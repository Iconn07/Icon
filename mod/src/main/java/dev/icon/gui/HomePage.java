package dev.icon.gui;

import dev.icon.core.Access;
import dev.icon.core.FpsHistory;
import dev.icon.core.Friends;
import dev.icon.core.Icon;
import dev.icon.core.Keybinds;
import dev.icon.core.Stats;
import dev.icon.module.Category;
import dev.icon.module.Module;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;

/**
 * Startseite: Begruessung, Spielerkarte mit Zeiten und FPS-Kurve, Modul-Ring mit Kategorien,
 * aktive Module zum Schalten, Konfig, Freunde und Tasten. Zahlen zaehlen beim Oeffnen hoch.
 */
final class HomePage implements Page {
	private static final float GAP = 12, PLAYER_H = 96, MID_H = 192, DASHES = 48;

	private final IconScreen screen;
	private final Hovers hovers = new Hovers();
	private final Map<Module, Spring> toggles = new HashMap<>();
	private final List<Module> active = new ArrayList<>();
	private final List<Hit> hits = new ArrayList<>();

	private record Hit(float x, float y, float w, float h, Runnable action) {}

	HomePage(IconScreen screen) {
		this.screen = screen;
		onShow();
	}

	@Override public boolean staggered() { return true; }

	@Override public void onShow() {
		active.clear();
		for (Module m : Icon.modules().all()) if (m.isEnabled()) active.add(m);
	}

	@Override public String title() {
		int hour = LocalTime.now().getHour();
		String g = hour < 5 ? "Gute Nacht" : hour < 11 ? "Guten Morgen" : hour < 18 ? "Guten Tag" : "Guten Abend";
		return g + ", " + Heads.selfName();
	}

	@Override public String subtitle() { return "Alles auf einen Blick"; }

	static String status() {
		Minecraft mc = Minecraft.getInstance();
		String where;
		if (mc.hasSingleplayerServer()) where = "Spielt Einzelspieler";
		else if (mc.getCurrentServer() != null) where = "Auf " + mc.getCurrentServer().name;
		else if (mc.level != null) where = "In einer Welt";
		else where = "Im Hauptmenü";
		return where + "  ·  " + Fmt.date(LocalDate.now());
	}

	@Override public void render(Canvas c, float x, float y, float w, float h, double mx, double my) {
		hits.clear();
		Enter e = screen.enter;
		e.begin(c, 0);
		player(c, x, y, w, mx, my);
		e.end(c);

		float y1 = y + PLAYER_H + GAP;
		float mw = Math.round(w * 0.6f), aw = w - mw - GAP;
		e.begin(c, 1);
		modules(c, x, y1, mw, MID_H, mx, my);
		e.end(c);
		e.begin(c, 2);
		activeCard(c, x + mw + GAP, y1, aw, MID_H, mx, my);
		e.end(c);

		float y2 = y1 + MID_H + GAP, bh = y + h - y2, bw = (w - 2 * GAP) / 3;
		e.begin(c, 3);
		configCard(c, x, y2, bw, bh, mx, my);
		e.end(c);
		e.begin(c, 4);
		friendsCard(c, x + bw + GAP, y2, bw, bh, mx, my);
		e.end(c);
		e.begin(c, 5);
		keysCard(c, x + 2 * (bw + GAP), y2, bw, bh, mx, my);
		e.end(c);
	}

	// --- Spielerkarte ---

