package dev.icon.module.hud;

import dev.icon.core.Icon;
import dev.icon.gui.Anim;
import dev.icon.gui.Canvas;
import dev.icon.gui.Fonts;
import dev.icon.gui.Theme;
import dev.icon.hud.HudModule;
import dev.icon.module.Category;
import dev.icon.module.Module;
import dev.icon.setting.BoolSetting;
import dev.icon.setting.HudPos;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Liste der laufenden Module, nach Laenge sortiert, mit Farbverlauf.
 * Module gleiten beim An- und Ausschalten weich herein und hinaus.
 * Richtet sich nach dem Anker: rechts verankert = rechtsbuendig, unten verankert = waechst nach oben.
 */
public final class ArrayListHud extends HudModule {
	private static final float LINE = 18, GAP = 2, PAD = 7, BAR = 2;

	private final BoolSetting bar = add(new BoolSetting("bar", "Leiste", "Farbige Leiste an der Seite jeder Zeile.", true));
	private final BoolSetting category = add(new BoolSetting("category", "Kategorie", "Zeigt die Kategorie klein hinter dem Namen.", false));

	private static final class Entry {
		final Module module;
		final Anim in = new Anim(0, 260);
		float width, a;
		String suffix = "";

		Entry(Module m) { module = m; }
	}

	private final Map<Module, Entry> entries = new HashMap<>();
	private final List<Entry> shown = new ArrayList<>();

	public ArrayListHud() {
		super("hud_arraylist", "Modulliste", "Zeigt die laufenden Module, nach Länge sortiert.", new HudPos(1, 0, -6, 6));
		enabledByDefault();
	}

	@Override protected boolean measure(Canvas c, boolean sample) {
		shown.clear();
		boolean cat = category.get();
		for (Module m : Icon.modules().all()) {
			if (m.category() == Category.HUD) continue;
			Entry e = entries.computeIfAbsent(m, Entry::new);
			// Beispiel im Editor: feste Werte, die echte Animation bleibt unberuehrt
			if (sample) e.a = shown.size() < 3 ? 1 : 0;
			else {
				e.in.set(m.isRunning() ? 1 : 0);
				e.a = e.in.get();
			}
			if (e.a <= 0.001f) continue;
			e.suffix = cat ? "  " + m.category().displayName() : "";
			e.width = c.width(m.name(), Fonts.LABEL) + (cat ? c.width(e.suffix, Fonts.SMALL) : 0) + PAD * 2 + (bar.get() ? BAR + 2 : 0);
			shown.add(e);
		}
		if (shown.isEmpty()) return false;
		shown.sort((a, b) -> Float.compare(b.width, a.width));
		float mw = 0, th = 0;
		for (Entry e : shown) {
			mw = Math.max(mw, e.width);
			th += (LINE + GAP) * e.a;
		}
		w = (float) Math.ceil(mw);
		h = Math.max(LINE, th - GAP);
		return true;
	}

	@Override protected void draw(Canvas c, boolean sample) {
		float ax = anchorX();
		boolean up = anchorY() == 1;
		int n = shown.size();
		float y = up ? h : 0;
		float old = c.alpha;
		for (int i = 0; i < n; i++) {
			Entry e = shown.get(i);
			float a = e.a;
			float step = (LINE + GAP) * a;
			if (up) y -= step;
			// gleitet zur verankerten Seite hinaus
			float slide = (1 - a) * (e.width + 10);
			float x = ax == 1 ? w - e.width + slide : ax == 0 ? -slide : (w - e.width) / 2;
			int color = Theme.mix(Theme.accentA(), Theme.accentB(), n == 1 ? 0 : (float) i / (n - 1));
			c.alpha = old * a;
			float ly = y;
			panel(c, x, ly, e.width, LINE, 5);
			float tx = x + PAD;
			if (bar.get()) {
				float bx = ax == 1 ? x + e.width - BAR - 3 : x + 3;
				c.rect(bx, ly + 4, BAR, LINE - 8, 1, color);
				if (ax != 1) tx += BAR + 2;
			}
			float nw = c.text(e.module.name(), tx, ly + (LINE - Fonts.LABEL.lineHeight()) / 2, Fonts.LABEL, Theme.mix(color, Theme.TEXT, 0.35f));
			if (!e.suffix.isEmpty()) c.text(e.suffix, tx + nw, ly + (LINE - Fonts.SMALL.lineHeight()) / 2 + 0.5f, Fonts.SMALL, Theme.MUTED);
			if (!up) y += step;
		}
		c.alpha = old;
	}
}
