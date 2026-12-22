package dev.icon.lab;

import org.bukkit.plugin.java.JavaPlugin;

/** Einstieg des Paper-Plugins. Freigabe-Protokoll folgt in Phase 5. */
public final class IconLab extends JavaPlugin {
	@Override
	public void onEnable() {
		getLogger().info("IconLab " + getPluginMeta().getVersion() + " geladen.");
	}
}
