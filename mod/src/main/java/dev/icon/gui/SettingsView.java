package dev.icon.gui;

import dev.icon.core.Input;
import dev.icon.setting.Bind;
import dev.icon.setting.BoolSetting;
import dev.icon.setting.ColorSetting;
import dev.icon.setting.ItemListSetting;
import dev.icon.setting.KeySetting;
import dev.icon.setting.ModeSetting;
import dev.icon.setting.NumberSetting;
import dev.icon.setting.RangeSetting;
import dev.icon.setting.Setting;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;

/**
 * Liste von Einstellungen mit animierten Bedienelementen.
 * Wird fuer Moduleinstellungen und die Icon-Einstellungen genutzt.
 */
final class SettingsView {
	private static final float ROW_GAP = 6, PICKER_H = 112;

	private final IconScreen screen;
	private final Map<Setting<?>, RowState> states = new HashMap<>();
	private Setting<?> dragging;
	private int dragPart; // 0 Wert/unten, 1 oben (Bereich), 2 SV-Feld, 3 Farbton, 4 Deckkraft
	private KeySetting capturing;
	private ColorSetting openColor;
	private String highlight = "";
	private float x, y, w;

	private static final class RowState {
		final Anim hover = new Anim(0, 150);
		final Anim value = new Anim(-1, 180);
		final Anim seg = new Anim(-1, 200);
		final Anim open = new Anim(0, 220);
		float hue = -1;
		float[] segX, segW;
		final Spring segPos = new Spring(380, 26), segWidth = new Spring(380, 26);
	}

	SettingsView(IconScreen screen) {
		this.screen = screen;
	}

	void setHighlight(String query) { highlight = query.toLowerCase(Locale.ROOT); }
	boolean capturing() { return capturing != null; }
	boolean dragging() { return dragging != null; }

	private RowState state(Setting<?> s) {
		return states.computeIfAbsent(s, k -> new RowState());
	}

	static float rowHeight(Setting<?> s, float open) {
		float base = s instanceof NumberSetting || s instanceof RangeSetting ? 40 : 30;
		if (s instanceof ColorSetting) base += PICKER_H * open;
		return base;
	}

	/** Gesamthoehe aller sichtbaren Zeilen. */
	float height(List<Setting<?>> list) {
		float h = 0;
		for (Setting<?> s : list) if (s.isVisible()) h += rowHeight(s, state(s).open.get()) + ROW_GAP;
		return h;
	}

	void render(Canvas c, List<Setting<?>> list, float x, float y, float w, double mx, double my, boolean mouseInside) {
		this.x = x; this.y = y; this.w = w;
		float cy = y;
		for (Setting<?> s : list) {
			if (!s.isVisible()) continue;
			RowState st = state(s);
			float rh = rowHeight(s, st.open.get());
			boolean hover = mouseInside && mx >= x && mx < x + w && my >= cy && my < cy + rh;
			st.hover.set(hover ? 1 : 0);
			float hv = st.hover.get();
			boolean hit = !highlight.isEmpty() && s.name().toLowerCase(Locale.ROOT).contains(highlight);
			if (hv > 0.01f || hit) c.rect(x - 8, cy, w + 16, rh, Theme.R_CONTROL, hit ? Theme.alpha(Theme.accentA(), 0.16f) : Theme.alpha(0x0AFFFFFF, hv));
			if (hover) screen.setTooltip(s.tooltip());
			row(c, s, st, x, cy, w, mx, my, hv);
			cy += rh + ROW_GAP;
		}
	}

