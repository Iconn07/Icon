package dev.icon.gui;

import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.Locale;

/** Kurze deutsche Formatierung fuer Zeiten und Daten. */
final class Fmt {
	private Fmt() {}

	static String duration(long seconds) {
		if (seconds < 60) return seconds + "s";
		long m = seconds / 60;
		if (m < 60) return m + "m";
		return (m / 60) + "h " + (m % 60) + "m";
	}

	static String date(LocalDate d) {
		return d.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.GERMAN) + ", " + d.getDayOfMonth() + ". "
				+ d.getMonth().getDisplayName(TextStyle.FULL, Locale.GERMAN);
	}

	static String weekday(LocalDate d) {
		return d.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.GERMAN).replace(".", "");
	}
}
