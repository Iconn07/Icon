package dev.icon.gui;

import dev.icon.hud.Hud;
import dev.icon.hud.HudLayout;
import dev.icon.hud.HudModule;
import dev.icon.hud.HudSize;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * HUD-Editor: Elemente ziehen (rasten an Raendern, Mitte und anderen Elementen ein),
 * Mausrad = Groesse, Rechtsklick = Einstellungen, R = Position zuruecksetzen.
 */
public final class HudEditorScreen extends Screen {
	private static final float BAR_W = 720, BAR_H = 48, LIST_W = 250, ROW_H = 32, POP_W = 380;
	private static final String HINT = "Ziehen: verschieben  ·  Mausrad: Größe  ·  Rechtsklick: Einstellungen  ·  R: zurück  ·  Shift: frei";

	private final Screen parent;
	/** Bedienelemente in Design-Einheiten. */
	private final Canvas ui = new Canvas();
	/** Rahmen und Hilfslinien in Bildschirm-Pixeln (Stufe 1,0, Ursprung 0). */
	private final Canvas px = new Canvas();
	private final Tooltip tip = new Tooltip();
	private final SettingsView view = new SettingsView(tip);
	private final Anim open = new Anim(0, 260), listOpen = new Anim(0, 200), popOpen = new Anim(0, 200);
	private final Anim barFade = new Anim(1, 160);
	private final Map<HudModule, Anim> hover = new HashMap<>();
	private final Map<HudModule, Spring> toggles = new HashMap<>();
	private final Hovers buttons = new Hovers();

	private HudModule dragging, hovered, popup;
	private float grabX, grabY;
	private float guideX = Float.NaN, guideY = Float.NaN;
	private boolean listShown;
	private final float[] lines = new float[64], hit = new float[1];
	private float popX, popY, popH;

	public HudEditorScreen(Screen parent) {
		super(Component.literal("HUD-Editor"));
		this.parent = parent;
	}

	@Override protected void init() {
		Hud.setEditorOpen(true);
		open.set(1);
	}

	@Override public void removed() {
		Hud.setEditorOpen(false);
	}

	@Override public boolean isPauseScreen() { return false; }

	@Override public void onClose() {
		minecraft.setScreen(parent);
	}

	// --- Masse ---

	private void layoutUi() {
		ui.layout(UiScale.step((int) BAR_W + 40, 420), 0, 0);
		// Stufe 1 hat Faktor 1,0: eine Design-Einheit = ein Bildschirm-Pixel
		px.layout(1, 0, 0);
	}

	private float uw() { return (float) ui.toX(width); }
	private float uh() { return (float) ui.toY(height); }
	private float barX() { return (uw() - BAR_W) / 2; }
	private float barY() { return 14; }
	private float listX() { return barX() + BAR_W - LIST_W; }
	private float listY() { return barY() + BAR_H + 8; }
	private float listH() { return Hud.elements().size() * ROW_H + 16; }

	private float pix(double gui) { return (float) (gui * minecraft.getWindow().getGuiScale()); }

	// --- Zeichnen ---

	@Override public void renderBackground(GuiGraphics g, int mx, int my, float delta) {
		if (minecraft.level == null) {
			super.renderBackground(g, mx, my, delta);
			return;
		}
		g.fill(0, 0, width, height, Theme.alpha(0x99050409, open.get()));
	}

	@Override public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		super.render(g, mouseX, mouseY, delta);
		layoutUi();
		tip.clear();
		float mpx = pix(mouseX), mpy = pix(mouseY);
		double ux = ui.toX(mouseX), uy = ui.toY(mouseY);
		boolean overUi = overUi(ux, uy);

		// 1) Elemente selbst
		List<HudModule> list = Hud.elements();
		for (int i = 0; i < list.size(); i++) {
			HudModule m = list.get(i);
			if (m.isEnabled()) Hud.draw(g, m, true);
		}

