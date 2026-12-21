package dev.icon.gui;

import dev.icon.core.Access;
import dev.icon.core.Icon;
import dev.icon.core.Input;
import dev.icon.module.Category;
import dev.icon.module.Module;
import dev.icon.setting.Bind;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;

/**
 * Modul-Karten in zwei Spalten, rechts die Einstellungen.
 * Linksklick schaltet, Rechtsklick oeffnet die Einstellungen, Mittelklick belegt die Taste.
 */
final class ModulesPage implements Page {
	private static final int GAP = 8, CARD_H = 52, PANEL_W = 272;
	private final IconScreen screen;
	private final SettingsPanel settings;
	private Category category;
	private int x, y, w, h, scroll, contentHeight;
	private Module bindingCard;

	ModulesPage(IconScreen screen, Category category) {
		this.screen = screen;
		this.settings = new SettingsPanel(screen);
		this.category = category;
	}

	Category category() { return category; }

	void setCategory(Category c) {
		if (c == category) return;
		category = c;
		scroll = 0;
		bindingCard = null;
		settings.show(null);
	}

	private List<Module> modules() { return Icon.modules().in(category); }

	private int gridWidth() { return settings.module() != null ? w - PANEL_W - GAP : w; }

	@Override public void render(GuiGraphics g, int x, int y, int w, int h, double mx, double my) {
		this.x = x; this.y = y; this.w = w; this.h = h;
		int gw = gridWidth();
		int cw = (gw - GAP) / 2;
		List<Module> list = modules();
		g.enableScissor(x, y, x + gw, y + h);
		for (int i = 0; i < list.size(); i++) {
			int cx = x + (i % 2) * (cw + GAP);
			int cy = y + (i / 2) * (CARD_H + GAP) - scroll;
			if (cy + CARD_H < y || cy > y + h) continue;
			card(g, list.get(i), cx, cy, cw, mx, my);
		}
		contentHeight = ((list.size() + 1) / 2) * (CARD_H + GAP);
		g.disableScissor();
		if (settings.module() != null) settings.render(g, x + gw + GAP, y, PANEL_W, h, mx, my);
	}

	private void card(GuiGraphics g, Module m, int cx, int cy, int cw, double mx, double my) {
		boolean blocked = Access.isBlocked(m);
		boolean hover = Ui.inside(mx, my, cx, cy, cw, CARD_H) && Ui.inside(mx, my, x, y, gridWidth(), h);
		int bg = m == settings.module() ? Theme.CARD_SELECTED : hover ? Theme.CARD_HOVER : Theme.CARD;
		Ui.rect(g, cx, cy, cw, CARD_H, bg);
		int textColor = blocked ? Theme.DISABLED : Theme.TEXT;
		Ui.text(g, Ui.fit(m.name(), cw - 52), cx + 12, cy + 10, textColor);
		if (m.restricted()) Ui.text(g, "G", cx + 16 + Ui.font().width(Ui.fit(m.name(), cw - 52)), cy + 10, Theme.alpha(Theme.ACCENT_B, blocked ? 0.4f : 1f));
		String sub = blocked ? Access.NOT_GRANTED_HINT : m.description();
		Ui.text(g, Ui.fit(sub, cw - 24), cx + 12, cy + 23, blocked ? Theme.WARN : Theme.MUTED);
		String bind = m == bindingCard ? "Taste drücken... (Esc: abbrechen, Entf: löschen)" : "Taste: " + Input.name(m.bind().get()).getString();
		Ui.text(g, Ui.fit(bind, cw - 24), cx + 12, cy + 36, m == bindingCard ? Theme.ACCENT_B : Theme.MUTED);
		Ui.toggle(g, cx + cw - 38, cy + 8, m.isEnabled(), !blocked);
		if (hover) {
			if (m.compatHint() != null) screen.setTooltip(m.compatHint());
			else if (m.restricted()) screen.setTooltip("Geschütztes Modul: nur Singleplayer, Server auf diesem PC oder mit IconLab-Freigabe.");
		}
		if (m.compatHint() != null) Ui.text(g, "!", cx + cw - 46, cy + 11, Theme.WARN);
	}

	@Override public boolean mouseClicked(double mx, double my, int button) {
		if (bindingCard != null) {
			if (button >= GLFW.GLFW_MOUSE_BUTTON_MIDDLE) bindingCard.bind().set(Bind.mouse(button));
			bindingCard = null;
			return true;
		}
		if (settings.mouseClicked(mx, my, button)) return true;
		int gw = gridWidth();
		if (!Ui.inside(mx, my, x, y, gw, h)) return false;
		int cw = (gw - GAP) / 2;
		List<Module> list = modules();
		for (int i = 0; i < list.size(); i++) {
			int cx = x + (i % 2) * (cw + GAP);
			int cy = y + (i / 2) * (CARD_H + GAP) - scroll;
			if (!Ui.inside(mx, my, cx, cy, cw, CARD_H)) continue;
			Module m = list.get(i);
			switch (button) {
				case GLFW.GLFW_MOUSE_BUTTON_LEFT -> {
					if (Access.isBlocked(m)) screen.showBanner(Access.NOT_GRANTED_HINT);
					else m.toggle();
				}
				case GLFW.GLFW_MOUSE_BUTTON_RIGHT -> settings.show(settings.module() == m ? null : m);
				case GLFW.GLFW_MOUSE_BUTTON_MIDDLE -> bindingCard = m;
				default -> {}
			}
			return true;
		}
		return false;
	}

	@Override public boolean mouseDragged(double mx, double my) { return settings.mouseDragged(mx, my); }

	@Override public void mouseReleased() { settings.mouseReleased(); }

	@Override public boolean mouseScrolled(double mx, double my, double amount) {
		if (settings.mouseScrolled(mx, my, amount)) return true;
		scroll = (int) Math.max(0, Math.min(Math.max(0, contentHeight - h), scroll - amount * 20));
		return true;
	}

	@Override public boolean keyPressed(KeyEvent e) {
		if (bindingCard != null) {
			if (e.key() == GLFW.GLFW_KEY_DELETE || e.key() == GLFW.GLFW_KEY_BACKSPACE) bindingCard.bind().set(Bind.NONE);
			else if (e.key() != GLFW.GLFW_KEY_ESCAPE) bindingCard.bind().set(Bind.key(e.key()));
			bindingCard = null;
			return true;
		}
		return settings.keyPressed(e.key());
	}

	@Override public boolean capturesKeys() { return bindingCard != null || settings.capturing(); }
}
