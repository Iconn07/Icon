package dev.icon.gui;

import dev.icon.core.Icon;
import net.minecraft.client.input.KeyEvent;

/** Einstellungen von Icon selbst (Farben, Glas, Bewegung, Groesse). */
final class ClientPage implements Page {
	private final SettingsView view;
	private final Scroll scroll = new Scroll();
	private float h;

	ClientPage(IconScreen screen) {
		view = new SettingsView(screen);
	}

	@Override public String subtitle() { return "Aussehen des Menüs. Gilt für alle Profile."; }

	@Override public void search(String q) { view.setHighlight(q.trim()); }

	@Override public void render(Canvas c, float x, float y, float w, float h, double mx, double my) {
		this.h = h;
		float col = Math.min(w, 420);
		scroll.setMax(view.height(Icon.client().all()) - h);
		c.scissor(x - 4, y - 2, col + 8, h + 4);
		view.render(c, Icon.client().all(), x, y - scroll.get(), col, mx, my, my >= y && my < y + h);
		c.endScissor();
		float ix = x + col + 32, iw = w - col - 32;
		if (iw > 120) {
			c.text("Hinweise", ix, y, Fonts.LABEL, Theme.TEXT);
			float ty = y + 20;
			ty += c.wrap("Glas \"Voll\" nutzt die Unschärfe aus den Minecraft-Optionen (Zugänglichkeit → Menü-Hintergrundunschärfe).", ix, ty, iw, Fonts.SMALL, Theme.MUTED, 5) * Fonts.SMALL.lineHeight() + 10;
			ty += c.wrap("\"Weniger Bewegung\" schaltet alle Animationen ab.", ix, ty, iw, Fonts.SMALL, Theme.MUTED, 3) * Fonts.SMALL.lineHeight() + 10;
			c.wrap("Das Fenster lässt sich an der Kopfzeile verschieben. Doppelklick dort setzt es zurück in die Mitte.", ix, ty, iw, Fonts.SMALL, Theme.MUTED, 4);
		}
	}

	@Override public boolean mouseClicked(double mx, double my, int button) { return view.mouseClicked(Icon.client().all(), mx, my, button); }
	@Override public boolean mouseDragged(double mx, double my) { return view.mouseDragged(mx, my); }
	@Override public void mouseReleased() { view.mouseReleased(); }
	@Override public boolean mouseScrolled(double mx, double my, double amount) { scroll.by(amount); return true; }
	@Override public boolean keyPressed(KeyEvent e) { return view.keyPressed(e); }
	@Override public boolean capturesKeys() { return view.capturing(); }
}
