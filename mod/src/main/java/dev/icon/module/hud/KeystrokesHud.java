package dev.icon.module.hud;

import dev.icon.core.Clicks;
import dev.icon.gui.Anim;
import dev.icon.gui.Canvas;
import dev.icon.gui.Fonts;
import dev.icon.gui.Theme;
import dev.icon.hud.HudModule;
import dev.icon.setting.BoolSetting;
import dev.icon.setting.HudPos;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;

/** Tastenanzeige: Bewegungstasten, Maustasten mit CPS und Leertaste. Leuchtet beim Druecken auf. */
public final class KeystrokesHud extends HudModule {
	private static final float K = 28, G = 3, MOUSE_H = 32, SPACE_H = 14;

	private final BoolSetting mouse = add(new BoolSetting("mouse", "Maustasten", "Zeigt linke und rechte Maustaste.", true));
	private final BoolSetting cps = add(new BoolSetting("cps", "CPS anzeigen", "Klicks pro Sekunde in den Maustasten.", true));
	private final BoolSetting space = add(new BoolSetting("space", "Leertaste", "Zeigt die Sprungtaste.", true));

	private final Anim[] press = new Anim[7];

	public KeystrokesHud() {
		super("hud_keystrokes", "Tastenanzeige", "Zeigt, welche Tasten du gerade drückst.", new HudPos(0, 0, 6, 206));
		for (int i = 0; i < press.length; i++) press[i] = new Anim(0, 90);
	}

	@Override protected boolean measure(Canvas c, boolean sample) {
		w = 3 * K + 2 * G;
		h = 2 * K + G;
		if (mouse.get()) h += G + (cps.get() ? MOUSE_H : K - 4);
		if (space.get()) h += G + SPACE_H;
		return Minecraft.getInstance().options != null;
	}

	@Override protected void draw(Canvas c, boolean sample) {
		Options o = Minecraft.getInstance().options;
		key(c, 0, o.keyUp, K + G, 0, K, K);
		key(c, 1, o.keyLeft, 0, K + G, K, K);
		key(c, 2, o.keyDown, K + G, K + G, K, K);
		key(c, 3, o.keyRight, 2 * (K + G), K + G, K, K);
		float y = 2 * K + 2 * G;
		if (mouse.get()) {
			float mw = (w - G) / 2, mh = cps.get() ? MOUSE_H : K - 4;
			long now = System.currentTimeMillis();
			mouseKey(c, 4, o.keyAttack, "LMB", Clicks.left(now), 0, y, mw, mh);
			mouseKey(c, 5, o.keyUse, "RMB", Clicks.right(now), mw + G, y, mw, mh);
			y += mh + G;
		}
		if (space.get()) {
			float t = fill(c, 6, o.keyJump.isDown(), 0, y, w, SPACE_H);
			c.rect(w / 2 - 12, y + SPACE_H / 2 - 1, 24, 2, 1, Theme.mix(Theme.MUTED, Theme.onAccent(), t));
		}
	}

	/** Hintergrund mit Druck-Animation. Gibt den Druck-Anteil zurueck. */
	private float fill(Canvas c, int i, boolean down, float x, float y, float kw, float kh) {
		press[i].set(down ? 1 : 0);
		float t = press[i].get();
		panel(c, x, y, kw, kh, 6);
		if (t > 0.01f) {
			float old = c.alpha;
			c.alpha = old * t;
			c.gradientV(x, y, kw, kh, 6, Theme.accentB(), Theme.accentA());
			c.alpha = old;
		}
		return t;
	}

	private void key(Canvas c, int i, KeyMapping k, float x, float y, float kw, float kh) {
		float t = fill(c, i, k.isDown(), x, y, kw, kh);
		String label = c.fit(k.getTranslatedKeyMessage().getString().toUpperCase(java.util.Locale.ROOT), kw - 4, Fonts.LABEL);
		c.textCenter(label, x + kw / 2, y + (kh - Fonts.LABEL.lineHeight()) / 2, Fonts.LABEL, Theme.mix(Theme.TEXT, Theme.onAccent(), t));
	}

	private void mouseKey(Canvas c, int i, KeyMapping k, String label, int clicks, float x, float y, float kw, float kh) {
		float t = fill(c, i, k.isDown(), x, y, kw, kh);
		int col = Theme.mix(Theme.TEXT, Theme.onAccent(), t);
		if (cps.get()) {
			c.textCenter(label, x + kw / 2, y + 4, Fonts.LABEL, col);
			c.textCenter(clicks + " CPS", x + kw / 2, y + 18, Fonts.SMALL, Theme.mix(Theme.MUTED, Theme.onAccent(), t));
		} else {
			c.textCenter(label, x + kw / 2, y + (kh - Fonts.LABEL.lineHeight()) / 2, Fonts.LABEL, col);
		}
	}
}
