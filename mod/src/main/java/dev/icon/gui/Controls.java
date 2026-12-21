package dev.icon.gui;

/** Gemeinsame Bedienelemente, gezeichnet mit dem SDF-Shader. */
final class Controls {
	private Controls() {}

	static final float SWITCH_W = 30, SWITCH_H = 16;

	static boolean in(double mx, double my, float x, float y, float w, float h) {
		return mx >= x && my >= y && mx < x + w && my < y + h;
	}

	/** Zeile in einer Liste (Karte mit Hover). */
	static void row(Canvas c, float x, float y, float w, float h, float hover, boolean active) {
		c.rect(x, y, w, h, Theme.R_CONTROL, Theme.mix(Theme.CARD, Theme.CARD_HOVER, hover));
		if (active) {
			c.gradientH(x, y, w, h, Theme.R_CONTROL, Theme.alpha(Theme.accentA(), 0.16f), Theme.alpha(Theme.accentB(), 0.08f));
			c.border(x, y, w, h, Theme.R_CONTROL, 1, Theme.alpha(Theme.accentA(), 0.6f));
		}
	}

	/** Schalter; {@code t} = 0 (aus) bis 1 (an), animiert. */
	static void toggle(Canvas c, float x, float y, float t, boolean enabled, float hover) {
		float fade = enabled ? 1 : 0.4f;
		int off = Theme.alpha(Theme.mix(Theme.TRACK, 0x2EFFFFFF, hover), fade);
		c.rect(x, y, SWITCH_W, SWITCH_H, SWITCH_H / 2, off);
		if (t > 0.01f) {
			float a = t * fade;
			c.gradientH(x, y, SWITCH_W, SWITCH_H, SWITCH_H / 2, Theme.alpha(Theme.accentA(), a), Theme.alpha(Theme.accentB(), a));
		}
		float knob = SWITCH_H - 4;
		float kx = x + 2 + (SWITCH_W - knob - 4) * t;
		c.shadow(kx, y + 2, knob, knob, knob / 2, 3, Theme.alpha(0x60000000, fade));
		c.rect(kx, y + 2, knob, knob, knob / 2, Theme.alpha(Theme.TEXT, enabled ? 1 : 0.6f));
	}

	/** Slider-Spur mit Fuellung von {@code a} bis {@code b} (0..1) und Knoepfen. */
	static void slider(Canvas c, float x, float y, float w, float a, float b, boolean range, float hover) {
		float h = 4;
		c.rect(x, y - h / 2, w, h, h / 2, Theme.TRACK);
		float xa = x + a * w, xb = x + b * w;
		float from = range ? xa : x, to = range ? xb : xa;
		if (to - from > 0.5f) c.gradientH(from, y - h / 2, to - from, h, h / 2, Theme.accentA(), Theme.accentB());
		knob(c, xa, y, hover);
		if (range) knob(c, xb, y, hover);
	}

	private static void knob(Canvas c, float cx, float cy, float hover) {
		float s = 12 + 2 * hover;
		if (hover > 0.01f) c.shadow(cx - s / 2, cy - s / 2, s, s, s / 2, 8, Theme.alpha(Theme.accentA(), 0.45f * hover));
		c.shadow(cx - s / 2, cy - s / 2 + 1, s, s, s / 2, 3, 0x70000000);
		c.rect(cx - s / 2, cy - s / 2, s, s, s / 2, Theme.TEXT);
	}

	/** Pillenfoermiger Knopf. */
	static void button(Canvas c, float x, float y, float w, float h, String label, float hover, boolean accent) {
		if (accent) {
			c.shadow(x, y + 2, w, h, Theme.R_CONTROL, 8 * hover, Theme.alpha(Theme.accentA(), 0.5f));
			c.gradientH(x, y, w, h, Theme.R_CONTROL, Theme.accentA(), Theme.accentB());
		} else {
			c.rect(x, y, w, h, Theme.R_CONTROL, Theme.mix(Theme.CARD, Theme.CARD_HOVER, hover));
			c.border(x, y, w, h, Theme.R_CONTROL, 1, Theme.LINE);
		}
		c.textCenter(label, x + w / 2, y + (h - Fonts.LABEL.lineHeight()) / 2 + 1, Fonts.LABEL, Theme.TEXT);
	}

	/** Kleines Etikett (z. B. Taste). */
	static float chip(Canvas c, float x, float y, String label, int bg, int fg) {
		float w = c.width(label, Fonts.SMALL) + 12;
		c.rect(x, y, w, 16, 6, bg);
		c.text(label, x + 6, y + 2, Fonts.SMALL, fg);
		return w;
	}
}
