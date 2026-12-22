package dev.icon.hud;

import dev.icon.setting.ModeSetting;

/** Groesse eines HUD-Elements. */
public enum HudSize implements ModeSetting.Named {
	S75("75 %", 0.75f), S100("100 %", 1f), S125("125 %", 1.25f), S150("150 %", 1.5f), S200("200 %", 2f);

	private final String displayName;
	public final float factor;

	HudSize(String displayName, float factor) {
		this.displayName = displayName;
		this.factor = factor;
	}

	@Override public String displayName() { return displayName; }
}
