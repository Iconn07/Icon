package dev.icon.setting;

import com.google.gson.JsonElement;
import java.util.function.BooleanSupplier;

/**
 * Basis aller Einstellungen: Standardwert, Tooltip, Zuruecksetzen, JSON.
 * Ungueltige Werte aus einer Datei werden ignoriert, der aktuelle Wert bleibt.
 */
public abstract class Setting<T> {
	private final String id;
	private final String name;
	private final String tooltip;
	private final T defaultValue;
	private T value;
	private Runnable changeListener = () -> {};
	private BooleanSupplier visible = () -> true;

	protected Setting(String id, String name, String tooltip, T defaultValue) {
		this.id = id;
		this.name = name;
		this.tooltip = tooltip;
		this.defaultValue = defaultValue;
		this.value = defaultValue;
	}

	public final String id() { return id; }
	public final String name() { return name; }
	public final String tooltip() { return tooltip; }
	public final T defaultValue() { return defaultValue; }
	public final T get() { return value; }

	/** Setzt den Wert; er wird vorher auf den gueltigen Bereich gebracht. */
	public final void set(T newValue) {
		T v = sanitize(newValue);
		if (v == null || v.equals(value)) return;
		value = v;
		changeListener.run();
	}

	public final void reset() { set(defaultValue); }
	public final boolean isDefault() { return value.equals(defaultValue); }

	public final void onChange(Runnable listener) { this.changeListener = listener; }

	/** Nur sichtbar, wenn die Bedingung gilt (z. B. abhaengig von einem Schalter). */
	@SuppressWarnings("unchecked")
	public final <S extends Setting<T>> S visibleIf(BooleanSupplier condition) {
		this.visible = condition;
		return (S) this;
	}

	public final boolean isVisible() { return visible.getAsBoolean(); }

	/** Liefert einen gueltigen Wert oder {@code null}, wenn der Wert unbrauchbar ist. */
	protected T sanitize(T v) { return v; }

	public abstract JsonElement toJson();

	/** Liest den Wert; bei falschem Typ bleibt der bisherige Wert. */
	public final void fromJson(JsonElement json) {
		try {
			T parsed = parse(json);
			if (parsed != null) set(parsed);
		} catch (RuntimeException ignored) {
			// falscher Typ oder Format: Wert bleibt unveraendert
		}
	}

	protected abstract T parse(JsonElement json);
}
