package dev.icon.gui;

import dev.icon.core.Icon;

/**
 * Unterbrechbare Animation nach echter Zeit. Ein neues Ziel startet vom aktuellen Wert aus.
 * Mit "Weniger Bewegung" springt der Wert sofort.
 */
public final class Anim {
	private final int durationMs;
	private float from, to, value;
	private long start;

	public Anim(float initial, int durationMs) {
		this.from = this.to = this.value = initial;
		this.durationMs = durationMs;
	}

	public void set(float target) {
		if (target == to) return;
		from = get();
		to = target;
		start = System.nanoTime();
	}

	public void snap(float v) {
		from = to = value = v;
	}

	public float target() { return to; }

	public float get() {
		if (value == to || reduced()) return value = to;
		float t = (System.nanoTime() - start) / 1e6f / durationMs;
		if (t >= 1) return value = to;
		return value = from + (to - from) * ease(t);
	}

	public boolean done() { return get() == to; }

	/** Weiches Abbremsen (cubic out). */
	static float ease(float t) {
		float u = 1 - t;
		return 1 - u * u * u;
	}

	static boolean reduced() {
		return Icon.client() != null && Icon.client().reducedMotion.get();
	}
}
