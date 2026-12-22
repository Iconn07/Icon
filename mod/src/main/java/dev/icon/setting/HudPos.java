package dev.icon.setting;

/**
 * Lage eines HUD-Elements: Anker (0 = links/oben, 0,5 = Mitte, 1 = rechts/unten)
 * und Abstand vom Anker in Referenz-Pixeln (1080p).
 */
public record HudPos(float ax, float ay, float dx, float dy) {
	public HudPos {
		ax = anchor(ax);
		ay = anchor(ay);
	}

	/** Nur 0, 0,5 und 1 sind erlaubt. */
	static float anchor(float a) {
		if (Float.isNaN(a)) return 0;
		return a < 0.25f ? 0 : a > 0.75f ? 1 : 0.5f;
	}
}
