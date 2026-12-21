package dev.icon.gui;

import dev.icon.config.ClientSettings;
import dev.icon.core.Icon;

/** Farben und Masse (Abschnitt 6). Akzent kommt aus den Client-Einstellungen. */
public final class Theme {
	private Theme() {}

	public static final int BG = 0xFF0E0B16;
	public static final int TEXT = 0xFFF5F3FF;
	public static final int MUTED = 0xFFA8A1BD;
	public static final int FAINT = 0x80A8A1BD;
	public static final int CARD = 0x0FFFFFFF;       // 6 %
	public static final int CARD_HOVER = 0x1AFFFFFF; // 10 %
	public static final int LINE = 0x12FFFFFF;
	public static final int TRACK = 0x1FFFFFFF;
	public static final int WARN = 0xFFFBBF24;
	public static final int DANGER = 0xFFF87171;
	public static final int SUCCESS = 0xFF34D399;

	public static final float R_WINDOW = 18, R_CARD = 12, R_CONTROL = 8;

	public static int accentA() { return Icon.client() != null ? Icon.client().accentA.argb() : 0xFF8B5CF6; }
	public static int accentB() { return Icon.client() != null ? Icon.client().accentB.argb() : 0xFFEC4899; }

	/** Textfarbe auf vollem Akzent: dunkel, wenn der Akzent hell ist (z. B. Mono). */
	public static int onAccent() {
		float l = (lum(accentA()) + lum(accentB())) / 2;
		return l > 0.6f ? 0xFF111114 : TEXT;
	}

	private static float lum(int c) {
		return (((c >> 16) & 0xFF) * 0.299f + ((c >> 8) & 0xFF) * 0.587f + (c & 0xFF) * 0.114f) / 255f;
	}

	/** Grundfarbe des Glases (Farbschema). */
	public static int tint() { return Icon.client() != null ? Icon.client().tint.argb() | 0xFF000000 : BG; }

	public static boolean aurora() { return Icon.client() == null || Icon.client().aurora.get(); }

	/** Deckkraft des Fensters je nach Glas-Stufe. */
	public static float windowAlpha() {
		return switch (glass()) {
			case FULL -> Icon.client() != null ? Icon.client().glassOpacity.floatValue() / 100f : 0.62f;
			case REDUCED -> 0.9f;
			case OFF -> 0.97f;
		};
	}

	public static ClientSettings.Glass glass() {
		return Icon.client() != null ? Icon.client().glass.get() : ClientSettings.Glass.FULL;
	}

	/** Farbe mit Deckkraft-Faktor (0..1). */
	public static int alpha(int argb, float a) {
		int base = (argb >>> 24) & 0xFF;
		int na = Math.max(0, Math.min(255, Math.round(base * a)));
		return (na << 24) | (argb & 0xFFFFFF);
	}

	/** Farbe mit fester Deckkraft (0..1). */
	public static int withAlpha(int argb, float a) {
		return (Math.max(0, Math.min(255, Math.round(a * 255))) << 24) | (argb & 0xFFFFFF);
	}

	/** Mischung zweier Farben, t = 0..1. */
	public static int mix(int a, int b, float t) {
		int r = 0;
		for (int shift = 0; shift < 32; shift += 8) {
			int ca = (a >>> shift) & 0xFF, cb = (b >>> shift) & 0xFF;
			r |= (Math.round(ca + (cb - ca) * t) & 0xFF) << shift;
		}
		return r;
	}
}
