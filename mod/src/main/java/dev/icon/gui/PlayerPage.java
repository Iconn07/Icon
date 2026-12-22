package dev.icon.gui;

import dev.icon.core.Icon;
import dev.icon.core.Stats;
import dev.icon.module.Module;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

/**
 * Statistik-Seite: der eigene Skin in 3D (drehbar), Kacheln fuer heute, gesamt und Sitzungen,
 * Spielzeit der letzten 7 Tage als Balken, Aktivitaet der letzten Wochen und die meistgenutzten Module.
 * Alles bleibt lokal in config/icon/stats.json.
 */
final class PlayerPage implements Page {
	private static final float GAP = 12, LEFT_W = 216, TILE_H = 74, CHART_H = 176, WEEKS = 12;

	private final IconScreen screen;
	private final Hovers hovers = new Hovers();
	private PlayerModel wide, slim;
	private float yaw = 28, pitch = -4;
	private boolean dragging;
	private double lastX, lastY;
	private float skinX, skinY, skinW, skinH;

	PlayerPage(IconScreen screen) {
		this.screen = screen;
	}

	@Override public boolean staggered() { return true; }
	@Override public String title() { return "Statistik"; }
	@Override public String subtitle() { return "Deine Zeit mit Icon. Bleibt nur auf diesem PC."; }

	@Override public void render(Canvas c, float x, float y, float w, float h, double mx, double my) {
		Enter e = screen.enter;
		e.begin(c, 0);
		skinCard(c, x, y, LEFT_W, h, mx, my);
		e.end(c);

		Stats s = Icon.stats();
		LocalDate today = LocalDate.now();
		float rx = x + LEFT_W + GAP, rw = w - LEFT_W - GAP, tw = (rw - 2 * GAP) / 3;
		e.begin(c, 1);
		tile(c, rx, y, tw, "Heute", Icons.Kind.CLOCK, s.seconds(today), true, 1);
		e.end(c);
		e.begin(c, 2);
		tile(c, rx + tw + GAP, y, tw, "Gesamt", Icons.Kind.CALENDAR, s.totalSeconds(), true, 2);
		e.end(c);
		e.begin(c, 3);
		tile(c, rx + 2 * (tw + GAP), y, tw, "Sitzungen", Icons.Kind.POWER, s.sessions(), false, 3);
		e.end(c);

		float cy = y + TILE_H + GAP;
		e.begin(c, 4);
		chart(c, rx, cy, rw, CHART_H, s, today, mx, my);
		e.end(c);

		float by = cy + CHART_H + GAP, bh = y + h - by, bw = (rw - GAP) / 2;
		e.begin(c, 5);
		heatmap(c, rx, by, bw, bh, s, today, mx, my);
		e.end(c);
		e.begin(c, 6);
		topModules(c, rx + bw + GAP, by, bw, bh, s);
		e.end(c);
	}

	// --- Skin ---

	private void skinCard(Canvas c, float x, float y, float w, float h, double mx, double my) {
		Controls.card(c, x, y, w, h, null, 0);
		c.gradientV(x, y, w, h * 0.7f, Theme.R_CARD, Theme.alpha(Theme.accentA(), 0.16f), Theme.alpha(Theme.accentA(), 0f));
		// Bodenschatten unter der Figur
		c.shadow(x + w / 2 - 50, y + h - 92, 100, 14, 7, 14, 0x66000000);
		skinX = x + 16;
		skinY = y + 18;
		skinW = w - 32;
		skinH = h - 100;
		boolean hov = Controls.in(mx, my, skinX, skinY, skinW, skinH);
		if (hov && !dragging) screen.setTooltip("Ziehen zum Drehen");
		// Das 3D-Modell erscheint erst, wenn die Karte eingeblendet ist (es kann nicht halbtransparent sein)
		if (c.alpha > 0.97f) skin(c);
		c.textCenter(Heads.selfName(), x + w / 2, y + h - 66, Fonts.HEAD, Theme.TEXT);
		String where = HomePage.status();
		int dot = where.indexOf("  ·  ");
		c.textCenter(c.fit(dot > 0 ? where.substring(0, dot) : where, w - 24, Fonts.SMALL), x + w / 2, y + h - 40, Fonts.SMALL, Theme.MUTED);
		float sy = y + h - 22;
		c.rect(x + w / 2 - 22, sy, 8, 8, 4, Theme.SUCCESS);
		c.text("online", x + w / 2 - 10, sy - 1, Fonts.SMALL, Theme.FAINT);
	}

