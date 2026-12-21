package dev.icon.gui;

import dev.icon.config.ClientSettings;
import dev.icon.config.ClientSettings.Preset;
import dev.icon.core.Icon;
import dev.icon.setting.Setting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.input.KeyEvent;

/** Einstellungen von Icon selbst: Farbschema-Galerie oben, darunter alle Werte. */
final class ClientPage implements Page {
	static final float PRESET_H = 100;
	private static final float SW_W = 62, SW_H = 64, SW_GAP = 8;

	private final IconScreen screen;
	private final SettingsView view;
	private final Scroll scroll = new Scroll();
	private final Hovers hovers = new Hovers();
	private final List<Setting<?>> rows = new ArrayList<>();
	private float x, y;

	ClientPage(IconScreen screen) {
		this.screen = screen;
		view = new SettingsView(screen);
		ClientSettings cs = Icon.client();
		for (Setting<?> s : cs.all()) if (s != cs.preset) rows.add(s);
	}

	@Override public String subtitle() { return "Aussehen des Menüs. Gilt für alle Profile."; }

	@Override public void search(String q) { view.setHighlight(q.trim()); }

	/** Mitte einer Vorlage (Design-Koordinaten), fuer Spieltests. */
	float[] presetCenter(Preset p) {
		return new float[] {x + p.ordinal() * (SW_W + SW_GAP) + SW_W / 2, y + 22 + SW_H / 2};
	}

	@Override public void render(Canvas c, float x, float y, float w, float h, double mx, double my) {
		this.x = x;
		this.y = y;
		float col = Math.min(w, 430);
		Preset cur = Icon.client().preset.get();
		c.text("Farbschema", x, y, Fonts.LABEL, Theme.TEXT);
		for (Preset p : Preset.values()) {
			float sx = x + p.ordinal() * (SW_W + SW_GAP), sy = y + 22;
			boolean hover = Controls.in(mx, my, sx, sy, SW_W, SW_H);
			float hv = hovers.get(p, hover);
			boolean sel = p == cur;
			int a = p == Preset.CUSTOM ? Theme.accentA() : p.a, b = p == Preset.CUSTOM ? Theme.accentB() : p.b;
			int tint = p == Preset.CUSTOM ? Theme.tint() : p.tint;
			if (sel) c.shadow(sx, sy + 3, SW_W, SW_H, 12, 12, Theme.alpha(a, 0.45f));
			c.rect(sx, sy, SW_W, SW_H, 12, tint);
			c.gradientV(sx + 8, sy + 8, SW_W - 16, 26, 8, a, b);
			c.gradientV(sx + 8, sy + 8, SW_W - 16, 13, 6, 0x33FFFFFF, 0x00FFFFFF);
			c.borderGradientV(sx, sy, SW_W, SW_H, 12, sel ? 1.5f : 1, sel ? 0xCCFFFFFF : Theme.mix(0x26FFFFFF, 0x4DFFFFFF, hv), sel ? Theme.alpha(b, 0.8f) : 0x0AFFFFFF);
			c.textCenter(p.displayName(), sx + SW_W / 2, sy + 42, Fonts.SMALL, sel ? Theme.TEXT : Theme.mix(Theme.MUTED, Theme.TEXT, hv));
		}

		float sy = y + PRESET_H;
		float sh = h - PRESET_H;
		scroll.setMax(view.height(rows) - sh);
		c.scissor(x - 4, sy - 2, col + 8, sh + 4);
		view.render(c, rows, x, sy - scroll.get(), col, mx, my, my >= sy && my < sy + sh);
		c.endScissor();

		float ix = x + col + 32, iw = w - col - 32;
		if (iw > 120) {
			c.text("Hinweise", ix, sy, Fonts.LABEL, Theme.TEXT);
			float ty = sy + 20;
			ty += c.wrap("Glas \"Voll\" nutzt die Unschärfe aus den Minecraft-Optionen (Zugänglichkeit → Menü-Hintergrundunschärfe).", ix, ty, iw, Fonts.SMALL, Theme.MUTED, 5) * Fonts.SMALL.lineHeight() + 10;
			ty += c.wrap("Eigene Farben stellen das Schema auf \"Eigene\".", ix, ty, iw, Fonts.SMALL, Theme.MUTED, 3) * Fonts.SMALL.lineHeight() + 10;
			c.wrap("Das Fenster lässt sich an der Kopfzeile verschieben. Doppelklick dort setzt es zurück in die Mitte.", ix, ty, iw, Fonts.SMALL, Theme.MUTED, 4);
		}
	}

	@Override public boolean mouseClicked(double mx, double my, int button) {
		if (button == 0 && !view.capturing()) {
			for (Preset p : Preset.values()) {
				float sx = x + p.ordinal() * (SW_W + SW_GAP), sy = y + 22;
				if (Controls.in(mx, my, sx, sy, SW_W, SW_H)) {
					screen.ripple(mx, my, sx, sy, SW_W, SW_H);
					Icon.client().preset.set(p);
					return true;
				}
			}
		}
		return view.mouseClicked(rows, mx, my, button);
	}

	@Override public boolean mouseDragged(double mx, double my) { return view.mouseDragged(mx, my); }
	@Override public void mouseReleased() { view.mouseReleased(); }
	@Override public boolean mouseScrolled(double mx, double my, double amount) { scroll.by(amount); return true; }
	@Override public boolean keyPressed(KeyEvent e) { return view.keyPressed(e); }
	@Override public boolean capturesKeys() { return view.capturing(); }
}