	private void row(Canvas c, Setting<?> s, RowState st, float x, float y, float w, double mx, double my, float hv) {
		float right = x + w;
		c.text(s.name(), x, y + 8, Fonts.BODY, Theme.TEXT);
		float cr = right;
		if (!s.isDefault()) {
			boolean hr = mx >= right - 14 && mx < right + 2 && my >= y + 4 && my < y + 24;
			c.text("\u21BA", right - 10, y + 7, Fonts.BODY, hr ? Theme.TEXT : Theme.FAINT);
			if (hr) screen.setTooltip("Auf Standard zurücksetzen");
			cr -= 20;
		}
		switch (s) {
			case BoolSetting b -> {
				st.value.set(b.get() ? 1 : 0);
				if (st.value.target() == -1) st.value.snap(b.get() ? 1 : 0);
				Controls.toggle(c, cr - Controls.SWITCH_W, y + 7, st.value.get(), true, hv);
			}
			case NumberSetting n -> {
				c.textRight(n.format(), cr, y + 8, Fonts.SMALL, Theme.MUTED);
				float f = (float) n.fraction();
				if (dragging == n) st.value.snap(f); else st.value.set(f);
				Controls.slider(c, x + 6, y + 30, w - 12, st.value.get(), 0, false, hv);
			}
			case RangeSetting r -> {
				c.textRight(r.format(), cr, y + 8, Fonts.SMALL, Theme.MUTED);
				double span = r.max() - r.min();
				float a = (float) ((r.low() - r.min()) / span), b = (float) ((r.high() - r.min()) / span);
				if (dragging == r) { st.value.snap(a); st.seg.snap(b); } else { st.value.set(a); st.seg.set(b); }
				Controls.slider(c, x + 6, y + 30, w - 12, st.value.get(), st.seg.get(), true, hv);
			}
			case ModeSetting<?> m -> mode(c, m, st, cr, y, mx, my);
			case KeySetting k -> {
				String label = k == capturing ? "Taste drücken…" : Input.name(k.get()).getString();
				float bw = Math.max(44, c.width(label, Fonts.SMALL) + 18);
				boolean hb = mx >= cr - bw && mx < cr && my >= y + 4 && my < y + 26;
				int bg = k == capturing ? Theme.alpha(Theme.accentA(), 0.35f) : hb ? Theme.CARD_HOVER : Theme.CARD;
				c.rect(cr - bw, y + 4, bw, 22, 6, bg);
				c.border(cr - bw, y + 4, bw, 22, 6, 1, k == capturing ? Theme.accentA() : Theme.LINE);
				c.textCenter(label, cr - bw / 2, y + 8, Fonts.SMALL, Theme.TEXT);
			}
			case ColorSetting col -> color(c, col, st, x, cr, y, w);
			case ItemListSetting l -> c.textRight(l.get().size() + " Items", cr, y + 8, Fonts.SMALL, Theme.MUTED);
			default -> {}
		}
	}

	private void mode(Canvas c, ModeSetting<?> m, RowState st, float right, float y, double mx, double my) {
		Enum<?>[] opts = m.options();
		float total = 0;
		float[] widths = new float[opts.length];
		for (int i = 0; i < opts.length; i++) {
			widths[i] = c.width(((ModeSetting.Named) opts[i]).displayName(), Fonts.LABEL) + 16;
			total += widths[i];
		}
		float x0 = right - total - 4;
		c.rect(x0, y + 3, total + 4, 24, 8, 0x0FFFFFFF);
		c.border(x0, y + 3, total + 4, 24, 8, 1, 0x0FFFFFFF);
		float sx = x0 + 2, selX = 0, selW = 0;
		for (int i = 0; i < opts.length; i++) {
			if (opts[i] == m.get()) { selX = sx; selW = widths[i]; }
			sx += widths[i];
		}
		st.segPos.set(selX);
		st.segWidth.set(selW);
		float stretch = Math.min(10, Math.abs(st.segPos.velocity()) * 0.015f);
		float segX = st.segPos.get() - stretch / 2, segW = st.segWidth.get() + stretch;
		c.shadow(segX, y + 6, segW, 20, 6, 8, Theme.alpha(Theme.accentA(), 0.35f));
		c.gradientH(segX, y + 5, segW, 20, 6, Theme.alpha(Theme.accentA(), 0.6f), Theme.alpha(Theme.accentB(), 0.6f));
		if (st.segX == null || st.segX.length != opts.length) { st.segX = new float[opts.length]; st.segW = new float[opts.length]; }
		sx = x0 + 2;
		for (int i = 0; i < opts.length; i++) {
			st.segX[i] = sx;
			st.segW[i] = widths[i];
			boolean sel = opts[i] == m.get();
			c.textCenter(((ModeSetting.Named) opts[i]).displayName(), sx + widths[i] / 2, y + 8, sel ? Fonts.LABEL : Fonts.SMALL, sel ? (Theme.onAccent() == Theme.TEXT ? Theme.TEXT : 0xFF111114) : Theme.MUTED);
			sx += widths[i];
		}
	}

