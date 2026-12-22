package dev.icon.module;

import static org.junit.jupiter.api.Assertions.*;

import dev.icon.setting.Bind;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ModuleManagerTest {
	@Test void runsOnlyWhenAllowed() {
		ModuleManager mm = new ModuleManager();
		TestModule m = new TestModule("a", true);
		mm.register(m);
		boolean[] allowed = {false};
		mm.setAccess(x -> allowed[0]);
		m.setEnabled(true);
		mm.tick();
		assertFalse(m.isRunning());
		assertEquals(0, m.ticks);
		allowed[0] = true;
		mm.tick();
		assertTrue(m.isRunning());
		assertEquals(1, m.activations);
		assertEquals(1, m.ticks);
		allowed[0] = false;
		mm.tick();
		assertFalse(m.isRunning());
		assertEquals(1, m.deactivations);
		assertTrue(m.isEnabled(), "Wunsch des Nutzers bleibt erhalten");
	}

	@Test void toggleAndHoldBinds() {
		ModuleManager mm = new ModuleManager();
		mm.setAccess(x -> true);
		TestModule m = new TestModule("a", false);
		mm.register(m);
		m.bind().set(Bind.key(82));
		Map<Module, Boolean> last = new HashMap<>();
		boolean[] down = {true};
		mm.handleBinds(x -> down[0], last);
		mm.handleBinds(x -> down[0], last);
		assertTrue(m.isEnabled(), "Halten der Taste schaltet nur einmal");
		down[0] = false;
		mm.handleBinds(x -> down[0], last);
		assertTrue(m.isEnabled());

		m.setEnabled(false);
		m.bindMode().set(BindMode.HOLD);
		down[0] = true;
		mm.handleBinds(x -> down[0], last);
		mm.tick();
		assertTrue(m.isRunning());
		down[0] = false;
		mm.handleBinds(x -> down[0], last);
		mm.tick();
		assertFalse(m.isRunning());
	}

	@Test void disableAllStopsEverything() {
		ModuleManager mm = new ModuleManager();
		mm.setAccess(x -> true);
		TestModule a = new TestModule("a", false), b = new TestModule("b", true);
		mm.register(a);
		mm.register(b);
		a.setEnabled(true);
		b.setEnabled(true);
		mm.tick();
		mm.disableAll();
		assertFalse(a.isEnabled() || b.isEnabled() || a.isRunning() || b.isRunning());
	}

	@Test void disableAllKeepsHud() {
		ModuleManager mm = new ModuleManager();
		Module hud = new Module("hud", "HUD", "Test", Category.HUD, false) {};
		mm.register(hud);
		hud.setEnabled(true);
		mm.disableAll();
		assertTrue(hud.isEnabled());
	}

	@Test void duplicateIdsRejected() {
		ModuleManager mm = new ModuleManager();
		mm.register(new TestModule("a", false));
		assertThrows(IllegalStateException.class, () -> mm.register(new TestModule("a", false)));
	}
}
