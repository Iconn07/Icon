package dev.icon.core;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import dev.icon.setting.Bind;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Abfrage und Anzeige von Tasten. */
public final class Input {
	private Input() {}

	public static boolean isDown(Bind b) {
		if (!b.isBound()) return false;
		Window w = Minecraft.getInstance().getWindow();
		return b.mouse()
				? GLFW.glfwGetMouseButton(w.handle(), b.code()) == GLFW.GLFW_PRESS
				: InputConstants.isKeyDown(w, b.code());
	}

	public static Component name(Bind b) {
		if (!b.isBound()) return Component.literal("-");
		return (b.mouse() ? InputConstants.Type.MOUSE : InputConstants.Type.KEYSYM).getOrCreate(b.code()).getDisplayName();
	}
}
