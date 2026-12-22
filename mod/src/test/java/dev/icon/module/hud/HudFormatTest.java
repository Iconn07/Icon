package dev.icon.module.hud;

import static org.junit.jupiter.api.Assertions.*;

import dev.icon.core.Clicks;
import org.junit.jupiter.api.Test;

class HudFormatTest {
	@Test void effectTime() {
		assertEquals("0:00", EffectsHud.time(0));
		assertEquals("0:09", EffectsHud.time(199));
		assertEquals("1:30", EffectsHud.time(1800));
		assertEquals("12:05", EffectsHud.time(14500));
	}

	@Test void effectLevel() {
		assertEquals("II", EffectsHud.roman(2));
		assertEquals("IV", EffectsHud.roman(4));
		assertEquals("X", EffectsHud.roman(10));
		assertEquals("12", EffectsHud.roman(12));
	}

	@Test void clicksCountOnlyLastSecond() {
		long t = 1_000_000;
		for (int i = 0; i < 5; i++) Clicks.press(0, t - 1500 + i * 10); // zu alt
		for (int i = 0; i < 7; i++) Clicks.press(0, t - 900 + i * 100);
		Clicks.press(1, t - 10);
		assertEquals(7, Clicks.left(t));
		assertEquals(1, Clicks.right(t));
	}
}
