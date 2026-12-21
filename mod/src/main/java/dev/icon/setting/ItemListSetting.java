package dev.icon.setting;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Liste von Item-IDs wie "minecraft:totem_of_undying". Keine Duplikate, Reihenfolge bleibt. */
public final class ItemListSetting extends Setting<List<String>> {
	private static final Pattern ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");

	public ItemListSetting(String id, String name, String tooltip, List<String> defaultValue) {
		super(id, name, tooltip, List.copyOf(defaultValue));
	}

	public boolean contains(String itemId) { return get().contains(itemId); }

	public void add(String itemId) {
		List<String> l = new ArrayList<>(get());
		l.add(itemId);
		set(l);
	}

	public void remove(String itemId) {
		List<String> l = new ArrayList<>(get());
		l.remove(itemId);
		set(l);
	}

	@Override protected List<String> sanitize(List<String> v) {
		if (v == null) return null;
		List<String> out = new ArrayList<>();
		for (String s : v) if (s != null && ID.matcher(s).matches() && !out.contains(s)) out.add(s);
		return List.copyOf(out);
	}

	@Override public JsonElement toJson() {
		JsonArray a = new JsonArray();
		get().forEach(a::add);
		return a;
	}

	@Override protected List<String> parse(JsonElement json) {
		List<String> l = new ArrayList<>();
		for (JsonElement e : json.getAsJsonArray()) l.add(e.getAsString());
		return l;
	}
}
