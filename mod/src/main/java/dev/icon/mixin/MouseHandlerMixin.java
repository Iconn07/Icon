package dev.icon.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.icon.module.render.Zoom;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.ScrollWheelHandler;
import net.minecraft.client.player.LocalPlayer;
import org.joml.Vector2i;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MouseHandler.class)
abstract class MouseHandlerMixin {
	@WrapOperation(method = "turnPlayer",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
	private void icon$zoomMouse(LocalPlayer player, double dx, double dy, Operation<Void> original) {
		double s = Zoom.mouseScale();
		original.call(player, dx * s, dy * s);
	}

	@WrapOperation(method = "onScroll",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/ScrollWheelHandler;onMouseScroll(DD)Lorg/joml/Vector2i;"))
	private Vector2i icon$zoomScroll(ScrollWheelHandler handler, double x, double y, Operation<Vector2i> original) {
		Vector2i v = original.call(handler, x, y);
		return Zoom.onScroll(v.y) ? new Vector2i() : v;
	}
}
