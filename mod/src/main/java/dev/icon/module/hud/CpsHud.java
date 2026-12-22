package dev.icon.module.hud;

import dev.icon.core.Clicks;
import dev.icon.gui.Theme;
import dev.icon.hud.StatElement;
import dev.icon.setting.BoolSetting;
import dev.icon.setting.HudPos;

/** Klicks pro Sekunde (links, optional rechts). Zaehlt nur, veraendert keine Klicks. */
public final class CpsHud extends StatElement {
	private final BoolSetting right = add(new BoolSetting("right", "Rechtsklicks", "Zeigt auch die Rechtsklicks: links · rechts.", true));

	public CpsHud() {
		super("hud_cps", "CPS", "Zeigt deine Klicks pro Sekunde.", new HudPos(0, 0, 6, 66));
	}

	@Override protected boolean update(boolean sample) {
		long now = System.currentTimeMillis();
		int l = Clicks.left(now), r = Clicks.right(now);
		set("CPS", right.get() ? l + "  ·  " + r : Integer.toString(l), Theme.TEXT);
		return true;
	}
}
