package dev.icon.gui;

import dev.icon.render.Shapes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Zeichenflaeche in Design-Einheiten. Ein Design-Pixel = {@code scale} Bildschirm-Pixel,
 * unabhaengig von der GUI-Skalierung. Text wird auf ganze Bildschirm-Pixel gelegt.
 */
public final class Canvas {
	public GuiGraphics g;
	/** Bildschirm-Pixel pro Design-Einheit. */
	public float scale;
	int step;
	/** GUI-Einheiten pro Design-Einheit. */
	float k;
	/** Ursprung in GUI-Einheiten (auf Bildschirm-Pixel gerundet). */
	float ox, oy;
	/** Globale Deckkraft (Einblenden). */
	public float alpha = 1;

	private Font font;

	/** Legt Stufe und Ursprung (gx, gy) in GUI-Einheiten fest. */
	public void layout(int step, float gx, float gy) {
		this.step = step;
		this.scale = Fonts.STEPS[step];
		int gs = Minecraft.getInstance().getWindow().getGuiScale();
		this.k = scale / gs;
		this.ox = Math.round(gx * gs) / (float) gs;
		this.oy = Math.round(gy * gs) / (float) gs;
	}

	/** Beginnt das Zeichnen mit dem zuletzt festgelegten Layout. */
	public void begin(GuiGraphics g) {
		this.g = g;
		if (font == null) font = Minecraft.getInstance().font;
		g.pose().pushMatrix();
		g.pose().translate(ox, oy);
		g.pose().scale(k, k);
	}

	public void begin(GuiGraphics g, int step, float gx, float gy) {
		layout(step, gx, gy);
		begin(g);
	}

	public void end() {
		g.pose().popMatrix();
	}

	/** GUI-Koordinate -> Design-Koordinate. */
	public double toX(double guiX) { return (guiX - ox) / k; }
	public double toY(double guiY) { return (guiY - oy) / k; }

	/** Design-Koordinate -> GUI-Koordinate. */
	public double fromX(double x) { return ox + x * k; }
	public double fromY(double y) { return oy + y * k; }

	/** Auf ganze Bildschirm-Pixel runden. */
	public float snap(float v) { return Math.round(v * scale) / scale; }

	public int a(int color) {
		if (alpha >= 1) return color;
		return Theme.alpha(color, alpha);
	}

	public void rect(float x, float y, float w, float h, float r, int color) {
		Shapes.rect(g, x, y, w, h, r, a(color));
	}

	public void gradientH(float x, float y, float w, float h, float r, int left, int right) {
		Shapes.gradientH(g, x, y, w, h, r, a(left), a(right));
	}

	public void gradientV(float x, float y, float w, float h, float r, int top, int bottom) {
		Shapes.gradientV(g, x, y, w, h, r, a(top), a(bottom));
	}

	public void corners(float x, float y, float w, float h, float r, int tl, int tr, int br, int bl) {
		Shapes.corners(g, x, y, w, h, r, a(tl), a(tr), a(br), a(bl));
	}

	public void border(float x, float y, float w, float h, float r, float width, int color) {
		Shapes.border(g, x, y, w, h, r, width, a(color));
	}

	public void borderGradientV(float x, float y, float w, float h, float r, float width, int top, int bottom) {
		Shapes.borderGradientV(g, x, y, w, h, r, width, a(top), a(bottom));
	}

	public void shadow(float x, float y, float w, float h, float r, float softness, int color) {
		Shapes.shadow(g, x, y, w, h, r, softness, a(color));
	}

	/** Text mit Oberkante bei y. Gibt die Breite zurueck. */
	public float text(String s, float x, float y, Fonts f, int color) {
		if (s.isEmpty()) return 0;
		Component c = Component.literal(s).withStyle(f.style(step));
		// Grundlinie der TTF-Glyphen liegt bei y + 7 (Schrift-Einheiten)
		return drawAt(c, snap(x), snap(y + f.ascent()) - 7, color);
	}