	private void color(Canvas c, ColorSetting col, RowState st, float x, float right, float y, float w) {
		int argb = col.argb();
		String hex = ColorSetting.toHex(argb);
		c.textRight(hex, right - 32, y + 8, Fonts.SMALL, Theme.MUTED);
		c.rect(right - 26, y + 6, 26, 18, 5, 0xFF000000 | argb);
		c.border(right - 26, y + 6, 26, 18, 5, 1, 0x33FFFFFF);
		st.open.set(col == openColor ? 1 : 0);
		float o = st.open.get();
		if (o < 0.02f) return;
		float alphaOld = c.alpha;
		c.alpha *= o;
		float[] hsv = hsv(argb);
		if (st.hue < 0 || hsv[1] > 0.02f && hsv[2] > 0.02f) st.hue = hsv[0];
		float px = x, py = y + 32, sw = w - 56, sh = 92;
		int hueColor = 0xFF000000 | java.awt.Color.HSBtoRGB(st.hue, 1, 1);
		c.corners(px, py, sw, sh, 6, 0xFFFFFFFF, hueColor, 0xFF000000, 0xFF000000);
		float kx = px + hsv[1] * sw, ky = py + (1 - hsv[2]) * sh;
		c.border(kx - 5, ky - 5, 10, 10, 5, 2, Theme.TEXT);
		float hx = px + sw + 8;
		for (int i = 0; i < 6; i++) {
			int top = 0xFF000000 | java.awt.Color.HSBtoRGB(i / 6f, 1, 1), bot = 0xFF000000 | java.awt.Color.HSBtoRGB((i + 1) / 6f, 1, 1);
			c.gradientV(hx, py + i * sh / 6, 16, sh / 6 + 0.5f, i == 0 || i == 5 ? 3 : 0, top, bot);
		}
		c.rect(hx - 2, py + st.hue * sh - 1.5f, 20, 3, 1.5f, Theme.TEXT);
		float ax = hx + 24;
		c.gradientV(ax, py, 16, sh, 3, 0xFF000000 | argb, argb & 0x00FFFFFF | 0x10000000);
		c.border(ax, py, 16, sh, 3, 1, 0x33FFFFFF);
		float aY = py + (1 - ((argb >>> 24) & 0xFF) / 255f) * sh;
		c.rect(ax - 2, aY - 1.5f, 20, 3, 1.5f, Theme.TEXT);
		c.alpha = alphaOld;
	}

	private static float[] hsv(int argb) {
		return java.awt.Color.RGBtoHSB((argb >> 16) & 0xFF, (argb >> 8) & 0xFF, argb & 0xFF, null);
	}

	/** Klick; gibt true zurueck, wenn er verarbeitet wurde. */
	boolean mouseClicked(List<Setting<?>> list, double mx, double my, int button) {
		if (capturing != null) {
			if (button >= GLFW.GLFW_MOUSE_BUTTON_MIDDLE) capturing.set(Bind.mouse(button));
			capturing = null;
			return true;
		}
		float cy = y;
		for (Setting<?> s : list) {
			if (!s.isVisible()) continue;
			RowState st = state(s);
			float rh = rowHeight(s, st.open.get());
			if (my >= cy && my < cy + rh && mx >= x - 8 && mx < x + w + 8) return clickRow(s, st, cy, mx, my, button);
			cy += rh + ROW_GAP;
		}
		return false;
	}

