package dev.icon.gui;

import dev.icon.config.ClientSettings;
import dev.icon.config.ClientSettings.Preset;
import dev.icon.core.Icon;
import dev.icon.core.Keybinds;
import dev.icon.setting.Setting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.client.input.KeyEvent;

/**
 * Einstellungen von Icon selbst, in Abschnitten: Darstellung (Farbpunkte, Glas, Groesse), Animation, Klang, Steuerung.
 * Gilt fuer alle Profile.
 */
final class ClientPage implements Page {
	private static final float GAP = 12, HEAD = 42, DOTS_H = 38, DOT = 20, DOT_GAP = 10, KEY_ROW = 34;

	private record Section(String title, List<Setting<?>> rows, SettingsView view, boolean dots, boolean keys) {}

	private final IconScreen screen;
	private final List<Section> sections = new ArrayList<>();
	private final Scroll scroll = new Scroll();
	private final Hovers hovers = new Hovers();
	private final Spring[] dotSel = new Spring[Preset.values().length];
	private final float[][] dotPos = new float[Preset.values().length][];
	private float x, y, w, h, keysButtonX, keysButtonY;

	ClientPage(IconScreen screen) {
		this.screen = screen;
		ClientSettings cs = Icon.client();
		sections.add(new Section("Darstellung", List.of(cs.accentA, cs.accentB, cs.tint, cs.glass, cs.glassOpacity, cs.size, cs.aurora),
				new SettingsView(screen.tip), true, false));
		sections.add(new Section("Animation", List.of(cs.reducedMotion, cs.toasts), new SettingsView(screen.tip), false, false));
		sections.add(new Section("Klang", List.of(cs.sounds, cs.volume), new SettingsView(screen.tip), false, false));
		sections.add(new Section("Steuerung", List.of(), new SettingsView(screen.tip), false, true));
		for (int i = 0; i < dotSel.length; i++) dotSel[i] = new Spring(360, 20);
	}

	@Override public boolean staggered() { return true; }
	@Override public String subtitle() { return "Aussehen, Klang und Tasten des Menüs. Gilt für alle Profile."; }

	@Override public void search(String q) {
		for (Section s : sections) s.view.setHighlight(q.trim());
	}

	private static KeyMapping[] keys() {
		return new KeyMapping[] {Keybinds.openMenu, Keybinds.panic, Keybinds.nextProfile, Keybinds.friend};
	}

	private static final String[] KEY_NAMES = {"Menü öffnen", "Alles aus", "Nächstes Profil", "Freund markieren"};

	private float sectionHeight(Section s, float iw) {
		float h = HEAD + s.view.height(s.rows, iw) + 14;
		if (s.dots) h += DOTS_H;
		if (s.keys) h = HEAD + keys().length * KEY_ROW + 46;
		return h;
	}

	/** Mitte eines Farbpunkts (Design-Koordinaten), fuer Spieltests. */
	float[] presetCenter(Preset p) { return dotPos[p.ordinal()]; }

	/** Mitte des Bedienelements einer Einstellung (Design-Koordinaten), fuer Spieltests. */
	float[] controlCenter(String id) {
		for (Section s : sections)
			for (Setting<?> st : s.rows) if (st.id().equals(id)) return s.view.controlCenter(st);
		return null;
	}

	@Override public void render(Canvas c, float x, float y, float w, float h, double mx, double my) {
		this.x = x; this.y = y; this.w = w; this.h = h;
		float iw = w - 36;
		float total = 0;
		for (Section s : sections) total += sectionHeight(s, iw) + GAP;
		scroll.setMax(total - GAP - h);
		boolean inside = Controls.in(mx, my, x, y, w, h);
		c.scissor(x - 16, y - 2, w + 32, h + 4);
		float cy = y - scroll.get();
		for (int i = 0; i < sections.size(); i++) {
			Section s = sections.get(i);
			float sh = sectionHeight(s, iw);
			if (cy + sh >= y - 20 && cy <= y + h + 20) {
				screen.enter.begin(c, i);
				Controls.card(c, x, cy, w, sh, s.title, 0);
				float ry = cy + HEAD;
				if (s.dots) {
					dots(c, x + 18, ry, iw, inside ? mx : -1, my);
					ry += DOTS_H;
				}
				if (s.keys) keys(c, x + 18, ry, iw, inside ? mx : -1, my);
				else s.view.render(c, s.rows, x + 18, ry, iw, mx, my, inside);
				screen.enter.end(c);
			}
			cy += sh + GAP;
		}
		c.endScissor();
	}

