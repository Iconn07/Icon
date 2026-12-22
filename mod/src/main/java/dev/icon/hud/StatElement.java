package dev.icon.hud;

import dev.icon.gui.Canvas;
import dev.icon.gui.Fonts;
import dev.icon.gui.Theme;
import dev.icon.setting.HudPos;

/** Kleine Kachel "BEZEICHNUNG Wert" (FPS, Ping, CPS). */
public abstract class StatElement extends HudModule {
	private static final float H = 24, PAD = 9, GAP = 6;
	private String label = "", value = "";
	private int valueColor = Theme.TEXT;

	protected StatElement(String id, String name, String description, HudPos pos) {
		super(id, name, description, pos);
	}

	/** Setzt Bezeichnung, Wert und Farbe des Werts; {@code false} = nichts anzeigen. */
	protected abstract boolean update(boolean sample);

	protected final void set(String label, String value, int valueColor) {
		this.label = label;
		this.value = value;
		this.valueColor = valueColor;
	}

	@Override protected final boolean measure(Canvas c, boolean sample) {
		if (!update(sample)) return false;
		w = Math.round(PAD + c.width(label, Fonts.SMALL) + GAP + c.width(value, Fonts.LABEL) + PAD);
		h = H;
		return true;
	}

	@Override protected final void draw(Canvas c, boolean sample) {
		panel(c, 0, 0, w, h, 8);
		float lx = c.text(label, PAD, (H - Fonts.SMALL.lineHeight()) / 2 + 0.5f, Fonts.SMALL, Theme.mix(Theme.accentB(), Theme.TEXT, 0.25f));
		c.text(value, PAD + lx + GAP, (H - Fonts.LABEL.lineHeight()) / 2, Fonts.LABEL, valueColor);
	}

	/** Gruen, gelb oder rot je nach Wert (fuer FPS und Ping). */
	protected static int grade(float v, float good, float bad) {
		float t = Math.max(0, Math.min(1, (v - good) / (bad - good)));
		return t < 0.5f ? Theme.mix(Theme.TEXT, Theme.WARN, t * 2 * 0.6f) : Theme.mix(Theme.mix(Theme.TEXT, Theme.WARN, 0.6f), Theme.DANGER, (t - 0.5f) * 2);
	}
}
