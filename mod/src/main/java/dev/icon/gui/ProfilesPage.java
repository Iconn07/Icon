package dev.icon.gui;

import dev.icon.config.ConfigManager;
import dev.icon.core.Icon;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.util.Util;

/** Profile: wechseln, anlegen, loeschen, exportieren, importieren. */
final class ProfilesPage implements Page {
	private static final int ROW = 22;
	private final IconScreen screen;
	private final TextField newName = new TextField("Name für neues Profil", 24);
	private String confirmDelete;
	private int x, y, w;

	ProfilesPage(IconScreen screen) {
		this.screen = screen;
		newName.onSubmit(this::create);
	}

	private void create(String name) {
		if (!ConfigManager.isValidName(name)) {
			screen.showBanner("Ungültiger Name (Buchstaben, Zahlen, Leerzeichen, - und _)");
		} else if (Icon.config().create(name)) {
			newName.clear();
			screen.showBanner("Profil \"" + name + "\" angelegt");
		} else {
			screen.showBanner("Profil \"" + name + "\" gibt es schon");
		}
	}

	@Override public void render(GuiGraphics g, int x, int y, int w, int h, double mx, double my) {
		this.x = x; this.y = y; this.w = w;
		ConfigManager cfg = Icon.config();
		int half = (w - 8) / 2;
		Ui.text(g, "Klick wechselt das Profil.", x, y, Theme.TEXT);
		Ui.text(g, Ui.fit("Änderungen werden automatisch gespeichert.", half), x, y + 12, Theme.MUTED);
		int cy = y + 30;
		for (String p : cfg.profiles()) {
			boolean active = p.equals(cfg.active());
			boolean hover = Ui.inside(mx, my, x, cy, half, ROW - 2);
			Ui.rect(g, x, cy, half, ROW - 2, active ? Theme.CARD_SELECTED : hover ? Theme.CARD_HOVER : Theme.CARD);
			Ui.text(g, Ui.fit(p, half - 80), x + 8, cy + 6, Theme.TEXT);
			if (active) Ui.textRight(g, "aktiv", x + half - 8, cy + 6, Theme.ACCENT_B);
			else {
				boolean confirm = p.equals(confirmDelete);
				String label = confirm ? "Wirklich?" : "Löschen";
				Ui.textRight(g, label, x + half - 8, cy + 6, confirm ? Theme.DANGER : Theme.MUTED);
			}
			cy += ROW;
		}
		newName.x = x; newName.y = cy + 4; newName.w = half - 74;
		newName.render(g, mx, my);
		Ui.button(g, x + half - 70, cy + 4, 70, 18, "Anlegen", Ui.inside(mx, my, x + half - 70, cy + 4, 70, 18));
		Ui.text(g, "Kopiert die Werte des aktiven Profils.", x, cy + 26, Theme.MUTED);

		int rx = x + half + 8;
		Ui.text(g, "Import und Export", rx, y, Theme.TEXT);
		Ui.text(g, Ui.fit("Ordner: config/icon/exports", half), rx, y + 12, Theme.MUTED);
		Ui.button(g, rx, y + 30, 100, 18, "Exportieren", Ui.inside(mx, my, rx, y + 30, 100, 18));
		Ui.button(g, rx + 104, y + 30, 100, 18, "Ordner öffnen", Ui.inside(mx, my, rx + 104, y + 30, 100, 18));
		int iy = y + 56;
		List<Path> files = cfg.importable();
		Ui.text(g, files.isEmpty() ? "Keine Dateien zum Importieren." : "Klick importiert als neues Profil:", rx, iy, Theme.MUTED);
		iy += 14;
		for (Path f : files) {
			boolean hover = Ui.inside(mx, my, rx, iy, half, ROW - 2);
			Ui.rect(g, rx, iy, half, ROW - 2, hover ? Theme.CARD_HOVER : Theme.CARD);
			Ui.text(g, Ui.fit(f.getFileName().toString(), half - 16), rx + 8, iy + 6, Theme.TEXT);
			iy += ROW;
		}
	}

	@Override public boolean mouseClicked(double mx, double my, int button) {
		if (button != 0) return false;
		ConfigManager cfg = Icon.config();
		int half = (w - 8) / 2;
		if (newName.mouseClicked(mx, my)) return true;
		int cy = y + 30;
		for (String p : cfg.profiles()) {
			if (Ui.inside(mx, my, x, cy, half, ROW - 2)) {
				boolean onDelete = mx > x + half - 60 && !p.equals(cfg.active());
				if (onDelete) {
					if (p.equals(confirmDelete)) {
						cfg.delete(p);
						screen.showBanner("Profil \"" + p + "\" gelöscht");
						confirmDelete = null;
					} else confirmDelete = p;
				} else {
					confirmDelete = null;
					cfg.switchTo(p);
					screen.showBanner("Profil \"" + p + "\" aktiv");
				}
				return true;
			}
			cy += ROW;
		}
		confirmDelete = null;
		if (Ui.inside(mx, my, x + half - 70, cy + 4, 70, 18)) {
			create(newName.text().trim());
			return true;
		}
		int rx = x + half + 8;
		if (Ui.inside(mx, my, rx, y + 30, 100, 18)) {
			try {
				Path out = cfg.export();
				screen.showBanner("Exportiert: " + out.getFileName());
			} catch (IOException e) {
				screen.showBanner("Export fehlgeschlagen");
			}
			return true;
		}
		if (Ui.inside(mx, my, rx + 104, y + 30, 100, 18)) {
			try {
				Files.createDirectories(cfg.exportDir());
				Util.getPlatform().openPath(cfg.exportDir());
			} catch (IOException e) {
				screen.showBanner("Ordner konnte nicht geöffnet werden");
			}
			return true;
		}
		int iy = y + 70;
		for (Path f : cfg.importable()) {
			if (Ui.inside(mx, my, rx, iy, half, ROW - 2)) {
				String name = cfg.importFile(f);
				String problem = cfg.takeProblem();
				screen.showBanner(name != null ? "Importiert als \"" + name + "\"" : problem != null ? problem : "Import fehlgeschlagen");
				return true;
			}
			iy += ROW;
		}
		return false;
	}

	@Override public boolean keyPressed(KeyEvent e) { return newName.keyPressed(e); }
	@Override public boolean charTyped(CharacterEvent e) { return newName.charTyped(e); }
	@Override public boolean capturesKeys() { return newName.focused(); }
}
