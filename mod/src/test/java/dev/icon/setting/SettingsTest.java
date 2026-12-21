package dev.icon.setting;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import java.util.List;
import org.junit.jupiter.api.Test;

class SettingsTest {
	enum Mode implements ModeSetting.Named {
		A, B, C;
		@Override public String displayName() { return name(); }
	}

	@Test void numberIsClampedAndSnapped() {
		NumberSetting n = new NumberSetting("n", "N", "", 3.0, 1.0, 6.0, 0.5, "");
		n.set(9.0);
		assertEquals(6.0, n.get());
		n.set(2.74);
		assertEquals(2.5, n.get());
		n.set(Double.NaN);
		assertEquals(2.5, n.get());
		n.reset();
		assertTrue(n.isDefault());
	}

	@Test void rangeKeepsOrder() {
		RangeSetting r = new RangeSetting("r", "R", "", 80, 120, 0, 500, 10, "ms");
		r.setLow(200);
		assertEquals(200, r.low());
		assertEquals(200, r.high());
		r.setHigh(100);
		assertEquals(100, r.low());
		assertEquals("100-100ms", r.format());
	}

	@Test void modeCyclesAndParses() {
		ModeSetting<Mode> m = new ModeSetting<>("m", "M", "", Mode.A);
		m.cycle(-1);
		assertEquals(Mode.C, m.get());
		m.fromJson(JsonParser.parseString("\"B\""));
		assertEquals(Mode.B, m.get());
		m.fromJson(JsonParser.parseString("\"X\""));
		assertEquals(Mode.B, m.get());
	}

	@Test void colorHexRoundTrip() {
		assertEquals(0xFF8B5CF6, ColorSetting.fromHex("#8B5CF6"));
		assertEquals("#808B5CF6", ColorSetting.toHex(0x808B5CF6));
		assertNull(ColorSetting.fromHex("#XYZ"));
	}

	@Test void wrongTypeKeepsValue() {
		BoolSetting b = new BoolSetting("b", "B", "", true);
		b.fromJson(JsonParser.parseString("42"));
		assertTrue(b.get());
		NumberSetting n = new NumberSetting("n", "N", "", 3, 1, 6, 1, "");
		n.fromJson(JsonParser.parseString("{\"x\":1}"));
		assertEquals(3.0, n.get());
	}

	@Test void itemListFiltersInvalidAndDuplicates() {
		ItemListSetting l = new ItemListSetting("l", "L", "", List.of("minecraft:totem_of_undying"));
		l.add("minecraft:totem_of_undying");
		l.add("Kein Item");
		l.add("minecraft:golden_apple");
		assertEquals(List.of("minecraft:totem_of_undying", "minecraft:golden_apple"), l.get());
	}

	@Test void keyRejectsOutOfRange() {
		KeySetting k = new KeySetting("k", "K", "", Bind.NONE);
		k.fromJson(JsonParser.parseString("{\"code\":82,\"mouse\":false}"));
		assertEquals(Bind.key(82), k.get());
		k.fromJson(JsonParser.parseString("{\"code\":99,\"mouse\":true}"));
		assertEquals(Bind.key(82), k.get());
		k.fromJson(JsonParser.parseString("{\"code\":-1}"));
		assertEquals(Bind.NONE, k.get());
	}

	@Test void listenerFiresOnlyOnRealChange() {
		int[] calls = {0};
		BoolSetting b = new BoolSetting("b", "B", "", false);
		b.onChange(() -> calls[0]++);
		b.set(false);
		b.set(true);
		b.set(true);
		assertEquals(1, calls[0]);
	}
}
