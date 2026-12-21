package dev.icon.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.icon.module.Module;
import dev.icon.module.ModuleManager;
import dev.icon.setting.Setting;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Profile als JSON unter {@code config/icon/profiles}. Speichert automatisch kurz nach jeder Aenderung.
 * Eine kaputte Datei wird gesichert und durch Standardwerte ersetzt, nie ein Absturz.
 */
public final class ConfigManager {
	public static final int FORMAT = 1;
	public static final String DEFAULT_PROFILE = "Standard";
	private static final long SAVE_DELAY_MS = 1000;
	private static final Pattern NAME = Pattern.compile("[\\p{L}0-9 _-]{1,24}");
	private static final Logger LOG = LoggerFactory.getLogger("Icon/Config");

	private final Path root, profiles, exports, mainFile;
	private final ModuleManager modules;
	private String active = DEFAULT_PROFILE;
	private boolean dirty;
	private boolean loading;
	private long dirtySince;
	private String lastProblem;

	public ConfigManager(Path root, ModuleManager modules) {
		this.root = root;
		this.profiles = root.resolve("profiles");
		this.exports = root.resolve("exports");
		this.mainFile = root.resolve("icon.json");
		this.modules = modules;
		modules.onChange(this::markDirty);
	}

	public String active() { return active; }
	public Path exportDir() { return exports; }

	/** Letztes Problem beim Laden (fuer einen Hinweis im Menue), danach geloescht. */
	public String takeProblem() {
		String p = lastProblem;
		lastProblem = null;
		return p;
	}

	/** Beim Start: aktives Profil aus icon.json lesen und laden. */
	public void load() {
		String wanted = DEFAULT_PROFILE;
		if (Files.exists(mainFile)) {
			try {
				JsonObject o = JsonFiles.read(mainFile).getAsJsonObject();
				if (o.has("profile")) wanted = o.get("profile").getAsString();
			} catch (IOException | RuntimeException e) {
				problem("icon.json", e);
			}
		}
		active = isValidName(wanted) ? wanted : DEFAULT_PROFILE;
		loadProfile(active);
	}

	public void markDirty() {
		if (loading) return;
		if (!dirty) dirtySince = System.currentTimeMillis();
		dirty = true;
	}

	/** Aus dem Client-Tick: speichert, sobald seit der ersten Aenderung eine Sekunde vergangen ist. */
	public void tick(long nowMs) {
		if (dirty && nowMs - dirtySince >= SAVE_DELAY_MS) save();
	}

	public void save() {
		dirty = false;
		try {
			JsonFiles.write(profileFile(active), serialize());
			JsonObject main = new JsonObject();
			main.addProperty("format", FORMAT);
			main.addProperty("profile", active);
			JsonFiles.write(mainFile, main);
		} catch (IOException e) {
			LOG.error("Speichern fehlgeschlagen", e);
		}
	}

	public List<String> profiles() {
		List<String> out = new ArrayList<>();
		if (Files.isDirectory(profiles)) {
			try (Stream<Path> s = Files.list(profiles)) {
				s.map(p -> p.getFileName().toString())
						.filter(n -> n.endsWith(".json"))
						.map(n -> n.substring(0, n.length() - 5))
						.filter(ConfigManager::isValidName)
						.forEach(out::add);
			} catch (IOException e) {
				LOG.warn("Profile konnten nicht gelistet werden", e);
			}
		}
		if (!out.contains(active)) out.add(active);
		out.sort(String.CASE_INSENSITIVE_ORDER);
		return out;
	}

	public void switchTo(String name) {
		if (!isValidName(name) || name.equals(active)) return;
		if (dirty) save();
		active = name;
		loadProfile(name);
		save();
	}

	/** Naechstes Profil (Taste "Profil wechseln"). */
	public String cycle() {
		List<String> all = profiles();
		switchTo(all.get((all.indexOf(active) + 1) % all.size()));
		return active;
	}

	/** Neues Profil als Kopie des aktuellen. */
	public boolean create(String name) {
		if (!isValidName(name) || Files.exists(profileFile(name))) return false;
		if (dirty) save();
		try {
			JsonFiles.write(profileFile(name), serialize());
		} catch (IOException e) {
			LOG.error("Profil anlegen fehlgeschlagen", e);
			return false;
		}
		switchTo(name);
		return true;
	}

	public boolean delete(String name) {
		if (name.equals(active) || !isValidName(name)) return false;
		try {
			return Files.deleteIfExists(profileFile(name));
		} catch (IOException e) {
			LOG.error("Profil loeschen fehlgeschlagen", e);
			return false;
		}
	}

