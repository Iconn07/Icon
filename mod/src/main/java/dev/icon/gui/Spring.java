package dev.icon.gui;

/**
 * Gedaempfte Feder nach echter Zeit: weiche, leicht ueberschwingende Bewegung, jederzeit umlenkbar.
 * Mit "Weniger Bewegung" springt der Wert sofort.
 */
public final class Spring {
	private final float stiffness, damping;
	private float value, velocity, target;
	private long last;
	private boolean init;

	/** Standard: zuegig mit leichtem Ueberschwingen. */
	public Spring() { this(320, 22); }

	public Spring(float stiffness, float damping) {
		this.stiffness = stiffness;
		this.damping = damping;
	}

	public void set(float t) {
		if (!init) snap(t);
		target = t;
	}

	public void snap(float v) {
		value = target = v;
		velocity = 0;
		init = true;
		last = System.nanoTime();
	}

	public boolean initialized() { return init; }
	public float target() { return target; }
	public float velocity() { return velocity; }

	/** Kurzer Stoss (z. B. beim Klicken). */
	public void kick(float v) { velocity += v; }

	public float get() {
		long now = System.nanoTime();
		float dt = Math.min(0.05f, (now - last) / 1e9f);
		last = now;
		if (Anim.reduced()) {
			value = target;
			velocity = 0;
			return value;
		}
		// in kleinen Schritten integrieren, damit es bei niedriger FPS stabil bleibt
		int n = Math.max(1, (int) Math.ceil(dt / 0.004f));
		float h = dt / n;
		for (int i = 0; i < n; i++) {
			float a = stiffness * (target - value) - damping * velocity;
			velocity += a * h;
			value += velocity * h;
		}
		if (Math.abs(target - value) < 0.0005f && Math.abs(velocity) < 0.001f) {
			value = target;
			velocity = 0;
		}
		return value;
	}
}
