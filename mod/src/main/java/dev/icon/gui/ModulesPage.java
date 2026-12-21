package dev.icon.gui;

import dev.icon.core.Access;
import dev.icon.core.Icon;
import dev.icon.core.Input;
import dev.icon.module.Category;
import dev.icon.module.Module;
import dev.icon.setting.Bind;
import dev.icon.setting.Setting;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;

/**
 * Modul-Karten in zwei Spalten, rechts gleitet das Einstellungsfeld herein.
 * Linksklick schaltet, Rechtsklick oeffnet die Einstellungen, Mittelklick belegt die Taste.
 */
final class ModulesPage implements Page {
	private static final float GAP = 12, CARD_H = 88, PANEL_W = 288;

	private final IconScreen screen;
	private final SettingsView settings;
	private final Map<Module, CardState> cards = new HashMap<>();
	private final Anim panel = new Anim(0, 240);
	private final Scroll scroll = new Scroll();
	private final Scroll panelScroll = new Scroll();
	private Category category;
	private Module selected, shownInPanel, bindingCard;
	private String query = "";
	private float x, y, w, h;

	private static final class CardState {
		final Anim hover = new Anim(0, 180);
		final Spring on = new Spring(420, 24);
		final Spring press = new Spring(500, 22);
		final Anim lx = new Anim(-1, 240), ly = new Anim(-1, 240), lw = new Anim(-1, 240);
		float cx, cy, cw;

		void layout(float x, float y, float w) {
			if (lx.target() == -1) { lx.snap(x); ly.snap(y); lw.snap(w); }
			lx.set(x); ly.set(y); lw.set(w);
		}
	}

	ModulesPage(IconScreen screen, Category category) {
		this.screen = screen;
		this.settings = new SettingsView(screen);
		this.category = category;
	}

	Category category() { return category; }

	void setCategory(Category c) {
		category = c;
		cards.clear();
		scroll.reset();
		bindingCard = null;
		select(null);
	}

	private void select(Module m) {
		selected = m;
		panel.set(m != null ? 1 : 0);
		if (m != null) {
			shownInPanel = m;
			panelScroll.reset();
		}
	}

	@Override public void search(String q) {
		query = q.trim().toLowerCase(Locale.ROOT);
		settings.setHighlight(query);
		cards.clear();
		scroll.reset();
	}

	boolean searching() { return !query.isEmpty(); }

	List<Module> modules() {
		if (query.isEmpty()) return Icon.modules().in(category);
		List<Module> out = new ArrayList<>();
		for (Module m : Icon.modules().all()) if (matches(m) || !matchingSettings(m).isEmpty()) out.add(m);
		return out;
	}

	private boolean matches(Module m) {
		return m.name().toLowerCase(Locale.ROOT).contains(query) || m.description().toLowerCase(Locale.ROOT).contains(query);
	}

	private List<String> matchingSettings(Module m) {
		List<String> out = new ArrayList<>();
		if (query.isEmpty()) return out;
		for (Setting<?> s : m.settings())
			if (s.name().toLowerCase(Locale.ROOT).contains(query) || s.tooltip().toLowerCase(Locale.ROOT).contains(query)) out.add(s.name());
		return out;
	}

	@Override public String subtitle() {
		int n = modules().size();
		if (searching()) return n == 0 ? "Keine Treffer" : n + (n == 1 ? " Treffer" : " Treffer");
		return n + (n == 1 ? " Modul" : " Module") + "  ·  Rechtsklick: Einstellungen  ·  Mittelklick: Taste";
	}

	private float gridWidth() {
		return selected != null ? w - PANEL_W - GAP : w;
	}

