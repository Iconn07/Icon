package dev.icon.core;

import com.mojang.blaze3d.platform.InputConstants;
import dev.icon.gui.IconScreen;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

/** Alle Tasten von Icon. Die Kategorie wird genau einmal registriert. */
public final class Keybinds {
	public static final KeyMapping.Category CATEGORY =
			KeyMapping.Category.register(Identifier.fromNamespaceAndPath(Icon.MOD_ID, "main"));

	public static KeyMapping openMenu;

	private Keybinds() {}

	static void register() {
		openMenu = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.icon.open_menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, CATEGORY));
	}

	static void handle(Minecraft mc) {
		while (openMenu.consumeClick()) {
			if (mc.screen == null) mc.setScreen(new IconScreen());
		}
	}
}