		// 2) Rahmen, Namen und Hilfslinien
		hovered = dragging != null ? dragging : overUi ? null : elementAt(mpx, mpy);
		float sw = pix(width), sh = pix(height);
		px.begin(g);
		px.alpha = open.get();
		if (dragging != null) {
			px.rect(sw / 2 - 0.5f, 0, 1, sh, 0, 0x1FFFFFFF);
			px.rect(0, sh / 2 - 0.5f, sw, 1, 0, 0x1FFFFFFF);
			if (!Float.isNaN(guideX)) px.rect(guideX - 0.5f, 0, 1, sh, 0, Theme.alpha(Theme.accentB(), 0.9f));
			if (!Float.isNaN(guideY)) px.rect(0, guideY - 0.5f, sw, 1, 0, Theme.alpha(Theme.accentB(), 0.9f));
		}
		float u = Hud.unit();
		for (int i = 0; i < list.size(); i++) {
			HudModule m = list.get(i);
			if (!m.isEnabled()) continue;
			Anim h = hover.computeIfAbsent(m, k -> new Anim(0, 140));
			h.set(m == hovered || m == popup ? 1 : 0);
			float t = h.get(), pad = 3 * u, r = 6 * u;
			float x = m.screenX() - pad, y = m.screenY() - pad, w = m.screenW() + 2 * pad, hh = m.screenH() + 2 * pad;
			if (t > 0.01f) px.rect(x, y, w, hh, r, Theme.alpha(Theme.accentA(), 0.10f * t));
			px.border(x, y, w, hh, r, Math.max(1, u), Theme.mix(0x33FFFFFF, Theme.accentB(), t));
		}
		px.alpha = 1;
		px.end();

		// 3) Namensschild am aktiven Element (in Design-Einheiten)
		ui.begin(g);
		ui.alpha = open.get();
		if (hovered != null) nameTag(hovered);

