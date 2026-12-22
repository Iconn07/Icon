package dev.icon.module.hud;

import dev.icon.gui.Canvas;
import dev.icon.gui.Fonts;
import dev.icon.gui.Theme;
import dev.icon.hud.HudModule;
import dev.icon.setting.BoolSetting;
import dev.icon.setting.HudPos;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;

/** Aktive Effekte mit Symbol, Stufe, Restzeit und Balken. Kann die Vanilla-Anzeige oben rechts ersetzen. */
public final class EffectsHud extends HudModule {
	private static final float ROW = 26, GAP = 4, ICON = 18, PAD = 6;

	private final BoolSetting hideVanilla = add(new BoolSetting("hide_vanilla", "Vanilla ausblenden",
			"Blendet die normale Effekt-Anzeige oben rechts aus, solange diese Anzeige an ist.", true));
	private final BoolSetting bars = add(new BoolSetting("bars", "Restzeit-Balken", "Dünner Balken, der mit der Zeit abläuft.", true));

	private final List<MobEffectInstance> list = new ArrayList<>();
	private final Map<Holder<MobEffect>, Integer> longest = new HashMap<>();
	private final List<String> names = new ArrayList<>(), times = new ArrayList<>();
	private static List<MobEffectInstance> samples;

	public EffectsHud() {
		super("hud_effects", "Effekte", "Zeigt deine Effekte mit Restzeit.", new HudPos(1, 0.5f, -6, -40));
		enabledByDefault();
	}

	/** Fuer den Ersatz der Vanilla-Anzeige: true = Vanilla nicht zeichnen. */
	public boolean hidesVanilla() { return isRunning() && hideVanilla.get(); }

	@Override protected boolean measure(Canvas c, boolean sample) {
		Player p = Minecraft.getInstance().player;
		if (p == null) return false;
		list.clear();
		if (sample) list.addAll(samples());
		else for (MobEffectInstance e : p.getActiveEffects()) if (e.showIcon()) list.add(e);
		if (list.isEmpty()) {
			longest.clear();
			return false;
		}
		list.sort((a, b) -> Integer.compare(b.getDuration(), a.getDuration()));
		names.clear();
		times.clear();
		float max = 0;
		for (MobEffectInstance e : list) {
			String n = e.getEffect().value().getDisplayName().getString();
			if (e.getAmplifier() > 0) n += " " + roman(e.getAmplifier() + 1);
			String t = e.isInfiniteDuration() ? "immer" : time(e.getDuration());
			names.add(n);
			times.add(t);
			max = Math.max(max, c.width(n, Fonts.LABEL) + 14 + c.width(t, Fonts.SMALL));
			longest.merge(e.getEffect(), e.getDuration(), Math::max);
		}
		w = (float) Math.ceil(PAD * 2 + ICON + 8 + Math.max(90, max));
		h = list.size() * (ROW + GAP) - GAP;
		return true;
	}

	private static List<MobEffectInstance> samples() {
		if (samples == null) samples = List.of(new MobEffectInstance(MobEffects.SPEED, 2400, 1), new MobEffectInstance(MobEffects.STRENGTH, 900, 0),
				new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 300, 0));
		return samples;
	}

	static String time(int ticks) {
		int s = ticks / 20;
		return s / 60 + ":" + (s % 60 < 10 ? "0" : "") + s % 60;
	}

	static String roman(int n) {
		return switch (n) {
			case 2 -> "II"; case 3 -> "III"; case 4 -> "IV"; case 5 -> "V";
			case 6 -> "VI"; case 7 -> "VII"; case 8 -> "VIII"; case 9 -> "IX"; case 10 -> "X";
			default -> Integer.toString(n);
		};
	}

	@Override protected void draw(Canvas c, boolean sample) {
		boolean right = anchorX() == 1;
		for (int i = 0; i < list.size(); i++) {
			MobEffectInstance e = list.get(i);
			float y = i * (ROW + GAP);
			panel(c, 0, y, w, ROW, 7);
			boolean good = e.getEffect().value().isBeneficial();
			// blinkt in den letzten 10 Sekunden wie bei Vanilla, nur ruhiger
			float blink = !e.isInfiniteDuration() && e.endsWithin(200) ? 0.6f + 0.4f * (float) Math.abs(Math.cos(e.getDuration() * Math.PI / 20)) : 1;
			float old = c.alpha;
			c.alpha = old * blink;
			float ix = right ? w - PAD - ICON : PAD;
			c.sprite(Gui.getMobEffectSprite(e.getEffect()), ix, y + (ROW - ICON) / 2, ICON, 18);
			c.alpha = old;
			float tx = right ? PAD : PAD + ICON + 8, tr = right ? w - PAD - ICON - 8 : w - PAD;
			c.text(names.get(i), tx, y + (ROW - Fonts.LABEL.lineHeight()) / 2 - 1, Fonts.LABEL, good ? Theme.TEXT : Theme.mix(Theme.DANGER, Theme.TEXT, 0.35f));
			c.textRight(times.get(i), tr, y + (ROW - Fonts.SMALL.lineHeight()) / 2 - 0.5f, Fonts.SMALL, Theme.MUTED);
			if (bars.get() && !e.isInfiniteDuration()) {
				int max = sample ? e.getDuration() * 3 / 2 : Math.max(1, longest.getOrDefault(e.getEffect(), e.getDuration()));
				float f = Math.min(1, (float) e.getDuration() / max);
				float bw = tr - tx;
				c.rect(tx, y + ROW - 5, bw, 2, 1, Theme.TRACK);
				c.gradientH(tx, y + ROW - 5, bw * f, 2, 1, Theme.accentA(), Theme.accentB());
			}
		}
	}

	/** Effekte, die zu Ende sind, aus der Merkliste nehmen (sonst stimmt der Balken beim naechsten Mal nicht). */
	@Override protected void onTick() {
		Player p = Minecraft.getInstance().player;
		if (p == null || longest.isEmpty()) return;
		longest.keySet().removeIf(h -> !p.hasEffect(h));
	}
}
