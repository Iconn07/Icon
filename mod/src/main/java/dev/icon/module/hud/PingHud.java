package dev.icon.module.hud;

import dev.icon.gui.Theme;
import dev.icon.hud.StatElement;
import dev.icon.setting.BoolSetting;
import dev.icon.setting.HudPos;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;

/** Verbindung zum Server in Millisekunden (Wert aus der Spielerliste, so wie der Server ihn meldet). */
public final class PingHud extends StatElement {
	private final BoolSetting colored = add(new BoolSetting("colored", "Farbig", "Hoher Ping wird gelb oder rot.", true));

	public PingHud() {
		super("hud_ping", "Ping", "Zeigt deinen Ping zum Server.", new HudPos(0, 0, 6, 36));
		enabledByDefault();
	}

	@Override protected boolean update(boolean sample) {
		Minecraft mc = Minecraft.getInstance();
		int ms;
		if (sample) ms = 42;
		else {
			if (mc.player == null || mc.getConnection() == null) return false;
			PlayerInfo info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
			if (info == null) return false;
			ms = info.getLatency();
		}
		set("PING", ms + " ms", colored.get() ? grade(ms, 80, 250) : Theme.TEXT);
		return true;
	}
}