		// 4) Leiste oben, Elemente-Liste, Einstellungen
		barFade.set(dragging != null ? 0.15f : 1);
		float old = ui.alpha;
		ui.alpha = old * barFade.get();
		bar(ux, uy);
		listOpen.set(listShown ? 1 : 0);
		if (listOpen.get() > 0.01f) elementList(ux, uy);
		ui.alpha = old;
		popOpen.set(popup != null ? 1 : 0);
		if (popup != null || popOpen.get() > 0.01f) popupCard(ux, uy);
		tip.render(ui, ux, uy, uw(), uh(), dragging != null);
		ui.alpha = 1;
		ui.end();
	}

	private void nameTag(HudModule m) {
		float x = (float) ui.toX(m.screenX() / minecraft.getWindow().getGuiScale());
		float y = (float) ui.toY(m.screenY() / minecraft.getWindow().getGuiScale());
		float bottom = (float) ui.toY((m.screenY() + m.screenH()) / minecraft.getWindow().getGuiScale());
		String label = m.name() + "  ·  " + m.size.get().displayName();
		float w = ui.width(label, Fonts.SMALL) + 14, h = 18;
		float ty = y - h - 6 < 0 ? bottom + 6 : y - h - 6;
		float tx = Math.max(4, Math.min(uw() - w - 4, x));
		ui.rect(tx, ty, w, h, 6, Theme.withAlpha(Theme.BG, 0.92f));
		ui.border(tx, ty, w, h, 6, 1, Theme.alpha(Theme.accentB(), 0.5f));
		ui.text(label, tx + 7, ty + (h - Fonts.SMALL.lineHeight()) / 2 + 0.5f, Fonts.SMALL, Theme.TEXT);
	}

	private void bar(double mx, double my) {
		float x = barX(), y = barY();
		ui.shadow(x, y + 6, BAR_W, BAR_H, 14, 20, 0x99000000);
		ui.rect(x, y, BAR_W, BAR_H, 14, Theme.withAlpha(Theme.tint(), 0.94f));
		ui.borderGradientV(x, y, BAR_W, BAR_H, 14, 1, 0x2EFFFFFF, 0x0AFFFFFF);
		Icons.draw(ui, Icons.Kind.HUD, x + 16, y + 15, 18, Theme.accentB());
		float tw = ui.text("HUD-Editor", x + 42, y + (BAR_H - Fonts.TITLE.lineHeight()) / 2, Fonts.TITLE, Theme.TEXT);
		float bw1 = 96, bw2 = 78, bh = 30, by = y + (BAR_H - bh) / 2;
		float b2 = x + BAR_W - 9 - bw2, b1 = b2 - 8 - bw1;
		float hx = x + 42 + tw + 16;
		ui.text(ui.fit(HINT, b1 - hx - 12, Fonts.SMALL), hx, y + (BAR_H - Fonts.SMALL.lineHeight()) / 2 + 0.5f, Fonts.SMALL, Theme.MUTED);
		Controls.button(ui, b1, by, bw1, bh, "Elemente", buttons.get("list", Controls.in(mx, my, b1, by, bw1, bh)), false);
		Controls.button(ui, b2, by, bw2, bh, "Fertig", buttons.get("done", Controls.in(mx, my, b2, by, bw2, bh)), true);
	}

	private void elementList(double mx, double my) {
		float a = listOpen.get();
		float old = ui.alpha;
		ui.alpha = old * a;
		float x = listX(), y = listY() - (1 - a) * 6, h = listH();
		ui.shadow(x, y + 6, LIST_W, h, 14, 20, 0x99000000);
		ui.rect(x, y, LIST_W, h, 14, Theme.withAlpha(Theme.tint(), 0.96f));
		ui.borderGradientV(x, y, LIST_W, h, 14, 1, 0x2EFFFFFF, 0x0AFFFFFF);
		List<HudModule> list = Hud.elements();
		for (int i = 0; i < list.size(); i++) {
			HudModule m = list.get(i);
			float ry = y + 8 + i * ROW_H;
			boolean in = Controls.in(mx, my, x + 6, ry, LIST_W - 12, ROW_H);
			float hv = buttons.get(m.id(), in);
			if (hv > 0.01f) ui.rect(x + 6, ry, LIST_W - 12, ROW_H, 9, Theme.alpha(0x14FFFFFF, hv));
			ui.text(ui.fit(m.name(), LIST_W - 80, Fonts.LABEL), x + 18, ry + (ROW_H - Fonts.LABEL.lineHeight()) / 2, Fonts.LABEL, m.isEnabled() ? Theme.TEXT : Theme.MUTED);
			Spring s = toggles.computeIfAbsent(m, k -> new Spring(420, 24));
			s.set(m.isEnabled() ? 1 : 0);
			Controls.toggle(ui, x + LIST_W - 18 - Controls.SWITCH_W, ry + (ROW_H - Controls.SWITCH_H) / 2, s.get(), true, hv);
			if (in) tip.set(m.description());
		}
		ui.alpha = old;
	}

	private void popupCard(double mx, double my) {
		HudModule m = popup;
		if (m == null) return;
		float a = popOpen.get();
		float old = ui.alpha;
		ui.alpha = old * a;
		float inner = POP_W - 32;
		popH = 54 + view.height(m.settings(), inner) + 52;
		popH = Math.min(popH, uh() - 16);
		// rechts neben dem Element, sonst links davon
		int gs = minecraft.getWindow().getGuiScale();
		float ex = (float) ui.toX(m.screenX() / gs), ey = (float) ui.toY(m.screenY() / gs);
		float ew = (float) ui.toX((m.screenX() + m.screenW()) / gs) - ex;
		float x = ex + ew + 12;
		if (x + POP_W > uw() - 8) x = ex - 12 - POP_W;
		x = Math.max(8, Math.min(uw() - POP_W - 8, x));
		float y = Math.max(8, Math.min(uh() - popH - 8, ey));
		popX = x;
		popY = y;
		y += (1 - a) * 6;
		ui.shadow(x, y + 8, POP_W, popH, 16, 26, 0xAA000000);
		ui.rect(x, y, POP_W, popH, 16, Theme.withAlpha(Theme.tint(), 0.97f));
		ui.borderGradientV(x, y, POP_W, popH, 16, 1, 0x33FFFFFF, 0x0AFFFFFF);
		ui.text(m.name(), x + 16, y + 16, Fonts.TITLE, Theme.TEXT);
		ui.caps("Einstellungen", x + 16, y + 36, Theme.FAINT);
		float cx = x + POP_W - 30, cy = y + 12;
		boolean ci = Controls.in(mx, my, cx, cy, 18, 18);
		Icons.draw(ui, Icons.Kind.CLOSE, cx + 3, cy + 3, 12, ci ? Theme.TEXT : Theme.MUTED);
		view.render(ui, m.settings(), x + 16, y + 54, inner, mx, my, true);
		float by = y + popH - 44, bw = 170;
		Controls.button(ui, x + 16, by, bw, 30, "Position zurücksetzen", buttons.get("reset", Controls.in(mx, my, x + 16, by, bw, 30)), false);
		ui.alpha = old;
	}

	// --- Treffer ---

	private boolean overUi(double ux, double uy) {
		if (Controls.in(ux, uy, barX(), barY(), BAR_W, BAR_H)) return true;
		if (listShown && Controls.in(ux, uy, listX(), listY(), LIST_W, listH())) return true;
		return popup != null && Controls.in(ux, uy, popX, popY, POP_W, popH);
	}

	/** Oberstes Element unter dem Zeiger (Pixel). */
	private HudModule elementAt(float x, float y) {
		List<HudModule> list = Hud.elements();
		float pad = 3 * Hud.unit();
		for (int i = list.size() - 1; i >= 0; i--) {
			HudModule m = list.get(i);
			if (!m.isEnabled()) continue;
			if (x >= m.screenX() - pad && y >= m.screenY() - pad && x < m.screenX() + m.screenW() + pad && y < m.screenY() + m.screenH() + pad) return m;
		}
		return null;
	}

	// --- Eingabe ---

	@Override public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
		layoutUi();
		double ux = ui.toX(e.x()), uy = ui.toY(e.y());
		int button = e.button();
		if (popup != null) {
			if (Controls.in(ux, uy, popX, popY, POP_W, popH)) {
				if (Controls.in(ux, uy, popX + POP_W - 30, popY + 12, 18, 18)) {
					popup = null;
					return true;
				}
				if (Controls.in(ux, uy, popX + 16, popY + popH - 44, 170, 30)) {
					popup.pos.reset();
					Sounds.click(1f);
					return true;
				}
				view.mouseClicked(popup.settings(), ux, uy, button);
				return true;
			}
			if (view.capturing()) return view.mouseClicked(popup.settings(), ux, uy, button);
			popup = null;
		}
		float bw1 = 96, bw2 = 78, bh = 30, by = barY() + (BAR_H - bh) / 2;
		float b2 = barX() + BAR_W - 9 - bw2, b1 = b2 - 8 - bw1;
		if (button == 0 && Controls.in(ux, uy, b2, by, bw2, bh)) {
			Sounds.click(1f);
			onClose();
			return true;
		}
		if (button == 0 && Controls.in(ux, uy, b1, by, bw1, bh)) {
			listShown = !listShown;
			Sounds.click(listShown ? 1.1f : 0.9f);
			return true;
		}
		if (listShown) {
			if (Controls.in(ux, uy, listX(), listY(), LIST_W, listH())) {
				int i = (int) ((uy - listY() - 8) / ROW_H);
				List<HudModule> list = Hud.elements();
				if (button == 0 && i >= 0 && i < list.size()) {
					list.get(i).toggle();
					Sounds.click(list.get(i).isEnabled() ? 1.1f : 0.9f);
				}
				return true;
			}
			listShown = false;
		}
		if (Controls.in(ux, uy, barX(), barY(), BAR_W, BAR_H)) return true;
		HudModule m = elementAt(pix(e.x()), pix(e.y()));
		if (m != null && button == 0) {
			dragging = m;
			grabX = pix(e.x()) - m.screenX();
			grabY = pix(e.y()) - m.screenY();
			return true;
		}
		if (m != null && button == 1) {
			popup = m;
			Sounds.click(1.05f);
			return true;
		}
		return super.mouseClicked(e, doubleClick);
	}

	@Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
		if (dragging != null) {
			move(dragging, pix(e.x()) - grabX, pix(e.y()) - grabY, !shiftDown());
			return true;
		}
		if (popup != null) {
			layoutUi();
			return view.mouseDragged(ui.toX(e.x()), ui.toY(e.y()));
		}
		return super.mouseDragged(e, dx, dy);
	}

	/** Verschiebt ein Element; mit Einrasten an Bildschirmrand, Mitte und anderen Elementen. */
	private void move(HudModule m, float x, float y, boolean snap) {
		guideX = guideY = Float.NaN;
		if (snap) {
			float sw = pix(width), sh = pix(height), u = Hud.unit(), margin = 6 * u, threshold = 6 * u;
			int n = 0;
			lines[n++] = margin;
			lines[n++] = sw / 2;
			lines[n++] = sw - margin;
			n = addEdges(m, n, true);
			x = HudLayout.snap(x, m.screenW(), lines, n, threshold, hit);
			guideX = hit[0];
			n = 0;
			lines[n++] = margin;
			lines[n++] = sh / 2;
			lines[n++] = sh - margin;
			n = addEdges(m, n, false);
			y = HudLayout.snap(y, m.screenH(), lines, n, threshold, hit);
			guideY = hit[0];
		}
		Hud.moveTo(m, x, y);
	}

	private int addEdges(HudModule self, int n, boolean horizontal) {
		for (HudModule o : Hud.elements()) {
			if (o == self || !o.isEnabled() || n > lines.length - 3) continue;
			float p = horizontal ? o.screenX() : o.screenY(), s = horizontal ? o.screenW() : o.screenH();
			lines[n++] = p;
			lines[n++] = p + s / 2;
			lines[n++] = p + s;
		}
		return n;
	}

	private boolean shiftDown() {
		var w = minecraft.getWindow();
		return com.mojang.blaze3d.platform.InputConstants.isKeyDown(w, GLFW.GLFW_KEY_LEFT_SHIFT)
				|| com.mojang.blaze3d.platform.InputConstants.isKeyDown(w, GLFW.GLFW_KEY_RIGHT_SHIFT);
	}

	@Override public boolean mouseReleased(MouseButtonEvent e) {
		if (dragging != null) {
			dragging = null;
			guideX = guideY = Float.NaN;
			return true;
		}
		view.mouseReleased();
		return super.mouseReleased(e);
	}

	@Override public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		layoutUi();
		if (overUi(ui.toX(mx), ui.toY(my)) || sy == 0) return true;
		HudModule m = elementAt(pix(mx), pix(my));
		if (m == null) return true;
		HudSize[] sizes = HudSize.values();
		int i = Math.max(0, Math.min(sizes.length - 1, m.size.get().ordinal() + (sy > 0 ? 1 : -1)));
		if (sizes[i] != m.size.get()) {
			// Mitte bleibt stehen
			float cx = m.screenX() + m.screenW() / 2, cy = m.screenY() + m.screenH() / 2;
			float f = sizes[i].factor / m.size.get().factor;
			m.size.set(sizes[i]);
			Hud.moveTo(m, cx - m.screenW() * f / 2, cy - m.screenH() * f / 2);
			Sounds.click(sy > 0 ? 1.1f : 0.9f);
		}
		return true;
	}

	@Override public boolean keyPressed(KeyEvent e) {
		if (popup != null && view.capturing()) return view.keyPressed(e);
		if (e.key() == GLFW.GLFW_KEY_ESCAPE) {
			if (popup != null) {
				popup = null;
				return true;
			}
			if (listShown) {
				listShown = false;
				return true;
			}
			onClose();
			return true;
		}
		if (e.key() == GLFW.GLFW_KEY_R) {
			HudModule m = popup != null ? popup : hovered;
			if (m != null) {
				m.pos.reset();
				Sounds.click(1f);
				return true;
			}
		}
		return super.keyPressed(e);
	}

	// --- Fuer Spieltests ---

	/** Mitte eines Elements in GUI-Koordinaten oder null. */
	public double[] elementCenter(String id) {
		int gs = minecraft.getWindow().getGuiScale();
		for (HudModule m : Hud.elements())
			if (m.id().equals(id)) return new double[] {(m.screenX() + m.screenW() / 2) / gs, (m.screenY() + m.screenH() / 2) / gs};
		return null;
	}

	public void toggleListForTest() { listShown = !listShown; }

	public String popupId() { return popup == null ? null : popup.id(); }

	/** Fuer den Log: welche Elemente gerade an sind. */
	static int enabledCount() {
		int n = 0;
		for (HudModule m : Hud.elements()) if (m.isEnabled()) n++;
		return n;
	}
}
