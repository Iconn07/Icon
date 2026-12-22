package dev.icon.hud;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import dev.icon.setting.HudPos;
import dev.icon.setting.PosSetting;
import org.junit.jupiter.api.Test;

class HudLayoutTest {
	@Test void cornersStayAtTheirEdgeOnAnyScreen() {
		HudPos topRight = new HudPos(1, 0, -6, 6);
		assertEquals(1920 - 100 - 6, HudLayout.x(topRight, 1920, 100, 1));
		assertEquals(6, HudLayout.y(topRight, 1080, 20, 1));
		// 1440p: Abstand waechst mit
		assertEquals(2560 - 133 - 8, HudLayout.x(topRight, 2560, 133, 1.3333f));
	}

	@Test void centerAnchorCentersElement() {
		HudPos center = new HudPos(0.5f, 0.5f, 0, 0);
		assertEquals(910, HudLayout.x(center, 1920, 100, 1));
		assertEquals(530, HudLayout.y(center, 1080, 20, 1));
	}

	@Test void neverLeavesTheScreen() {
		HudPos far = new HudPos(0, 0, 5000, -300);
		assertEquals(1820, HudLayout.x(far, 1920, 100, 1));
		assertEquals(0, HudLayout.y(far, 1080, 20, 1));
	}

	@Test void roundTripThroughTopLeft() {
		for (float x : new float[] {10, 600, 900, 1500, 1810}) {
			HudPos p = HudLayout.fromTopLeft(x, 300, 1920, 1080, 100, 30, 1.5f);
			assertEquals(x, HudLayout.x(p, 1920, 100, 1.5f), 0.5f);
			assertEquals(300, HudLayout.y(p, 1080, 30, 1.5f), 0.5f);
		}
	}

	@Test void anchorFollowsScreenThird() {
		assertEquals(0, HudLayout.fromTopLeft(100, 100, 1920, 1080, 100, 30, 1).ax());
		assertEquals(0.5f, HudLayout.fromTopLeft(900, 100, 1920, 1080, 100, 30, 1).ax());
		assertEquals(1, HudLayout.fromTopLeft(1700, 900, 1920, 1080, 100, 30, 1).ax());
		assertEquals(1, HudLayout.fromTopLeft(1700, 900, 1920, 1080, 100, 30, 1).ay());
	}

	@Test void snapPicksNearestEdge() {
		float[] lines = {6, 960, 1914};
		float[] hit = new float[1];
		// linke Kante 9 -> 6
		assertEquals(6, HudLayout.snap(9, 100, lines, 3, 6, hit));
		assertEquals(6, hit[0]);
		// Mitte 963 -> 960
		assertEquals(910, HudLayout.snap(913, 100, lines, 3, 6, hit));
		assertEquals(960, hit[0]);
		// rechte Kante 1911 -> 1914
		assertEquals(1814, HudLayout.snap(1811, 100, lines, 3, 6, hit));
		// zu weit weg: bleibt
		assertEquals(500, HudLayout.snap(500, 100, lines, 3, 6, hit));
		assertTrue(Float.isNaN(hit[0]));
	}

	@Test void positionIsSavedAndLoaded() {
		PosSetting s = new PosSetting("pos", new HudPos(0, 0, 6, 6));
		assertFalse(s.isVisible());
		s.set(new HudPos(1, 0.5f, -12.34f, 7));
		PosSetting t = new PosSetting("pos", new HudPos(0, 0, 6, 6));
		t.fromJson(JsonParser.parseString(s.toJson().toString()));
		assertEquals(new HudPos(1, 0.5f, -12.3f, 7), t.get());
		// kaputte Werte: alter Wert bleibt
		t.fromJson(JsonParser.parseString("{\"ax\":\"x\"}"));
		assertEquals(new HudPos(1, 0.5f, -12.3f, 7), t.get());
		t.fromJson(JsonParser.parseString("{\"ax\":0.3,\"ay\":2,\"dx\":1,\"dy\":2}"));
		assertEquals(new HudPos(0.5f, 1, 1, 2), t.get());
	}
}
