package dev.icon.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.icon.module.render.Fullbright;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LightTexture.class)
abstract class LightTextureMixin {
	/** Zweites floatValue() in updateLightTexture ist options.gamma() (erstes: darknessEffectScale). */
	@ModifyExpressionValue(method = "updateLightTexture",
			at = @At(value = "INVOKE", target = "Ljava/lang/Double;floatValue()F", ordinal = 1))
	private float icon$fullbright(float gamma) {
		return Fullbright.gamma(gamma);
	}
}
