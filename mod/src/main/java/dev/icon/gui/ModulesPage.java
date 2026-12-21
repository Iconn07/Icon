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
 * Module als Zeilen in zwei Spalten. Ein Klick auf den Pfeil (oder Rechtsklick) klappt die Einstellungen
 * direkt in der Karte auf, die Karten darunter rutschen weich nach. Linksklick schaltet, Mittelklick belegt die Taste.
 */
final class ModulesPage implements Page {
	private static final float GAP = 12, HEAD_H = 64, PAD = 18, FOOT_H = 46;

	private final IconScreen screen;
	private final Map<Module, Card> cards = new HashMap<>();
	private final Scroll scroll = new Scroll();
	private Category category;
	private Module expanded, binding;
	private long revealUntil;
	private String query = "";
	private float x, y, w, h;
	private double mouseX, mouseY;
	private Card pressed;

	private static final class Card {
		final Anim hover = new Anim(0, 160);
		final Spring on = new Spring(420, 24);
		final Spring press = new Spring(520, 24);
		final Spring open = new Spring(240, 26);
		final Spring chevron = new Spring(320, 22);
		final SettingsView view;
		float cx, cy, cw, ch, bodyH;

		Card(IconScreen screen) { view = new SettingsView(screen.tip); }
	}

	ModulesPage(IconScreen screen, Category category) {
		this.screen = screen;
		this.category = category;
	}

	Category category() { return category; }

	void setCategory(Category c) {
		category = c;
		cards.clear();
		scroll.reset();
		binding = null;
		expanded = null;
	}

	@Override public boolean staggered() { return true; }

	@Override public void search(String q) {
		query = q.trim().toLowerCase(Locale.ROOT);
		cards.clear();
		scroll.reset();
		expanded = null;
	}

	boolean searching() { return !query.isEmpty(); }

