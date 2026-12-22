package dev.icon.gui;

import java.util.HashMap;
import java.util.Map;

/** Hover-Animationen pro Schluessel, damit Listen weich reagieren. */
final class Hovers {
	private final Map<Object, Anim> map = new HashMap<>();

	float get(Object key, boolean hover) {
		Anim a = map.computeIfAbsent(key, k -> new Anim(0, 150));
		a.set(hover ? 1 : 0);
		return a.get();
	}
}