	private void player(Canvas c, float x, float y, float w, double mx, double my) {
		float h = PLAYER_H, r = Theme.R_CARD + 2;
		boolean hov = Controls.in(mx, my, x, y, w, h);
		float hv = hovers.get("player", hov);
		c.shadow(x, y + 8, w, h, r, 26, Theme.alpha(Theme.accentA(), 0.16f + 0.10f * hv));
		c.rect(x, y, w, h, r, Theme.tint());
		c.gradientH(x, y, w, h, r, Theme.alpha(Theme.accentA(), 0.30f), Theme.alpha(Theme.accentB(), 0.05f));
		c.gradientV(x, y, w, h, r, 0x12FFFFFF, 0x00FFFFFF);
		c.borderGradientV(x, y, w, h, r, 1, Theme.alpha(Theme.accentB(), 0.5f + 0.2f * hv), Theme.alpha(Theme.accentA(), 0.10f));
		hits.add(new Hit(x, y, w, h, () -> screen.go(IconScreen.Nav.PLAYER, null)));
		if (hov) screen.setTooltip("Statistik ansehen");

		float hs = 60, hx = x + 18, hy = y + 18;
		c.shadow(hx, hy + 4, hs, hs, 6, 12, 0x73000000);
		Heads.drawSelf(c, hx, hy, hs);
		c.border(hx - 1, hy - 1, hs + 2, hs + 2, 3, 1, 0x1FFFFFFF);
		// Online-Punkt mit sanftem Puls
		float dx = hx + hs - 8, dy = hy + hs - 8, ds = 12;
		if (!Anim.reduced()) {
			float t = (System.currentTimeMillis() % 2200) / 2200f;
			float pr = ds / 2 + 9 * t;
			c.shadow(dx + ds / 2 - pr, dy + ds / 2 - pr, 2 * pr, 2 * pr, pr, 3, Theme.alpha(Theme.SUCCESS, 0.45f * (1 - t)));
		}
		c.rect(dx - 2.5f, dy - 2.5f, ds + 5, ds + 5, (ds + 5) / 2, Theme.tint());
		c.rect(dx, dy, ds, ds, ds / 2, Theme.SUCCESS);

		float tx = hx + hs + 18;
		c.text(Heads.selfName(), tx, y + 17, Fonts.HEAD, Theme.TEXT);
		c.text(status(), tx, y + 41, Fonts.SMALL, Theme.MUTED);

		float fpsW = 168, fx = x + w - 18 - fpsW;
		Stats s = Icon.stats();
		long now = System.currentTimeMillis();
		LocalDate today = LocalDate.now();
		int streak = s.streak(today);
		float px = tx, py = y + 60;
		String[] labels = {"Sitzung " + Fmt.duration(s.sessionSeconds(now)), "Heute " + Fmt.duration(s.seconds(today)),
				streak + (streak == 1 ? " Tag" : " Tage") + " in Folge"};
		Icons.Kind[] icons = {Icons.Kind.CLOCK, Icons.Kind.CALENDAR, Icons.Kind.STREAK};
		for (int i = 0; i < labels.length; i++) {
			float pw = 8 + 12 + 6 + c.width(labels[i], Fonts.SMALL) + 10;
			if (px + pw > fx - 16) break;
			px += Controls.pill(c, px, py, icons[i], labels[i]) + 6;
		}
		fps(c, fx, y + 16, fpsW, h - 32);
	}

