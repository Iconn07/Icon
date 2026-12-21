package dev.icon.gui;

import dev.icon.core.Keybinds;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/** Einfaches Menue-Fenster (Phase 1). Das endgueltige Design folgt in Phase 3. */
public final class IconScreen extends Screen {
	private static final int WIDTH = 320, HEIGHT = 180;
	private static final int BG = 0xE00E0B16, EDGE = 0xFF8B5CF6, TEXT = 0xFFF5F3FF, MUTED = 0xFFA8A1BD;

	public IconScreen() {
		super(Component.translatable("screen.icon.title"));
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		super.render(g, mouseX, mouseY, delta);
		int x = (width - WIDTH) / 2, y = (height - HEIGHT) / 2;
		g.fill(x, y, x + WIDTH, y + HEIGHT, BG);
		g.renderOutline(x, y, WIDTH, HEIGHT, EDGE);
		g.drawCenteredString(font, title, width / 2, y + 16, TEXT);
		g.drawCenteredString(font, Component.translatable("screen.icon.hint"), width / 2, y + HEIGHT - 24, MUTED);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (Keybinds.openMenu.matches(event)) {
			onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
