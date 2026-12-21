package dev.icon.render;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import org.joml.Matrix3x2f;

/** Zeichnet SDF-Formen in die GUI. Koordinaten im aktuellen Pose-Raum. */
public final class Shapes {
	private Shapes() {}

	public static void rect(GuiGraphics g, float x, float y, float w, float h, float r, int color) {
		submit(g, x, y, w, h, r, 0, 0, color, color, color, color);
	}

	public static void gradientH(GuiGraphics g, float x, float y, float w, float h, float r, int left, int right) {
		submit(g, x, y, w, h, r, 0, 0, left, right, right, left);
	}

	public static void gradientV(GuiGraphics g, float x, float y, float w, float h, float r, int top, int bottom) {
		submit(g, x, y, w, h, r, 0, 0, top, top, bottom, bottom);
	}

	/** Vier Eckfarben: oben links, oben rechts, unten rechts, unten links. */
	public static void corners(GuiGraphics g, float x, float y, float w, float h, float r, int tl, int tr, int br, int bl) {
		submit(g, x, y, w, h, r, 0, 0, tl, tr, br, bl);
	}

	public static void border(GuiGraphics g, float x, float y, float w, float h, float r, float width, int color) {
		submit(g, x, y, w, h, r, 0, width, color, color, color, color);
	}

	public static void borderGradientV(GuiGraphics g, float x, float y, float w, float h, float r, float width, int top, int bottom) {
		submit(g, x, y, w, h, r, 0, width, top, top, bottom, bottom);
	}

	/** Weicher Schatten/Glow um die Form; {@code softness} ist die Breite des Uebergangs. */
	public static void shadow(GuiGraphics g, float x, float y, float w, float h, float r, float softness, int color) {
		if (softness <= 0) return;
		submit(g, x, y, w, h, r, softness, 0, color, color, color, color);
	}

	private static void submit(GuiGraphics g, float x, float y, float w, float h, float r, float soft, float border,
			int tl, int tr, int br, int bl) {
		if (w <= 0 || h <= 0 || ((tl | tr | br | bl) >>> 24) == 0) return;
		Matrix3x2f pose = new Matrix3x2f(g.pose());
		float e = soft + 1;
		ScreenRectangle area = new ScreenRectangle((int) Math.floor(x - e), (int) Math.floor(y - e),
				(int) Math.ceil(w + 2 * e) + 1, (int) Math.ceil(h + 2 * e) + 1).transformMaxBounds(pose);
		ScreenRectangle scissor = g.scissorStack.peek();
		ScreenRectangle bounds = scissor != null ? scissor.intersection(area) : area;
		if (bounds == null) return;
		g.guiRenderState.submitGuiElement(new RoundRectState(pose, x, y, w, h, r, soft, border, tl, tr, br, bl, scissor, bounds));
	}
}
