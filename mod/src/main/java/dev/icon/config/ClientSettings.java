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

	/** Akzentfarben (Punkte in den Einstellungen). Zweiter Wert: etwas hellerer Verlaufston. */
	public enum Preset implements ModeSetting.Named {
		VIOLET("Violett", 0xFF8B5CF6, 0xFFA78BFA, 0xFF131116),
		BLUE("Blau", 0xFF3B82F6, 0xFF60A5FA, 0xFF111318),
		TEAL("Türkis", 0xFF14B8A6, 0xFF2DD4BF, 0xFF101515),
		GREEN("Grün", 0xFF22C55E, 0xFF4ADE80, 0xFF111511),
		YELLOW("Gelb", 0xFFEAB308, 0xFFFACC15, 0xFF161410),
		ORANGE("Orange", 0xFFF97316, 0xFFFB923C, 0xFF161210),
		RED("Rot", 0xFFEF4444, 0xFFF87171, 0xFF161011),
		PINK("Pink", 0xFFEC4899, 0xFFF472B6, 0xFF161015),
		MONO("Mono", 0xFFF5F5F5, 0xFFA1A1AA, 0xFF101012),
		CUSTOM("Eigene", 0, 0, 0);
		private final String name;
		public final int a, b, tint;
		Preset(String name, int a, int b, int tint) { this.name = name; this.a = a; this.b = b; this.tint = tint; }
		@Override public String displayName() { return name; }
	}

	/** Groesse von Menue und HUD. */
	public enum Size implements ModeSetting.Named {
		SMALL("Klein", 85), NORMAL("Normal", 100), LARGE("Groß", 115), XL("Sehr groß", 130);
		private final String name;
		public final int percent;
		Size(String name, int percent) { this.name = name; this.percent = percent; }
		@Override public String displayName() { return name; }
	}

	private static final Logger LOG = LoggerFactory.getLogger("Icon/Client");

	public final ModeSetting<Preset> preset = new ModeSetting<>("preset", "Farbschema",
			"Akzentfarbe des Menüs. Eigene Farben stellen auf \"Eigene\" um.", Preset.VIOLET);
	public final ColorSetting accentA = new ColorSetting("accent_a", "Akzent", "Hauptfarbe für Schalter, Slider und Markierungen.", 0xFF8B5CF6);
	public final ColorSetting accentB = new ColorSetting("accent_b", "Akzent 2", "Zweite Farbe für sanfte Verläufe.", 0xFFA78BFA);
	public final ColorSetting tint = new ColorSetting("tint", "Hintergrund", "Grundfarbe der Flächen.", 0xFF131116);
	public final ModeSetting<Glass> glass = new ModeSetting<>("glass", "Glas-Effekt",
			"Voll: weichgezeichneter Hintergrund mit Lichtkante. Reduziert: ohne Weichzeichner. Aus: schlicht und am schnellsten.", Glass.FULL);
	public final NumberSetting glassOpacity = new NumberSetting("glass_opacity", "Glas-Deckkraft",
			"Wie stark die Fläche den Hintergrund abdeckt (nur bei Glas \"Voll\").", 88, 35, 98, 1, "%");
	public final BoolSetting aurora = new BoolSetting("aurora", "Leuchten",
			"Weiches Farbleuchten hinter dem Fenster, das langsam wandert.", false);
	public final BoolSetting reducedMotion = new BoolSetting("reduced_motion", "Weniger Bewegung",
			"Schaltet Animationen ab. Alles erscheint sofort.", false);
	public final BoolSetting toasts = new BoolSetting("toasts", "Toasts",
			"Kleine Meldung unten rechts, wenn ein Modul an- oder ausgeht.", true);
	public final ModeSetting<Size> size = new ModeSetting<>("ui_size", "Größe",
			"Wie groß Menü und HUD erscheinen.", Size.NORMAL);
	public final BoolSetting sounds = new BoolSetting("ui_sounds", "UI-Klänge",
			"Leises Klicken beim Umschalten und Navigieren.", true);
	public final NumberSetting volume = new NumberSetting("ui_volume", "Lautstärke",
			"Lautstärke der UI-Klänge.", 60, 0, 100, 5, "%");

	private final List<Setting<?>> all = List.of(preset, accentA, accentB, tint, glass, glassOpacity, size, aurora, reducedMotion, toasts, sounds, volume);
	private final Path file;
	private float windowX, windowY;
	private boolean dirty, applying;

	public ClientSettings(Path file) {
		this.file = file;
		for (Setting<?> s : all) s.onChange(() -> dirty = true);
		preset.onChange(() -> {
			dirty = true;
			Preset p = preset.get();
			if (p == Preset.CUSTOM) return;
			applying = true;
			accentA.set(p.a);
			accentB.set(p.b);
			tint.set(p.tint);
			applying = false;
		});
		Runnable custom = () -> {
			dirty = true;
			if (!applying) preset.set(Preset.CUSTOM);
		};
		accentA.onChange(custom);
		accentB.onChange(custom);
		tint.onChange(custom);
		// Eigene Farben nur zeigen, wenn "Eigene" gewaehlt ist; Deckkraft nur bei vollem Glas
		accentA.visibleIf(() -> preset.get() == Preset.CUSTOM);
		accentB.visibleIf(() -> preset.get() == Preset.CUSTOM);
		tint.visibleIf(() -> preset.get() == Preset.CUSTOM);
		glassOpacity.visibleIf(() -> glass.get() == Glass.FULL);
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
