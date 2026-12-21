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
 * Spielt Phase 1 und 2 im echten Client durch: Menue per Rechtsshift, Klicks auf Karten,
 * Fullbright bei Nacht, Zoom, "Alles aus", Speichern.
 */
public final class MenuGameTest implements FabricClientGameTest {
	// Layout aus IconScreen/ModulesPage (Fenster-Koordinaten)
	private static final int CARD0_X = 184 + 163, CARD1_X = 184 + 326 + 8 + 163, CARD_Y = 36 + 26;
	private static final int NAV_X = 80, NAV_FIRST_Y = 40 + 5;

	@Override
	public void runTest(ClientGameTestContext ctx) {
		// Groesseres Fenster und GUI-Skalierung 2, damit die Screenshots gut lesbar sind
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("time set midnight");
			world.getClientWorld().waitForChunksRender();
			ctx.runOnClient(mc -> mc.options.guiScale().set(2));
			ctx.getInput().resizeWindow(1708, 960);
			ctx.waitTicks(20);
			assertEquals(Access.State.SINGLEPLAYER, ctx.computeOnClient(mc -> Access.state()));
			Path dark = ctx.takeScreenshot("night-normal");

			// Phase 1: Rechtsshift oeffnet und schliesst
			ctx.getInput().pressKey(GLFW.GLFW_KEY_RIGHT_SHIFT);
			ctx.waitForScreen(IconScreen.class);
			ctx.getInput().pressKey(GLFW.GLFW_KEY_RIGHT_SHIFT);
			ctx.waitFor(mc -> mc.screen == null);
			ctx.getInput().pressKey(GLFW.GLFW_KEY_RIGHT_SHIFT);
			ctx.waitForScreen(IconScreen.class);

			// Movement: Sprint per Linksklick an, Rechtsklick zeigt Einstellungen
			click(ctx, CARD0_X, CARD_Y, GLFW.GLFW_MOUSE_BUTTON_LEFT);
			assertTrue(enabled(ctx, "sprint"), "Linksklick schaltet Sprint an");
			click(ctx, CARD0_X, CARD_Y, GLFW.GLFW_MOUSE_BUTTON_RIGHT);
			ctx.takeScreenshot("menu-movement");

			// Render: Fullbright und Zoom an
			click(ctx, NAV_X, NAV_FIRST_Y + 20, GLFW.GLFW_MOUSE_BUTTON_LEFT);
			click(ctx, CARD0_X, CARD_Y, GLFW.GLFW_MOUSE_BUTTON_LEFT);
			assertTrue(enabled(ctx, "fullbright"), "Fullbright an");
			click(ctx, CARD0_X, CARD_Y, GLFW.GLFW_MOUSE_BUTTON_RIGHT);
			ctx.takeScreenshot("menu-render");
			// Zoom ist links/rechts im Raster je nach offenem Panel; Karte 1 liegt nun links unten? -> Panel schliessen
			click(ctx, CARD0_X, CARD_Y, GLFW.GLFW_MOUSE_BUTTON_RIGHT);
			click(ctx, CARD1_X, CARD_Y, GLFW.GLFW_MOUSE_BUTTON_LEFT);
			assertTrue(enabled(ctx, "zoom"), "Zoom an");

			// Mittelklick belegt die Taste von Zoom mit R
			click(ctx, CARD1_X, CARD_Y, GLFW.GLFW_MOUSE_BUTTON_MIDDLE);
			ctx.getInput().pressKey(GLFW.GLFW_KEY_R);
			ctx.waitTick();
			assertEquals(GLFW.GLFW_KEY_R, (int) ctx.computeOnClient(mc -> Icon.modules().get("zoom").bind().get().code()));

			// Profile- und Freunde-Seite
			int pagesY = NAV_FIRST_Y + 2 * 20 + 17;
			click(ctx, NAV_X, pagesY, GLFW.GLFW_MOUSE_BUTTON_LEFT);
			ctx.takeScreenshot("menu-profiles");
			click(ctx, NAV_X, pagesY + 20, GLFW.GLFW_MOUSE_BUTTON_LEFT);
			ctx.takeScreenshot("menu-friends");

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

			// Alles aus (Ende)
			ctx.getInput().pressKey(GLFW.GLFW_KEY_END);
			ctx.waitTicks(2);
			assertFalse(enabled(ctx, "sprint") || enabled(ctx, "fullbright") || enabled(ctx, "zoom"), "Alles aus");
		}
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

	/** Klick an Fenster-Koordinaten des Menues. */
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
