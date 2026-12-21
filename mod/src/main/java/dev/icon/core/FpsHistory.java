package dev.icon.core;

/** FPS der letzten 60 Sekunden, einmal pro Sekunde gemessen (fuer die Kurve auf der Startseite). */
public final class FpsHistory {
	public static final int SIZE = 60;
	private static final int[] values = new int[SIZE];
	private static int count, head;
	private static long last;

	private FpsHistory() {}

	static void sample(long nowMs, int fps) {
		if (nowMs - last < 1000) return;
		last = nowMs;
		values[head] = fps;
		head = (head + 1) % SIZE;
		count = Math.min(SIZE, count + 1);
	}

	public static int count() { return count; }

	/** i = 0 ist der aelteste Wert. */
	public static int get(int i) { return values[(head - count + i + SIZE * 2) % SIZE]; }
}
