package dev.icon.gui;

/** Gemeinsame Bedienelemente, gezeichnet mit dem SDF-Shader. Ruhig, flach, mit feiner Lichtkante. */
final class Controls {
	private Controls() {}

	static final float SWITCH_W = 32, SWITCH_H = 18;

	static boolean in(double mx, double my, float x, float y, float w, float h) {
		return mx >= x && my >= y && mx < x + w && my < y + h;
	}

	/** Zeile in einer Liste (Karte mit Hover). */
	static void row(Canvas c, float x, float y, float w, float h, float hover, boolean active) {
		glass(c, x, y, w, h, Theme.R_CARD - 2, hover);
		if (active) {
			c.gradientH(x, y, w, h, Theme.R_CARD - 2, Theme.alpha(Theme.accentA(), 0.14f), Theme.alpha(Theme.accentB(), 0.03f));
			c.border(x, y, w, h, Theme.R_CARD - 2, 1, Theme.alpha(Theme.accentA(), 0.5f));
		}
	}

	/** Karte mit kleiner Ueberschrift in Grossbuchstaben. Hover hebt sie leicht an. */
	static void card(Canvas c, float x, float y, float w, float h, String caps, float hover) {
		if (hover > 0.01f) c.shadow(x, y + 6, w, h, Theme.R_CARD, 18, Theme.alpha(0xFF000000, 0.35f * hover));
		glass(c, x, y, w, h, Theme.R_CARD, hover);
		if (caps != null) c.caps(caps, x + 18, y + 16, Theme.FAINT);
	}

	/** Glas-Flaeche (Karten, Zeilen): leichte Fuellung, oben hellere Kante. */
	static void glass(Canvas c, float x, float y, float w, float h, float r, float hover) {
		c.rect(x, y, w, h, r, Theme.mix(0x0BFFFFFF, 0x12FFFFFF, hover));
		c.borderGradientV(x, y, w, h, r, 1, Theme.mix(0x1AFFFFFF, 0x2EFFFFFF, hover), 0x08FFFFFF);
	}

	/** Schalter; {@code t} = 0 (aus) bis 1 (an), darf leicht ueberschwingen. Der Knopf dehnt sich in der Bewegung. */
	static void toggle(Canvas c, float x, float y, float t, boolean enabled, float hover) {
		float fade = enabled ? 1 : 0.4f;
		float tc = Math.max(0, Math.min(1, t));
		int off = Theme.alpha(Theme.mix(0x26FFFFFF, 0x38FFFFFF, hover), fade);
		c.rect(x, y, SWITCH_W, SWITCH_H, SWITCH_H / 2, off);
		if (tc > 0.01f) {
			float a = tc * fade;
			if (hover > 0.01f) c.shadow(x, y, SWITCH_W, SWITCH_H, SWITCH_H / 2, 8, Theme.alpha(Theme.accentA(), 0.4f * a * hover));
			c.gradientH(x, y, SWITCH_W, SWITCH_H, SWITCH_H / 2, Theme.alpha(Theme.accentA(), a), Theme.alpha(Theme.accentB(), a));
		}
		float knob = SWITCH_H - 4;
		float stretch = 6 * 4 * tc * (1 - tc);
		float kw = knob + stretch;
		float kx = x + 2 + (SWITCH_W - kw - 4) * Math.max(-0.08f, Math.min(1.08f, t));
		kx = Math.max(x + 1, Math.min(x + SWITCH_W - kw - 1, kx));
		c.shadow(kx, y + 2.5f, kw, knob, knob / 2, 3, Theme.alpha(0x70000000, fade));
		int knobColor = Theme.onAccent() == Theme.TEXT ? Theme.TEXT : Theme.mix(Theme.TEXT, 0xFF1A1A1F, tc);
		c.rect(kx, y + 2, kw, knob, knob / 2, Theme.alpha(knobColor, enabled ? 1 : 0.6f));
	}

