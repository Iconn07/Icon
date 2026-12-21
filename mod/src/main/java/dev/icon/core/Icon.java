package dev.icon.core;

import dev.icon.config.ClientSettings;
import dev.icon.config.ConfigManager;
import dev.icon.hud.Hud;
import dev.icon.hud.Toasts;
import dev.icon.render.IconPipelines;
import dev.icon.module.Module;
import dev.icon.module.ModuleManager;
import dev.icon.module.hud.*;
import dev.icon.module.movement.Sprint;
import dev.icon.module.render.Fullbright;
import dev.icon.module.render.Zoom;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Einstiegspunkt der Mod. Baut die Dienste auf und verteilt die Events. */
public final class Icon implements ClientModInitializer {
	public static final String MOD_ID = "icon";
	public static final Logger LOG = LoggerFactory.getLogger("Icon");

	private static ModuleManager modules;
	private static ConfigManager config;
	private static Friends friends;
	private static ClientSettings client;
	private static Stats stats;
	private static long lastStatsSave;
	private static final Map<Module, Boolean> lastBindState = new HashMap<>();

	public static ModuleManager modules() { return modules; }
	public static ConfigManager config() { return config; }
	public static Friends friends() { return friends; }
	/** Einstellungen von Icon selbst (Menue-Aussehen). Null vor dem Start. */
	public static ClientSettings client() { return client; }
	/** Lokale Spielstatistik. */
	public static Stats stats() { return stats; }

	@Override
	public void onInitializeClient() {
		Path dir = FabricLoader.getInstance().getConfigDir().resolve(MOD_ID);

		modules = new ModuleManager();
		modules.register(new Sprint());
		modules.register(new Fullbright());
		modules.register(new Zoom());
		modules.register(new ArrayListHud());
		modules.register(new FpsHud());
		modules.register(new PingHud());
		modules.register(new CpsHud());
		modules.register(new CoordsHud());
		modules.register(new KeystrokesHud());
		modules.register(new ArmorHud());
		modules.register(new EffectsHud());
		modules.register(new CooldownHud());
		modules.register(new TargetHud());
		modules.register(new CountersHud());
		modules.applyCompat(FabricLoader.getInstance()::isModLoaded);

		config = new ConfigManager(dir, modules);
		config.load();
		friends = new Friends(dir.resolve("friends.json"));
		friends.load();
		client = new ClientSettings(dir.resolve("client.json"));
		client.load();
		stats = new Stats(dir.resolve("stats.json"));
		stats.load();
		modules.onToggle(m -> {
			if (m.isEnabled()) stats.countModuleUse(m.id());
		});

		IconPipelines.init();
		Hud.register();
		Toasts.register();
		Target.register();

		Keybinds.register();

		ClientTickEvents.END_CLIENT_TICK.register(Icon::onTick);
		ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) -> {
			SocketAddress addr = handler.getConnection().getRemoteAddress();
			Access.onJoin(mc.hasSingleplayerServer(), addr instanceof InetSocketAddress isa ? isa.getAddress() : null);
			stats.startSession(System.currentTimeMillis());
			LOG.info("Welt betreten: {}", Access.state());
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> {
			Access.onLeave();
			stats.endSession();
			stats.saveIfDirty(java.time.LocalDate.now());
		});
		ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> {
			config.save();
			client.saveIfDirty();
			stats.saveIfDirty(java.time.LocalDate.now());
		});
		LOG.info("Icon geladen: {} Module, Profil \"{}\".", modules.all().size(), config.active());
	}

	private static void onTick(Minecraft mc) {
		Keybinds.handle(mc);
		if (mc.player != null && mc.screen == null) modules.handleBinds(m -> Input.isDown(m.bind().get()), lastBindState);
		else {
			modules.releaseAll();
			lastBindState.clear();
		}
		modules.tick();
		config.tick(System.currentTimeMillis());
		if (mc.screen == null) client.saveIfDirty();
		long now = System.currentTimeMillis();
		FpsHistory.sample(now, mc.getFps());
		if (mc.level != null && !mc.isPaused()) stats.addPlaytime(java.time.LocalDate.now(), 0.05);
		if (now - lastStatsSave > 30_000) {
			lastStatsSave = now;
			stats.saveIfDirty(java.time.LocalDate.now());
		}
	}
}