	private void skin(Canvas c) {
		Minecraft mc = Minecraft.getInstance();
		if (wide == null) {
			wide = new PlayerModel(mc.getEntityModels().bakeLayer(ModelLayers.PLAYER), false);
			slim = new PlayerModel(mc.getEntityModels().bakeLayer(ModelLayers.PLAYER_SLIM), true);
		}
		PlayerSkin skin = Heads.selfSkin();
		PlayerModel model = skin.model() == PlayerModelType.SLIM ? slim : wide;
		int x0 = (int) Math.round(c.fromX(skinX)), y0 = (int) Math.round(c.fromY(skinY));
		int x1 = (int) Math.round(c.fromX(skinX + skinW)), y1 = (int) Math.round(c.fromY(skinY + skinH));
		if (x1 - x0 < 8 || y1 - y0 < 8) return;
		float idle = dragging || Anim.reduced() ? 0 : (float) Math.sin(System.nanoTime() / 1e9 * 0.7) * 14;
		float scale = 0.97f * (y1 - y0) / 2.125f;
		c.g.submitSkinRenderState(model, skin.body().texturePath(), scale, pitch, yaw + idle, -1.0625f, x0, y0, x1, y1);
	}

	// --- Kacheln ---

	private void tile(Canvas c, float x, float y, float w, String caps, Icons.Kind icon, long value, boolean time, int i) {
		Controls.card(c, x, y, w, TILE_H, caps, 0);
		Icons.draw(c, icon, x + w - 32, y + 13, 14, Theme.FAINT);
		long shown = Math.round(value * screen.enter.slow(i));
		c.text(time ? Fmt.duration(shown) : String.valueOf(shown), x + 18, y + 36, Fonts.HERO, Theme.TEXT);
	}

	// --- Balken der letzten 7 Tage ---

	private void chart(Canvas c, float x, float y, float w, float h, Stats s, LocalDate today, double mx, double my) {
		Controls.card(c, x, y, w, h, "Spielzeit", 0);
		long[] v = new long[7];
		long sum = 0, max = 60;
		for (int i = 0; i < 7; i++) {
			v[i] = s.seconds(today.minusDays(6 - i));
			sum += v[i];
			max = Math.max(max, v[i]);
		}
		float p = screen.enter.slow(4);
		float vw = c.text(Fmt.duration(Math.round(sum * p)), x + 18, y + 34, Fonts.HERO, Theme.TEXT);
		c.text("letzte 7 Tage  ·  " + Fmt.duration(sum / 7) + " pro Tag im Schnitt", x + 18 + vw + 10, y + 43, Fonts.SMALL, Theme.MUTED);

		float top = y + 72, bottom = y + h - 30, ch = bottom - top;
		float slot = (w - 36) / 7, bw = Math.min(30, slot - 14);
		for (int i = 0; i < 7; i++) {
			float bx = x + 18 + i * slot + (slot - bw) / 2;
			float frac = v[i] / (float) max * screen.enter.slow(5 + i);
			float bh = Math.max(v[i] > 0 ? 3 : 2, ch * frac);
			boolean isToday = i == 6;
			boolean hov = Controls.in(mx, my, bx - 6, top, bw + 12, ch + 22);
			float hv = hovers.get("bar" + i, hov);
			if (v[i] == 0) c.rect(bx, bottom - 2, bw, 2, 1, 0x1AFFFFFF);
			else if (isToday) {
				c.shadow(bx, bottom - bh + 2, bw, bh, 6, 10, Theme.alpha(Theme.accentA(), 0.35f + 0.25f * hv));
				c.gradientV(bx, bottom - bh, bw, bh, Math.min(6, bw / 2), Theme.accentB(), Theme.accentA());
			} else {
				c.gradientV(bx, bottom - bh, bw, bh, Math.min(6, bw / 2), Theme.alpha(Theme.accentB(), 0.5f + 0.3f * hv), Theme.alpha(Theme.accentA(), 0.35f + 0.3f * hv));
			}
			LocalDate d = today.minusDays(6 - i);
			c.textCenter(Fmt.weekday(d), bx + bw / 2, bottom + 9, Fonts.SMALL, isToday ? Theme.TEXT : Theme.FAINT);
			if (hov) screen.setTooltip(Fmt.date(d) + ": " + Fmt.duration(v[i]));
		}
	}

