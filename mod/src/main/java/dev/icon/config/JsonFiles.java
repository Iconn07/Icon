package dev.icon.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Sicheres Lesen/Schreiben von JSON: atomar schreiben, kaputte Dateien sichern. */
public final class JsonFiles {
	static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

	private JsonFiles() {}

	/** Liest JSON. Wirft bei Lese- oder Formatfehlern. */
	public static JsonElement read(Path file) throws IOException {
		try {
			return JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));
		} catch (RuntimeException e) {
			throw new IOException("Kein gueltiges JSON: " + e.getMessage(), e);
		}
	}

	/** Schreibt erst in eine Temp-Datei und ersetzt dann, damit nie eine halbe Datei entsteht. */
	public static void write(Path file, JsonElement json) throws IOException {
		Files.createDirectories(file.getParent());
		Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
		Files.writeString(tmp, GSON.toJson(json), StandardCharsets.UTF_8);
		try {
			Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (AtomicMoveNotSupportedException e) {
			Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
		}
	}

	/** Verschiebt eine kaputte Datei nach "name.broken-DATUM" und gibt den neuen Pfad zurueck. */
	public static Path backupBroken(Path file) throws IOException {
		Path backup = file.resolveSibling(file.getFileName() + ".broken-" + LocalDateTime.now().format(STAMP));
		Files.move(file, backup, StandardCopyOption.REPLACE_EXISTING);
		return backup;
	}
}
