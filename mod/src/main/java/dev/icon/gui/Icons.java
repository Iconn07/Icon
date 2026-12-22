package dev.icon.gui;

import dev.icon.module.Category;

/**
 * Eigene Linien-Symbole aus SDF-Formen (Kapseln, Ringe, Rauten). Gestochen scharf in jeder Groesse.
 * Alle Symbole sind fuer ein 16 x 16 Feld entworfen.
 */
public final class Icons {
	private Icons() {}

	public enum Kind { MACE, ELYTRA, TOTEM, SPEAR, COMBAT, CRYSTAL, MOVEMENT, RENDER, COSMETIC, HUD, PROFILES, FRIENDS, MODS, SETTINGS, SEARCH, CLOSE, HOME, CHEVRON, CLOCK, STREAK, CALENDAR, POWER, HEART }

	static Kind of(Category c) {
		return switch (c) {
			case MACE -> Kind.MACE;
			case ELYTRA -> Kind.ELYTRA;
			case TOTEM -> Kind.TOTEM;
			case SPEAR -> Kind.SPEAR;
			case COMBAT -> Kind.COMBAT;
			case CRYSTAL -> Kind.CRYSTAL;
			case MOVEMENT -> Kind.MOVEMENT;
			case RENDER -> Kind.RENDER;
			case COSMETIC -> Kind.COSMETIC;
			case HUD -> Kind.HUD;
		};
	}

	private static final float S = 1.5f; // Strichstaerke