	@Override public void render(Canvas c, float x, float y, float w, float h, double mx, double my) {
		this.x = x; this.y = y; this.w = w; this.h = h;
		this.mouseX = mx; this.mouseY = my;
		float gw = gridWidth();
		int cols = gw >= 480 ? 2 : 1;
		float cw = (gw - GAP * (cols - 1)) / cols;
		List<Module> list = modules();
		int rows = (list.size() + cols - 1) / cols;
		scroll.setMax(rows * (CARD_H + GAP) - GAP - h);
		float sc = scroll.get();
		float p0 = panel.get();
		boolean inGrid = mx >= x && mx < x + w - (PANEL_W + GAP) * p0 && my >= y && my < y + h;
		c.scissor(x - 16, y - 4, w + 32, h + 8);
		if (list.isEmpty()) c.textCenter(searching() ? "Nichts gefunden." : "Keine Module in dieser Kategorie.", x + gw / 2, y + 40, Fonts.BODY, Theme.MUTED);
		for (int i = 0; i < list.size(); i++) {
			Module m = list.get(i);
			CardState st = cards.computeIfAbsent(m, k -> new CardState());
			st.layout((i % cols) * (cw + GAP), (i / cols) * (CARD_H + GAP), cw);
			st.cx = x + st.lx.get();
			st.cy = y + st.ly.get() - sc;
			st.cw = st.lw.get();
			if (st.cy + CARD_H < y - 20 || st.cy > y + h + 20) continue;
			boolean hover = inGrid && mx >= st.cx && mx < st.cx + st.cw && my >= st.cy && my < st.cy + CARD_H;
			card(c, m, st, hover);
		}
		c.endScissor();

		float p = panel.get();
		if (p > 0.01f && shownInPanel != null) panel(c, x + w - PANEL_W + (1 - p) * 40, y, PANEL_W, h, mx, my, p);
		else if (p <= 0.01f && selected == null) shownInPanel = null;
	}

	private void card(Canvas c, Module m, CardState st, boolean hover) {
		boolean blocked = Access.isBlocked(m);
		st.hover.set(hover && !blocked ? 1 : 0);
		st.on.set(m.isEnabled() ? 1 : 0);
		if (!st.press.initialized()) st.press.snap(1);
		float hv = st.hover.get(), on = st.on.get(), pr = st.press.get();
		float x = st.cx, y = st.cy, w = st.cw, h = CARD_H;
		float alphaOld = c.alpha;
		c.alpha *= blocked ? 0.45f : 1;

		// Druecken: Karte federt kurz zusammen
		var pose = c.g.pose();
		pose.pushMatrix();
		float scale = pr * (1 + 0.012f * hv);
		pose.translate(x + w / 2, y + h / 2);
		pose.scale(scale, scale);
		pose.translate(-(x + w / 2), -(y + h / 2));

		if (hv > 0.01f) c.shadow(x, y + 6, w, h, Theme.R_CARD + 2, 20, Theme.alpha(Theme.accentA(), 0.22f * hv));
		boolean sel = m == selected;
		Controls.glass(c, x, y, w, h, Theme.R_CARD + 2, hv);
		float onc = Math.max(0, Math.min(1, on));
		if (onc > 0.01f) {
			c.gradientH(x, y, w, h, Theme.R_CARD + 2, Theme.alpha(Theme.accentA(), 0.16f * onc), Theme.alpha(Theme.accentB(), 0.04f * onc));
			c.borderGradientV(x, y, w, h, Theme.R_CARD + 2, 1, Theme.alpha(Theme.accentA(), 0.55f * onc), Theme.alpha(Theme.accentB(), 0.10f * onc));
		}
		if (sel) c.border(x, y, w, h, Theme.R_CARD + 2, 1.5f, Theme.alpha(Theme.TEXT, 0.55f));
		// Lichtfleck folgt der Maus
		if (hv > 0.01f) {
			c.scissor(x + 1, y + 1, w - 2, h - 2);
			float r = 70;
			c.shadow((float) mouseX - r, (float) mouseY - r, 2 * r, 2 * r, r, r * 0.8f, Theme.alpha(0xFFFFFFFF, 0.07f * hv));
			c.endScissor();
		}

		float tx = x + 18;
		float nameW = c.text(c.fit(m.name(), w - 110, Fonts.LABEL), tx, y + 16, Fonts.LABEL, Theme.TEXT);
		float bx = tx + nameW + 8;
		if (m.restricted()) bx += Controls.chip(c, bx, y + 14, "Geschützt", Theme.alpha(Theme.accentB(), 0.18f), Theme.mix(Theme.accentB(), Theme.TEXT, 0.4f)) + 6;
		if (m.compatHint() != null) Controls.chip(c, bx, y + 14, "!", Theme.alpha(Theme.WARN, 0.18f), Theme.WARN);
		Controls.toggle(c, x + w - 18 - Controls.SWITCH_W, y + 15, on, !blocked, hv);

		if (blocked) c.text(Access.NOT_GRANTED_HINT, tx, y + 38, Fonts.SMALL, Theme.WARN);
		else {
			List<String> hits = matchingSettings(m);
			if (!hits.isEmpty() && !matches(m)) c.text(c.fit("Einstellung: " + String.join(", ", hits), w - 36, Fonts.SMALL), tx, y + 38, Fonts.SMALL, Theme.mix(Theme.accentA(), Theme.TEXT, 0.5f));
			else c.wrap(m.description(), tx, y + 37, w - 36, Fonts.SMALL, Theme.MUTED, 2);
		}
		if (m == bindingCard) {
			Controls.chip(c, tx, y + h - 26, "Taste drücken…  Esc: abbrechen · Entf: löschen", Theme.alpha(Theme.accentA(), 0.4f), Theme.TEXT);
		} else if (m.bind().get().isBound()) {
			Controls.chip(c, tx, y + h - 26, Input.name(m.bind().get()).getString(), 0x14FFFFFF, Theme.MUTED);
		}
		if (searching()) c.textRight(m.category().displayName(), x + w - 18, y + h - 24, Fonts.SMALL, Theme.FAINT);
		pose.popMatrix();

		c.alpha = alphaOld;
		if (hover) {
			if (blocked) screen.setTooltip(Access.NOT_GRANTED_HINT + ". Geschützte Module laufen nur im Singleplayer, auf einem Server auf diesem PC oder mit Freigabe durch IconLab.");
			else if (m.compatHint() != null) screen.setTooltip(m.compatHint());
		}
	}