	private float drawAt(Component c, float x, float y, int color) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.drawString(font, c, 0, 0, a(color), false);
		g.pose().popMatrix();
		return font.width(c);
	}

	public float width(String s, Fonts f) {
		if (font == null) font = Minecraft.getInstance().font;
		return font.width(Component.literal(s).withStyle(f.style(step)));
	}

	public float textRight(String s, float right, float y, Fonts f, int color) {
		float w = width(s, f);
		text(s, right - w, y, f, color);
		return w;
	}

	public void textCenter(String s, float cx, float y, Fonts f, int color) {
		text(s, cx - width(s, f) / 2, y, f, color);
	}

	/** Kleine Ueberschrift in Grossbuchstaben mit Sperrung. Gibt die Breite zurueck. */
	public float caps(String s, float x, float y, int color) {
		String u = s.toUpperCase(java.util.Locale.GERMAN);
		float cx = x;
		for (int i = 0; i < u.length(); ) {
			int cp = u.codePointAt(i);
			String ch = new String(Character.toChars(cp));
			text(ch, cx, y, Fonts.SMALL, color);
			cx += width(ch, Fonts.SMALL) + 1.1f;
			i += Character.charCount(cp);
		}
		return cx - x - 1.1f;
	}

	/** Kuerzt Text mit "..." auf eine Breite. */
	public String fit(String s, float maxWidth, Fonts f) {
		if (width(s, f) <= maxWidth) return s;
		String ell = "\u2026";
		int lo = 0, hi = s.length();
		while (lo < hi) {
			int mid = (lo + hi + 1) / 2;
			if (width(s.substring(0, mid) + ell, f) <= maxWidth) lo = mid; else hi = mid - 1;
		}
		return s.substring(0, lo).stripTrailing() + ell;
	}

	/** Bricht Text in Zeilen um (hoechstens maxLines, letzte mit "..."). Gibt die Zeilenzahl zurueck. */
	public int wrap(String s, float x, float y, float maxWidth, Fonts f, int color, int maxLines) {
		return wrap(s, x, y, maxWidth, f, color, maxLines, true);
	}

	/** Zeilenzahl, die {@link #wrap} brauchen wuerde. */
	public int wrapLines(String s, float maxWidth, Fonts f, int maxLines) {
		return wrap(s, 0, 0, maxWidth, f, 0, maxLines, false);
	}

	private int wrap(String s, float x, float y, float maxWidth, Fonts f, int color, int maxLines, boolean draw) {
		String[] words = s.split(" ");
		StringBuilder line = new StringBuilder();
		int lines = 0;
		for (int i = 0; i < words.length; i++) {
			String test = line.isEmpty() ? words[i] : line + " " + words[i];
			if (width(test, f) > maxWidth && !line.isEmpty()) {
				if (lines == maxLines - 1) {
					if (draw) text(fit(line + " " + String.join(" ", java.util.Arrays.copyOfRange(words, i, words.length)), maxWidth, f), x, y + lines * f.lineHeight(), f, color);
					return lines + 1;
				}
				if (draw) text(line.toString(), x, y + lines * f.lineHeight(), f, color);
				lines++;
				line = new StringBuilder(words[i]);
			} else line = new StringBuilder(test);
		}
		if (!line.isEmpty()) {
			if (draw) text(line.toString(), x, y + lines * f.lineHeight(), f, color);
			lines++;
		}
		return lines;
	}

	/** Item-Icon mit Groesse {@code size} Design-Einheiten. */
	public void item(ItemStack stack, float x, float y, float size) {
		if (alpha < 0.5f) return;
		g.pose().pushMatrix();
		g.pose().translate(snap(x), snap(y));
		g.pose().scale(size / 16f, size / 16f);
		g.renderItem(stack, 0, 0);
		g.pose().popMatrix();
	}

	/** Linie mit runden Enden. */
	public void line(float x1, float y1, float x2, float y2, float width, int color) {
		float dx = x2 - x1, dy = y2 - y1;
		float len = (float) Math.sqrt(dx * dx + dy * dy);
		g.pose().pushMatrix();
		g.pose().translate(x1, y1);
		g.pose().rotate((float) Math.atan2(dy, dx));
		rect(-width / 2, -width / 2, len + width, width, width / 2, color);
		g.pose().popMatrix();
	}

	/** Bild (Textur {@code texW x texH}) auf {@code w x h} Design-Einheiten. */
	public void image(net.minecraft.resources.Identifier id, float x, float y, float w, float h, int texW, int texH) {
		g.pose().pushMatrix();
		g.pose().translate(snap(x), snap(y));
		g.pose().scale(w / texW, h / texH);
		g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, id, 0, 0, 0, 0, texW, texH, texW, texH, a(0xFFFFFFFF));
		g.pose().popMatrix();
	}

	/** Sprite aus dem GUI-Atlas (z. B. Effekt-Symbol) mit Kantenlaenge {@code size}. */
	public void sprite(net.minecraft.resources.Identifier id, float x, float y, float size, int texSize) {
		g.pose().pushMatrix();
		g.pose().translate(snap(x), snap(y));
		g.pose().scale(size / texSize, size / texSize);
		g.blitSprite(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, id, 0, 0, texSize, texSize, a(0xFFFFFFFF));
		g.pose().popMatrix();
	}

	public void scissor(float x, float y, float w, float h) {
		g.enableScissor((int) Math.floor(x), (int) Math.floor(y), (int) Math.ceil(x + w), (int) Math.ceil(y + h));
	}

	public void endScissor() {
		g.disableScissor();
	}
}
