package dev.icon.setting;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;

/** Bereich mit unterem und oberem Wert (z. B. Verzoegerung 80-120 ms). */
public final class RangeSetting extends Setting<RangeSetting.Range> {
	public record Range(double low, double high) {}

	private final double min, max, step;
	private final String unit;

	public RangeSetting(String id, String name, String tooltip, double low, double high, double min, double max, double step, String unit) {
		super(id, name, tooltip, new Range(Steps.snap(Math.min(low, high), min, max, step), Steps.snap(Math.max(low, high), min, max, step)));
		this.min = min;
		this.max = max;
		this.step = step;
		this.unit = unit;
	}

	public double min() { return min; }
	public double max() { return max; }
	public double step() { return step; }
	public double low() { return get().low(); }
	public double high() { return get().high(); }

	public void setLow(double v) { set(new Range(v, Math.max(v, high()))); }
	public void setHigh(double v) { set(new Range(Math.min(v, low()), v)); }

	public String format() { return Steps.format(low(), step) + "-" + Steps.format(high(), step) + unit; }

	@Override protected Range sanitize(Range r) {
		if (r == null || Double.isNaN(r.low()) || Double.isNaN(r.high())) return null;
		double a = Steps.snap(r.low(), min, max, step), b = Steps.snap(r.high(), min, max, step);
		return new Range(Math.min(a, b), Math.max(a, b));
	}

	@Override public JsonElement toJson() {
		JsonArray a = new JsonArray();
		a.add(low());
		a.add(high());
		return a;
	}

	@Override protected Range parse(JsonElement json) {
		JsonArray a = json.getAsJsonArray();
		return a.size() == 2 ? new Range(a.get(0).getAsDouble(), a.get(1).getAsDouble()) : null;
	}
}
