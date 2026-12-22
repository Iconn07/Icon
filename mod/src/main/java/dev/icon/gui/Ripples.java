package dev.icon.gui;

import java.util.ArrayList;
import java.util.List;

/** Klick-Welle: ein weicher Kreis waechst vom Klickpunkt aus und blendet aus, begrenzt auf ein Feld. */
final class Ripples {
	private static final long MS = 520;

	private record Ripple(float x, float y, float bx, float by, float bw, float bh, long start) {}

	private final List<Ripple> list = new ArrayList<>();

	void add(double x, double y, float bx, float by, float bw, float bh) {
		if (Anim.reduced()) return;
		list.add(new Ripple((float) x, (float) y, bx, by, bw, bh, System.nanoTime()));
	}

	void render(Canvas c) {
		long now = System.nanoTime();
		list.removeIf(r -> (now - r.start) / 1e6 > MS);
		for (Ripple r : list) {
			float t = (now - r.start) / 1e6f / MS;
			float e = Anim.ease(t);
			float max = (float) Math.hypot(Math.max(r.x - r.bx, r.bx + r.bw - r.x), Math.max(r.y - r.by, r.by + r.bh - r.y));
			float rad = 6 + max * e;
			c.scissor(r.bx, r.by, r.bw, r.bh);
			c.shadow(r.x - rad, r.y - rad, 2 * rad, 2 * rad, rad, rad * 0.35f, Theme.alpha(0xFFFFFFFF, 0.16f * (1 - t)));
			c.endScissor();
		}
	}
}
