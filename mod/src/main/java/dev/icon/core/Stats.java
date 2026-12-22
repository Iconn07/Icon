package dev.icon.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.icon.config.JsonFiles;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Lokale Spielstatistik fuer Start- und Profilseite: Spielzeit pro Tag, Sitzungen, Modul-Nutzung.
 * Bleibt nur auf diesem PC in config/icon/stats.json, wird nirgends hingeschickt.
 */
public final class Stats {
	private static final Logger LOG = LoggerFactory.getLogger("Icon/Stats");
	private static final int KEEP_DAYS = 400;

	private final Path file;
	private final TreeMap<LocalDate, Long> secondsPerDay = new TreeMap<>();
	private final Map<String, Integer> moduleUses = new HashMap<>();
	private int sessions;
	private long sessionMs = -1;
	private double pending;
	private boolean dirty;

	public Stats(Path file) { this.file = file; }

	/** Welt betreten: neue Sitzung. */
	public void startSession(long nowMs) {
		sessions++;
		sessionMs = nowMs;
		dirty = true;
	}

	public void endSession() { sessionMs = -1; }

	public boolean inSession() { return sessionMs >= 0; }

	/** Laufende Sitzung in Sekunden (0 ausserhalb einer Welt). */
	public long sessionSeconds(long nowMs) { return sessionMs < 0 ? 0 : (nowMs - sessionMs) / 1000; }

	/** Spielzeit hinzufuegen (z. B. 0,05 s pro Tick). */
	public void addPlaytime(LocalDate day, double seconds) {
		pending += seconds;
		if (pending >= 1) {
			long whole = (long) pending;
			pending -= whole;
			secondsPerDay.merge(day, whole, Long::sum);
			dirty = true;
		}
	}

	public void countModuleUse(String id) {
		moduleUses.merge(id, 1, Integer::sum);
		dirty = true;
	}

	public long seconds(LocalDate day) { return secondsPerDay.getOrDefault(day, 0L); }

	public long totalSeconds() {
		long t = 0;
		for (long s : secondsPerDay.values()) t += s;
		return t;
	}

	public int sessions() { return sessions; }

	/** Tage in Folge mit Spielzeit bis heute (heute zaehlt, wenn schon gespielt, sonst ab gestern). */
	public int streak(LocalDate today) {
		LocalDate d = seconds(today) > 0 ? today : today.minusDays(1);
		int n = 0;
		while (seconds(d) > 0) {
			n++;
			d = d.minusDays(1);
		}
		return n;
	}

	/** Die meistgenutzten Module, absteigend. */
	public List<Map.Entry<String, Integer>> topModules(int n) {
		List<Map.Entry<String, Integer>> l = new ArrayList<>(moduleUses.entrySet());
		l.sort((a, b) -> b.getValue() - a.getValue());
		return l.subList(0, Math.min(n, l.size()));
	}

	public void load() {
		if (!Files.exists(file)) return;
		try {
			JsonObject o = JsonFiles.read(file).getAsJsonObject();
			sessions = o.has("sessions") ? o.get("sessions").getAsInt() : 0;
			if (o.has("days")) for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("days").entrySet())
				secondsPerDay.put(LocalDate.parse(e.getKey()), e.getValue().getAsLong());
			if (o.has("modules")) for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("modules").entrySet())
				moduleUses.put(e.getKey(), e.getValue().getAsInt());
		} catch (IOException | RuntimeException e) {
			LOG.warn("stats.json beschädigt, beginne neu: {}", e.getMessage());
			secondsPerDay.clear();
			moduleUses.clear();
			sessions = 0;
			try {
				JsonFiles.backupBroken(file);
			} catch (IOException io) {
				LOG.error("Sicherung fehlgeschlagen", io);
			}
		}
	}

	public void saveIfDirty(LocalDate today) {
		if (!dirty) return;
		dirty = false;
		while (!secondsPerDay.isEmpty() && secondsPerDay.firstKey().isBefore(today.minusDays(KEEP_DAYS))) secondsPerDay.pollFirstEntry();
		JsonObject o = new JsonObject();
		o.addProperty("sessions", sessions);
		JsonObject days = new JsonObject();
		secondsPerDay.forEach((d, s) -> days.addProperty(d.toString(), s));
		o.add("days", days);
		JsonObject mods = new JsonObject();
		moduleUses.forEach(mods::addProperty);
		o.add("modules", mods);
		try {
			JsonFiles.write(file, o);
		} catch (IOException e) {
			LOG.error("stats.json speichern fehlgeschlagen", e);
		}
	}
}
