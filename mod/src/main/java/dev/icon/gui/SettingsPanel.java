package dev.icon.gui;

import dev.icon.core.Access;
import dev.icon.core.Input;
import dev.icon.module.Module;
import dev.icon.setting.Bind;
import dev.icon.setting.BoolSetting;
import dev.icon.setting.KeySetting;
import dev.icon.setting.ModeSetting;
import dev.icon.setting.NumberSetting;
import dev.icon.setting.RangeSetting;
import dev.icon.setting.Setting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.lwjgl.glfw.GLFW;

/** Rechte Spalte: Einstellungen des gewaehlten Moduls. */
final class SettingsPanel {
	private static final int PAD = 12, RESET_W = 84;
	private final IconScreen screen;
	private Module module;
	private int x, y, w, h, scroll, contentHeight;
	private Setting<?> dragging;
	private boolean dragHigh;
	private KeySetting capturing;

	SettingsPanel(IconScreen screen) {
		this.screen = screen;
	}

	Module module() { return module; }

	void show(Module m) {
		module = m;
		scroll = 0;
		capturing = null;
		dragging = null;
	}

	boolean capturing() { return capturing != null; }

	void render(GuiGraphics g, int x, int y, int w, int h, double mx, double my) {
		this.x = x; this.y = y; this.w = w; this.h = h;
		Ui.rect(g, x, y, w, h, Theme.CARD);
		if (module == null) return;
		g.enableScissor(x, y, x + w, y + h);
		int cy = y + PAD - scroll;
		int right = x + w - PAD;

		Ui.text(g, module.name(), x + PAD, cy, Theme.TEXT);
		boolean resetHover = Ui.inside(mx, my, right - RESET_W, cy - 3, RESET_W, 14);
		Ui.button(g, right - RESET_W, cy - 3, RESET_W, 14, "Zurücksetzen", resetHover);
		cy += 14;
		for (FormattedCharSequence line : Ui.font().split(Component.literal(module.description()), w - 2 * PAD)) {
			g.drawString(Ui.font(), line, x + PAD, cy, Theme.MUTED, false);
			cy += 10;
		}
		if (Access.isBlocked(module)) {
			Ui.text(g, Access.NOT_GRANTED_HINT, x + PAD, cy + 2, Theme.WARN);
			cy += 12;
		}
		if (module.compatHint() != null) {
			for (FormattedCharSequence line : Ui.font().split(Component.literal(module.compatHint()), w - 2 * PAD)) {
				g.drawString(Ui.font(), line, x + PAD, cy + 2, Theme.WARN, false);
				cy += 10;
			}
			cy += 2;
		}
		cy += 8;

		for (Setting<?> s : module.settings()) {
			if (!s.isVisible()) continue;
			int rowH = rowHeight(s);
			boolean hover = Ui.inside(mx, my, x, cy - 2, w, rowH) && my >= y && my < y + h;
			if (hover) {
				Ui.rect(g, x + 4, cy - 2, w - 8, rowH, 0x08FFFFFF);
				screen.setTooltip(s.tooltip());
			}
			renderRow(g, s, x + PAD, cy, w - 2 * PAD, mx, my);
			cy += rowH + 4;
		}
		contentHeight = cy + scroll - y;
		g.disableScissor();
	}

	private static int rowHeight(Setting<?> s) {
		return s instanceof NumberSetting || s instanceof RangeSetting ? 28 : 16;
	}

	private void renderRow(GuiGraphics g, Setting<?> s, int rx, int ry, int rw, double mx, double my) {
		int right = rx + rw;
		Ui.text(g, s.name(), rx, ry + 4, Theme.TEXT);
		int controlRight = right;
		if (!s.isDefault()) {
			boolean hr = Ui.inside(mx, my, right - 12, ry + 1, 12, 14);
			Ui.text(g, "\u21BA", right - 9, ry + 4, hr ? Theme.TEXT : Theme.MUTED);
			controlRight -= 16;
		}
		switch (s) {
			case BoolSetting b -> Ui.toggle(g, controlRight - 26, ry + 1, b.get(), true);
			case NumberSetting n -> {
				Ui.textRight(g, n.format(), controlRight, ry + 4, Theme.MUTED);
				slider(g, rx, ry + 18, rw, n.fraction(), -1);
			}
			case RangeSetting r -> {
				Ui.textRight(g, r.format(), controlRight, ry + 4, Theme.MUTED);
				double span = r.max() - r.min();
				slider(g, rx, ry + 18, rw, (r.low() - r.min()) / span, (r.high() - r.min()) / span);
			}
			case ModeSetting<?> m -> {
				String label = "< " + m.get().displayName() + " >";
				Ui.textRight(g, label, controlRight, ry + 4, Theme.TEXT);
			}
			case KeySetting k -> {
				String label = k == capturing ? "Taste drücken..." : Input.name(k.get()).getString();
				int bw = Math.max(40, Ui.font().width(label) + 10);
				Ui.button(g, controlRight - bw, ry, bw, 16, label, Ui.inside(mx, my, controlRight - bw, ry, bw, 16) || k == capturing);
			}
			default -> Ui.textRight(g, String.valueOf(s.get()), controlRight, ry + 4, Theme.MUTED);
		}
	}

