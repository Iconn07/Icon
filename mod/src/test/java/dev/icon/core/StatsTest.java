package dev.icon.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class StatsTest {
	@TempDir Path dir;

	@Test
	void playtimeAndStreakSurviveRestart() throws Exception {
		LocalDate today = LocalDate.of(2026, 12, 21);
		Stats s = new Stats(dir.resolve("stats.json"));
		for (int i = 0; i < 40; i++) s.addPlaytime(today, 0.05); // 2 s
		s.addPlaytime(today.minusDays(1), 60);
		s.addPlaytime(today.minusDays(3), 60); // Luecke am Tag -2
		s.startSession(0);
		s.countModuleUse("sprint");
		s.countModuleUse("sprint");
		s.countModuleUse("zoom");
		s.saveIfDirty(today);

		Stats r = new Stats(dir.resolve("stats.json"));
		r.load();
		assertEquals(2, r.seconds(today));
		assertEquals(122, r.totalSeconds());
		assertEquals(2, r.streak(today));
		assertEquals(1, r.sessions());
		assertEquals("sprint", r.topModules(1).getFirst().getKey());
	}

	@Test
	void streakCountsFromYesterdayIfNotPlayedToday() {
		LocalDate today = LocalDate.of(2026, 12, 21);
		Stats s = new Stats(dir.resolve("a.json"));
		s.addPlaytime(today.minusDays(1), 5);
		s.addPlaytime(today.minusDays(2), 5);
		assertEquals(2, s.streak(today));
		assertEquals(0, new Stats(dir.resolve("b.json")).streak(today));
	}

	@Test
	void brokenFileStartsFresh() throws Exception {
		Path f = dir.resolve("stats.json");
		Files.writeString(f, "{kaputt");
		Stats s = new Stats(f);
		s.load();
		assertEquals(0, s.totalSeconds());
	}
}
