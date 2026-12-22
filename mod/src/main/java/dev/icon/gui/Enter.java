package dev.icon.gui;

/**
 * Gestaffeltes Einblenden: Karten erscheinen nacheinander, leicht von unten, weich.
 * Startet neu beim Oeffnen und bei jedem Seitenwechsel. Zahlen, Ringe und Balken laufen mit {@link #slow} hoch.
 */
final class Enter {
	private static final float STEP_MS = 45, DURATION_MS = 340, SLOW_MS = 900;
	private long start = System.nanoTime();
	private final float[] saved = new float[16];
	private int depth;

	void restart() { start = System.nanoTime(); }

	/** Fortschritt 0..1 fuer Element Nummer i. */
	float at(int i) { return progress(i, DURATION_MS); }

	/** Langsamer Fortschritt fuer Zaehler, Ringe und Balken. */
	float slow(int i) { return progress(i, SLOW_MS); }

	private float progress(int i, float duration) {
		if (Anim.reduced()) return 1;
		float t = ((System.nanoTime() - start) / 1e6f - i * STEP_MS) / duration;
		t = Math.max(0, Math.min(1, t));
		float u = 1 - t;
		return 1 - u * u * u * u; // quart out: schnell los, sehr weich am Ende
	}

	/** Beginnt Element i: von unten herein, eingeblendet. Mit {@link #end} abschliessen. */
	float begin(Canvas c, int i) {
		float e = at(i);
		c.g.pose().pushMatrix();
		c.g.pose().translate(0, (1 - e) * 12);
		saved[depth++] = c.alpha;
		c.alpha *= e;
		return e;
	}

	void end(Canvas c) {
		c.alpha = saved[--depth];
		c.g.pose().popMatrix();
	}
}
