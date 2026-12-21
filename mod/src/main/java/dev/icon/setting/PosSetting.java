package dev.icon.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/** Position eines HUD-Elements. Wird im HUD-Editor geaendert, nicht in der Liste angezeigt. */
public final class PosSetting extends Setting<HudPos> {
	public PosSetting(String id, HudPos defaultValue) {
		super(id, "Position", "Lage auf dem Bildschirm. Im HUD-Editor verschieben.", defaultValue);
		visibleIf(() -> false);
	}

	@Override protected HudPos sanitize(HudPos v) {
		if (v == null || !Float.isFinite(v.dx()) || !Float.isFinite(v.dy())) return null;
		// auf eine Nachkommastelle, damit die Datei lesbar bleibt
		return new HudPos(v.ax(), v.ay(), Math.round(v.dx() * 10) / 10f, Math.round(v.dy() * 10) / 10f);
	}

	@Override public JsonElement toJson() {
		JsonObject o = new JsonObject();
		o.addProperty("ax", get().ax());
		o.addProperty("ay", get().ay());
		o.addProperty("dx", get().dx());
		o.addProperty("dy", get().dy());
		return o;
	}

	@Override protected HudPos parse(JsonElement json) {
		JsonObject o = json.getAsJsonObject();
		return new HudPos(o.get("ax").getAsFloat(), o.get("ay").getAsFloat(), o.get("dx").getAsFloat(), o.get("dy").getAsFloat());
	}
}
