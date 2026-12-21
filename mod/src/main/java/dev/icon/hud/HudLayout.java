package dev.icon.hud;

import dev.icon.setting.HudPos;

/**
 * Reine Rechnung fuer HUD-Positionen (ohne Minecraft, deshalb testbar).
 * Alle Werte in Bildschirm-Pixeln; {@code unit} = Pixel pro Referenz-Pixel.
 */
public final class HudLayout {
	private HudLayout() {}

	/** Linke Kante in Pixeln, immer ganz auf dem Bildschirm. */
	public static float x(HudPos p, float screenW, float elemW, float unit) {
		return place(p.ax(), p.dx(), screenW, elemW, unit);
	}

	/** Obere Kante in Pixeln, immer ganz auf dem Bildschirm. */
	public static float y(HudPos p, float screenH, float elemH, float unit) {
		return place(p.ay(), p.dy(), screenH, elemH, unit);
	}

	private static float place(float anchor, float offset, float screen, float elem, float unit) {
		float free = Math.max(0, screen - elem);
		float v = anchor * free + offset * unit;
		return Math.round(Math.max(0, Math.min(free, v)));
	}

	/** Position aus der linken oberen Ecke; der Anker ist das Bildschirmdrittel, in dem die Mitte liegt. */
	public static HudPos fromTopLeft(float x, float y, float screenW, float screenH, float elemW, float elemH, float unit) {
		float ax = anchor(x + elemW / 2, screenW), ay = anchor(y + elemH / 2, screenH);
		float dx = (x - ax * Math.max(0, screenW - elemW)) / unit;
		float dy = (y - ay * Math.max(0, screenH - elemH)) / unit;
		return new HudPos(ax, ay, dx, dy);
	}

	static float anchor(float center, float size) {
		if (center < size / 3) return 0;
		if (center > size * 2 / 3) return 1;
		return 0.5f;
	}

	/**
	 * Rastet eine Strecke {@code [pos, pos + size]} ein: Anfang, Mitte oder Ende auf die naechste Linie,
	 * wenn sie naeher als {@code threshold} liegt. {@code hit[0]} bekommt die Linie oder NaN.
	 */
	public static float snap(float pos, float size, float[] lines, int count, float threshold, float[] hit) {
		float best = threshold, result = pos, line = Float.NaN;
		for (int i = 0; i < count; i++) {
			float l = lines[i];
			for (int e = 0; e < 3; e++) {
				float edge = pos + size * e / 2f;
				float d = Math.abs(edge - l);
				if (d < best) {
					best = d;
					result = pos + (l - edge);
					line = l;
				}
			}
		}
		hit[0] = line;
		return result;
	}
}
