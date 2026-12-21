package dev.icon.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.icon.core.Icon;
import dev.icon.gui.HudEditorScreen;
import dev.icon.gui.IconScreen;
import dev.icon.hud.Hud;
import dev.icon.hud.HudModule;
import dev.icon.setting.HudPos;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import org.lwjgl.glfw.GLFW;

/**
 * Phase 4: HUD im Spiel, HUD-Editor (ziehen, Einstellungen, Mausrad, zuruecksetzen), Speichern und Laden,
 * Screenshots bei mehreren GUI-Skalierungen und Fenstergroessen.
 */
public final class HudGameTest implements FabricClientGameTest {
	private static final String ID = "hud_fps";

	@Override
	public void runTest(ClientGameTestContext ctx) {
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("time set noon");
			world.getClientWorld().waitForChunksRender();
			ctx.runOnClient(mc -> mc.options.guiScale().set(2));
			ctx.getInput().resizeWindow(1920, 1080);
			ctx.waitTicks(20);
			ctx.takeScreenshot("hud-ingame");

			// Editor ueber das Menue (Startseite -> HUD-Karte geht ueber openHudEditor)
			ctx.setScreen(() -> new HudEditorScreen(null));
			ctx.waitTicks(10);
			ctx.takeScreenshot("hud-editor");

			// FPS nach unten rechts ziehen: Anker wechselt auf rechts unten
			double[] c = center(ctx);
			drag(ctx, c, 1700, 950);
			HudPos p = pos(ctx);
			check(p.ax() == 1 && p.ay() == 1, "Anker rechts unten erwartet, war " + p);
			ctx.takeScreenshot("hud-editor-moved");

			// Mausrad vergroessert
			c = center(ctx);
			ctx.getInput().setCursorPos(c[0], c[1]);
			ctx.getInput().scroll(1);
			ctx.waitTicks(2);
			check(ctx.computeOnClient(mc -> module().size.get().name()).equals("S125"), "Mausrad: 125 %");

			// Rechtsklick oeffnet die Einstellungen
			c = center(ctx);
			ctx.getInput().setCursorPos(c[0], c[1]);
			ctx.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
			ctx.waitTicks(8);
			check(ID.equals(ctx.computeOnClient(mc -> ((HudEditorScreen) mc.screen).popupId())), "Einstellungen offen");
			ctx.takeScreenshot("hud-editor-settings");
			ctx.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
			ctx.waitTicks(4);
			check(ctx.computeOnClient(mc -> mc.screen instanceof HudEditorScreen && ((HudEditorScreen) mc.screen).popupId() == null), "Esc schliesst nur die Einstellungen");

			// Zur Mitte ziehen: rastet auf die Bildschirmmitte ein
			c = center(ctx);
			double[] mid = ctx.computeOnClient(mc -> new double[] {mc.getWindow().getScreenWidth() / 2.0, mc.getWindow().getScreenHeight() / 2.0});
			drag(ctx, c, mid[0] + 3, mid[1] - 2);
			p = pos(ctx);
			check(p.ax() == 0.5f && p.ay() == 0.5f && p.dx() == 0 && p.dy() == 0, "Einrasten in der Mitte, war " + p);

			// Weg nach rechts unten und speichern
			c = center(ctx);
			drag(ctx, c, 1700, 950);
			ctx.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
			ctx.waitFor(mc -> mc.screen == null);
			ctx.waitTicks(4);
			ctx.takeScreenshot("hud-ingame-moved");
			HudPos saved = pos(ctx);
			ctx.runOnClient(mc -> Icon.config().save());
			JsonObject so = readProfile().getAsJsonObject("modules").getAsJsonObject(ID).getAsJsonObject("settings");
			check(so.getAsJsonObject("pos").get("ax").getAsFloat() == 1f, "Position in der Datei");
			check("S125".equals(so.get("size").getAsString()), "Groesse in der Datei");

			// Neu laden: Position bleibt
			ctx.runOnClient(mc -> module().pos.reset());
			ctx.runOnClient(mc -> Icon.config().load());
			check(saved.equals(pos(ctx)), "Position nach dem Laden: " + pos(ctx));

			// R setzt zurueck
			ctx.setScreen(() -> new HudEditorScreen(null));
			ctx.waitTicks(6);
			c = center(ctx);
			ctx.getInput().setCursorPos(c[0], c[1]);
			ctx.waitTicks(2);
			ctx.getInput().pressKey(GLFW.GLFW_KEY_R);
			ctx.waitTicks(2);
			check(ctx.computeOnClient(mc -> module().pos.isDefault()), "R setzt zurueck");
			ctx.runOnClient(mc -> module().size.reset());

			// Alle Elemente mit echten Werten: Ruestung, Items, Effekte, ein geschlagenes Ziel, gedrueckte Taste
			ctx.setScreen(() -> null);
			ctx.runOnClient(mc -> {
				for (HudModule m : Hud.elements()) m.setEnabled(true);
			});
			var srv = world.getServer();
			srv.runCommand("item replace entity @p armor.head with diamond_helmet");
			srv.runCommand("item replace entity @p armor.chest with netherite_chestplate");
			srv.runCommand("item replace entity @p armor.legs with iron_leggings[damage=180]");
			srv.runCommand("item replace entity @p armor.feet with diamond_boots[damage=400]");
			srv.runCommand("give @p totem_of_undying 2");
			srv.runCommand("give @p ender_pearl 16");
			srv.runCommand("give @p wind_charge 9");
			srv.runCommand("effect give @p speed 120 1");
			srv.runCommand("effect give @p strength 45");
			srv.runCommand("execute at @p rotated as @p run summon husk ^ ^ ^3 {NoAI:1b,PersistenceRequired:1b}");
			ctx.waitTicks(10);
			ctx.runOnClient(mc -> {
				for (var e : mc.level.entitiesForRendering())
					if (e.getType() == net.minecraft.world.entity.EntityType.HUSK) mc.gameMode.attack(mc.player, e);
			});
			ctx.waitTicks(3);
			ctx.getInput().holdKey(GLFW.GLFW_KEY_A);
			ctx.waitTicks(2);
			ctx.takeScreenshot("hud-all");
			ctx.getInput().releaseKey(GLFW.GLFW_KEY_A);
			check(ctx.computeOnClient(mc -> dev.icon.core.Target.current() != null), "Ziel erkannt");
			ctx.setScreen(() -> new HudEditorScreen(null));
			ctx.waitTicks(8);
			ctx.takeScreenshot("hud-editor-all");
			// Elemente-Liste
			ctx.runOnClient(mc -> ((HudEditorScreen) mc.screen).toggleListForTest());
			ctx.waitTicks(6);
			ctx.takeScreenshot("hud-editor-list");
			ctx.setScreen(() -> null);

			// Skalierungen und Fenstergroessen
			for (int scale = 1; scale <= 4; scale += 3) {
				int sc = scale;
				ctx.runOnClient(mc -> {
					mc.options.guiScale().set(sc);
					mc.resizeDisplay();
				});
				ctx.waitTicks(4);
				ctx.takeScreenshot("hud-scale-" + scale);
			}
			ctx.runOnClient(mc -> {
				mc.options.guiScale().set(2);
				mc.resizeDisplay();
			});
			ctx.getInput().resizeWindow(1280, 720);
			ctx.waitTicks(6);
			ctx.takeScreenshot("hud-720p");
			ctx.getInput().resizeWindow(2560, 1440);
			ctx.waitTicks(6);
			ctx.takeScreenshot("hud-1440p");
			ctx.setScreen(() -> new HudEditorScreen(null));
			ctx.waitTicks(8);
			ctx.takeScreenshot("hud-editor-1440p");
			ctx.setScreen(() -> null);
			ctx.getInput().resizeWindow(1920, 1080);
			ctx.waitTicks(4);

			// Weg aus dem Menue: Startseite hat die HUD-Karte, die den Editor oeffnet
			ctx.getInput().pressKey(GLFW.GLFW_KEY_RIGHT_SHIFT);
			ctx.waitForScreen(IconScreen.class);
			ctx.runOnClient(mc -> ((IconScreen) mc.screen).openHudEditorForTest());
			ctx.waitForScreen(HudEditorScreen.class);
			ctx.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
			ctx.waitForScreen(IconScreen.class);
		}
	}

	private static HudModule module() { return (HudModule) Icon.modules().get(ID); }

	private static HudPos pos(ClientGameTestContext ctx) { return ctx.computeOnClient(mc -> module().pos.get()); }

	/** Mitte des Elements in Fensterkoordinaten. */
	private static double[] center(ClientGameTestContext ctx) {
		return ctx.computeOnClient(mc -> {
			double[] g = ((HudEditorScreen) mc.screen).elementCenter(ID);
			double f = (double) mc.getWindow().getScreenWidth() / mc.getWindow().getGuiScaledWidth();
			return new double[] {g[0] * f, g[1] * f};
		});
	}

	private static void drag(ClientGameTestContext ctx, double[] from, double tx, double ty) {
		ctx.getInput().setCursorPos(from[0], from[1]);
		ctx.waitTick();
		ctx.getInput().holdMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
		ctx.waitTick();
		for (int i = 1; i <= 6; i++) {
			ctx.getInput().setCursorPos(from[0] + (tx - from[0]) * i / 6, from[1] + (ty - from[1]) * i / 6);
			ctx.waitTick();
		}
		ctx.getInput().releaseMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
		ctx.waitTicks(2);
	}

	private static void check(boolean ok, String msg) {
		if (!ok) throw new AssertionError(msg);
	}

	private static JsonObject readProfile() {
		try {
			Path p = FabricLoader.getInstance().getConfigDir().resolve("icon/profiles/Standard.json");
			return JsonParser.parseString(Files.readString(p)).getAsJsonObject();
		} catch (Exception e) {
			throw new AssertionError("Profil nicht lesbar", e);
		}
	}
}
