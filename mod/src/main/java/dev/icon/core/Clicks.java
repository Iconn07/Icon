package dev.icon.core;

/** Zaehlt Mausklicks im Spiel (nicht in Menues) fuer die CPS-Anzeige. Feste Puffer, keine Objekte pro Klick. */
public final class Clicks {
	private static final int CAP = 64;
	private static final long[] left = new long[CAP], right = new long[CAP];
	private static int leftHead, rightHead;

	private Clicks() {}

	/** Vom Mixin: Taste 0 = links, 1 = rechts. */
	public static void press(int button, long nowMs) {
		if (button == 0) left[leftHead++ & (CAP - 1)] = nowMs;
		else if (button == 1) right[rightHead++ & (CAP - 1)] = nowMs;
	}

	public static int left(long nowMs) { return count(left, nowMs); }
	public static int right(long nowMs) { return count(right, nowMs); }

	/** Klicks in der letzten Sekunde. */
	static int count(long[] buf, long nowMs) {
		int n = 0;
		for (long t : buf) if (t != 0 && nowMs - t < 1000) n++;
		return n;
	}
}