	/** FPS der letzten Minute: Zahl oben, darunter eine Kurve, die sich beim Oeffnen von links aufbaut. */
	private void fps(Canvas c, float x, float y, float w, float h) {
		int n = FpsHistory.count();
		int cur = Minecraft.getInstance().getFps();
		float nw = c.text(String.valueOf(cur), x, y - 2, Fonts.HERO, Theme.TEXT);
		c.text("FPS", x + nw + 5, y + 9, Fonts.SMALL, Theme.MUTED);
		float gy = y + 30, gh = h - 30;
		if (n < 2) {
			c.text("misst …", x, gy + gh / 2 - 6, Fonts.SMALL, Theme.FAINT);
			return;
		}
		int lo = Integer.MAX_VALUE, hi = 0;
		for (int i = 0; i < n; i++) {
			lo = Math.min(lo, FpsHistory.get(i));
			hi = Math.max(hi, FpsHistory.get(i));
		}
		float span = Math.max(10, hi - lo) * 1.25f, base = Math.max(0, (hi + lo) / 2f - span / 2);
		float p = screen.enter.slow(1);
		int shown = Math.max(1, Math.round((n - 1) * p));
		float step = w / (FpsHistory.SIZE - 1), x0 = x + w - (n - 1) * step;
		float px = 0, py = 0;
		for (int i = 0; i <= shown; i++) {
			float vx = x0 + i * step, vy = gy + gh - (FpsHistory.get(i) - base) / span * gh;
			vy = Math.max(gy, Math.min(gy + gh, vy));
			if (i > 0) {
				c.gradientV(px, Math.min(py, vy), vx - px + 0.6f, gy + gh - Math.min(py, vy), 0, Theme.alpha(Theme.accentA(), 0.22f), Theme.alpha(Theme.accentA(), 0f));
				c.line(px, py, vx, vy, 1.6f, Theme.mix(Theme.accentA(), Theme.accentB(), i / (float) n));
			}
			px = vx;
			py = vy;
		}
		c.shadow(px - 5, py - 5, 10, 10, 5, 6, Theme.alpha(Theme.accentB(), 0.6f));
		c.rect(px - 3, py - 3, 6, 6, 3, Theme.TEXT);
	}

	// --- Module: Ring und Kategorien ---

	private void modules(Canvas c, float x, float y, float w, float h, double mx, double my) {
		Controls.card(c, x, y, w, h, "Module", 0);
		int total = Icon.modules().all().size(), on = 0;
		for (Module m : Icon.modules().all()) if (m.isEnabled()) on++;
		float p = screen.enter.slow(2);
		float cx = x + 18 + 58, cy = y + 40 + (h - 40) / 2 - 4, r = 58;
		int lit = total == 0 ? 0 : Math.round(DASHES * on / (float) total * p);
		for (int k = 0; k < DASHES; k++) {
			double a = -Math.PI / 2 + k * 2 * Math.PI / DASHES;
			float cos = (float) Math.cos(a), sin = (float) Math.sin(a);
			float r0 = r - 10, r1 = r;
			int col = k < lit ? Theme.mix(Theme.accentA(), Theme.accentB(), k / DASHES) : 0x1AFFFFFF;
			if (k == lit - 1) c.shadow(cx + cos * (r0 + r1) / 2 - 5, cy + sin * (r0 + r1) / 2 - 5, 10, 10, 5, 6, Theme.alpha(Theme.accentB(), 0.7f));
			c.line(cx + cos * r0, cy + sin * r0, cx + cos * r1, cy + sin * r1, 2.6f, col);
		}
		String num = String.valueOf(Math.round(on * p));
		c.textCenter(num, cx, cy - 22, Fonts.NUMBER, Theme.TEXT);
		c.textCenter("von " + total + " aktiv", cx, cy + 14, Fonts.SMALL, Theme.MUTED);

		List<Category> cats = new ArrayList<>();
		for (Category cat : Category.values()) if (!Icon.modules().in(cat).isEmpty()) cats.add(cat);
		float lx = cx + r + 28, lw = x + w - 16 - lx, ly = y + 40, rh = 36;
		int rows = Math.min(cats.size(), 4);
		for (int i = 0; i < rows; i++) {
			Category cat = cats.get(i);
			float ry = ly + i * (rh + 2);
			if (i == 3 && cats.size() > 4) {
				c.text("+ " + (cats.size() - 3) + " weitere Kategorien", lx + 2, ry + 10, Fonts.SMALL, Theme.FAINT);
				break;
			}
			List<Module> ms = Icon.modules().in(cat);
			int a = 0;
			for (Module m : ms) if (m.isEnabled()) a++;
			boolean hov = Controls.in(mx, my, lx - 6, ry, lw + 6, rh);
			float hv = hovers.get(cat, hov);
			if (hv > 0.01f) c.rect(lx - 6, ry, lw + 6, rh, 9, Theme.alpha(0x0FFFFFFF, hv));
			c.rect(lx, ry + 4, 28, 28, 8, Theme.mix(0x12FFFFFF, Theme.alpha(Theme.accentA(), 0.25f), a > 0 ? 1 : hv * 0.5f));
			Icons.draw(c, Icons.of(cat), lx + 7, ry + 11, 14, a > 0 ? Theme.mix(Theme.accentB(), Theme.TEXT, 0.35f) : Theme.MUTED);
			c.text(c.fit(cat.displayName(), lw - 80, Fonts.LABEL), lx + 38, ry + 4, Fonts.LABEL, Theme.TEXT);
			c.textRight(a + "/" + ms.size(), lx + lw - 6, ry + 5, Fonts.SMALL, Theme.FAINT);
			Controls.bar(c, lx + 38, ry + 23, lw - 44, 4, a / (float) ms.size() * screen.enter.slow(3 + i));
			hits.add(new Hit(lx - 6, ry, lw + 6, rh, () -> screen.go(IconScreen.Nav.MODULES, cat)));
			if (hov) screen.setTooltip(cat.displayName() + " öffnen");
		}
	}

