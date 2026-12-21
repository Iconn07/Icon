package dev.icon.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;

/** Eine Seite im Inhaltsbereich. Koordinaten sind Fenster-Koordinaten (unskaliert). */
interface Page {
	void render(GuiGraphics g, int x, int y, int w, int h, double mx, double my);

	default boolean mouseClicked(double mx, double my, int button) { return false; }
	default boolean mouseDragged(double mx, double my) { return false; }
	default void mouseReleased() {}
	default boolean mouseScrolled(double mx, double my, double amount) { return false; }
	default boolean keyPressed(KeyEvent e) { return false; }
	default boolean charTyped(CharacterEvent e) { return false; }
	/** True, solange die Seite Tasten fuer sich braucht (Textfeld, Tastenbelegung). */
	default boolean capturesKeys() { return false; }
}
