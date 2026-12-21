package dev.icon.gametest;

import dev.icon.gui.IconScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import org.lwjgl.glfw.GLFW;

/** Startet eine Welt, oeffnet und schliesst das Menue per Rechtsshift und macht Screenshots. */
public final class MenuGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext ctx) {
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			world.getClientWorld().waitForChunksRender();

			ctx.getInput().pressKey(GLFW.GLFW_KEY_RIGHT_SHIFT);
			ctx.waitForScreen(IconScreen.class);
			ctx.takeScreenshot("icon-menu-open");

			ctx.getInput().pressKey(GLFW.GLFW_KEY_RIGHT_SHIFT);
			ctx.waitFor(mc -> mc.screen == null);

			ctx.getInput().pressKey(GLFW.GLFW_KEY_RIGHT_SHIFT);
			ctx.waitForScreen(IconScreen.class);
			ctx.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
			ctx.waitFor(mc -> mc.screen == null);
			ctx.takeScreenshot("icon-menu-closed");
		}
	}
}
