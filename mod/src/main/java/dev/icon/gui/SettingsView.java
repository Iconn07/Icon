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
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;

/**
 * Liste von Einstellungen mit animierten Bedienelementen: Name links, Bedienelement rechts.
 * Breit genug: Slider in derselben Zeile. Viele Optionen: Auswahl mit Pfeilen statt Segmenten.
 */
final class SettingsView {
	private static final float ROW_GAP = 4, ROW_H = 32, PICKER_H = 112, INLINE_MIN_W = 330, STEPPER_W = 150;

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
		final Anim open = new Anim(0, 240);
		final Anim step = new Anim(1, 220);
		int stepDir;
		float hue = -1, top;
		float[] segX, segW;
		float stepX = -1;
		final Spring segPos = new Spring(380, 26), segWidth = new Spring(380, 26);
	}

	SettingsView(IconScreen screen) {
		this.screen = screen;
	}

	void setHighlight(String query) { highlight = query.toLowerCase(Locale.ROOT); }
	boolean capturing() { return capturing != null; }
	boolean dragging() { return dragging != null; }

	/** Klappt den Farbwaehler einer Farbe auf. */
	void openPicker(ColorSetting c) { openColor = c; }

	private RowState state(Setting<?> s) {
		return states.computeIfAbsent(s, k -> new RowState());
	}

	private static boolean inline(float w) { return w >= INLINE_MIN_W; }

	private static float rowHeight(Setting<?> s, float open, float w) {
		boolean slider = s instanceof NumberSetting || s instanceof RangeSetting;
		float base = slider && !inline(w) ? 44 : ROW_H;
		if (s instanceof ColorSetting) base += PICKER_H * open;
		return base;
	}

	/** Gesamthoehe aller sichtbaren Zeilen bei Breite {@code w}. */
	float height(List<Setting<?>> list, float w) {
		float h = 0;
		for (Setting<?> s : list) if (s.isVisible()) h += rowHeight(s, state(s).open.get(), w) + ROW_GAP;
		return Math.max(0, h - ROW_GAP);
	}

	/** Mitte des Bedienelements einer Zeile (nach dem letzten Zeichnen), fuer Spieltests. */
	float[] controlCenter(Setting<?> s) {
		RowState st = states.get(s);
		if (st == null) return null;
		return new float[] {x + w - 13, st.top + ROW_H / 2};
	}

	void render(Canvas c, List<Setting<?>> list, float x, float y, float w, double mx, double my, boolean mouseInside) {
		this.x = x; this.y = y; this.w = w;
		float cy = y;
		for (Setting<?> s : list) {
			if (!s.isVisible()) continue;
			RowState st = state(s);
			float rh = rowHeight(s, st.open.get(), w);
			st.top = cy;
			boolean hover = mouseInside && mx >= x - 8 && mx < x + w + 8 && my >= cy && my < cy + rh;
			st.hover.set(hover ? 1 : 0);
			float hv = st.hover.get();
			boolean hit = !highlight.isEmpty() && s.name().toLowerCase(Locale.ROOT).contains(highlight);
			if (hv > 0.01f || hit) c.rect(x - 10, cy, w + 20, rh, Theme.R_CONTROL, hit ? Theme.alpha(Theme.accentA(), 0.16f) : Theme.alpha(0x09FFFFFF, hv));
			if (hover) screen.setTooltip(s.tooltip());
			row(c, s, st, x, cy, w, mx, my, hv);
			cy += rh + ROW_GAP;
		}
	}

	private void row(Canvas c, Setting<?> s, RowState st, float x, float y, float w, double mx, double my, float hv) {
		float right = x + w;
		float ty = y + (ROW_H - Fonts.BODY.lineHeight()) / 2;
		c.text(s.name(), x, ty, Fonts.BODY, Theme.TEXT);
		float cr = right;
		if (!s.isDefault()) {
			boolean hr = mx >= right - 14 && mx < right + 4 && my >= y + 6 && my < y + 26;
			c.text("\u21BA", right - 10, ty - 1, Fonts.BODY, hr ? Theme.TEXT : Theme.FAINT);
			if (hr) screen.setTooltip("Auf Standard zurücksetzen");
			cr -= 22;
		}
		float cy = y + ROW_H / 2;
		switch (s) {
			case BoolSetting b -> {
				if (st.value.target() == -1) st.value.snap(b.get() ? 1 : 0);
				st.value.set(b.get() ? 1 : 0);
				Controls.toggle(c, cr - Controls.SWITCH_W, cy - Controls.SWITCH_H / 2, st.value.get(), true, hv);
			}
			case NumberSetting n -> {
				float f = (float) n.fraction();
				if (dragging == n) st.value.snap(f); else st.value.set(f);
				if (st.value.target() == -1) st.value.snap(f);
				if (inline(w)) {
					float[] t = track(false);
					c.textRight(n.format(), right - 22, ty, Fonts.LABEL, Theme.TEXT);
					Controls.slider(c, t[0], cy, t[1], st.value.get(), 0, false, hv);
				} else {
					c.textRight(n.format(), cr, ty, Fonts.SMALL, Theme.MUTED);
					Controls.slider(c, x + 7, y + 34, w - 14, st.value.get(), 0, false, hv);
				}
			}
			case RangeSetting r -> {
				double span = r.max() - r.min();
				float a = (float) ((r.low() - r.min()) / span), b = (float) ((r.high() - r.min()) / span);
				if (dragging == r) { st.value.snap(a); st.seg.snap(b); } else { st.value.set(a); st.seg.set(b); }
				if (st.value.target() == -1) { st.value.snap(a); st.seg.snap(b); }
				if (inline(w)) {
					float[] t = track(true);
					c.textRight(r.format(), right - 22, ty, Fonts.LABEL, Theme.TEXT);
					Controls.slider(c, t[0], cy, t[1], st.value.get(), st.seg.get(), true, hv);
				} else {
					c.textRight(r.format(), cr, ty, Fonts.SMALL, Theme.MUTED);
					Controls.slider(c, x + 7, y + 34, w - 14, st.value.get(), st.seg.get(), true, hv);
				}
			}
			case ModeSetting<?> m -> mode(c, m, st, x, cr, y, w, mx, my);
			case KeySetting k -> {
				String label = k == capturing ? "Taste drücken…" : Input.name(k.get()).getString();
				float bw = Math.max(48, c.width(label, Fonts.SMALL) + 20);
				boolean hb = mx >= cr - bw && mx < cr && my >= y + 5 && my < y + 27;
				int bg = k == capturing ? Theme.alpha(Theme.accentA(), 0.35f) : hb ? Theme.CARD_HOVER : 0x0FFFFFFF;
				c.rect(cr - bw, y + 5, bw, 22, 7, bg);
				c.border(cr - bw, y + 5, bw, 22, 7, 1, k == capturing ? Theme.accentA() : Theme.LINE);
				c.textCenter(label, cr - bw / 2, y + 10, Fonts.SMALL, Theme.TEXT);
			}
			case ColorSetting col -> color(c, col, st, x, cr, y, w);
			case ItemListSetting l -> c.textRight(l.get().size() + " Items", cr, ty, Fonts.SMALL, Theme.MUTED);
			default -> {}
		}
	}

	private float sliderX(float w) { return x + Math.max(120, w * 0.42f); }

	private static String label(Enum<?> e) { return ((ModeSetting.Named) e).displayName(); }

	private void mode(Canvas c, ModeSetting<?> m, RowState st, float x, float right, float y, float w, double mx, double my) {
		Enum<?>[] opts = m.options();
		float total = 0;
		float[] widths = new float[opts.length];
		for (int i = 0; i < opts.length; i++) {
			widths[i] = c.width(label(opts[i]), Fonts.LABEL) + 18;
			total += widths[i];
		}
		float nameW = c.width(m.name(), Fonts.BODY) + 24;
		if (opts.length > 4 || total + 4 > right - x - nameW) {
			stepper(c, m, st, right, y, mx, my);
			return;
		}
		st.stepX = -1;
		float x0 = right - total - 4;
		c.rect(x0, y + 4, total + 4, 24, 9, 0x0FFFFFFF);
		c.border(x0, y + 4, total + 4, 24, 9, 1, 0x0DFFFFFF);
		float sx = x0 + 2, selX = 0, selW = 0;
		for (int i = 0; i < opts.length; i++) {
			if (opts[i] == m.get()) { selX = sx; selW = widths[i]; }
			sx += widths[i];
		}
		st.segPos.set(selX);
		st.segWidth.set(selW);
		float stretch = Math.min(10, Math.abs(st.segPos.velocity()) * 0.015f);
		float segX = st.segPos.get() - stretch / 2, segW = st.segWidth.get() + stretch;
		c.shadow(segX, y + 7, segW, 20, 7, 8, Theme.alpha(Theme.accentA(), 0.3f));
		c.gradientH(segX, y + 6, segW, 20, 7, Theme.alpha(Theme.accentA(), 0.75f), Theme.alpha(Theme.accentB(), 0.75f));
		c.gradientV(segX, y + 6, segW, 20, 7, 0x1FFFFFFF, 0x00FFFFFF);
		if (st.segX == null || st.segX.length != opts.length) { st.segX = new float[opts.length]; st.segW = new float[opts.length]; }
		sx = x0 + 2;
		for (int i = 0; i < opts.length; i++) {
			st.segX[i] = sx;
			st.segW[i] = widths[i];
			boolean sel = opts[i] == m.get();
			boolean hov = Controls.in(mx, my, sx, y + 4, widths[i], 24);
			int col = sel ? Theme.onAccent() : hov ? Theme.TEXT : Theme.MUTED;
			c.textCenter(label(opts[i]), sx + widths[i] / 2, y + 10, Fonts.LABEL, col);
			sx += widths[i];
		}
	}

	/** "‹ Wert ›": Klick links oder rechts blaettert, der Wert gleitet in Klickrichtung. */
	private void stepper(Canvas c, ModeSetting<?> m, RowState st, float right, float y, double mx, double my) {
		float sx = right - STEPPER_W, sy = y + 4, sh = 24;
		st.stepX = sx;
		boolean hl = Controls.in(mx, my, sx, sy, STEPPER_W / 2, sh), hr = Controls.in(mx, my, sx + STEPPER_W / 2, sy, STEPPER_W / 2, sh);
		c.rect(sx, sy, STEPPER_W, sh, 9, 0x0FFFFFFF);
		c.border(sx, sy, STEPPER_W, sh, 9, 1, 0x0DFFFFFF);
		Controls.arrow(c, sx + 13, sy + sh / 2, -1, hl ? Theme.TEXT : Theme.FAINT);
		Controls.arrow(c, sx + STEPPER_W - 13, sy + sh / 2, 1, hr ? Theme.TEXT : Theme.FAINT);
		float t = st.step.get();
		float old = c.alpha;
		c.scissor(sx + 22, sy, STEPPER_W - 44, sh);
		c.alpha = old * t;
		c.textCenter(c.fit(label(m.get()), STEPPER_W - 48, Fonts.LABEL), sx + STEPPER_W / 2 + (1 - t) * 14 * st.stepDir, sy + 6, Fonts.LABEL, Theme.TEXT);
		c.alpha = old;
		c.endScissor();
	}

	private void color(Canvas c, ColorSetting col, RowState st, float x, float right, float y, float w) {
		int argb = col.argb();
		String hex = ColorSetting.toHex(argb);
		c.textRight(hex, right - 34, y + 10, Fonts.SMALL, Theme.MUTED);
		c.rect(right - 26, y + 7, 26, 18, 6, 0xFF000000 | argb);
		c.border(right - 26, y + 7, 26, 18, 6, 1, 0x33FFFFFF);
		st.open.set(col == openColor ? 1 : 0);
		float o = st.open.get();
		if (o < 0.02f) return;
		float alphaOld = c.alpha;
		c.alpha *= o;
		float[] hsv = hsv(argb);
		if (st.hue < 0 || hsv[1] > 0.02f && hsv[2] > 0.02f) st.hue = hsv[0];
		float px = x, py = y + 34, sw = pickerW(w), sh = 92;
		int hueColor = 0xFF000000 | java.awt.Color.HSBtoRGB(st.hue, 1, 1);
		c.corners(px, py, sw, sh, 7, 0xFFFFFFFF, hueColor, 0xFF000000, 0xFF000000);
		float kx = px + hsv[1] * sw, ky = py + (1 - hsv[2]) * sh;
		c.border(kx - 5, ky - 5, 10, 10, 5, 2, Theme.TEXT);
		float hx = px + sw + 10;
		for (int i = 0; i < 6; i++) {
			int top = 0xFF000000 | java.awt.Color.HSBtoRGB(i / 6f, 1, 1), bot = 0xFF000000 | java.awt.Color.HSBtoRGB((i + 1) / 6f, 1, 1);
			c.gradientV(hx, py + i * sh / 6, 16, sh / 6 + 0.5f, i == 0 || i == 5 ? 4 : 0, top, bot);
		}
		c.rect(hx - 2, py + st.hue * sh - 1.5f, 20, 3, 1.5f, Theme.TEXT);
		float ax = hx + 26;
		c.gradientV(ax, py, 16, sh, 4, 0xFF000000 | argb, argb & 0x00FFFFFF | 0x10000000);
		c.border(ax, py, 16, sh, 4, 1, 0x33FFFFFF);
		float aY = py + (1 - ((argb >>> 24) & 0xFF) / 255f) * sh;
		c.rect(ax - 2, aY - 1.5f, 20, 3, 1.5f, Theme.TEXT);
		c.alpha = alphaOld;
	}

	private static float pickerW(float w) { return Math.min(w - 60, 260); }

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
			float rh = rowHeight(s, st.open.get(), w);
			if (my >= cy && my < cy + rh && mx >= x - 10 && mx < x + w + 10) return clickRow(s, st, cy, mx, my, button);
			cy += rh + ROW_GAP;
		}
		return false;
	}

	private boolean clickRow(Setting<?> s, RowState st, float ry, double mx, double my, int button) {
		float right = x + w;
		if (!s.isDefault() && mx >= right - 14 && my < ry + ROW_H) {
			s.reset();
			return true;
		}
		float cr = s.isDefault() ? right : right - 22;
		switch (s) {
			case BoolSetting b -> {
				if (button == 0) {
					b.toggle();
					Sounds.click(b.get() ? 1.15f : 0.9f);
				}
			}
			case ModeSetting<?> m -> {
				if (st.stepX >= 0) {
					if (mx >= st.stepX) step(m, st, mx < st.stepX + STEPPER_W / 2 ? -1 : 1);
				} else selectMode(m, st, mx, button);
			}
			case KeySetting k -> { if (button == 0) capturing = k; }
			case NumberSetting n -> {
				boolean onTrack = inline(w) ? mx >= sliderX(w) - 8 : my >= ry + 24;
				if (onTrack) { dragging = n; dragPart = 0; mouseDragged(mx, my); }
			}
			case RangeSetting r -> {
				boolean onTrack = inline(w) ? mx >= sliderX(w) - 8 : my >= ry + 24;
				if (onTrack) {
					float[] t = track(true);
					double f = (mx - t[0]) / t[1];
					double v = r.min() + f * (r.max() - r.min());
					dragPart = Math.abs(v - r.high()) < Math.abs(v - r.low()) || v > r.high() ? 1 : 0;
					dragging = r;
					mouseDragged(mx, my);
				}
			}
			case ColorSetting col -> {
				if (my < ry + ROW_H) {
					openColor = openColor == col ? null : col;
				} else if (openColor == col) {
					float py = ry + 34, sw = pickerW(w), sh = 92, hx = x + sw + 10, ax = hx + 26;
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
	private static void step(ModeSetting m, RowState st, int dir) {
		m.cycle(dir);
		st.stepDir = dir;
		st.step.snap(0);
		st.step.set(1);
		Sounds.click(1.05f);
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static void selectMode(ModeSetting m, RowState st, double mx, int button) {
		if (st.segX != null) {
			for (int i = 0; i < st.segX.length; i++) {
				if (mx >= st.segX[i] && mx < st.segX[i] + st.segW[i]) {
					if (m.get() != m.options()[i]) Sounds.click(1.05f);
					m.set(m.options()[i]);
					return;
				}
			}
		}
		m.cycle(button == 1 ? -1 : 1);
	}

	/** Spur eines Sliders: {Start, Breite}. Rechts bleibt immer Platz fuer Wert und Zuruecksetzen, damit nichts springt. */
	private float[] track(boolean range) {
		if (inline(w)) {
			float sx = sliderX(w);
			float vw = range ? 76 : 50;
			return new float[] {sx, x + w - 22 - vw - 10 - sx};
		}
		return new float[] {x + 7, w - 14};
	}

	boolean mouseDragged(double mx, double my) {
		if (dragging == null) return false;
		switch (dragging) {
			case NumberSetting n -> {
				float[] t = track(false);
				n.setFraction(clamp((mx - t[0]) / t[1]));
			}
			case RangeSetting r -> {
				float[] t = track(true);
				double v = r.min() + clamp((mx - t[0]) / t[1]) * (r.max() - r.min());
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