	private double mouseX, mouseY;

	private void panel(Canvas c, float px, float py, float pw, float ph, double mx, double my, float p) {
		Module m = shownInPanel;
		float alphaOld = c.alpha;
		c.alpha *= p;
		c.shadow(px - 4, py + 8, pw, ph, Theme.R_CARD + 2, 24, 0x66000000);
		c.rect(px, py, pw, ph, Theme.R_CARD + 2, Theme.alpha(Theme.tint(), 0.86f));
		c.gradientV(px, py, pw, 80, Theme.R_CARD + 2, 0x0FFFFFFF, 0x00FFFFFF);
		c.borderGradientV(px, py, pw, ph, Theme.R_CARD + 2, 1, 0x40FFFFFF, 0x0DFFFFFF);
		float pad = 18;
		c.scissor(px, py + 1, pw, ph - 2);
		float sc = panelScroll.get();
		float cy = py + pad - sc;
		c.text(c.fit(m.name(), pw - 2 * pad - 30, Fonts.TITLE), px + pad, cy, Fonts.TITLE, Theme.TEXT);
		boolean closeHover = mx >= px + pw - pad - 18 && mx < px + pw - pad + 2 && my >= cy - 2 && my < cy + 18;
		if (closeHover) c.rect(px + pw - pad - 16, cy - 3, 20, 20, 10, 0x1AFFFFFF);
		Icons.draw(c, Icons.Kind.CLOSE, px + pw - pad - 14, cy - 1, 16, closeHover ? Theme.TEXT : Theme.MUTED);
		cy += 22;
		cy += c.wrap(m.description(), px + pad, cy, pw - 2 * pad, Fonts.SMALL, Theme.MUTED, 4) * Fonts.SMALL.lineHeight() + 6;
		if (Access.isBlocked(m)) {
			c.text(Access.NOT_GRANTED_HINT, px + pad, cy, Fonts.SMALL, Theme.WARN);
			cy += 16;
		}
		if (m.compatHint() != null) {
			cy += c.wrap(m.compatHint(), px + pad, cy, pw - 2 * pad, Fonts.SMALL, Theme.WARN, 3) * Fonts.SMALL.lineHeight() + 4;
		}
		boolean resetHover = mx >= px + pad && mx < px + pad + 120 && my >= cy && my < cy + 26;
		Controls.button(c, px + pad, cy, 120, 26, "Alles zurücksetzen", resetHover ? 1 : 0, false);
		resetY = cy;
		cy += 38;
		settingsTop = cy;
		boolean inside = mx >= px && mx < px + pw && my >= py && my < py + ph;
		settings.render(c, m.settings(), px + pad, cy, pw - 2 * pad, mx, my, inside);
		float content = cy + sc - py + settings.height(m.settings()) + pad;
		panelScroll.setMax(content - ph);
		c.endScissor();
		c.alpha = alphaOld;
		panelX = px;
	}

