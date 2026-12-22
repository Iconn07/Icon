package dev.icon.module.hud;

import dev.icon.gui.Anim;
import dev.icon.gui.Canvas;
import dev.icon.gui.Fonts;
import dev.icon.gui.Theme;
import dev.icon.hud.HudModule;
import dev.icon.setting.BoolSetting;
import dev.icon.setting.HudPos;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

/** Aufladung des Angriffs als Balken (gleicher Wert wie die Vanilla-Anzeige am Fadenkreuz). */
public final class CooldownHud extends HudModule {
	private static final float BAR_W = 76, BAR_H = 4, PAD = 6;

	private final BoolSetting onlyCharging = add(new BoolSetting("only_charging", "Nur beim Aufladen", "Blendet sich aus, wenn der Angriff voll aufgeladen ist.", true));
	private final BoolSetting percent = add(new BoolSetting("percent", "Prozent", "Zeigt den Wert als Zahl daneben.", false));

	private final Anim visible = new Anim(0, 180);
	private float value, alpha;

	public CooldownHud() {
		super("hud_cooldown", "Angriffs-Cooldown", "Zeigt, wie weit dein nächster Schlag aufgeladen ist.", new HudPos(0.5f, 0.5f, 0, 26));
	}

	@Override protected boolean measure(Canvas c, boolean sample) {
		Player p = Minecraft.getInstance().player;
		if (p == null) return false;
		if (sample) {
			value = 0.6f;
			alpha = 1;
		} else {
			value = p.getAttackStrengthScale(0);
			visible.set(!onlyCharging.get() || value < 1 ? 1 : 0);
			alpha = visible.get();
			if (alpha <= 0.001f) return false;
		}
		w = PAD * 2 + BAR_W + (percent.get() ? 6 + c.width("100 %", Fonts.SMALL) : 0);
		h = PAD * 2 + BAR_H + (percent.get() ? 4 : 0);
		return true;
	}

	@Override protected void draw(Canvas c, boolean sample) {
		float old = c.alpha;
		c.alpha = old * alpha;
		panel(c, 0, 0, w, h, h / 2);
		float by = (h - BAR_H) / 2;
		c.rect(PAD, by, BAR_W, BAR_H, BAR_H / 2, Theme.TRACK);
		int full = value >= 1 ? Theme.SUCCESS : Theme.accentB();
		c.gradientH(PAD, by, Math.max(BAR_H, BAR_W * value), BAR_H, BAR_H / 2, Theme.accentA(), full);
		if (percent.get()) c.text(Math.round(value * 100) + " %", PAD + BAR_W + 6, (h - Fonts.SMALL.lineHeight()) / 2 + 0.5f, Fonts.SMALL, Theme.TEXT);
		c.alpha = old;
	}
}
