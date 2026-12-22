package dev.icon.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.icon.config.JsonFiles;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Freundesliste (profiluebergreifend). Freunde werden nie angegriffen. */
public final class Friends {
	public record Friend(UUID uuid, String name) {}

	private static final Logger LOG = LoggerFactory.getLogger("Icon/Friends");
	private final Path file;
	private final Map<UUID, String> friends = new LinkedHashMap<>();

	public Friends(Path file) {
		this.file = file;
	}

	public boolean isFriend(UUID uuid) { return friends.containsKey(uuid); }

	public List<Friend> all() {
		List<Friend> out = new ArrayList<>();
		friends.forEach((u, n) -> out.add(new Friend(u, n)));
		out.sort((a, b) -> a.name().compareToIgnoreCase(b.name()));
		return Collections.unmodifiableList(out);
	}

	/** Fuegt hinzu oder entfernt. Gibt true zurueck, wenn der Spieler jetzt Freund ist. */
	public boolean toggle(UUID uuid, String name) {
		boolean nowFriend;
		if (friends.remove(uuid) != null) nowFriend = false;
		else {
			friends.put(uuid, name);
			nowFriend = true;
		}
		save();
		return nowFriend;
	}

	public void remove(UUID uuid) {
		if (friends.remove(uuid) != null) save();
	}

	/** Aktualisiert den Namen, falls sich der Spielername geaendert hat. */
	public void updateName(UUID uuid, String name) {
		if (friends.containsKey(uuid) && !name.equals(friends.get(uuid))) {
			friends.put(uuid, name);
			save();
		}
	}

	public void load() {
		friends.clear();
		if (!Files.exists(file)) return;
		try {
			for (JsonElement e : JsonFiles.read(file).getAsJsonArray()) {
				JsonObject o = e.getAsJsonObject();
				friends.put(UUID.fromString(o.get("uuid").getAsString()), o.get("name").getAsString());
			}
		} catch (IOException | RuntimeException e) {
			LOG.warn("friends.json beschaedigt, wird gesichert: {}", e.getMessage());
			friends.clear();
			try {
				JsonFiles.backupBroken(file);
			} catch (IOException io) {
				LOG.error("Sicherung fehlgeschlagen", io);
			}
		}
	}

	private void save() {
		JsonArray a = new JsonArray();
		friends.forEach((u, n) -> {
			JsonObject o = new JsonObject();
			o.addProperty("uuid", u.toString());
			o.addProperty("name", n);
			a.add(o);
		});
		try {
			JsonFiles.write(file, a);
		} catch (IOException e) {
			LOG.error("Freunde speichern fehlgeschlagen", e);
		}
	}
}
