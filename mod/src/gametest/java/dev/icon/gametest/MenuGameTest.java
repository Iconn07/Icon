package dev.icon.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.icon.core.Access;
import dev.icon.core.Icon;
import dev.icon.gui.IconScreen;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import org.lwjgl.glfw.GLFW;

/**
 * Spielt Phase 1 bis 3 im echten Client durch: Menue per Rechtsshift, Klicks auf Karten, Suche,
 * alle Seiten, GUI-Skalierungen, Fullbright bei Nacht, Zoom, "Alles aus" mit Toasts, Speichern.
 */
public final class MenuGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext ctx) {
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("time set midnight");
			world.getClientWorld().waitForChunksRender();
			ctx.runOnClient(mc -> mc.options.guiScale().set(2));
			ctx.getInput().resizeWindow(1920, 1080);
			ctx.waitTicks(20);
			assertEquals(Access.State.SINGLEPLAYER, ctx.computeOnClient(mc -> Access.state()));
			Path dark = ctx.takeScreenshot("night-normal");

			// Phase 1: Rechtsshift oeffnet und schliesst (mit Ausblenden)
			openMenu(ctx);
			ctx.getInput().pressKey(GLFW.GLFW_KEY_RIGHT_SHIFT);
			ctx.waitFor(mc -> mc.screen == null);
			openMenu(ctx);

			// Movement: Sprint per Linksklick an, Rechtsklick zeigt Einstellungen
			clickNav(ctx, "Movement");
			clickCard(ctx, "sprint", GLFW.GLFW_MOUSE_BUTTON_LEFT);
			ctx.takeScreenshot("menu-click-effect");
			assertTrue(enabled(ctx, "sprint"), "Linksklick schaltet Sprint an");
			clickCard(ctx, "sprint", GLFW.GLFW_MOUSE_BUTTON_RIGHT);
			ctx.waitTicks(8);
			ctx.takeScreenshot("menu-movement");

