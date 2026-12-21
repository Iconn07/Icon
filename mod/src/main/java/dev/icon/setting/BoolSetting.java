package dev.icon.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** Schalter an/aus. */
public final class BoolSetting extends Setting<Boolean> {
	public BoolSetting(String id, String name, String tooltip, boolean defaultValue) {
		super(id, name, tooltip, defaultValue);
	}

	public void toggle() { set(!get()); }

	@Override public JsonElement toJson() { return new JsonPrimitive(get()); }

	@Override protected Boolean parse(JsonElement json) {
		JsonPrimitive p = json.getAsJsonPrimitive();
		return p.isBoolean() ? p.getAsBoolean() : null;
	}
}
