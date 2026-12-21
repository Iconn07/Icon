package dev.icon.module;

/** Kategorien in der Reihenfolge der Seitenleiste. */
public enum Category {
	MACE("Mace"),
	ELYTRA("Elytra"),
	TOTEM("Totem & Inventar"),
	SPEAR("Spear"),
	COMBAT("Combat"),
	CRYSTAL("Crystal"),
	MOVEMENT("Movement"),
	RENDER("Render"),
	COSMETIC("Kosmetik"),
	HUD("HUD");

	private final String displayName;

	Category(String displayName) { this.displayName = displayName; }

	public String displayName() { return displayName; }
}
