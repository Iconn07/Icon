package dev.icon.core;

import com.mojang.blaze3d.platform.InputConstants;
import dev.icon.gui.IconScreen;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import org.lwjgl.glfw.GLFW;

/** Feste Tasten von Icon (in Optionen -> Steuerung -> Icon aenderbar). Kategorie nur einmal registriert. */
public final class Keybinds {
	public static final KeyMapping.Category CATEGORY =
			KeyMapping.Category.register(Identifier.fromNamespaceAndPath(Icon.MOD_ID, "main"));

	public static KeyMapping openMenu, panic, nextProfile, friend, hudEditor;

	private Keybinds() {}

	static void register() {
		openMenu = register("open_menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT);
		panic = register("panic", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_END);
		nextProfile = register("next_profile", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue());
		hudEditor = register("hud_editor", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue());
		friend = register("friend", InputConstants.Type.MOUSE, GLFW.GLFW_MOUSE_BUTTON_MIDDLE);
	}

	private static KeyMapping register(String name, InputConstants.Type type, int code) {
		return KeyBindingHelper.registerKeyBinding(new KeyMapping("key.icon." + name, type, code, CATEGORY));
	}

	static void handle(Minecraft mc) {
		while (openMenu.consumeClick()) {
			if (mc.screen == null) mc.setScreen(new IconScreen());
		}
		while (hudEditor.consumeClick()) {
			if (mc.screen == null) mc.setScreen(new dev.icon.gui.HudEditorScreen(null));
		}
		while (panic.consumeClick()) {
			Icon.modules().disableAll();
			notify(mc, Component.translatable("message.icon.panic"));
		}
		while (nextProfile.consumeClick()) {
			String p = Icon.config().cycle();
			notify(mc, Component.translatable("message.icon.profile", p));
		}
		while (friend.consumeClick()) {
			if (mc.crosshairPickEntity instanceof Player target && target != mc.player) {
				String name = target.getName().getString();
				boolean added = Icon.friends().toggle(target.getUUID(), name);
				notify(mc, Component.translatable(added ? "message.icon.friend_added" : "message.icon.friend_removed", name));
			}
		}
	}

	private static void notify(Minecraft mc, Component text) {
		if (mc.player != null) mc.player.displayClientMessage(text, true);
	}
}
