package dev.icon.gui;

/** Farben und Masse des Menues (Abschnitt 6). Das volle Design folgt in Phase 3. */
public final class Theme {
	private Theme() {}

	public static final int ACCENT_A = 0xFF8B5CF6;
	public static final int ACCENT_B = 0xFFEC4899;
	public static final int BACKGROUND = 0xB80E0B16; // ca. 72 %
	public static final int SIDEBAR = 0x330E0B16;
	public static final int CARD = 0x0FFFFFFF;       // 6 %
	public static final int CARD_HOVER = 0x1AFFFFFF; // 10 %
	public static final int CARD_SELECTED = 0x268B5CF6;
	public static final int LINE = 0x14FFFFFF;
	public static final int TEXT = 0xFFF5F3FF;
	public static final int MUTED = 0xFFA8A1BD;
	public static final int DISABLED = 0x66A8A1BD;
	public static final int TRACK_OFF = 0x33FFFFFF;
	public static final int WARN = 0xFFFBBF24;
	public static final int DANGER = 0xFFF87171;

	/** Farbe mit anderer Deckkraft (0..1). */
	public static int alpha(int argb, float a) {
		int base = (argb >>> 24) & 0xFF;
		return (Math.round(base * a) << 24) | (argb & 0xFFFFFF);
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