	private float panelX, resetY, settingsTop;

	@Override public boolean mouseClicked(double mx, double my, int button) {
		if (bindingCard != null) {
			if (button >= GLFW.GLFW_MOUSE_BUTTON_MIDDLE) bindingCard.bind().set(Bind.mouse(button));
			bindingCard = null;
			return true;
		}
		if (selected != null && (settings.capturing() || mx >= panelX)) {
			if (settings.capturing()) return settings.mouseClicked(selected.settings(), mx, my, button);
			float pad = 18;
			if (mx >= panelX + PANEL_W - pad - 18 && my < y + pad + 20) {
				select(null);
				return true;
			}
			if (button == 0 && mx >= panelX + pad && mx < panelX + pad + 120 && my >= resetY && my < resetY + 26) {
				selected.resetAll();
				screen.showBanner(selected.name() + " zurückgesetzt");
				return true;
			}
			if (settings.mouseClicked(selected.settings(), mx, my, button)) return true;
			return mx >= panelX;
		}
		for (Module m : modules()) {
			CardState st = cards.get(m);
			if (st == null || mx < st.cx || mx >= st.cx + st.cw || my < st.cy || my >= st.cy + CARD_H) continue;
			if (my < y || my > y + h) return false;
			st.press.set(0.96f);
			pressed = st;
			screen.ripple(mx, my, st.cx, st.cy, st.cw, CARD_H);
			switch (button) {
				case GLFW.GLFW_MOUSE_BUTTON_LEFT -> {
					if (Access.isBlocked(m)) screen.showBanner(Access.NOT_GRANTED_HINT);
					else m.toggle();
				}
				case GLFW.GLFW_MOUSE_BUTTON_RIGHT -> select(selected == m ? null : m);
				case GLFW.GLFW_MOUSE_BUTTON_MIDDLE -> bindingCard = m;
				default -> {}
			}
			return true;
		}
		return false;
	}

	@Override public boolean mouseDragged(double mx, double my) { return settings.mouseDragged(mx, my); }

	private CardState pressed;

	@Override public void mouseReleased() {
		settings.mouseReleased();
		if (pressed != null) {
			pressed.press.set(1);
			pressed = null;
		}
	}

	@Override public boolean mouseScrolled(double mx, double my, double amount) {
		if (selected != null && mx >= panelX) panelScroll.by(amount);
		else scroll.by(amount);
		return true;
	}

	@Override public boolean keyPressed(KeyEvent e) {
		if (bindingCard != null) {
			if (e.key() == GLFW.GLFW_KEY_DELETE || e.key() == GLFW.GLFW_KEY_BACKSPACE) bindingCard.bind().set(Bind.NONE);
			else if (e.key() != GLFW.GLFW_KEY_ESCAPE) bindingCard.bind().set(Bind.key(e.key()));
			bindingCard = null;
			return true;
		}
		if (settings.keyPressed(e)) return true;
		if (e.key() == GLFW.GLFW_KEY_ESCAPE && selected != null) {
			select(null);
			return true;
		}
		return false;
	}

	@Override public boolean capturesKeys() { return bindingCard != null || settings.capturing(); }

	/** Fuer Spieltests: Mitte der Karte eines Moduls (Design-Koordinaten) oder null. */
	float[] cardCenter(String id) {
		Module m = Icon.modules().get(id);
		if (!modules().contains(m)) return null;
		CardState st = cards.get(m);
		return st == null ? null : new float[] {st.cx + st.cw / 2, st.cy + CARD_H / 2};
	}
}