	String expandedId() { return expanded == null ? null : expanded.id(); }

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
			if (s.isVisible() && (s.name().toLowerCase(Locale.ROOT).contains(query) || s.tooltip().toLowerCase(Locale.ROOT).contains(query))) out.add(s.name());
		return out;
	}

	@Override public String subtitle() {
		int n = modules().size();
		if (searching()) return n == 0 ? "Keine Treffer" : n + " Treffer";
		int on = 0;
		for (Module m : modules()) if (m.isEnabled()) on++;
		return n + (n == 1 ? " Modul" : " Module") + ", " + on + " an  ·  Rechtsklick oder Pfeil: Einstellungen  ·  Mittelklick: Taste";
	}

	private Card card(Module m) {
		return cards.computeIfAbsent(m, k -> {
			Card c = new Card(screen);
			c.view.setHighlight(query);
			return c;
		});
	}

	private float bodyHeight(Module m, Card st, float cw) {
		return 13 + st.view.height(m.settings(), cw - 2 * PAD) + FOOT_H;
	}

	@Override public void render(Canvas c, float x, float y, float w, float h, double mx, double my) {
		this.x = x; this.y = y; this.w = w; this.h = h;
		this.mouseX = mx; this.mouseY = my;
		List<Module> list = modules();
		int cols = w >= 520 ? 2 : 1;
		float cw = (w - GAP * (cols - 1)) / cols;
		float sc = scroll.get();
		float[] colY = new float[cols];
		java.util.Arrays.fill(colY, hudBar() ? HUD_BAR_H + GAP : 0);
		for (int i = 0; i < list.size(); i++) {
			Module m = list.get(i);
			Card st = card(m);
			int col = i % cols;
			st.bodyH = bodyHeight(m, st, cw);
			st.open.set(m == expanded ? 1 : 0);
			st.chevron.set(m == expanded ? 1 : 0);
			float open = Math.max(0, st.open.get());
			st.cx = x + col * (cw + GAP);
			st.cy = y + colY[col] - sc;
			st.cw = cw;
			st.ch = HEAD_H + st.bodyH * open;
			colY[col] += st.ch + GAP;
		}
		float content = 0;
		for (float v : colY) content = Math.max(content, v - GAP);
		scroll.setMax(content - h);
		// Aufgeklappte Karte ganz zeigen: waehrend sie waechst, scrollt die Seite mit
		if (expanded != null && System.currentTimeMillis() < revealUntil) {
			Card st = cards.get(expanded);
			if (st != null) {
				float top = st.cy + sc - y, bottom = top + HEAD_H + st.bodyH;
				float target = scroll.target();
				if (bottom - target > h) target = bottom - h + 4;
				if (top < target) target = top;
				if (target != scroll.target()) scroll.to(target);
			}
		}

		boolean inside = mx >= x && mx < x + w && my >= y && my < y + h;
		c.scissor(x - 16, y - 2, w + 32, h + 4);
		if (hudBar()) hudEditorBar(c, x, y - sc, w, mx, my, inside);
		if (list.isEmpty())
			c.textCenter(searching() ? "Nichts gefunden." : "Keine Module in dieser Kategorie.", x + w / 2, y + 40, Fonts.BODY, Theme.MUTED);
		for (int i = 0; i < list.size(); i++) {
			Module m = list.get(i);
			Card st = cards.get(m);
			if (st.cy + st.ch < y - 20 || st.cy > y + h + 20) continue;
			boolean hover = inside && Controls.in(mx, my, st.cx, st.cy, st.cw, st.ch);
			screen.enter.begin(c, i);
			card(c, m, st, hover, mx, my);
			screen.enter.end(c);
		}
		c.endScissor();
	}

	private static final float HUD_BAR_H = 60;
	private final Anim hudHover = new Anim(0, 150);

	/** In der HUD-Kategorie steht oben der Weg in den Editor. */
	private boolean hudBar() { return category == Category.HUD && !searching(); }

	private void hudEditorBar(Canvas c, float x, float y, float w, double mx, double my, boolean inside) {
		boolean hov = inside && Controls.in(mx, my, x, y, w, HUD_BAR_H);
		hudHover.set(hov ? 1 : 0);
		float hv = hudHover.get();
		Controls.glass(c, x, y, w, HUD_BAR_H, Theme.R_CARD, hv);
		c.gradientH(x, y, w, HUD_BAR_H, Theme.R_CARD, Theme.alpha(Theme.accentA(), 0.16f), Theme.alpha(Theme.accentB(), 0.02f));
		Icons.draw(c, Icons.Kind.HUD, x + PAD, y + 20, 20, Theme.accentB());
		c.text("HUD-Editor", x + PAD + 32, y + 13, Fonts.LABEL, Theme.TEXT);
		c.text("Anzeigen auf dem Bildschirm verschieben, einrasten und vergrößern", x + PAD + 32, y + 33, Fonts.SMALL, Theme.MUTED);
		float bw = 104;
		Controls.button(c, x + w - PAD - bw, y + 15, bw, 30, "Öffnen", hv, true);
	}

	private float chevronX(Card st) { return st.cx + st.cw - PAD - Controls.SWITCH_W - 34; }

	private void card(Canvas c, Module m, Card st, boolean hover, double mx, double my) {
		boolean blocked = Access.isBlocked(m);
		boolean headHover = hover && my < st.cy + HEAD_H;
		st.hover.set(hover ? 1 : 0);
		st.on.set(m.isEnabled() ? 1 : 0);
		if (!st.press.initialized()) st.press.snap(1);
		float hv = st.hover.get(), on = st.on.get(), pr = st.press.get();
		float open = Math.max(0, Math.min(1, st.open.get()));
		float x = st.cx, y = st.cy, w = st.cw, h = st.ch;
		float alphaOld = c.alpha;
		c.alpha *= blocked ? 0.5f : 1;

		// Druecken: Kopf der Karte federt kurz zusammen
		var pose = c.g.pose();
		pose.pushMatrix();
		float ps = open > 0.01f ? 1 : pr;
		pose.translate(x + w / 2, y + HEAD_H / 2);
		pose.scale(ps, ps);
		pose.translate(-(x + w / 2), -(y + HEAD_H / 2));

		float r = Theme.R_CARD;
		if (hv > 0.01f || open > 0.01f) c.shadow(x, y + 6, w, h, r, 20, Theme.alpha(0xFF000000, 0.3f * Math.max(hv, open)));
		Controls.glass(c, x, y, w, h, r, Math.max(hv * 0.8f, open * 0.6f));
		float onc = Math.max(0, Math.min(1, on));
		if (onc > 0.01f) c.gradientH(x, y, w, Math.min(h, HEAD_H), r, Theme.alpha(Theme.accentA(), 0.10f * onc), Theme.alpha(Theme.accentB(), 0.0f));
		if (open > 0.01f) c.border(x, y, w, h, r, 1, Theme.alpha(0xFFFFFFFF, 0.10f * open));

		float tx = x + PAD;
		float nameW = c.text(c.fit(m.name(), w - 150, Fonts.LABEL), tx, y + 15, Fonts.LABEL, Theme.TEXT);
		float bx = tx + nameW + 8;
		if (m.restricted()) bx += Controls.chip(c, bx, y + 13, "Geschützt", Theme.alpha(Theme.accentB(), 0.16f), Theme.mix(Theme.accentB(), Theme.TEXT, 0.45f)) + 5;
		if (m.compatHint() != null) bx += Controls.chip(c, bx, y + 13, "!", Theme.alpha(Theme.WARN, 0.18f), Theme.WARN) + 5;
		if (m.bind().get().isBound() && m != binding) Controls.chip(c, bx, y + 13, Input.name(m.bind().get()).getString(), 0x14FFFFFF, Theme.MUTED);

		float dw = w - PAD - 96;
		if (m == binding) {
			c.text(c.fit("Taste drücken…  Esc: abbrechen · Entf: löschen", dw, Fonts.SMALL), tx, y + 36, Fonts.SMALL, Theme.mix(Theme.accentA(), Theme.TEXT, 0.4f));
		} else if (blocked) {
			c.text(c.fit(Access.NOT_GRANTED_HINT, dw, Fonts.SMALL), tx, y + 36, Fonts.SMALL, Theme.WARN);
		} else {
			List<String> hits = matchingSettings(m);
			String desc = !hits.isEmpty() && !matches(m) ? "Einstellung: " + String.join(", ", hits) : m.description();
			if (searching()) desc = m.category().displayName() + "  ·  " + desc;
			c.text(c.fit(desc, dw, Fonts.SMALL), tx, y + 36, Fonts.SMALL, !hits.isEmpty() && !matches(m) ? Theme.mix(Theme.accentA(), Theme.TEXT, 0.5f) : Theme.MUTED);
		}

		// Pfeil dreht sich beim Aufklappen
		float chx = chevronX(st), chy = y + (HEAD_H - 16) / 2;
		boolean chHover = headHover && Controls.in(mx, my, chx - 6, y, 28, HEAD_H);
		if (chHover) c.rect(chx - 4, chy - 4, 24, 24, 12, 0x14FFFFFF);
		float rot = (float) Math.PI * Math.max(-0.1f, Math.min(1.1f, st.chevron.get()));
		pose.pushMatrix();
		pose.translate(chx + 8, chy + 8);
		pose.rotate(rot);
		pose.translate(-(chx + 8), -(chy + 8));
		Icons.draw(c, Icons.Kind.CHEVRON, chx, chy, 16, chHover || open > 0.5f ? Theme.TEXT : Theme.FAINT);
		pose.popMatrix();
		Controls.toggle(c, x + w - PAD - Controls.SWITCH_W, y + (HEAD_H - Controls.SWITCH_H) / 2, on, !blocked, headHover ? 1 : hv * 0.5f);
		pose.popMatrix();

		// Aufgeklappter Teil: Einstellungen, darunter Zuruecksetzen
		if (open > 0.005f) {
			float by = y + HEAD_H;
			float old = c.alpha;
			c.alpha *= Math.min(1, open * 1.6f);
			c.scissor(x, by, w, h - HEAD_H);
			c.rect(x + PAD, by, w - 2 * PAD, 1, 0, Theme.LINE);
			boolean in = hover && my >= by;
			st.view.render(c, m.settings(), x + PAD, by + 12, w - 2 * PAD, mx, my, in);
			float fy = by + st.bodyH - FOOT_H + 4;
			boolean rh = in && Controls.in(mx, my, x + PAD, fy, 116, 28);
			Controls.button(c, x + PAD, fy, 116, 28, "Zurücksetzen", rh ? 1 : 0, false);
			if (rh) screen.setTooltip("Alle Einstellungen dieses Moduls auf Standard, Modul aus.");
			if (m.compatHint() != null) c.text(c.fit(m.compatHint(), w - 2 * PAD - 130, Fonts.SMALL), x + PAD + 128, fy + 9, Fonts.SMALL, Theme.WARN);
			c.endScissor();
			c.alpha = old;
		}

		c.alpha = alphaOld;
		if (headHover) {
			if (blocked) screen.setTooltip(Access.NOT_GRANTED_HINT + ". Geschützte Module laufen nur im Singleplayer, auf einem Server auf diesem PC oder mit Freigabe durch IconLab.");
			else if (chHover) screen.setTooltip(open > 0.5f ? "Einstellungen zuklappen" : "Einstellungen aufklappen");
			else if (m.compatHint() != null) screen.setTooltip(m.compatHint());
			else if (c.width(m.description(), Fonts.SMALL) > w - PAD - 96) screen.setTooltip(m.description());
		}
	}

	private void toggleExpand(Module m) {
		expanded = expanded == m ? null : m;
		revealUntil = expanded != null ? System.currentTimeMillis() + 700 : 0;
		Sounds.click(expanded != null ? 1.1f : 0.95f);
	}

	@Override public boolean mouseClicked(double mx, double my, int button) {
		if (binding != null) {
			if (button >= GLFW.GLFW_MOUSE_BUTTON_MIDDLE) binding.bind().set(Bind.mouse(button));
			binding = null;
			return true;
		}
		if (expanded != null) {
			Card st = cards.get(expanded);
			if (st != null && st.view.capturing()) return st.view.mouseClicked(expanded.settings(), mx, my, button);
		}
		if (my < y || my > y + h) return false;
		if (hudBar() && button == 0 && Controls.in(mx, my, x, y - scroll.get(), w, HUD_BAR_H)) {
			screen.ripple(mx, my, x, y - scroll.get(), w, HUD_BAR_H);
			screen.openHudEditor();
			return true;
		}
		for (Module m : modules()) {
			Card st = cards.get(m);
			if (st == null || !Controls.in(mx, my, st.cx, st.cy, st.cw, st.ch)) continue;
			if (my < st.cy + HEAD_H) {
				st.press.set(0.975f);
				pressed = st;
				screen.ripple(mx, my, st.cx, st.cy, st.cw, HEAD_H);
				boolean onChevron = mx >= chevronX(st) - 6 && mx < chevronX(st) + 22;
				switch (button) {
					case GLFW.GLFW_MOUSE_BUTTON_LEFT -> {
						if (onChevron) toggleExpand(m);
						else if (Access.isBlocked(m)) screen.showBanner(Access.NOT_GRANTED_HINT);
						else {
							m.toggle();
							Sounds.click(m.isEnabled() ? 1.15f : 0.9f);
						}
					}
					case GLFW.GLFW_MOUSE_BUTTON_RIGHT -> toggleExpand(m);
					case GLFW.GLFW_MOUSE_BUTTON_MIDDLE -> binding = m;
					default -> {}
				}
				return true;
			}
			if (m != expanded) return true;
			float fy = st.cy + HEAD_H + st.bodyH - FOOT_H + 4;
			if (button == 0 && Controls.in(mx, my, st.cx + PAD, fy, 116, 28)) {
				m.resetAll();
				Sounds.click(0.9f);
				screen.showBanner(m.name() + " zurückgesetzt");
				return true;
			}
			st.view.mouseClicked(m.settings(), mx, my, button);
			return true;
		}
		return false;
	}

	@Override public boolean mouseDragged(double mx, double my) {
		Card st = expanded != null ? cards.get(expanded) : null;
		return st != null && st.view.mouseDragged(mx, my);
	}

	@Override public void mouseReleased() {
		for (Card st : cards.values()) st.view.mouseReleased();
		if (pressed != null) {
			pressed.press.set(1);
			pressed = null;
		}
	}

	@Override public boolean mouseScrolled(double mx, double my, double amount) {
		scroll.by(amount);
		return true;
	}

	@Override public boolean keyPressed(KeyEvent e) {
		if (binding != null) {
			if (e.key() == GLFW.GLFW_KEY_DELETE || e.key() == GLFW.GLFW_KEY_BACKSPACE) binding.bind().set(Bind.NONE);
			else if (e.key() != GLFW.GLFW_KEY_ESCAPE) binding.bind().set(Bind.key(e.key()));
			binding = null;
			return true;
		}
		Card st = expanded != null ? cards.get(expanded) : null;
		if (st != null && st.view.keyPressed(e)) return true;
		if (e.key() == GLFW.GLFW_KEY_ESCAPE && expanded != null) {
			toggleExpand(expanded);
			return true;
		}
		return false;
	}

	@Override public boolean capturesKeys() {
		if (binding != null) return true;
		Card st = expanded != null ? cards.get(expanded) : null;
		return st != null && st.view.capturing();
	}

	/** Fuer Spieltests: Mitte des Kopfes der Karte eines Moduls (Design-Koordinaten) oder null. */
	float[] cardCenter(String id) {
		Module m = Icon.modules().get(id);
		if (!modules().contains(m)) return null;
		Card st = cards.get(m);
		return st == null ? null : new float[] {st.cx + st.cw / 2, st.cy + HEAD_H / 2};
	}
}