			// Render: Fullbright und Zoom an
			clickNav(ctx, "Render");
			ctx.waitTicks(5);
			clickCard(ctx, "fullbright", GLFW.GLFW_MOUSE_BUTTON_LEFT);
			assertTrue(enabled(ctx, "fullbright"), "Fullbright an");
			clickCard(ctx, "zoom", GLFW.GLFW_MOUSE_BUTTON_LEFT);
			assertTrue(enabled(ctx, "zoom"), "Zoom an");
			clickCard(ctx, "zoom", GLFW.GLFW_MOUSE_BUTTON_RIGHT);
			ctx.waitTicks(8);
			ctx.takeScreenshot("menu-render");
			ctx.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE); // schliesst nur das Einstellungsfeld
			ctx.waitTicks(8);
			assertTrue(ctx.computeOnClient(mc -> mc.screen instanceof IconScreen), "Esc schliesst erst das Feld");

			// Mittelklick belegt die Taste von Zoom mit R
			clickCard(ctx, "zoom", GLFW.GLFW_MOUSE_BUTTON_MIDDLE);
			ctx.getInput().pressKey(GLFW.GLFW_KEY_R);
			ctx.waitTick();
			assertEquals(GLFW.GLFW_KEY_R, (int) ctx.computeOnClient(mc -> Icon.modules().get("zoom").bind().get().code()));

			// Suche: Strg+F, findet auch Einstellungen
			ctx.getInput().holdControl();
			ctx.getInput().pressKey(GLFW.GLFW_KEY_F);
			ctx.getInput().releaseControl();
			ctx.getInput().typeChars("stärke");
			ctx.waitTicks(8);
			ctx.takeScreenshot("menu-search");
			assertTrue(ctx.computeOnClient(mc -> ((IconScreen) mc.screen).cardCenter("fullbright") != null), "Suche findet Fullbright ueber die Einstellung");
			ctx.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE); // leert die Suche
			ctx.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE); // verlaesst das Suchfeld

			// Weitere Seiten
			for (String page : new String[] {"Profile", "Freunde", "Mods", "Einstellungen"}) {
				clickNav(ctx, page);
				ctx.waitTicks(8);
				ctx.takeScreenshot("menu-" + page.toLowerCase(java.util.Locale.ROOT));
			}
			// Mods: Einstellungen einer anderen Mod oeffnen und per Esc zurueck (nur mit Mod Menu)
			clickNav(ctx, "Mods");
			ctx.waitTicks(8);
			Object[] mod = ctx.computeOnClient(mc -> ((IconScreen) mc.screen).firstConfigurableMod());
			if (mod != null) {
				click(ctx, (Float) mod[1], (Float) mod[2], GLFW.GLFW_MOUSE_BUTTON_LEFT);
				ctx.waitFor(mc -> !(mc.screen instanceof IconScreen));
				ctx.waitTicks(10);
				ctx.takeScreenshot("mod-config-" + mod[0]);
				ctx.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
				ctx.waitForScreen(IconScreen.class);
				ctx.waitTicks(4);
			}
			clickNav(ctx, "Einstellungen");
			ctx.waitTicks(8);

			// Farbschema wechseln
			for (String preset : new String[] {"Ozean", "Mono", "Aurora"}) {
				float[] pc = ctx.computeOnClient(mc -> ((IconScreen) mc.screen).presetCenter(preset));
				click(ctx, pc[0], pc[1], GLFW.GLFW_MOUSE_BUTTON_LEFT);
				ctx.waitTicks(6);
				if (!preset.equals("Aurora")) ctx.takeScreenshot("theme-" + preset.toLowerCase(java.util.Locale.ROOT));
			}
			assertEquals("AURORA", ctx.computeOnClient(mc -> Icon.client().preset.get().name()));
			// Farbwaehler der ersten Akzentfarbe aufklappen
			click(ctx, 300, 196, GLFW.GLFW_MOUSE_BUTTON_LEFT);
			ctx.waitTicks(8);
			ctx.takeScreenshot("menu-colorpicker");
			click(ctx, 300, 196, GLFW.GLFW_MOUSE_BUTTON_LEFT);

			// Gleiches Layout bei jeder GUI-Skalierung, angepasst an die Fenstergroesse
			for (int scale = 1; scale <= 4; scale++) {
				int sc = scale;
				ctx.runOnClient(mc -> {
					mc.options.guiScale().set(sc);
					mc.resizeDisplay();
				});
				ctx.waitTicks(4);
				ctx.takeScreenshot("scale-" + scale + "-1080p");
			}
			ctx.runOnClient(mc -> {
				mc.options.guiScale().set(2);
				mc.resizeDisplay();
			});
			ctx.getInput().resizeWindow(1280, 720);
			ctx.waitTicks(6);
			ctx.takeScreenshot("size-720p");
			ctx.getInput().resizeWindow(2560, 1440);
			ctx.waitTicks(6);
			ctx.takeScreenshot("size-1440p");
			ctx.getInput().resizeWindow(1920, 1080);
			ctx.waitTicks(6);

			ctx.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
			ctx.waitFor(mc -> mc.screen == null);
			ctx.waitTicks(5);
			Path bright = ctx.takeScreenshot("night-fullbright");
			double before = luminance(dark), after = luminance(bright);
			assertTrue(after > before + 20, "Fullbright hellt auf: " + before + " -> " + after);

			ctx.getInput().holdKey(GLFW.GLFW_KEY_C);
			ctx.waitTicks(10);
			ctx.takeScreenshot("zoom");
			ctx.getInput().releaseKey(GLFW.GLFW_KEY_C);
			ctx.waitTicks(2);
			assertTrue(ctx.computeOnClient(mc -> mc.options.keySprint.isDown()), "Sprint haelt die Sprinttaste");

			// Speichern pruefen
			ctx.runOnClient(mc -> Icon.config().save());
			JsonObject saved = readProfile();
			assertTrue(saved.getAsJsonObject("modules").getAsJsonObject("fullbright").get("enabled").getAsBoolean());
			assertEquals(GLFW.GLFW_KEY_R, saved.getAsJsonObject("modules").getAsJsonObject("zoom")
					.getAsJsonObject("settings").getAsJsonObject("bind").get("code").getAsInt());

			// Alles aus (Ende), dabei erscheinen Toasts
			ctx.getInput().pressKey(GLFW.GLFW_KEY_END);
			ctx.waitTicks(4);
			ctx.takeScreenshot("toasts");
			assertFalse(enabled(ctx, "sprint") || enabled(ctx, "fullbright") || enabled(ctx, "zoom"), "Alles aus");
		}
	}

	private static void openMenu(ClientGameTestContext ctx) {
		ctx.getInput().pressKey(GLFW.GLFW_KEY_RIGHT_SHIFT);
		ctx.waitForScreen(IconScreen.class);
		ctx.waitTicks(6); // Einblenden
	}

	private static void clickNav(ClientGameTestContext ctx, String label) {
		float[] p = ctx.computeOnClient(mc -> ((IconScreen) mc.screen).navCenter(label));
		assertTrue(p != null, "Eintrag " + label + " fehlt");
		click(ctx, p[0], p[1], GLFW.GLFW_MOUSE_BUTTON_LEFT);
	}

	private static void clickCard(ClientGameTestContext ctx, String id, int button) {
		float[] p = ctx.computeOnClient(mc -> ((IconScreen) mc.screen).cardCenter(id));
		assertTrue(p != null, "Karte " + id + " fehlt");
		click(ctx, p[0] - 40, p[1], button);
	}

	private static void assertTrue(boolean ok, String msg) {
		if (!ok) throw new AssertionError(msg);
	}

	private static void assertTrue(boolean ok) { assertTrue(ok, "Bedingung nicht erfuellt"); }

	private static void assertFalse(boolean ok, String msg) { assertTrue(!ok, msg); }

	private static void assertEquals(Object expected, Object actual) {
		if (!expected.equals(actual)) throw new AssertionError("Erwartet " + expected + ", war " + actual);
	}

	private static boolean enabled(ClientGameTestContext ctx, String id) {
		return ctx.computeOnClient(mc -> Icon.modules().get(id).isEnabled());
	}

	/** Klick an Design-Koordinaten des Menues. */
	private static void click(ClientGameTestContext ctx, double wx, double wy, int button) {
		double[] pos = ctx.computeOnClient(mc -> {
			IconScreen s = (IconScreen) mc.screen;
			double f = (double) mc.getWindow().getScreenWidth() / mc.getWindow().getGuiScaledWidth();
			return new double[] {s.guiX(wx) * f, s.guiY(wy) * f};
		});
		ctx.getInput().setCursorPos(pos[0], pos[1]);
		ctx.getInput().pressMouse(button);
		ctx.waitTick();
	}

	private static JsonObject readProfile() {
		try {
			Path p = FabricLoader.getInstance().getConfigDir().resolve("icon/profiles/Standard.json");
			return JsonParser.parseString(Files.readString(p)).getAsJsonObject();
		} catch (Exception e) {
			throw new AssertionError("Profil nicht lesbar", e);
		}
	}

	private static double luminance(Path png) {
		try {
			BufferedImage img = ImageIO.read(png.toFile());
			long sum = 0;
			int n = 0;
			for (int y = 0; y < img.getHeight(); y += 4) {
				for (int x = 0; x < img.getWidth(); x += 4) {
					int c = img.getRGB(x, y);
					sum += ((c >> 16) & 0xFF) * 299 + ((c >> 8) & 0xFF) * 587 + (c & 0xFF) * 114;
					n++;
				}
			}
			return sum / 1000.0 / n;
		} catch (Exception e) {
			throw new AssertionError("Screenshot nicht lesbar", e);
		}
	}
}