	// --- Aktive Module ---

	private void activeCard(Canvas c, float x, float y, float w, float h, double mx, double my) {
		Controls.card(c, x, y, w, h, "Aktiv", 0);
		int on = 0;
		for (Module m : active) if (m.isEnabled()) on++;
		c.textRight(on + " an", x + w - 18, y + 16, Fonts.SMALL, Theme.FAINT);
		if (active.isEmpty()) {
			c.textCenter("Noch nichts an.", x + w / 2, y + h / 2 - 10, Fonts.BODY, Theme.MUTED);
			c.textCenter("Schalte Module in einer Kategorie an.", x + w / 2, y + h / 2 + 8, Fonts.SMALL, Theme.FAINT);
			return;
		}
		float ry = y + 38, rh = 34;
		int max = (int) ((h - 44) / rh);
		for (int i = 0; i < active.size(); i++) {
			if (i == max - 1 && active.size() > max) {
				c.text("+ " + (active.size() - i) + " weitere", x + 18, ry + 10, Fonts.SMALL, Theme.FAINT);
				break;
			}
			Module m = active.get(i);
			boolean blocked = Access.isBlocked(m);
			boolean hov = Controls.in(mx, my, x + 8, ry, w - 16, rh);
			float hv = hovers.get(m, hov);
			if (hv > 0.01f) c.rect(x + 8, ry, w - 16, rh, 9, Theme.alpha(0x0FFFFFFF, hv));
			float old = c.alpha;
			if (blocked) c.alpha *= 0.5f;
			c.text(c.fit(m.name(), w - 80, Fonts.LABEL), x + 18, ry + (rh - Fonts.LABEL.lineHeight()) / 2, Fonts.LABEL, Theme.TEXT);
			Spring t = toggles.computeIfAbsent(m, k -> {
				Spring s = new Spring(420, 24);
				s.snap(m.isEnabled() ? 1 : 0);
				return s;
			});
			t.set(m.isEnabled() ? 1 : 0);
			Controls.toggle(c, x + w - 18 - Controls.SWITCH_W, ry + (rh - Controls.SWITCH_H) / 2, t.get(), !blocked, hv);
			c.alpha = old;
			hits.add(new Hit(x + 8, ry, w - 16, rh, () -> {
				if (Access.isBlocked(m)) {
					screen.showBanner(Access.NOT_GRANTED_HINT);
					return;
				}
				m.toggle();
				Sounds.click(m.isEnabled() ? 1.15f : 0.9f);
			}));
			ry += rh;
		}
	}

	// --- Untere Reihe ---

