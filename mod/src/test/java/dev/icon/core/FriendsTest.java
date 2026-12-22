package dev.icon.core;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FriendsTest {
	@TempDir Path dir;

	@Test void toggleAndPersist() {
		UUID u = UUID.randomUUID();
		Friends f = new Friends(dir.resolve("friends.json"));
		assertTrue(f.toggle(u, "Steve"));
		Friends g = new Friends(dir.resolve("friends.json"));
		g.load();
		assertTrue(g.isFriend(u));
		assertFalse(g.toggle(u, "Steve"));
		assertFalse(g.isFriend(u));
	}

	@Test void brokenFileDoesNotCrash() throws Exception {
		Files.writeString(dir.resolve("friends.json"), "{{");
		Friends f = new Friends(dir.resolve("friends.json"));
		f.load();
		assertTrue(f.all().isEmpty());
	}
}
