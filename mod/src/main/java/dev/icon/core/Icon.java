package dev.icon.core;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Einstiegspunkt der Mod. Registriert Tasten und den Tick-Handler. */
public final class Icon implements ClientModInitializer {
	public static final String MOD_ID = "icon";
	public static final Logger LOG = LoggerFactory.getLogger("Icon");

	@Override
	public void onInitializeClient() {
		Keybinds.register();
		ClientTickEvents.END_CLIENT_TICK.register(Icon::onTick);
		LOG.info("Icon geladen.");
	}

	private static void onTick(Minecraft mc) {
		Keybinds.handle(mc);
	}
}
