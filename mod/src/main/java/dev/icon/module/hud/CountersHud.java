package dev.icon.module.hud;

import dev.icon.gui.Canvas;
import dev.icon.gui.Fonts;
import dev.icon.gui.Theme;
import dev.icon.hud.HudModule;
import dev.icon.setting.BoolSetting;
import dev.icon.setting.HudPos;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Zaehler fuer Totems, Enderperlen und Windkugeln im Inventar. */
public final class CountersHud extends HudModule {
	private static final float ICON = 16, PAD = 6, CELL_GAP = 10;

	private final BoolSetting totems = add(new BoolSetting("totems", "Totems", "Zählt Totems der Unsterblichkeit.", true));
	private final BoolSetting pearls = add(new BoolSetting("pearls", "Enderperlen", "Zählt Enderperlen.", true));
	private final BoolSetting wind = add(new BoolSetting("wind", "Windkugeln", "Zählt Windkugeln.", true));
	private final BoolSetting zero = add(new BoolSetting("zero", "Bei 0 zeigen", "Zeigt Items auch, wenn du keine hast (blass).", true));

	private static final Item[] ITEMS = {Items.TOTEM_OF_UNDYING, Items.ENDER_PEARL, Items.WIND_CHARGE};
	private static ItemStack[] icons;
	private final int[] counts = new int[3];
	private final int[] shown = new int[3];
	private final float[] cellW = new float[3];
	private int n;

	public CountersHud() {
		super("hud_counters", "Zähler", "Zählt Totems, Enderperlen und Windkugeln im Inventar.", new HudPos(1, 1, -6, -112));
		enabledByDefault();
	}

	private boolean wanted(int i) {
		return switch (i) {
			case 0 -> totems.get();
			case 1 -> pearls.get();
			default -> wind.get();
		};
	}

	@Override protected boolean measure(Canvas c, boolean sample) {
		Player p = Minecraft.getInstance().player;
		if (p == null) return false;
		if (icons == null) icons = new ItemStack[] {new ItemStack(ITEMS[0]), new ItemStack(ITEMS[1]), new ItemStack(ITEMS[2])};
		n = 0;
		float x = PAD;
		for (int i = 0; i < 3; i++) {
			if (!wanted(i)) continue;
			counts[i] = sample ? new int[] {2, 16, 9}[i] : p.getInventory().countItem(ITEMS[i]);
			if (counts[i] == 0 && !zero.get() && !sample) continue;
			cellW[n] = ICON + 4 + c.width(Integer.toString(counts[i]), Fonts.LABEL);
			shown[n++] = i;
			x += cellW[n - 1] + CELL_GAP;
		}
		if (n == 0) return false;
		w = (float) Math.ceil(x - CELL_GAP + PAD);
		h = PAD * 2 + ICON;
		return true;
	}

	@Override protected void draw(Canvas c, boolean sample) {
		panel(c, 0, 0, w, h, 8);
		float x = PAD;
		for (int k = 0; k < n; k++) {
			int i = shown[k];
			boolean none = counts[i] == 0;
			float old = c.alpha;
			if (none) c.alpha = old * 0.45f;
			c.item(icons[i], x, PAD, ICON);
			c.alpha = old;
			c.text(Integer.toString(counts[i]), x + ICON + 4, PAD + (ICON - Fonts.LABEL.lineHeight()) / 2, Fonts.LABEL, none ? Theme.FAINT : Theme.TEXT);
			x += cellW[k] + CELL_GAP;
		}
	}
}
