package dev.icon.gui;

import dev.icon.core.Friends;
import dev.icon.core.Icon;
import dev.icon.core.Keybinds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;

/** Freundesliste. Hinzufuegen per Taste auf einen Spieler oder per Name (Spieler muss online sein). */
final class FriendsPage implements Page {
	private static final float ROW = 40, GAP = 8;
	private final IconScreen screen;
	private final TextField name = new TextField("Spielername", 16);
	private final Hovers hovers = new Hovers();
	private float x, y, w;

	FriendsPage(IconScreen screen) {
		this.screen = screen;
		name.onSubmit(this::add);
	}

	@Override public String subtitle() {
		return "Freunde werden nie angegriffen. " + Keybinds.friend.getTranslatedKeyMessage().getString() + " auf einen Spieler fügt ihn hinzu oder entfernt ihn.";
	}

	private void add(String n) {
		if (n.isEmpty()) return;
		ClientPacketListener con = Minecraft.getInstance().getConnection();
		PlayerInfo info = con == null ? null : con.getPlayerInfo(n);
		if (info == null) {
			screen.showBanner("\"" + n + "\" ist nicht online.");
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

	private float col() { return Math.min(w, 480); }

	@Override public void render(Canvas c, float x, float y, float w, float h, double mx, double my) {
		this.x = x; this.y = y; this.w = w;
		float col = col();
		name.x = x; name.y = y; name.w = col - 128;
		name.render(c, mx, my);
		Controls.button(c, x + col - 120, y, 120, 30, "Hinzufügen", hovers.get("add", Controls.in(mx, my, x + col - 120, y, 120, 30)), true);
		float cy = y + 46;
		var list = Icon.friends().all();
		if (list.isEmpty()) c.text("Noch keine Freunde.", x, cy, Fonts.BODY, Theme.MUTED);
		for (Friends.Friend f : list) {
			boolean hover = Controls.in(mx, my, x, cy, col, ROW);
			Controls.row(c, x, cy, col, ROW, hovers.get(f.uuid(), hover), false);
			c.text(f.name(), x + 14, cy + (ROW - Fonts.BODY.lineHeight()) / 2, Fonts.BODY, Theme.TEXT);
			boolean hx = Controls.in(mx, my, x + col - 90, cy, 90, ROW);
			c.textRight("Entfernen", x + col - 14, cy + (ROW - Fonts.SMALL.lineHeight()) / 2, Fonts.SMALL, hx ? Theme.DANGER : Theme.MUTED);
			cy += ROW + GAP;
		}
	}

	@Override public boolean mouseClicked(double mx, double my, int button) {
		if (button != 0) return false;
		if (name.mouseClicked(mx, my)) return true;
		float col = col();
		if (Controls.in(mx, my, x + col - 120, y, 120, 30)) {
			add(name.text().trim());
			return true;
		}
		float cy = y + 46;
		for (Friends.Friend f : Icon.friends().all()) {
			if (Controls.in(mx, my, x + col - 90, cy, 90, ROW)) {
				Icon.friends().remove(f.uuid());
				screen.showBanner(f.name() + " entfernt");
				return true;
			}
			cy += ROW + GAP;
		}
		return false;
	}

	@Override public boolean keyPressed(KeyEvent e) { return name.keyPressed(e); }
	@Override public boolean charTyped(CharacterEvent e) { return name.charTyped(e); }
	@Override public boolean capturesKeys() { return name.focused(); }
}
