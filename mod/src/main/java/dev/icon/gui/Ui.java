package dev.icon.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** Kleine Zeichen-Helfer, die von allen Seiten genutzt werden. */
public final class Ui {
	private Ui() {}

	public static Font font() { return Minecraft.getInstance().font; }

	public static boolean inside(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && my >= y && mx < x + w && my < y + h;
	}

	public static void rect(GuiGraphics g, int x, int y, int w, int h, int color) {
		g.fill(x, y, x + w, y + h, color);
	}

	public static void text(GuiGraphics g, String s, int x, int y, int color) {
		g.drawString(font(), s, x, y, color, false);
	}

	/** Text auf Breite kuerzen, mit "..." am Ende. */
	public static String fit(String s, int maxWidth) {
		Font f = font();
		if (f.width(s) <= maxWidth) return s;
		return f.plainSubstrByWidth(s, Math.max(0, maxWidth - f.width("..."))) + "...";
	}

	public static void textRight(GuiGraphics g, String s, int right, int y, int color) {
		text(g, s, right - font().width(s), y, color);
	}

	public static void textCentered(GuiGraphics g, String s, int cx, int y, int color) {
		text(g, s, cx - font().width(s) / 2, y, color);
	}

	/** Schalter 26x14. */
	public static void toggle(GuiGraphics g, int x, int y, boolean on, boolean enabled) {
		int track = on ? Theme.ACCENT_A : Theme.TRACK_OFF;
		if (!enabled) track = Theme.alpha(track, 0.4f);
		rect(g, x, y, 26, 14, track);
		int kx = on ? x + 14 : x + 2;
		rect(g, kx, y + 2, 10, 10, enabled ? Theme.TEXT : Theme.DISABLED);
	}

	/** Knopf mit zentriertem Text. */
	public static void button(GuiGraphics g, int x, int y, int w, int h, String label, boolean hover) {
		rect(g, x, y, w, h, hover ? Theme.CARD_HOVER : Theme.CARD);
		textCentered(g, fit(label, w - 8), x + w / 2, y + (h - 8) / 2, Theme.TEXT);
	}
}