	// --- Aktivitaet: ein Feld pro Tag, Spalten sind Wochen ---

	private void heatmap(Canvas c, float x, float y, float w, float h, Stats s, LocalDate today, double mx, double my) {
		Controls.card(c, x, y, w, h, "Aktivität", 0);
		float gap = 3, cell = Math.min(10, Math.min((w - 36 - (WEEKS - 1) * gap) / WEEKS, (h - 50 - 6 * gap) / 7));
		LocalDate monday = today.with(DayOfWeek.MONDAY);
		LocalDate first = monday.minusWeeks((long) WEEKS - 1);
		float gx = x + 18, gy = y + 40;
		float p = screen.enter.slow(5);
		for (int wk = 0; wk < WEEKS; wk++) {
			for (int d = 0; d < 7; d++) {
				LocalDate day = first.plusWeeks(wk).plusDays(d);
				if (day.isAfter(today)) continue;
				long sec = s.seconds(day);
				float cx = gx + wk * (cell + gap), cy = gy + d * (cell + gap);
				float level = sec <= 0 ? 0 : sec < 15 * 60 ? 0.35f : sec < 45 * 60 ? 0.6f : sec < 90 * 60 ? 0.8f : 1f;
				float appear = Math.max(0, Math.min(1, p * 1.6f - wk / WEEKS * 0.6f));
				int col = level == 0 ? 0x12FFFFFF : Theme.alpha(Theme.mix(Theme.accentA(), Theme.accentB(), level), level * appear);
				c.rect(cx, cy, cell, cell, 2.5f, col);
				if (day.equals(today)) c.border(cx - 1.5f, cy - 1.5f, cell + 3, cell + 3, 3.5f, 1, 0x99FFFFFF);
				if (Controls.in(mx, my, cx, cy, cell, cell)) screen.setTooltip(Fmt.date(day) + ": " + Fmt.duration(sec));
			}
		}
	}

	// --- Meistgenutzt ---

	private void topModules(Canvas c, float x, float y, float w, float h, Stats s) {
		Controls.card(c, x, y, w, h, "Meistgenutzt", 0);
		List<Map.Entry<String, Integer>> top = s.topModules(3);
		if (top.isEmpty()) {
			c.text("Noch keine Daten.", x + 18, y + 42, Fonts.BODY, Theme.MUTED);
			c.text("Schalte Module an, dann erscheinen sie hier.", x + 18, y + 60, Fonts.SMALL, Theme.FAINT);
			return;
		}
		int max = top.getFirst().getValue();
		float ry = y + 40;
		for (int i = 0; i < top.size(); i++) {
			Map.Entry<String, Integer> en = top.get(i);
			Module m = Icon.modules().get(en.getKey());
			String name = m != null ? m.name() : en.getKey();
			c.text(c.fit(name, w - 80, Fonts.LABEL), x + 18, ry, Fonts.LABEL, Theme.TEXT);
			c.textRight(en.getValue() + "×", x + w - 18, ry + 1, Fonts.SMALL, Theme.FAINT);
			Controls.bar(c, x + 18, ry + 17, w - 36, 4, en.getValue() / (float) max * screen.enter.slow(6 + i));
			ry += 30;
		}
	}

	// --- Drehen per Ziehen ---

	@Override public boolean mouseClicked(double mx, double my, int button) {
		if (button == 0 && Controls.in(mx, my, skinX, skinY, skinW, skinH)) {
			dragging = true;
			lastX = mx;
			lastY = my;
			return true;
		}
		return false;
	}

	@Override public boolean mouseDragged(double mx, double my) {
		if (!dragging) return false;
		yaw += (float) (mx - lastX) * 1.6f;
		pitch = Math.max(-40, Math.min(40, pitch - (float) (my - lastY) * 1.6f));
		lastX = mx;
		lastY = my;
		return true;
	}

	@Override public void mouseReleased() { dragging = false; }
}
