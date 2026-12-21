package dev.icon.render;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** Eigene Render-Pipelines von Icon. */
public final class IconPipelines {
	private IconPipelines() {}

	/** Position, Farbe, lokale Position, halbe Groesse, Radius/Weichheit, Rahmenbreite. */
	public static final VertexFormat SDF_FORMAT = VertexFormat.builder()
			.add("Position", VertexFormatElement.POSITION)
			.add("Color", VertexFormatElement.COLOR)
			.add("UV0", VertexFormatElement.UV0)
			.add("UV1", VertexFormatElement.UV1)
			.add("UV2", VertexFormatElement.UV2)
			.add("LineWidth", VertexFormatElement.LINE_WIDTH)
			.build();

	public static final RenderPipeline ROUND_RECT = RenderPipelines.register(
			RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
					.withLocation(id("pipeline/round_rect"))
					.withVertexShader(id("core/round_rect"))
					.withFragmentShader(id("core/round_rect"))
					.withBlend(BlendFunction.TRANSLUCENT)
					.withVertexFormat(SDF_FORMAT, VertexFormat.Mode.QUADS)
					.withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
					.build());

	private static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath("icon", path);
	}

	/** Laedt die Klasse frueh, damit die Pipeline beim Ressourcen-Laden vorkompiliert wird. */
	public static void init() {}
}
