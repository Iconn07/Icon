package dev.icon.gui;

import dev.icon.core.Friends;
import dev.icon.core.Icon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;

/** Freundesliste. Hinzufuegen per Mittelklick auf einen Spieler oder per Name (Spieler muss online sein). */
final class FriendsPage implements Page {
	private static final int ROW = 22;
	private final IconScreen screen;
	private final TextField name = new TextField("Spielername", 16);
	private int x, y, w;

	FriendsPage(IconScreen screen) {
		this.screen = screen;
		name.onSubmit(this::add);
	}

	private void add(String n) {
		if (n.isEmpty()) return;
		ClientPacketListener con = Minecraft.getInstance().getConnection();
		PlayerInfo info = con == null ? null : con.getPlayerInfo(n);
		if (info == null) {
			screen.showBanner("\"" + n + "\" ist nicht online. Mittelklick auf den Spieler geht auch.");
			return;
		}
		Friends f = Icon.friends();
		if (f.isFriend(info.getProfile().id())) {
			screen.showBanner(info.getProfile().name() + " ist schon Freund");
			return;
		}
		f.toggle(info.getProfile().id(), info.getProfile().name());
		name.clear();
		screen.showBanner(info.getProfile().name() + " ist jetzt Freund");
	}

	@Override public void render(GuiGraphics g, int x, int y, int w, int h, double mx, double my) {
		this.x = x; this.y = y; this.w = w;
		int col = Math.min(w, 420);
		Ui.text(g, "Freunde werden nie angegriffen.", x, y, Theme.TEXT);
		Ui.text(g, Ui.fit("Mittelklick auf einen Spieler fügt ihn hinzu oder entfernt ihn.", w), x, y + 12, Theme.MUTED);
		name.x = x; name.y = y + 30; name.w = col - 104;
		name.render(g, mx, my);
		Ui.button(g, x + col - 100, y + 30, 100, 18, "Hinzufügen", Ui.inside(mx, my, x + col - 100, y + 30, 100, 18));
		int cy = y + 56;
		var list = Icon.friends().all();
		if (list.isEmpty()) Ui.text(g, "Noch keine Freunde.", x, cy, Theme.MUTED);
		for (Friends.Friend f : list) {
			boolean hover = Ui.inside(mx, my, x, cy, col, ROW - 2);
			Ui.rect(g, x, cy, col, ROW - 2, hover ? Theme.CARD_HOVER : Theme.CARD);
			Ui.text(g, f.name(), x + 8, cy + 6, Theme.TEXT);
			boolean hx = Ui.inside(mx, my, x + col - 70, cy, 70, ROW - 2);
			Ui.textRight(g, "Entfernen", x + col - 8, cy + 6, hx ? Theme.DANGER : Theme.MUTED);
			cy += ROW;
		}
	}

	@Override public boolean mouseClicked(double mx, double my, int button) {
		if (button != 0) return false;
		if (name.mouseClicked(mx, my)) return true;
		int col = Math.min(w, 420);
		if (Ui.inside(mx, my, x + col - 100, y + 30, 100, 18)) {
			add(name.text().trim());
			return true;
		}
		int cy = y + 56;
		for (Friends.Friend f : Icon.friends().all()) {
			if (Ui.inside(mx, my, x + col - 70, cy, 70, ROW - 2)) {
				Icon.friends().remove(f.uuid());
				screen.showBanner(f.name() + " entfernt");
				return true;
			}
			cy += ROW;
		}
		return false;
	}

	@Override public boolean keyPressed(KeyEvent e) { return name.keyPressed(e); }
	@Override public boolean charTyped(CharacterEvent e) { return name.charTyped(e); }
	@Override public boolean capturesKeys() { return name.focused(); }
}