	/** Akzentfarbe als Punkte; der letzte steht fuer eigene Farben. */
	private void dots(Canvas c, float x, float y, float w, double mx, double my) {
		c.text("Akzentfarbe", x, y + (32 - Fonts.BODY.lineHeight()) / 2, Fonts.BODY, Theme.TEXT);
		Preset cur = Icon.client().preset.get();
		Preset[] all = Preset.values();
		float total = all.length * DOT + (all.length - 1) * DOT_GAP;
		float dx = x + w - total, cy = y + 16;
		for (Preset p : all) {
			int i = p.ordinal();
			float cx = dx + i * (DOT + DOT_GAP) + DOT / 2;
			dotPos[i] = new float[] {cx, cy};
			boolean hov = Controls.in(mx, my, cx - DOT / 2 - 3, cy - DOT / 2 - 3, DOT + 6, DOT + 6);
			float hv = hovers.get(p, hov);
			Spring sel = dotSel[i];
			if (!sel.initialized()) sel.snap(p == cur ? 1 : 0);
			sel.set(p == cur ? 1 : 0);
			float sv = sel.get();
			float d = DOT * (1 + 0.12f * hv);
			if (sv > 0.01f) {
				float rd = d + 8 * Math.max(0, sv);
				c.border(cx - rd / 2, cy - rd / 2, rd, rd, rd / 2, 1.5f, Theme.alpha(Theme.TEXT, Math.min(1, sv) * 0.9f));
			}
			int a = p == Preset.CUSTOM ? 0 : p.a, b = p == Preset.CUSTOM ? 0 : p.b;
			if (p == Preset.CUSTOM) {
				c.corners(cx - d / 2, cy - d / 2, d, d, d / 2, 0xFFF87171, 0xFFFACC15, 0xFF60A5FA, 0xFF4ADE80);
				line(c, cx - 3.5f, cy, cx + 3.5f, cy);
				line(c, cx, cy - 3.5f, cx, cy + 3.5f);
			} else {
				if (hv > 0.01f) c.shadow(cx - d / 2, cy - d / 2 + 2, d, d, d / 2, 8, Theme.alpha(a, 0.5f * hv));
				c.gradientV(cx - d / 2, cy - d / 2, d, d, d / 2, b, a);
			}
			if (hov) screen.setTooltip(p == Preset.CUSTOM ? "Eigene Farben: öffnet die Farbwähler" : p.displayName());
		}
	}

	private static void line(Canvas c, float x1, float y1, float x2, float y2) {
		c.line(x1, y1, x2, y2, 1.6f, 0xE6FFFFFF);
	}

	private void keys(Canvas c, float x, float y, float w, double mx, double my) {
		KeyMapping[] ks = keys();
		for (int i = 0; i < ks.length; i++) {
			float ry = y + i * KEY_ROW;
			c.text(KEY_NAMES[i], x, ry + (KEY_ROW - Fonts.BODY.lineHeight()) / 2 - 2, Fonts.BODY, Theme.TEXT);
			String key = ks[i].getTranslatedKeyMessage().getString();
			float kw = Math.max(48, c.width(key, Fonts.SMALL) + 20);
			c.rect(x + w - kw, ry + 4, kw, 22, 7, 0x0FFFFFFF);
			c.border(x + w - kw, ry + 4, kw, 22, 7, 1, Theme.LINE);
			c.textCenter(key, x + w - kw / 2, ry + 9, Fonts.SMALL, Theme.TEXT);
		}
		keysButtonX = x;
		keysButtonY = y + ks.length * KEY_ROW + 6;
		boolean hb = Controls.in(mx, my, keysButtonX, keysButtonY, 150, 28);
		Controls.button(c, keysButtonX, keysButtonY, 150, 28, "Tasten ändern …", hovers.get("keys", hb) , false);
		if (hb) screen.setTooltip("Öffnet Optionen → Steuerung → Tastenbelegung. Icon hat dort eine eigene Gruppe.");
		c.text("Modul-Tasten: Mittelklick auf ein Modul", x + 166, keysButtonY + 9, Fonts.SMALL, Theme.FAINT);
	}

	@Override public boolean mouseClicked(double mx, double my, int button) {
		if (!Controls.in(mx, my, x, y, w, h)) return false;
		for (Section s : sections) if (s.view.capturing()) return s.view.mouseClicked(s.rows, mx, my, button);
		if (button == 0) {
			for (Preset p : Preset.values()) {
				float[] d = dotPos[p.ordinal()];
				if (d == null || !Controls.in(mx, my, d[0] - DOT / 2 - 3, d[1] - DOT / 2 - 3, DOT + 6, DOT + 6)) continue;
				screen.ripple(mx, my, d[0] - DOT, d[1] - DOT, DOT * 2, DOT * 2);
				Sounds.click(1.1f);
				ClientSettings cs = Icon.client();
				cs.preset.set(p);
				if (p == Preset.CUSTOM) sections.getFirst().view.openPicker(cs.accentA);
				return true;
			}
			if (Controls.in(mx, my, keysButtonX, keysButtonY, 150, 28)) {
				Sounds.click(1f);
				Minecraft mc = Minecraft.getInstance();
				mc.setScreen(new KeyBindsScreen(screen, mc.options));
				return true;
			}
		}
		for (Section s : sections) if (s.view.mouseClicked(s.rows, mx, my, button)) return true;
		return false;
	}

	@Override public boolean mouseDragged(double mx, double my) {
		for (Section s : sections) if (s.view.dragging()) return s.view.mouseDragged(mx, my);
		return false;
	}

	@Override public void mouseReleased() { for (Section s : sections) s.view.mouseReleased(); }
	@Override public boolean mouseScrolled(double mx, double my, double amount) { scroll.by(amount); return true; }

	@Override public boolean keyPressed(KeyEvent e) {
		for (Section s : sections) if (s.view.keyPressed(e)) return true;
		return false;
	}

	@Override public boolean capturesKeys() {
		for (Section s : sections) if (s.view.capturing()) return true;
		return false;
	}
}
