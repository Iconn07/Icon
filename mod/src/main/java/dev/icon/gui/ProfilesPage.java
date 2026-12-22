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
	private static final float ROW = 40, GAP = 8, COL_GAP = 12;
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

	// Geometrie: linke Karte (Profile), rechte Karte (Import/Export); Inhalt beginnt unter der Ueberschrift
	private static final float IN = 14, TOP = 42;

	private float rowsY() { return y + TOP; }
	private float createY() { return rowsY() + Icon.config().profiles().size() * (ROW + GAP) + 2; }
	private float leftH() { return createY() - y + 30 + 34; }
	private float rx() { return x + half() + COL_GAP; }
	private float buttonsY() { return y + TOP + 20; }
	private float importY() { return buttonsY() + 30 + 34; }

	@Override public boolean staggered() { return true; }

	@Override public void render(Canvas c, float x, float y, float w, float h, double mx, double my) {
		this.x = x; this.y = y; this.w = w;
		ConfigManager cfg = Icon.config();
		float half = half(), iw = half - 2 * IN;

		screen.enter.begin(c, 0);
		Controls.card(c, x, y, half, leftH(), "Deine Profile", 0);
		float cy = rowsY();
		for (String p : cfg.profiles()) {
			boolean active = p.equals(cfg.active());
			boolean hover = Controls.in(mx, my, x + IN, cy, iw, ROW);
			Controls.row(c, x + IN, cy, iw, ROW, hovers.get(p, hover), active);
			if (active) c.rect(x + IN + 12, cy + ROW / 2 - 3, 6, 6, 3, Theme.SUCCESS);
			c.text(c.fit(p, iw - 120, Fonts.LABEL), x + IN + (active ? 26 : 14), cy + (ROW - Fonts.LABEL.lineHeight()) / 2, Fonts.LABEL, Theme.TEXT);
			float ty = cy + (ROW - Fonts.SMALL.lineHeight()) / 2;
			if (active) c.textRight("aktiv", x + IN + iw - 14, ty, Fonts.SMALL, Theme.mix(Theme.accentB(), Theme.TEXT, 0.3f));
			else {
				boolean confirm = p.equals(confirmDelete);
				boolean hd = hover && mx > x + IN + iw - 80;
				c.textRight(confirm ? "Wirklich löschen?" : "Löschen", x + IN + iw - 14, ty, Fonts.SMALL, confirm || hd ? Theme.DANGER : Theme.MUTED);
			}
			cy += ROW + GAP;
		}
		float ny = createY();
		newName.x = x + IN; newName.y = ny; newName.w = iw - 104;
		newName.render(c, mx, my);
		Controls.button(c, x + IN + iw - 96, ny, 96, 30, "Anlegen", hovers.get("create", Controls.in(mx, my, x + IN + iw - 96, ny, 96, 30)), true);
		c.text("Kopiert die Werte des aktiven Profils.", x + IN + 4, ny + 40, Fonts.SMALL, Theme.FAINT);
		screen.enter.end(c);

		float rx = rx(), riw = half - 2 * IN;
		List<Path> files = cfg.importable();
		float rh = importY() - y + 18 + files.size() * (ROW + GAP) + 10;
		screen.enter.begin(c, 1);
		Controls.card(c, rx, y, half, rh, "Import und Export", 0);
		c.text(c.fit("Ordner: config/icon/exports", riw, Fonts.SMALL), rx + IN + 4, y + TOP, Fonts.SMALL, Theme.MUTED);
		float bw = (riw - 8) / 2, by = buttonsY();
		Controls.button(c, rx + IN, by, bw, 30, "Exportieren", hovers.get("export", Controls.in(mx, my, rx + IN, by, bw, 30)), false);
		Controls.button(c, rx + IN + bw + 8, by, bw, 30, "Ordner öffnen", hovers.get("open", Controls.in(mx, my, rx + IN + bw + 8, by, bw, 30)), false);
		float iy = importY();
		c.text(files.isEmpty() ? "Keine Dateien zum Importieren." : "Klick importiert als neues Profil:", rx + IN + 4, iy - 4, Fonts.SMALL, Theme.MUTED);
		iy += 18;
		for (Path f : files) {
			boolean hover = Controls.in(mx, my, rx + IN, iy, riw, ROW);
			Controls.row(c, rx + IN, iy, riw, ROW, hovers.get(f, hover), false);
			c.text(c.fit(f.getFileName().toString(), riw - 28, Fonts.BODY), rx + IN + 14, iy + (ROW - Fonts.BODY.lineHeight()) / 2, Fonts.BODY, Theme.TEXT);
			iy += ROW + GAP;
		}
		screen.enter.end(c);
	}

	@Override public boolean mouseClicked(double mx, double my, int button) {
		if (button != 0) return false;
		ConfigManager cfg = Icon.config();
		float iw = half() - 2 * IN;
		if (newName.mouseClicked(mx, my)) return true;
		float cy = rowsY();
		for (String p : cfg.profiles()) {
			if (Controls.in(mx, my, x + IN, cy, iw, ROW)) {
				boolean onDelete = mx > x + IN + iw - 80 && !p.equals(cfg.active());
				screen.ripple(mx, my, x + IN, cy, iw, ROW);
				if (onDelete) {
					if (p.equals(confirmDelete)) {
						cfg.delete(p);
						screen.showBanner("Profil \"" + p + "\" gelöscht");
						confirmDelete = null;
					} else confirmDelete = p;
				} else {
					confirmDelete = null;
					cfg.switchTo(p);
					Sounds.click(1.1f);
					screen.showBanner("Profil \"" + p + "\" aktiv");
				}
				return true;
			}
			cy += ROW + GAP;
		}
		confirmDelete = null;
		float ny = createY();
		if (Controls.in(mx, my, x + IN + iw - 96, ny, 96, 30)) {
			create(newName.text().trim());
			return true;
		}
		float rx = rx(), riw = half() - 2 * IN, bw = (riw - 8) / 2, by = buttonsY();
		if (Controls.in(mx, my, rx + IN, by, bw, 30)) {
			try {
				Path out = cfg.export();
				screen.showBanner("Exportiert: " + out.getFileName());
			} catch (IOException e) {
				screen.showBanner("Export fehlgeschlagen");
			}
			return true;
		}
		if (Controls.in(mx, my, rx + IN + bw + 8, by, bw, 30)) {
			try {
				Files.createDirectories(cfg.exportDir());
				Util.getPlatform().openPath(cfg.exportDir());
			} catch (IOException e) {
				screen.showBanner("Ordner konnte nicht geöffnet werden");
			}
			return true;
		}
		float iy = importY() + 18;
		for (Path f : cfg.importable()) {
			if (Controls.in(mx, my, rx + IN, iy, riw, ROW)) {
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
