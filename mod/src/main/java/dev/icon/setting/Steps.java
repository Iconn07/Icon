package dev.icon.setting;

import java.util.Locale;

/** Rundet Zahlen auf Schritte und formatiert sie passend zur Schrittweite. */
final class Steps {
	private Steps() {}

	static double snap(double v, double min, double max, double step) {
		double c = Math.max(min, Math.min(max, v));
		if (step > 0) c = min + Math.round((c - min) / step) * step;
		c = Math.max(min, Math.min(max, c));
		return Math.round(c * 1e6) / 1e6;
	}

	static String format(double v, double step) {
		int decimals = step >= 1 ? 0 : step >= 0.1 ? 1 : 2;
		return String.format(Locale.ROOT, "%." + decimals + "f", v);
	}
}