	private boolean linkCard(Canvas c, float x, float y, float w, float h, String caps, Object key, double mx, double my, Runnable action) {
		boolean hov = Controls.in(mx, my, x, y, w, h);
		float hv = hovers.get(key, hov);
		var pose = c.g.pose();
		pose.pushMatrix();
		pose.translate(0, -2 * hv);
		Controls.card(c, x, y, w, h, caps, hv);
		Controls.arrow(c, x + w - 20 + 2 * hv, y + 21, 1, Theme.mix(Theme.FAINT, Theme.TEXT, hv));
		pose.popMatrix();
		hits.add(new Hit(x, y, w, h, action));
		return hov;
	}

	private void configCard(Canvas c, float x, float y, float w, float h, double mx, double my) {
		if (linkCard(c, x, y, w, h, "Konfig", "cfg", mx, my, () -> screen.go(IconScreen.Nav.PROFILES, null))) screen.setTooltip("Profile verwalten");
		int n = Icon.config().profiles().size();
		c.text(c.fit(Icon.config().active(), w - 36, Fonts.TITLE), x + 18, y + 38, Fonts.TITLE, Theme.TEXT);
		c.text(n + (n == 1 ? " Profil" : " Profile") + "  ·  speichert automatisch", x + 18, y + 60, Fonts.SMALL, Theme.MUTED);
	}

	private void friendsCard(Canvas c, float x, float y, float w, float h, double mx, double my) {
		if (linkCard(c, x, y, w, h, "Freunde", "friends", mx, my, () -> screen.go(IconScreen.Nav.FRIENDS, null))) screen.setTooltip("Freunde verwalten");
		List<Friends.Friend> list = Icon.friends().all();
		if (list.isEmpty()) {
			c.text("Noch keine Freunde", x + 18, y + 40, Fonts.LABEL, Theme.TEXT);
			c.text(Keybinds.friend.getTranslatedKeyMessage().getString() + " auf einen Spieler", x + 18, y + 60, Fonts.SMALL, Theme.MUTED);
			return;
		}
		float hx = x + 18;
		int shown = Math.min(5, list.size());
		for (int i = 0; i < shown; i++) {
			Friends.Friend f = list.get(i);
			c.rect(hx - 2, y + 36, 28, 28, 5, Theme.tint());
			Heads.draw(c, Heads.skin(f.uuid()), hx, y + 38, 24);
			hx += 20;
		}
		if (list.size() > shown) c.text("+" + (list.size() - shown), hx + 12, y + 44, Fonts.SMALL, Theme.MUTED);
		c.text(list.size() + (list.size() == 1 ? " Freund" : " Freunde"), x + 18, y + 72, Fonts.SMALL, Theme.MUTED);
	}

	private void keysCard(Canvas c, float x, float y, float w, float h, double mx, double my) {
		if (linkCard(c, x, y, w, h, "Tasten", "keys", mx, my, () -> screen.go(IconScreen.Nav.CLIENT, null))) screen.setTooltip("Tasten in den Einstellungen");
		keyRow(c, x, y + 36, w, "Menü", Keybinds.openMenu.getTranslatedKeyMessage().getString());
		keyRow(c, x, y + 60, w, "Alles aus", Keybinds.panic.getTranslatedKeyMessage().getString());
	}

	private static void keyRow(Canvas c, float x, float y, float w, String label, String key) {
		c.text(label, x + 18, y + 3, Fonts.BODY, Theme.MUTED);
		float kw = c.width(key, Fonts.SMALL) + 12;
		Controls.chip(c, x + w - 18 - kw, y, key, 0x17FFFFFF, Theme.TEXT);
	}

	@Override public boolean mouseClicked(double mx, double my, int button) {
		if (button != 0) return false;
		for (int i = hits.size() - 1; i >= 0; i--) {
			Hit hit = hits.get(i);
			if (Controls.in(mx, my, hit.x, hit.y, hit.w, hit.h)) {
				screen.ripple(mx, my, hit.x, hit.y, hit.w, hit.h);
				hit.action.run();
				return true;
			}
		}
		return false;
	}
}