	/** Exportiert das aktuelle Profil nach {@code config/icon/exports}. */
	public Path export() throws IOException {
		if (dirty) save();
		String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
		Path out = exports.resolve(active + "-" + stamp + ".json");
		JsonFiles.write(out, serialize());
		return out;
	}

	/** Dateien, die importiert werden koennen. */
	public List<Path> importable() {
		List<Path> out = new ArrayList<>();
		if (Files.isDirectory(exports)) {
			try (Stream<Path> s = Files.list(exports)) {
				s.filter(p -> p.getFileName().toString().endsWith(".json")).sorted().forEach(out::add);
			} catch (IOException e) {
				LOG.warn("Exporte konnten nicht gelistet werden", e);
			}
		}
		return out;
	}

	/** Importiert eine Datei als neues Profil und wechselt dorthin. Gibt den Profilnamen zurueck oder null. */
	public String importFile(Path file) {
		JsonObject json;
		try {
			json = JsonFiles.read(file).getAsJsonObject();
			if (!json.has("modules")) throw new IOException("Kein Icon-Profil");
		} catch (IOException | RuntimeException e) {
			lastProblem = "Import fehlgeschlagen: " + file.getFileName();
			return null;
		}
		String base = file.getFileName().toString().replaceFirst("\\.json$", "").replaceAll("[^\\p{L}0-9 _-]", "");
		if (base.length() > 18) base = base.substring(0, 18);
		if (base.isEmpty()) base = "Import";
		String name = base;
		for (int i = 2; Files.exists(profileFile(name)) || name.equals(active); i++) name = base + "-" + i;
		try {
			JsonFiles.write(profileFile(name), json);
		} catch (IOException e) {
			LOG.error("Import fehlgeschlagen", e);
			return null;
		}
		switchTo(name);
		return name;
	}

	public static boolean isValidName(String name) {
		return name != null && NAME.matcher(name).matches() && !name.isBlank();
	}

	private Path profileFile(String name) {
		return profiles.resolve(name + ".json");
	}

	private void loadProfile(String name) {
		loading = true;
		try {
			for (Module m : modules.all()) m.resetAll();
			Path file = profileFile(name);
			if (!Files.exists(file)) return;
			try {
				apply(JsonFiles.read(file).getAsJsonObject());
			} catch (IOException | RuntimeException e) {
				problem(file.getFileName().toString(), e);
				for (Module m : modules.all()) m.resetAll();
				try {
					Path backup = JsonFiles.backupBroken(file);
					LOG.warn("Profil {} war beschaedigt, gesichert als {}", name, backup.getFileName());
				} catch (IOException io) {
					LOG.error("Sicherung der kaputten Datei fehlgeschlagen", io);
				}
			}
		} finally {
			loading = false;
			dirty = false;
		}
	}

	JsonObject serialize() {
		JsonObject root = new JsonObject();
		root.addProperty("format", FORMAT);
		JsonObject mods = new JsonObject();
		for (Module m : modules.all()) {
			JsonObject mo = new JsonObject();
			mo.addProperty("enabled", m.isEnabled());
			JsonObject so = new JsonObject();
			for (Setting<?> s : m.settings()) so.add(s.id(), s.toJson());
			mo.add("settings", so);
			mods.add(m.id(), mo);
		}
		root.add("modules", mods);
		return root;
	}

	/** Uebernimmt Werte; unbekannte Module/Einstellungen und falsche Typen werden uebersprungen. */
	void apply(JsonObject root) {
		JsonObject mods = root.getAsJsonObject("modules");
		if (mods == null) throw new IllegalArgumentException("modules fehlt");
		for (Module m : modules.all()) {
			JsonElement e = mods.get(m.id());
			if (e == null || !e.isJsonObject()) continue;
			JsonObject mo = e.getAsJsonObject();
			JsonElement en = mo.get("enabled");
			if (en != null && en.isJsonPrimitive() && en.getAsJsonPrimitive().isBoolean()) m.setEnabled(en.getAsBoolean());
			JsonElement se = mo.get("settings");
			if (se == null || !se.isJsonObject()) continue;
			JsonObject so = se.getAsJsonObject();
			for (Setting<?> s : m.settings()) {
				JsonElement v = so.get(s.id());
				if (v != null && !v.isJsonNull()) s.fromJson(v);
			}
		}
	}

	private void problem(String file, Exception e) {
		lastProblem = String.format(Locale.ROOT, "%s war beschaedigt. Sicherung angelegt, Standardwerte geladen.", file);
		LOG.warn("Datei {} konnte nicht gelesen werden: {}", file, e.getMessage());
	}
}
