package dev.icon.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.icon.setting.BoolSetting;
import dev.icon.setting.ColorSetting;
import dev.icon.setting.ModeSetting;
import dev.icon.setting.NumberSetting;
import dev.icon.setting.Setting;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Einstellungen von Icon selbst (Aussehen). Profiluebergreifend in config/icon/client.json. */
public final class ClientSettings {
	public enum Glass implements ModeSetting.Named {
		FULL("Voll"), REDUCED("Reduziert"), OFF("Aus");
		private final String name;
		Glass(String name) { this.name = name; }
		@Override public String displayName() { return name; }
	}

	private static final Logger LOG = LoggerFactory.getLogger("Icon/Client");

	public final ColorSetting accentA = new ColorSetting("accent_a", "Akzent links", "Startfarbe des Akzent-Verlaufs.", 0xFF8B5CF6);
	public final ColorSetting accentB = new ColorSetting("accent_b", "Akzent rechts", "Endfarbe des Akzent-Verlaufs.", 0xFFEC4899);
	public final ModeSetting<Glass> glass = new ModeSetting<>("glass", "Glas-Effekt",
			"Voll: weichgezeichneter Hintergrund mit Lichtkante. Reduziert: ohne Weichzeichner. Aus: schlicht und am schnellsten.", Glass.FULL);
	public final BoolSetting reducedMotion = new BoolSetting("reduced_motion", "Weniger Bewegung",
			"Schaltet Animationen ab. Alles erscheint sofort.", false);
	public final BoolSetting toasts = new BoolSetting("toasts", "Toasts",
			"Kleine Meldung unten rechts, wenn ein Modul an- oder ausgeht.", true);
	public final NumberSetting size = new NumberSetting("size", "Menügröße",
			"Größe des Menüs relativ zur Bildschirmhöhe.", 100, 75, 150, 5, "%");

	private final List<Setting<?>> all = List.of(accentA, accentB, glass, reducedMotion, toasts, size);
	private final Path file;
	private float windowX, windowY;
	private boolean dirty;

	public ClientSettings(Path file) {
		this.file = file;
		for (Setting<?> s : all) s.onChange(() -> dirty = true);
	}

	public List<Setting<?>> all() { return all; }

	/** Verschiebung des Fensters aus der Mitte, in Design-Einheiten. */
	public float windowX() { return windowX; }
	public float windowY() { return windowY; }

	public void setWindowOffset(float x, float y) {
		windowX = x;
		windowY = y;
		dirty = true;
	}

	public void load() {
		if (!Files.exists(file)) return;
		try {
			JsonObject o = JsonFiles.read(file).getAsJsonObject();
			for (Setting<?> s : all) {
				JsonElement e = o.get(s.id());
				if (e != null) s.fromJson(e);
			}
			if (o.has("window_x")) windowX = o.get("window_x").getAsFloat();
			if (o.has("window_y")) windowY = o.get("window_y").getAsFloat();
		} catch (IOException | RuntimeException e) {
			LOG.warn("client.json beschädigt, Standardwerte: {}", e.getMessage());
			try {
				JsonFiles.backupBroken(file);
			} catch (IOException io) {
				LOG.error("Sicherung fehlgeschlagen", io);
			}
		}
		dirty = false;
	}

	public void saveIfDirty() {
		if (!dirty) return;
		dirty = false;
		JsonObject o = new JsonObject();
		for (Setting<?> s : all) o.add(s.id(), s.toJson());
		o.addProperty("window_x", windowX);
		o.addProperty("window_y", windowY);
		try {
			JsonFiles.write(file, o);
		} catch (IOException e) {
			LOG.error("client.json speichern fehlgeschlagen", e);
		}
	}
}
