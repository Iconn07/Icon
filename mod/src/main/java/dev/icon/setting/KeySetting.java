package dev.icon.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/** Tastenbelegung. Esc oder Entf beim Belegen loescht sie (siehe Menue). */
public final class KeySetting extends Setting<Bind> {
	public KeySetting(String id, String name, String tooltip, Bind defaultValue) {
		super(id, name, tooltip, defaultValue);
	}

	@Override public JsonElement toJson() {
		JsonObject o = new JsonObject();
		o.addProperty("code", get().code());
		o.addProperty("mouse", get().mouse());
		return o;
	}

	@Override protected Bind parse(JsonElement json) {
		JsonObject o = json.getAsJsonObject();
		int code = o.get("code").getAsInt();
		boolean mouse = o.has("mouse") && o.get("mouse").getAsBoolean();
		if (code < 0) return Bind.NONE;
		if (mouse ? code > 7 : code > 348) return null;
		return new Bind(code, mouse);
	}
}
