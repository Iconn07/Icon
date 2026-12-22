package dev.icon.module.hud;

import dev.icon.core.Target;
import dev.icon.gui.Anim;
import dev.icon.gui.Canvas;
import dev.icon.gui.Fonts;
import dev.icon.gui.Heads;
import dev.icon.gui.Icons;
import dev.icon.gui.Theme;
import dev.icon.hud.HudModule;
import dev.icon.setting.BoolSetting;
import dev.icon.setting.HudPos;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Ziel-Anzeige fuer das zuletzt geschlagene Lebewesen: Kopf, Name, Leben als animierter Balken,
 * Ruestungswert und Entfernung. Liest nur sichtbare Werte, die das Spiel ohnehin anzeigt.
 */
public final class TargetHud extends HudModule {
	private static final float W = 176, H = 58, HEAD = 42, PAD = 8;

	private final BoolSetting distance = add(new BoolSetting("distance", "Entfernung", "Zeigt die Entfernung zum Ziel.", true));
	private final BoolSetting armor = add(new BoolSetting("armor", "Rüstung", "Zeigt den Rüstungswert des Ziels.", true));

	private final Anim health = new Anim(-1, 260), trail = new Anim(-1, 700), fade = new Anim(0, 200);
	private LivingEntity target, lastTarget;
	/** Was gerade gezeichnet wird (echtes Ziel oder Beispiel im Editor). */
	private LivingEntity shownTarget;
	private float shownAlpha, shownHealth, shownTrail;

	public TargetHud() {
		super("hud_target", "Ziel-Anzeige", "Zeigt Leben, Rüstung und Entfernung des zuletzt geschlagenen Ziels.", new HudPos(0.5f, 0.5f, 110, 30));
		enabledByDefault();
	}

	@Override protected boolean measure(Canvas c, boolean sample) {
		Player self = Minecraft.getInstance().player;
		if (self == null) return false;
		w = W;
		h = H;
		if (sample) {
			// Beispiel: man selbst mit 70 %, die Animation des echten Ziels bleibt unberuehrt
			shownTarget = self;
			shownAlpha = 1;
			shownHealth = shownTrail = 0.7f;
			return true;
		}
		LivingEntity t = Target.current();
		if (t != null) target = t;
		fade.set(t != null ? 1 : 0);
		if (target == null || fade.get() <= 0.001f) {
			if (fade.get() <= 0.001f) target = null;
			return false;
		}
		float f = Math.max(0, Math.min(1, target.getHealth() / Math.max(1, target.getMaxHealth())));
		if (target != lastTarget) {
			health.snap(f);
			trail.snap(f);
			lastTarget = target;
		}
		health.set(f);
		// der helle Rest folgt erst, wenn der Treffer "gesessen" hat
		if (f >= trail.get() || health.done()) trail.set(f);
		shownTarget = target;
		shownAlpha = fade.get();
		shownHealth = health.get();
		shownTrail = trail.get();
		return true;
	}

	@Override protected void draw(Canvas c, boolean sample) {
		LivingEntity t = shownTarget;
		float old = c.alpha;
		c.alpha = old * shownAlpha;
		panel(c, 0, 0, w, h, 12);
		// Kopf: Spieler-Skin, sonst Anfangsbuchstabe auf Akzentverlauf
		float hx = PAD, hy = (H - HEAD) / 2;
		if (t instanceof Player p) {
			c.rect(hx - 1, hy - 1, HEAD + 2, HEAD + 2, 8, Theme.withAlpha(0xFF000000, 0.4f));
			Heads.draw(c, Heads.skin(p.getUUID()), hx, hy, HEAD);
		} else {
			c.gradientV(hx, hy, HEAD, HEAD, 9, Theme.accentB(), Theme.accentA());
			String letter = t.getName().getString().substring(0, 1).toUpperCase(Locale.ROOT);
			c.textCenter(letter, hx + HEAD / 2, hy + (HEAD - Fonts.HERO.lineHeight()) / 2, Fonts.HERO, Theme.onAccent());
		}
		if (t.hurtTime > 0) c.rect(hx, hy, HEAD, HEAD, 8, Theme.withAlpha(Theme.DANGER, 0.45f * t.hurtTime / 10f));

		float tx = hx + HEAD + 10, tw = w - tx - PAD;
		String right = distance.get() ? String.format(Locale.GERMAN, "%.1f m", sample ? 3.2f : t.distanceTo(Minecraft.getInstance().player)) : "";
		float rw = right.isEmpty() ? 0 : c.textRight(right, w - PAD, 10, Fonts.SMALL, Theme.MUTED) + 6;
		c.text(c.fit(t.getName().getString(), tw - rw, Fonts.LABEL), tx, 8, Fonts.LABEL, Theme.TEXT);

		// Lebensbalken: heller Rest zeigt den letzten Treffer, Fuellung gleitet nach
		float by = 29, bh = 6;
		c.rect(tx, by, tw, bh, 3, Theme.TRACK);
		float tf = shownTrail, hf = shownHealth;
		if (tf > hf) c.rect(tx, by, tw * tf, bh, 3, 0x66FFFFFF);
		int hc = hf > 0.5f ? Theme.mix(Theme.WARN, Theme.SUCCESS, (hf - 0.5f) * 2) : Theme.mix(Theme.DANGER, Theme.WARN, hf * 2);
		c.gradientH(tx, by, Math.max(bh, tw * hf), bh, 3, Theme.mix(hc, Theme.accentA(), 0.25f), hc);

		float max = Math.max(1, t.getMaxHealth());
		float hp = sample ? max * 0.7f : t.getHealth() + t.getAbsorptionAmount();
		Icons.draw(c, Icons.Kind.HEART, tx, 41, 10, hc);
		float lx = tx + 14 + c.text(String.format(Locale.GERMAN, "%.1f", hp / 2), tx + 14, 40, Fonts.SMALL, Theme.TEXT);
		if (armor.get()) {
			int av = sample ? 20 : t.getArmorValue();
			c.text("Rüstung " + av, lx + 12, 40, Fonts.SMALL, Theme.MUTED);
		}
		c.alpha = old;
	}
}