	/** Slider-Spur mit Fuellung von {@code a} bis {@code b} (0..1) und Knoepfen. */
	static void slider(Canvas c, float x, float y, float w, float a, float b, boolean range, float hover) {
		float h = 5;
		c.rect(x, y - h / 2, w, h, h / 2, Theme.TRACK);
		float xa = x + a * w, xb = x + b * w;
		float from = range ? xa : x, to = range ? xb : xa;
		if (to - from > 0.5f) c.gradientH(from, y - h / 2, to - from, h, h / 2, Theme.accentA(), Theme.accentB());
		knob(c, xa, y, hover);
		if (range) knob(c, xb, y, hover);
	}

	private static void knob(Canvas c, float cx, float cy, float hover) {
		float s = 14 + 2 * hover;
		if (hover > 0.01f) c.shadow(cx - s / 2, cy - s / 2, s, s, s / 2, 8, Theme.alpha(Theme.accentA(), 0.4f * hover));
		c.shadow(cx - s / 2, cy - s / 2 + 1, s, s, s / 2, 3, 0x70000000);
		c.rect(cx - s / 2, cy - s / 2, s, s, s / 2, Theme.TEXT);
		float d = 6;
		c.rect(cx - d / 2, cy - d / 2, d, d, d / 2, Theme.onAccent() == Theme.TEXT ? Theme.accentA() : 0xFF1A1A1F);
	}

	/** Fortschrittsbalken; {@code f} = 0..1. */
	static void bar(Canvas c, float x, float y, float w, float h, float f) {
		c.rect(x, y, w, h, h / 2, 0x14FFFFFF);
		f = Math.max(0, Math.min(1, f));
		if (f > 0.001f) c.gradientH(x, y, Math.max(h, w * f), h, h / 2, Theme.accentA(), Theme.accentB());
	}

	/** Pillenfoermiger Knopf. */
	static void button(Canvas c, float x, float y, float w, float h, String label, float hover, boolean accent) {
		if (accent) {
			c.shadow(x, y + 3, w, h, Theme.R_CONTROL, 6 + 8 * hover, Theme.alpha(Theme.accentA(), 0.3f + 0.25f * hover));
			c.gradientH(x, y, w, h, Theme.R_CONTROL, Theme.accentA(), Theme.accentB());
			c.gradientV(x, y, w, h, Theme.R_CONTROL, 0x26FFFFFF, 0x00FFFFFF);
		} else {
			glass(c, x, y, w, h, Theme.R_CONTROL, hover);
		}
		c.textCenter(label, x + w / 2, y + (h - Fonts.LABEL.lineHeight()) / 2 + 1, Fonts.LABEL, accent ? Theme.onAccent() : Theme.TEXT);
	}

	/** Kleines Etikett (z. B. Taste). */
	static float chip(Canvas c, float x, float y, String label, int bg, int fg) {
		float w = c.width(label, Fonts.SMALL) + 12;
		c.rect(x, y, w, 16, 6, bg);
		c.text(label, x + 6, y + 2, Fonts.SMALL, fg);
		return w;
	}

	/** Pille mit Symbol und Text (z. B. "Heute 12m"). Gibt die Breite zurueck. */
	static float pill(Canvas c, float x, float y, Icons.Kind icon, String label) {
		float w = 8 + 12 + 6 + c.width(label, Fonts.SMALL) + 10;
		c.rect(x, y, w, 22, 11, 0x14FFFFFF);
		c.border(x, y, w, 22, 11, 1, 0x0DFFFFFF);
		Icons.draw(c, icon, x + 8, y + 5, 12, Theme.MUTED);
		c.text(label, x + 26, y + 6, Fonts.SMALL, Theme.TEXT);
		return w;
	}

	/** Kleiner Pfeil (Winkel) nach links (-1) oder rechts (+1). */
	static void arrow(Canvas c, float cx, float cy, int dir, int color) {
		float d = 3.2f * dir;
		c.line(cx - d / 2, cy - 4, cx + d / 2, cy, 1.5f, color);
		c.line(cx + d / 2, cy, cx - d / 2, cy + 4, 1.5f, color);
	}
}