	private boolean clickRow(Setting<?> s, RowState st, float ry, double mx, double my, int button) {
		float right = x + w;
		if (!s.isDefault() && mx >= right - 14 && my < ry + 26) {
			s.reset();
			return true;
		}
		float cr = s.isDefault() ? right : right - 20;
		switch (s) {
			case BoolSetting b -> { if (button == 0) b.toggle(); }
			case ModeSetting<?> m -> selectMode(m, st, mx, button);
			case KeySetting k -> { if (button == 0) capturing = k; }
			case NumberSetting n -> {
				if (my >= ry + 22) { dragging = n; dragPart = 0; mouseDragged(mx, my); }
			}
			case RangeSetting r -> {
				if (my >= ry + 22) {
					double f = (mx - x - 6) / (w - 12);
					double v = r.min() + f * (r.max() - r.min());
					dragPart = Math.abs(v - r.high()) < Math.abs(v - r.low()) || v > r.high() ? 1 : 0;
					dragging = r;
					mouseDragged(mx, my);
				}
			}
			case ColorSetting col -> {
				if (my < ry + 30) {
					openColor = openColor == col ? null : col;
				} else if (openColor == col) {
					float py = ry + 32, sw = w - 56, sh = 92, hx = x + sw + 8, ax = hx + 24;
					if (mx < x + sw) dragPart = 2;
					else if (mx >= hx && mx < hx + 16) dragPart = 3;
					else if (mx >= ax && mx < ax + 16) dragPart = 4;
					else return true;
					dragging = col;
					colorDragY = py;
					colorH = sh;
					colorW = sw;
					mouseDragged(mx, my);
				}
			}
			default -> {}
		}
		return true;
	}

	private float colorDragY, colorH, colorW;

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static void selectMode(ModeSetting m, RowState st, double mx, int button) {
		if (st.segX != null) {
			for (int i = 0; i < st.segX.length; i++) {
				if (mx >= st.segX[i] && mx < st.segX[i] + st.segW[i]) {
					m.set(m.options()[i]);
					return;
				}
			}
		}
		m.cycle(button == 1 ? -1 : 1);
	}

	boolean mouseDragged(double mx, double my) {
		if (dragging == null) return false;
		switch (dragging) {
			case NumberSetting n -> n.setFraction(clamp((mx - x - 6) / (w - 12)));
			case RangeSetting r -> {
				double v = r.min() + clamp((mx - x - 6) / (w - 12)) * (r.max() - r.min());
				if (dragPart == 1) r.setHigh(v); else r.setLow(v);
			}
			case ColorSetting col -> {
				RowState st = state(col);
				int argb = col.argb();
				float[] hsv = hsv(argb);
				float hue = st.hue >= 0 ? st.hue : hsv[0];
				int alpha = (argb >>> 24) & 0xFF;
				float fy = (float) clamp((my - colorDragY) / colorH);
				switch (dragPart) {
					case 2 -> {
						float sat = (float) clamp((mx - x) / colorW);
						argb = (alpha << 24) | (java.awt.Color.HSBtoRGB(hue, sat, 1 - fy) & 0xFFFFFF);
					}
					case 3 -> {
						st.hue = Math.min(0.999f, fy);
						argb = (alpha << 24) | (java.awt.Color.HSBtoRGB(st.hue, Math.max(hsv[1], 0.01f), Math.max(hsv[2], 0.01f)) & 0xFFFFFF);
					}
					case 4 -> argb = (Math.round((1 - fy) * 255) << 24) | (argb & 0xFFFFFF);
					default -> {}
				}
				col.set(argb);
			}
			default -> {}
		}
		return true;
	}

	void mouseReleased() { dragging = null; }

	/** Tastenbelegung: Esc bricht ab, Entf/Ruecktaste loescht. */
	boolean keyPressed(KeyEvent e) {
		if (capturing == null) return false;
		if (e.key() == GLFW.GLFW_KEY_DELETE || e.key() == GLFW.GLFW_KEY_BACKSPACE) capturing.set(Bind.NONE);
		else if (e.key() != GLFW.GLFW_KEY_ESCAPE) capturing.set(Bind.key(e.key()));
		capturing = null;
		return true;
	}

	private static double clamp(double v) { return Math.max(0, Math.min(1, v)); }
}
