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

	private static final float IN = 14, TOP = 42;

	private float col() { return Math.min(w, 520); }
	private float listY() { return y + TOP + 30 + 14; }

	@Override public boolean staggered() { return true; }

	@Override public void render(Canvas c, float x, float y, float w, float h, double mx, double my) {
		this.x = x; this.y = y; this.w = w;
		float col = col(), iw = col - 2 * IN;
		var list = Icon.friends().all();
		float ch = listY() - y + Math.max(1, list.size()) * (ROW + GAP) + 6;
		screen.enter.begin(c, 0);
		Controls.card(c, x, y, col, Math.min(ch, h), "Deine Freunde", 0);
		c.textRight(list.size() + (list.size() == 1 ? " Freund" : " Freunde"), x + col - 18, y + 16, Fonts.SMALL, Theme.FAINT);
		name.x = x + IN; name.y = y + TOP; name.w = iw - 128;
		name.render(c, mx, my);
		Controls.button(c, x + IN + iw - 120, y + TOP, 120, 30, "Hinzufügen", hovers.get("add", Controls.in(mx, my, x + IN + iw - 120, y + TOP, 120, 30)), true);
		float cy = listY();
		if (list.isEmpty()) c.text("Noch keine Freunde. Freunde werden nie angegriffen.", x + IN + 4, cy + 12, Fonts.BODY, Theme.MUTED);
		for (Friends.Friend f : list) {
			boolean hover = Controls.in(mx, my, x + IN, cy, iw, ROW);
			Controls.row(c, x + IN, cy, iw, ROW, hovers.get(f.uuid(), hover), false);
			Heads.draw(c, Heads.skin(f.uuid()), x + IN + 10, cy + 10, 20);
			c.text(f.name(), x + IN + 40, cy + (ROW - Fonts.LABEL.lineHeight()) / 2, Fonts.LABEL, Theme.TEXT);
			boolean hx = Controls.in(mx, my, x + IN + iw - 90, cy, 90, ROW);
			c.textRight("Entfernen", x + IN + iw - 14, cy + (ROW - Fonts.SMALL.lineHeight()) / 2, Fonts.SMALL, hx ? Theme.DANGER : Theme.MUTED);
			cy += ROW + GAP;
		}
		screen.enter.end(c);
	}

	@Override public boolean mouseClicked(double mx, double my, int button) {
		if (button != 0) return false;
		if (name.mouseClicked(mx, my)) return true;
		float iw = col() - 2 * IN;
		if (Controls.in(mx, my, x + IN + iw - 120, y + TOP, 120, 30)) {
			add(name.text().trim());
			return true;
		}
		float cy = listY();
		for (Friends.Friend f : Icon.friends().all()) {
			if (Controls.in(mx, my, x + IN + iw - 90, cy, 90, ROW)) {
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
