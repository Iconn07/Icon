package dev.icon.gui;

import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;

/** Eine Seite im Inhaltsbereich. Alle Koordinaten in Design-Einheiten. */
interface Page {
	void render(Canvas c, float x, float y, float w, float h, double mx, double my);

	/** Untertitel unter der Ueberschrift. */
	default String subtitle() { return ""; }

	/** Eigene Ueberschrift (sonst der Name des Eintrags). */
	default String title() { return null; }

	default boolean mouseClicked(double mx, double my, int button) { return false; }
	default boolean mouseDragged(double mx, double my) { return false; }
	default void mouseReleased() {}
	default boolean mouseScrolled(double mx, double my, double amount) { return false; }
	default boolean keyPressed(KeyEvent e) { return false; }
	default boolean charTyped(CharacterEvent e) { return false; }
	/** True, solange die Seite Tasten fuer sich braucht (Textfeld, Tastenbelegung). */
	default boolean capturesKeys() { return false; }
	/** Suchtext aus der Kopfzeile. */
	default void search(String query) {}
	/** Die Seite blendet ihre Karten selbst gestaffelt ein (sonst blendet das Fenster sie als Ganzes ein). */
	default boolean staggered() { return false; }
	/** Seite wird angezeigt (Oeffnen oder Wechsel). */
	default void onShow() {}
}
