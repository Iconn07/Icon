package dev.icon.gui;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.world.entity.player.PlayerSkin;

/** Spielerkoepfe (Gesicht + Huelle) aus dem Skin, mit Zwischenspeicher. */
public final class Heads {
	private Heads() {}

	private static final Map<UUID, Supplier<PlayerSkin>> SKINS = new HashMap<>();

	static String selfName() { return Minecraft.getInstance().getGameProfile().name(); }

	/** Eigener Skin (auch ausserhalb einer Welt). */
	public static PlayerSkin selfSkin() {
		var profile = Minecraft.getInstance().getGameProfile();
		return SKINS.computeIfAbsent(profile.id(), id -> Minecraft.getInstance().getSkinManager().createLookup(profile, false)).get();
	}

	/** Skin eines anderen Spielers: vom Server, wenn er online ist, sonst der Standard-Skin. */
	public static PlayerSkin skin(UUID id) {
		ClientPacketListener con = Minecraft.getInstance().getConnection();
		PlayerInfo info = con != null ? con.getPlayerInfo(id) : null;
		return info != null ? info.getSkin() : DefaultPlayerSkin.get(id);
	}

	static void drawSelf(Canvas c, float x, float y, float size) { draw(c, selfSkin(), x, y, size); }

	public static void draw(Canvas c, PlayerSkin skin, float x, float y, float size) {
		if (c.alpha < 0.02f) return;
		var pose = c.g.pose();
		pose.pushMatrix();
		pose.translate(c.snap(x), c.snap(y));
		pose.scale(size / 8f, size / 8f);
		PlayerFaceRenderer.draw(c.g, skin, 0, 0, 8, Theme.alpha(0xFFFFFFFF, c.alpha));
		pose.popMatrix();
	}
}
