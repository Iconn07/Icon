package dev.icon.module;

import dev.icon.setting.ModeSetting;

/** Umschalten: Taste schaltet an/aus. Halten: Modul laeuft nur, solange die Taste gedrueckt ist. */
public enum BindMode implements ModeSetting.Named {
	TOGGLE("Umschalten"),
	HOLD("Halten");

	private final String displayName;

	BindMode(String displayName) { this.displayName = displayName; }

	@Override public String displayName() { return displayName; }
}
