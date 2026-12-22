package dev.icon.module.hud;

import dev.icon.gui.Canvas;
import dev.icon.gui.Fonts;
import dev.icon.gui.Theme;
import dev.icon.hud.HudModule;
import dev.icon.setting.BoolSetting;
import dev.icon.setting.HudPos;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Koordinaten, Blickrichtung und Umrechnung zwischen Oberwelt und Nether. */
public final class CoordsHud extends HudModule {
	private static final float PAD = 9, ROW = 17, LABEL_W = 14;
	private final BoolSetting facing = add(new BoolSetting("facing", "Richtung", "Zeigt die Blickrichtung und die Achse.", true));
	private final BoolSetting nether = add(new BoolSetting("nether", "Nether-Umrechnung", "Zeigt die passenden Koordinaten in der anderen Dimension.", true));

	private final String[] labels = new String[5], values = new String[5];
	private int rows;

	public CoordsHud() {
		super("hud_coords", "Koordinaten", "Zeigt X, Y, Z, Blickrichtung und Nether-Koordinaten.", new HudPos(0, 0, 6, 96));
		enabledByDefault();
	}

	@Override protected boolean measure(Canvas c, boolean sample) {
		Player p = Minecraft.getInstance().player;
		if (p == null) return false;
		int x = p.getBlockX(), y = p.getBlockY(), z = p.getBlockZ();
		rows = 0;
		row("X", Integer.toString(x));
		row("Y", Integer.toString(y));
		row("Z", Integer.toString(z));
		if (facing.get()) row("", direction(p.getDirection()));
		if (nether.get()) {
			var dim = p.level().dimension();
			if (dim == Level.OVERWORLD) row("", "Nether  " + Math.floorDiv(x, 8) + "  " + Math.floorDiv(z, 8));
			else if (dim == Level.NETHER) row("", "Oberwelt  " + x * 8 + "  " + z * 8);
		}
		float max = 0;
		for (int i = 0; i < rows; i++) max = Math.max(max, c.width(values[i], Fonts.LABEL) + (labels[i].isEmpty() ? 0 : LABEL_W));
		// auf 8er-Schritte runden, damit die Kachel beim Laufen nicht zappelt
		w = (float) Math.ceil((PAD * 2 + max) / 8) * 8;
		h = PAD * 2 + rows * ROW - 3;
		return true;
	}

	private void row(String label, String value) {
		labels[rows] = label;
		values[rows] = value;
		rows++;
	}

	private static String direction(Direction d) {
		return switch (d) {
			case NORTH -> "Norden  -Z";
			case SOUTH -> "Süden  +Z";
			case EAST -> "Osten  +X";
			case WEST -> "Westen  -X";
			default -> d.getName();
		};
	}

	@Override protected void draw(Canvas c, boolean sample) {
		panel(c, 0, 0, w, h, 8);
		int accent = Theme.mix(Theme.accentB(), Theme.TEXT, 0.25f);
		for (int i = 0; i < rows; i++) {
			float y = PAD + i * ROW;
			float x = PAD;
			if (!labels[i].isEmpty()) {
				c.text(labels[i], x, y + 1.5f, Fonts.SMALL, accent);
				x += LABEL_W;
			}
			boolean extra = labels[i].isEmpty();
			c.text(values[i], x, y, extra ? Fonts.BODY : Fonts.LABEL, extra ? Theme.MUTED : Theme.TEXT);
		}
	}
}
