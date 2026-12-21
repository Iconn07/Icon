package dev.icon.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** Slider mit Minimum, Maximum und Schrittweite. */
public final class NumberSetting extends Setting<Double> {
	private final double min, max, step;
	private final String unit;

	public NumberSetting(String id, String name, String tooltip, double defaultValue, double min, double max, double step, String unit) {
		super(id, name, tooltip, Steps.snap(defaultValue, min, max, step));
		this.min = min;
		this.max = max;
		this.step = step;
		this.unit = unit;
	}

	public double min() { return min; }
	public double max() { return max; }
	public double step() { return step; }
	public String unit() { return unit; }

	public float floatValue() { return get().floatValue(); }
	public int intValue() { return (int) Math.round(get()); }

	/** Anteil 0..1 fuer die Anzeige im Slider. */
	public double fraction() { return (get() - min) / (max - min); }
	public void setFraction(double f) { set(min + f * (max - min)); }

	public String format() { return Steps.format(get(), step) + unit; }

	@Override protected Double sanitize(Double v) {
		if (v == null || v.isNaN() || v.isInfinite()) return null;
		return Steps.snap(v, min, max, step);
	}

	@Override public JsonElement toJson() { return new JsonPrimitive(get()); }

	@Override protected Double parse(JsonElement json) {
		JsonPrimitive p = json.getAsJsonPrimitive();
		return p.isNumber() ? p.getAsDouble() : null;
	}
}