	private static void slider(GuiGraphics g, int x, int y, int w, double a, double b) {
		Ui.rect(g, x, y + 2, w, 3, Theme.TRACK_OFF);
		if (b < 0) {
			int px = x + (int) Math.round(a * (w - 6));
			Ui.rect(g, x, y + 2, px - x + 3, 3, Theme.ACCENT_A);
			Ui.rect(g, px, y, 6, 7, Theme.TEXT);
		} else {
			int pa = x + (int) Math.round(a * (w - 6)), pb = x + (int) Math.round(b * (w - 6));
			Ui.rect(g, pa + 3, y + 2, pb - pa, 3, Theme.ACCENT_A);
			Ui.rect(g, pa, y, 6, 7, Theme.TEXT);
			Ui.rect(g, pb, y, 6, 7, Theme.TEXT);
		}
	}

	boolean mouseClicked(double mx, double my, int button) {
		if (capturing != null) {
			if (button >= GLFW.GLFW_MOUSE_BUTTON_MIDDLE) capturing.set(Bind.mouse(button));
			capturing = null;
			return true;
		}
		if (module == null || !Ui.inside(mx, my, x, y, w, h)) return false;
		int cy = y + PAD - scroll;
		int right = x + w - PAD;
		if (Ui.inside(mx, my, right - RESET_W, cy - 3, RESET_W, 14) && button == 0) {
			module.resetAll();
			return true;
		}
		cy += 14 + Ui.font().split(Component.literal(module.description()), w - 2 * PAD).size() * 10;
		if (Access.isBlocked(module)) cy += 12;
		if (module.compatHint() != null) cy += Ui.font().split(Component.literal(module.compatHint()), w - 2 * PAD).size() * 10 + 2;
		cy += 8;
		for (Setting<?> s : module.settings()) {
			if (!s.isVisible()) continue;
			int rowH = rowHeight(s);
			if (my >= cy - 2 && my < cy - 2 + rowH + 4) return clickRow(s, x + PAD, cy, w - 2 * PAD, mx, my, button);
			cy += rowH + 4;
		}
		return true;
	}

	private boolean clickRow(Setting<?> s, int rx, int ry, int rw, double mx, double my, int button) {
		int right = rx + rw;
		if (!s.isDefault() && Ui.inside(mx, my, right - 12, ry + 1, 12, 14)) {
			s.reset();
			return true;
		}
		switch (s) {
			case BoolSetting b -> { if (button == 0) b.toggle(); }
			case ModeSetting<?> m -> m.cycle(button == 1 ? -1 : 1);
			case KeySetting k -> { if (button == 0) capturing = k; }
			case NumberSetting n -> {
				if (my >= ry + 14) {
					dragging = n;
					mouseDragged(mx, my);
				}
			}
			case RangeSetting r -> {
				if (my >= ry + 14) {
					double f = (mx - rx - 3) / (rw - 6.0);
					double v = r.min() + f * (r.max() - r.min());
					dragHigh = Math.abs(v - r.high()) < Math.abs(v - r.low()) || (v > r.high());
					dragging = r;
					mouseDragged(mx, my);
				}
			}
			default -> {}
		}
		return true;
	}

	boolean mouseDragged(double mx, double my) {
		if (dragging == null) return false;
		int rx = x + PAD, rw = w - 2 * PAD;
		double f = Math.max(0, Math.min(1, (mx - rx - 3) / (rw - 6.0)));
		if (dragging instanceof NumberSetting n) n.setFraction(f);
		else if (dragging instanceof RangeSetting r) {
			double v = r.min() + f * (r.max() - r.min());
			if (dragHigh) r.setHigh(v); else r.setLow(v);
		}
		return true;
	}

	void mouseReleased() { dragging = null; }

	boolean mouseScrolled(double mx, double my, double amount) {
		if (module == null || !Ui.inside(mx, my, x, y, w, h)) return false;
		scroll = (int) Math.max(0, Math.min(Math.max(0, contentHeight - h), scroll - amount * 16));
		return true;
	}

	/** Tastenbelegung: Esc bricht ab, Entf/Ruecktaste loescht. */
	boolean keyPressed(int key) {
		if (capturing == null) return false;
		if (key == GLFW.GLFW_KEY_DELETE || key == GLFW.GLFW_KEY_BACKSPACE) capturing.set(Bind.NONE);
		else if (key != GLFW.GLFW_KEY_ESCAPE) capturing.set(Bind.key(key));
		capturing = null;
		return true;
	}

}
