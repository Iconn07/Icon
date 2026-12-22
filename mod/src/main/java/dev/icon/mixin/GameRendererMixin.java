package dev.icon.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.icon.module.render.Zoom;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
	/** Nur das Welt-Sichtfeld zoomen, nicht die Hand (useFovSetting == false). */
	@ModifyReturnValue(method = "getFov", at = @At("RETURN"))
	private float icon$zoom(float fov, Camera camera, float partialTick, boolean useFovSetting) {
		return useFovSetting ? Zoom.modifyFov(fov) : fov;
	}
}
