package dev.icon.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** Auswahl aus festen Optionen. Die Optionen sind ein Enum mit Anzeigenamen. */
public final class ModeSetting<E extends Enum<E> & ModeSetting.Named> extends Setting<E> {
	public interface Named { String displayName(); }

	private final E[] options;

	public ModeSetting(String id, String name, String tooltip, E defaultValue) {
		super(id, name, tooltip, defaultValue);
		this.options = defaultValue.getDeclaringClass().getEnumConstants();
	}

	public E[] options() { return options; }

	public void cycle(int direction) {
		int i = Math.floorMod(get().ordinal() + direction, options.length);
		set(options[i]);
	}

	@Override public JsonElement toJson() { return new JsonPrimitive(get().name()); }

	@Override protected E parse(JsonElement json) {
		String s = json.getAsString();
		for (E e : options) if (e.name().equals(s)) return e;
		return null;
	}
}
