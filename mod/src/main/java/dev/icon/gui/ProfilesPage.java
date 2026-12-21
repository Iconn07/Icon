package dev.icon.gui;

import dev.icon.config.ConfigManager;
import dev.icon.core.Icon;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.util.Util;

/** Profile: wechseln, anlegen, loeschen, exportieren, importieren. */
final class ProfilesPage implements Page {
	private static final float ROW = 40, GAP = 8, COL_GAP = 24;
	private final IconScreen screen;
	private final TextField newName = new TextField("Name für neues Profil", 24);
	private final Hovers hovers = new Hovers();
	private String confirmDelete;
	private float x, y, w;

	ProfilesPage(IconScreen screen) {
		this.screen = screen;
		newName.onSubmit(this::create);
	}

	@Override public String subtitle() { return "Klick wechselt das Profil. Änderungen werden automatisch gespeichert."; }

	private void create(String name) {
		if (!ConfigManager.isValidName(name)) {
			screen.showBanner("Ungültiger Name (Buchstaben, Zahlen, Leerzeichen, - und _)");
		} else if (Icon.config().create(name)) {
			newName.clear();
			newName.setFocused(false);
			screen.showBanner("Profil \"" + name + "\" angelegt");
		} else {
			screen.showBanner("Profil \"" + name + "\" gibt es schon");
		}
	}

	private float half() { return (w - COL_GAP) / 2; }

	@Override public void render(Canvas c, float x, float y, float w, float h, double mx, double my) {
		this.x = x; this.y = y; this.w = w;
		ConfigManager cfg = Icon.config();
		float half = half();
		c.text("Deine Profile", x, y, Fonts.LABEL, Theme.TEXT);
		float cy = y + 22;
		for (String p : cfg.profiles()) {
			boolean active = p.equals(cfg.active());
			boolean hover = Controls.in(mx, my, x, cy, half, ROW);
			Controls.row(c, x, cy, half, ROW, hovers.get(p, hover), active);
			c.text(c.fit(p, half - 110, Fonts.BODY), x + 14, cy + (ROW - Fonts.BODY.lineHeight()) / 2, Fonts.BODY, Theme.TEXT);
			float ty = cy + (ROW - Fonts.SMALL.lineHeight()) / 2;
			if (active) c.textRight("aktiv", x + half - 14, ty, Fonts.SMALL, Theme.mix(Theme.accentB(), Theme.TEXT, 0.3f));
			else {
				boolean confirm = p.equals(confirmDelete);
				boolean hd = hover && mx > x + half - 80;
				c.textRight(confirm ? "Wirklich löschen?" : "Löschen", x + half - 14, ty, Fonts.SMALL, confirm || hd ? Theme.DANGER : Theme.MUTED);
			}
			cy += ROW + GAP;
		}
		newName.x = x; newName.y = cy + 4; newName.w = half - 104;
		newName.render(c, mx, my);
		Controls.button(c, x + half - 96, cy + 4, 96, 30, "Anlegen", hovers.get("create", Controls.in(mx, my, x + half - 96, cy + 4, 96, 30)), true);
		c.text("Kopiert die Werte des aktiven Profils.", x, cy + 42, Fonts.SMALL, Theme.MUTED);

		float rx = x + half + COL_GAP;
		c.text("Import und Export", rx, y, Fonts.LABEL, Theme.TEXT);
		c.text(c.fit("Ordner: config/icon/exports", half, Fonts.SMALL), rx, y + 18, Fonts.SMALL, Theme.MUTED);
		float bw = (half - 8) / 2;
		Controls.button(c, rx, y + 38, bw, 30, "Exportieren", hovers.get("export", Controls.in(mx, my, rx, y + 38, bw, 30)), false);
		Controls.button(c, rx + bw + 8, y + 38, bw, 30, "Ordner öffnen", hovers.get("open", Controls.in(mx, my, rx + bw + 8, y + 38, bw, 30)), false);
		float iy = y + 84;
		List<Path> files = cfg.importable();
		c.text(files.isEmpty() ? "Keine Dateien zum Importieren." : "Klick importiert als neues Profil:", rx, iy, Fonts.SMALL, Theme.MUTED);
		iy += 20;
		for (Path f : files) {
			boolean hover = Controls.in(mx, my, rx, iy, half, ROW);
			Controls.row(c, rx, iy, half, ROW, hovers.get(f, hover), false);
			c.text(c.fit(f.getFileName().toString(), half - 28, Fonts.BODY), rx + 14, iy + (ROW - Fonts.BODY.lineHeight()) / 2, Fonts.BODY, Theme.TEXT);
			iy += ROW + GAP;
		}
	}

	@Override public boolean mouseClicked(double mx, double my, int button) {
		if (button != 0) return false;
		ConfigManager cfg = Icon.config();
		float half = half();
		if (newName.mouseClicked(mx, my)) return true;
		float cy = y + 22;
		for (String p : cfg.profiles()) {
			if (Controls.in(mx, my, x, cy, half, ROW)) {
				boolean onDelete = mx > x + half - 80 && !p.equals(cfg.active());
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
			cy += ROW + GAP;
		}
		confirmDelete = null;
		if (Controls.in(mx, my, x + half - 96, cy + 4, 96, 30)) {
			create(newName.text().trim());
			return true;
		}
		float rx = x + half + COL_GAP, bw = (half - 8) / 2;
		if (Controls.in(mx, my, rx, y + 38, bw, 30)) {
			try {
				Path out = cfg.export();
				screen.showBanner("Exportiert: " + out.getFileName());
			} catch (IOException e) {
				screen.showBanner("Export fehlgeschlagen");
			}
			return true;
		}
		if (Controls.in(mx, my, rx + bw + 8, y + 38, bw, 30)) {
			try {
				Files.createDirectories(cfg.exportDir());
				Util.getPlatform().openPath(cfg.exportDir());
			} catch (IOException e) {
				screen.showBanner("Ordner konnte nicht geöffnet werden");
			}
			return true;
		}
		float iy = y + 104;
		for (Path f : cfg.importable()) {
			if (Controls.in(mx, my, rx, iy, half, ROW)) {
				String name = cfg.importFile(f);
				String problem = cfg.takeProblem();
				screen.showBanner(name != null ? "Importiert als \"" + name + "\"" : problem != null ? problem : "Import fehlgeschlagen");
				return true;
			}
			iy += ROW + GAP;
		}
		return false;
	}

	@Override public boolean keyPressed(KeyEvent e) { return newName.keyPressed(e); }
	@Override public boolean charTyped(CharacterEvent e) { return newName.charTyped(e); }
	@Override public boolean capturesKeys() { return newName.focused(); }
}
