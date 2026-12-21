package dev.icon.module.hud;

import dev.icon.gui.Canvas;
import dev.icon.gui.Fonts;
import dev.icon.gui.Theme;
import dev.icon.hud.HudModule;
import dev.icon.setting.BoolSetting;
import dev.icon.setting.HudPos;
import dev.icon.setting.ModeSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Ruestung (und Hand-Item) mit Haltbarkeit. Wird rot, bevor etwas kaputtgeht. */
public final class ArmorHud extends HudModule {
	public enum Layout implements ModeSetting.Named {
		VERTICAL("Untereinander"), HORIZONTAL("Nebeneinander");
		private final String n;
		Layout(String n) { this.n = n; }
		@Override public String displayName() { return n; }
	}

	public enum Durability implements ModeSetting.Named {
		PERCENT("Prozent"), POINTS("Punkte"), OFF("Aus");
		private final String n;
		Durability(String n) { this.n = n; }
		@Override public String displayName() { return n; }
	}

	private static final float ICON = 16, PAD = 6, ROW = 20, CELL = 34;
	private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND};
	private static ItemStack[] samples;

	private final ModeSetting<Layout> layout = add(new ModeSetting<>("layout", "Anordnung", "Untereinander oder nebeneinander.", Layout.VERTICAL));
	private final ModeSetting<Durability> durability = add(new ModeSetting<>("durability", "Haltbarkeit", "Als Prozent, als verbleibende Punkte oder gar nicht.", Durability.PERCENT));
	private final BoolSetting hand = add(new BoolSetting("hand", "Hand-Item", "Zeigt auch das Item in der Hand, wenn es Haltbarkeit hat.", true));

	private final ItemStack[] items = new ItemStack[SLOTS.length];
	private final String[] texts = new String[SLOTS.length];
	private final int[] colors = new int[SLOTS.length];
	private int count;

	public ArmorHud() {
		super("hud_armor", "Rüstung", "Zeigt deine Rüstung mit Haltbarkeit.", new HudPos(1, 1, -6, -6));
		enabledByDefault();
	}

	@Override protected boolean measure(Canvas c, boolean sample) {
		Player p = Minecraft.getInstance().player;
		if (p == null) return false;
		count = 0;
		float maxText = 0;
		for (int i = 0; i < SLOTS.length; i++) {
			ItemStack s;
			if (sample) {
				if (i == 4) continue;
				s = samples()[i];
			} else {
				s = p.getItemBySlot(SLOTS[i]);
				if (s.isEmpty()) continue;
				if (i == 4 && (!hand.get() || !s.isDamageableItem())) continue;
			}
			items[count] = s;
			texts[count] = text(s, sample ? 0.86f - i * 0.2f : -1);
			colors[count] = color(s, sample ? 0.86f - i * 0.2f : -1);
			maxText = Math.max(maxText, c.width(texts[count], Fonts.SMALL));
			count++;
		}
		if (count == 0) return false;
		boolean showText = durability.get() != Durability.OFF;
		if (layout.get() == Layout.VERTICAL) {
			w = PAD * 2 + ICON + (showText ? 6 + Math.max(28, maxText) : 0);
			h = PAD * 2 + count * ROW - (ROW - ICON);
		} else {
			w = PAD * 2 + count * CELL - (CELL - Math.max(ICON, showText ? maxText : ICON));
			w = Math.max(w, PAD * 2 + ICON);
			h = PAD * 2 + ICON + (showText ? 13 : 0);
		}
		w = (float) Math.ceil(w);
		return true;
	}

	private static ItemStack[] samples() {
		if (samples == null) samples = new ItemStack[] {new ItemStack(Items.DIAMOND_HELMET), new ItemStack(Items.NETHERITE_CHESTPLATE),
				new ItemStack(Items.DIAMOND_LEGGINGS), new ItemStack(Items.DIAMOND_BOOTS)};
		return samples;
	}

	private static float fraction(ItemStack s, float sample) {
		if (sample >= 0) return sample;
		if (!s.isDamageableItem() || s.getMaxDamage() <= 0) return 1;
		return 1f - (float) s.getDamageValue() / s.getMaxDamage();
	}

	private String text(ItemStack s, float sample) {
		if (sample < 0 && !s.isDamageableItem()) return s.getCount() > 1 ? Integer.toString(s.getCount()) : "";
		float f = fraction(s, sample);
		return switch (durability.get()) {
			case PERCENT -> Math.round(f * 100) + " %";
			case POINTS -> Integer.toString(sample >= 0 ? Math.round(f * 500) : s.getMaxDamage() - s.getDamageValue());
			case OFF -> "";
		};
	}

	/** Gruen ueber Gelb nach Rot. */
	private static int color(ItemStack s, float sample) {
		float f = fraction(s, sample);
		if (f > 0.5f) return Theme.mix(Theme.WARN, Theme.SUCCESS, (f - 0.5f) * 2);
		return Theme.mix(Theme.DANGER, Theme.WARN, f * 2);
	}

	@Override protected void draw(Canvas c, boolean sample) {
		panel(c, 0, 0, w, h, 8);
		boolean showText = durability.get() != Durability.OFF;
		for (int i = 0; i < count; i++) {
			if (layout.get() == Layout.VERTICAL) {
				float y = PAD + i * ROW;
				c.item(items[i], PAD, y, ICON);
				if (showText) c.text(texts[i], PAD + ICON + 6, y + (ICON - Fonts.SMALL.lineHeight()) / 2 + 0.5f, Fonts.SMALL, colors[i]);
			} else {
				float x = PAD + i * CELL;
				float cw = Math.max(ICON, showText ? c.width(texts[i], Fonts.SMALL) : ICON);
				c.item(items[i], x + (cw - ICON) / 2, PAD, ICON);
				if (showText) c.textCenter(texts[i], x + cw / 2, PAD + ICON + 2, Fonts.SMALL, colors[i]);
			}
		}
	}
}
