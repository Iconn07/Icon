package dev.icon.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.GuiElementRenderState;
import org.joml.Matrix3x2fc;
import org.jspecify.annotations.Nullable;

/** Ein SDF-Rechteck fuer die GUI. Farben je Ecke: oben links, oben rechts, unten rechts, unten links. */
record RoundRectState(
		Matrix3x2fc pose,
		float x, float y, float w, float h,
		float radius, float softness, float border,
		int topLeft, int topRight, int bottomRight, int bottomLeft,
		@Nullable ScreenRectangle scissorArea,
		@Nullable ScreenRectangle bounds
) implements GuiElementRenderState {

	@Override public RenderPipeline pipeline() { return IconPipelines.ROUND_RECT; }

	@Override public TextureSetup textureSetup() { return TextureSetup.noTexture(); }

	@Override
	public void buildVertices(VertexConsumer vc) {
		float hx = w / 2, hy = h / 2;
		float e = softness + 1;
		float cx = x + hx, cy = y + hy;
		float x0 = cx - hx - e, x1 = cx + hx + e, y0 = cy - hy - e, y1 = cy + hy + e;
		int qx = Math.min(32767, Math.round(hx * 4)), qy = Math.min(32767, Math.round(hy * 4));
		int qr = Math.min(32767, Math.round(radius * 4)), qs = Math.min(32767, Math.round(softness * 4));
		vertex(vc, x0, y0, topLeft, -hx - e, -hy - e, qx, qy, qr, qs);
		vertex(vc, x0, y1, bottomLeft, -hx - e, hy + e, qx, qy, qr, qs);
		vertex(vc, x1, y1, bottomRight, hx + e, hy + e, qx, qy, qr, qs);
		vertex(vc, x1, y0, topRight, hx + e, -hy - e, qx, qy, qr, qs);
	}

	private void vertex(VertexConsumer vc, float px, float py, int color, float lx, float ly, int qx, int qy, int qr, int qs) {
		vc.addVertexWith2DPose(pose, px, py).setColor(color).setUv(lx, ly).setUv1(qx, qy).setUv2(qr, qs).setLineWidth(border);
	}
}
