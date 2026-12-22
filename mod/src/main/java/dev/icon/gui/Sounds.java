package dev.icon.gui;

import dev.icon.core.Icon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

/** Leise UI-Klaenge (abschaltbar in den Einstellungen). */
final class Sounds {
	private Sounds() {}

	static void click(float pitch) {
		if (Icon.client() == null || !Icon.client().sounds.get()) return;
		float vol = Icon.client().volume.floatValue() / 100f * 0.35f;
		if (vol <= 0) return;
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), pitch, vol));
	}
}
