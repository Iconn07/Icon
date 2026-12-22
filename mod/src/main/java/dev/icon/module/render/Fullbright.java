package dev.icon.module.render;

import dev.icon.module.Category;
import dev.icon.module.Module;
import dev.icon.setting.NumberSetting;

/** Hellt die Welt ueber den Gamma-Wert der Lightmap auf (vertraegt sich mit Iris). */
public final class Fullbright extends Module {
	private static Fullbright instance;

	private final NumberSetting strength = add(new NumberSetting("strength", "Stärke",
			"Wie stark aufgehellt wird. 1 entspricht der Vanilla-Einstellung \"Hell\".", 10, 1, 15, 0.5, ""));

	public Fullbright() {
		super("fullbright", "Fullbright", "Macht dunkle Bereiche hell, ohne Nachtsicht-Effekt.", Category.RENDER, false);
		instance = this;
	}

	/** Aus dem Mixin: ersetzt den Gamma-Wert, solange das Modul laeuft. */
	public static float gamma(float vanilla) {
		Fullbright f = instance;
		return f != null && f.isRunning() ? Math.max(vanilla, f.strength.floatValue()) : vanilla;
	}
}