	/** Zeichnet ein Symbol mit linker oberer Ecke (x, y) und Kantenlaenge {@code size}. */
	public static void draw(Canvas c, Kind k, float x, float y, float size, int color) {
		var pose = c.g.pose();
		pose.pushMatrix();
		pose.translate(x, y);
		pose.scale(size / 16f, size / 16f);
		switch (k) {
			case MACE -> {
				line(c, 4, 12.5f, 9, 7.5f, color);
				c.border(8, 2, 6, 6, 1.8f, S, color);
				c.rect(2.6f, 11.6f, 2.6f, 2.6f, 1.3f, color);
			}
			case ELYTRA -> {
				line(c, 8, 3, 2.5f, 12.5f, color);
				line(c, 8, 3, 13.5f, 12.5f, color);
				line(c, 5.6f, 7.5f, 6.4f, 13, color);
				line(c, 10.4f, 7.5f, 9.6f, 13, color);
			}
			case TOTEM -> {
				c.border(4, 2, 8, 12, 3, S, color);
				c.rect(6, 6, 1.6f, 1.6f, 0.8f, color);
				c.rect(8.4f, 6, 1.6f, 1.6f, 0.8f, color);
				line(c, 6.5f, 10.2f, 9.5f, 10.2f, color);
			}
			case SPEAR -> {
				line(c, 2.5f, 13.5f, 10.5f, 5.5f, color);
				diamond(c, 11.8f, 4.2f, 3.2f, color, true);
			}
			case COMBAT -> {
				line(c, 3, 13, 12.5f, 3.5f, color);
				line(c, 3.2f, 9, 7, 12.8f, color);
			}
			case CRYSTAL -> {
				diamond(c, 8, 8, 6, color, false);
				diamond(c, 8, 8, 2.2f, color, true);
			}
			case MOVEMENT -> {
				line(c, 3, 4, 7, 8, color);
				line(c, 7, 8, 3, 12, color);
				line(c, 8.5f, 4, 12.5f, 8, color);
				line(c, 12.5f, 8, 8.5f, 12, color);
			}
			case RENDER -> {
				c.border(1.8f, 4.2f, 12.4f, 7.6f, 3.8f, S, color);
				c.rect(6.2f, 6.2f, 3.6f, 3.6f, 1.8f, color);
			}
			case COSMETIC -> {
				line(c, 7, 2.5f, 7, 11.5f, color);
				line(c, 2.5f, 7, 11.5f, 7, color);
				c.rect(11.4f, 11.4f, 2.6f, 2.6f, 1.3f, color);
			}
			case HEART -> {
				c.rect(1.6f, 2.6f, 7, 7, 3.5f, color);
				c.rect(7.4f, 2.6f, 7, 7, 3.5f, color);
				diamond(c, 8, 8.6f, 5.6f, color, true);
			}
			case HUD -> {
				c.border(2, 3, 12, 10, 2.5f, S, color);
				c.rect(4.5f, 5.5f, 4, 1.5f, 0.75f, color);
				c.rect(4.5f, 9, 7, 1.5f, 0.75f, color);
			}
			case PROFILES -> {
				c.border(2.5f, 5.5f, 9, 8, 2.2f, S, color);
				line(c, 5.5f, 2.8f, 12.2f, 2.8f, color);
				line(c, 13.2f, 3.8f, 13.2f, 10.5f, color);
			}
			case FRIENDS -> {
				c.border(5.2f, 2, 5.6f, 5.6f, 2.8f, S, color);
				c.border(2.5f, 9.2f, 11, 6, 3, S, color);
			}
			case MODS -> {
				c.border(2, 2, 5.2f, 5.2f, 1.6f, S, color);
				c.border(8.8f, 2, 5.2f, 5.2f, 1.6f, S, color);
				c.border(2, 8.8f, 5.2f, 5.2f, 1.6f, S, color);
				c.rect(8.8f, 8.8f, 5.2f, 5.2f, 1.6f, color);
			}
			case SETTINGS -> {
				line(c, 2.5f, 4.5f, 13.5f, 4.5f, color);
				line(c, 2.5f, 11.5f, 13.5f, 11.5f, color);
				c.rect(9, 2.5f, 4, 4, 2, color);
				c.rect(3.5f, 9.5f, 4, 4, 2, color);
			}
			case SEARCH -> {
				c.border(2.5f, 2.5f, 8, 8, 4, S, color);
				line(c, 9.6f, 9.6f, 13.2f, 13.2f, color);
			}
			case CLOSE -> {
				line(c, 4, 4, 12, 12, color);
				line(c, 12, 4, 4, 12, color);
			}
			case HOME -> {
				line(c, 2.5f, 7.6f, 8, 2.6f, color);
				line(c, 8, 2.6f, 13.5f, 7.6f, color);
				c.border(4.2f, 7, 7.6f, 7, 1.6f, S, color);
			}
			case CHEVRON -> {
				line(c, 4, 6, 8, 10, color);
				line(c, 8, 10, 12, 6, color);
			}
			case CLOCK -> {
				c.border(2, 2, 12, 12, 6, S, color);
				line(c, 8, 8, 8, 4.8f, color);
				line(c, 8, 8, 10.4f, 9.4f, color);
			}
			case STREAK -> {
				line(c, 9.6f, 2, 5.4f, 8.6f, color);
				line(c, 5.4f, 8.6f, 10.6f, 7.4f, color);
				line(c, 10.6f, 7.4f, 6.4f, 14, color);
			}
			case CALENDAR -> {
				c.border(2.5f, 3.5f, 11, 10.5f, 2.2f, S, color);
				line(c, 3, 7, 13, 7, color);
				line(c, 5.5f, 2, 5.5f, 4.2f, color);
				line(c, 10.5f, 2, 10.5f, 4.2f, color);
			}
			case POWER -> {
				line(c, 8, 2.2f, 8, 7.2f, color);
				c.border(2.6f, 3.6f, 10.8f, 10.8f, 5.4f, S, color);
			}
		}
		pose.popMatrix();
	}

	/** Linie mit runden Enden (gedrehte Kapsel). */
	static void line(Canvas c, float x1, float y1, float x2, float y2, int color) {
		float dx = x2 - x1, dy = y2 - y1;
		float len = (float) Math.sqrt(dx * dx + dy * dy);
		var pose = c.g.pose();
		pose.pushMatrix();
		pose.translate(x1, y1);
		pose.rotate((float) Math.atan2(dy, dx));
		c.rect(-S / 2, -S / 2, len + S, S, S / 2, color);
		pose.popMatrix();
	}

	private static void diamond(Canvas c, float cx, float cy, float r, int color, boolean fill) {
		var pose = c.g.pose();
		pose.pushMatrix();
		pose.translate(cx, cy);
		pose.rotate((float) Math.PI / 4);
		float s = r * 1.414f;
		if (fill) c.rect(-s / 2, -s / 2, s, s, 0.8f, color);
		else c.border(-s / 2, -s / 2, s, s, 1.2f, S, color);
		pose.popMatrix();
	}
}
