package dev.icon.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import java.util.Locale;

/** Farbe als ARGB, gespeichert als "#AARRGGBB". */
public final class ColorSetting extends Setting<Integer> {
	public ColorSetting(String id, String name, String tooltip, int argb) {
		super(id, name, tooltip, argb);
	}

	public int argb() { return get(); }

	public static String toHex(int argb) { return String.format(Locale.ROOT, "#%08X", argb); }

	public static Integer fromHex(String s) {
		if (s == null) return null;
		String h = s.startsWith("#") ? s.substring(1) : s;
		if (h.length() == 6) h = "FF" + h;
		if (h.length() != 8) return null;
		try {
			return (int) Long.parseLong(h, 16);
		} catch (NumberFormatException e) {
			return null;
		}
	}

	@Override public JsonElement toJson() { return new JsonPrimitive(toHex(get())); }

	@Override protected Integer parse(JsonElement json) { return fromHex(json.getAsString()); }
}
