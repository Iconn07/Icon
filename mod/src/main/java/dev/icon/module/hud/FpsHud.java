package dev.icon.module.hud;

import dev.icon.gui.Theme;
import dev.icon.hud.StatElement;
import dev.icon.setting.BoolSetting;
import dev.icon.setting.HudPos;
import net.minecraft.client.Minecraft;

/** Bilder pro Sekunde. */
public final class FpsHud extends StatElement {
	private final BoolSetting colored = add(new BoolSetting("colored", "Farbig", "Wenige Bilder pro Sekunde werden gelb oder rot.", true));

	public FpsHud() {
		super("hud_fps", "FPS", "Zeigt die Bilder pro Sekunde.", new HudPos(0, 0, 6, 6));
		enabledByDefault();
	}

	@Override protected boolean update(boolean sample) {
		int fps = Minecraft.getInstance().getFps();
		set("FPS", Integer.toString(fps), colored.get() ? grade(-fps, -60, -20) : Theme.TEXT);
		return true;
	}
}
