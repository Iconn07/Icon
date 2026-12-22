package dev.icon.module;

import dev.icon.setting.BoolSetting;
import dev.icon.setting.NumberSetting;

/** Einfaches Modul fuer Tests. */
public final class TestModule extends Module {
	public final NumberSetting range = add(new NumberSetting("range", "Reichweite", "", 3.0, 1.0, 6.0, 0.1, ""));
	public final BoolSetting flag = add(new BoolSetting("flag", "Schalter", "", false));
	public int activations, deactivations, ticks;

	public TestModule(String id, boolean restricted) {
		super(id, id, "Test", Category.COMBAT, restricted);
	}

	@Override protected void onActivate() { activations++; }
	@Override protected void onDeactivate() { deactivations++; }
	@Override protected void onTick() { ticks++; }
}
