package dev.icon.config;

import static org.junit.jupiter.api.Assertions.*;

import dev.icon.module.ModuleManager;
import dev.icon.module.TestModule;
import dev.icon.setting.Bind;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConfigManagerTest {
	@TempDir Path dir;

	private record Setup(ModuleManager mm, TestModule m, ConfigManager cfg) {}

	private Setup setup() {
		ModuleManager mm = new ModuleManager();
		TestModule m = new TestModule("test", false);
		mm.register(m);
		ConfigManager cfg = new ConfigManager(dir, mm);
		cfg.load();
		return new Setup(mm, m, cfg);
	}

	@Test void valuesSurviveRestart() {
		Setup a = setup();
		a.m().setEnabled(true);
		a.m().range.set(4.5);
		a.m().bind().set(Bind.key(82));
		a.cfg().save();

		Setup b = setup();
		assertTrue(b.m().isEnabled());
		assertEquals(4.5, b.m().range.get());
		assertEquals(Bind.key(82), b.m().bind().get());
	}

	@Test void autosaveAfterDelay() {
		Setup a = setup();
		a.m().flag.set(true);
		long now = System.currentTimeMillis();
		a.cfg().tick(now);
		assertFalse(Files.exists(dir.resolve("profiles/Standard.json")), "nicht sofort");
		a.cfg().tick(now + 1500);
		assertTrue(Files.exists(dir.resolve("profiles/Standard.json")));
	}

	@Test void brokenFileIsBackedUpAndDefaultsLoaded() throws Exception {
		Files.createDirectories(dir.resolve("profiles"));
		Files.writeString(dir.resolve("profiles/Standard.json"), "{ kaputt");
		Setup a = setup();
		assertFalse(a.m().isEnabled());
		assertEquals(3.0, a.m().range.get());
		assertNotNull(a.cfg().takeProblem());
		try (Stream<Path> s = Files.list(dir.resolve("profiles"))) {
			assertTrue(s.anyMatch(p -> p.getFileName().toString().startsWith("Standard.json.broken-")));
		}
	}

	@Test void brokenMainFileDoesNotCrash() throws Exception {
		Files.writeString(dir.resolve("icon.json"), "[1,2");
		Setup a = setup();
		assertEquals(ConfigManager.DEFAULT_PROFILE, a.cfg().active());
	}

	@Test void wrongTypesAndUnknownKeysAreIgnored() throws Exception {
		Files.createDirectories(dir.resolve("profiles"));
		Files.writeString(dir.resolve("profiles/Standard.json"), """
				{"format":1,"modules":{
				  "test":{"enabled":"ja","settings":{"range":"weit","flag":true,"unbekannt":5}},
				  "gibtsnicht":{"enabled":true}}}
				""");
		Setup a = setup();
		assertFalse(a.m().isEnabled());
		assertEquals(3.0, a.m().range.get());
		assertTrue(a.m().flag.get());
	}

	@Test void profilesAreIndependent() {
		Setup a = setup();
		a.m().range.set(2.0);
		assertTrue(a.cfg().create("PvP"));
		assertEquals("PvP", a.cfg().active());
		a.m().range.set(5.0);
		a.cfg().switchTo("Standard");
		assertEquals(2.0, a.m().range.get());
		assertEquals("PvP", a.cfg().cycle());
		assertEquals(5.0, a.m().range.get());

		Setup b = setup();
		assertEquals("PvP", b.cfg().active(), "aktives Profil bleibt nach Neustart");
	}

	@Test void exportAndImport() throws Exception {
		Setup a = setup();
		a.m().range.set(5.5);
		Path out = a.cfg().export();
		assertTrue(Files.exists(out));
		a.m().range.set(1.0);
		String name = a.cfg().importFile(out);
		assertNotNull(name);
		assertEquals(name, a.cfg().active());
		assertEquals(5.5, a.m().range.get());

		Path bad = dir.resolve("exports/kaputt.json");
		Files.writeString(bad, "nope");
		assertNull(a.cfg().importFile(bad));
	}

	@Test void invalidProfileNamesRejected() {
		Setup a = setup();
		assertFalse(a.cfg().create("../boese"));
		assertFalse(a.cfg().create(""));
		assertFalse(a.cfg().delete("Standard"), "aktives Profil nicht loeschbar");
	}
}
