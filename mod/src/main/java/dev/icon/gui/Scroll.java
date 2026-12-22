package dev.icon.gui;

/** Weiches Scrollen: Ziel wird gesetzt, der angezeigte Wert gleitet hinterher. */
final class Scroll {
	private final Anim anim = new Anim(0, 160);
	private float target, max;

	float get() { return anim.get(); }

	void setMax(float max) {
		this.max = Math.max(0, max);
		if (target > this.max) {
			target = this.max;
			anim.set(target);
		}
	}

	void by(double amount) {
		target = (float) Math.max(0, Math.min(max, target - amount * 36));
		anim.set(target);
	}

	/** Scrollt weich auf eine Position (wird auf den gueltigen Bereich begrenzt). */
	void to(float t) {
		target = Math.max(0, Math.min(max, t));
		anim.set(target);
	}

	float target() { return target; }

	void reset() {
		target = 0;
		anim.snap(0);
	}
}
