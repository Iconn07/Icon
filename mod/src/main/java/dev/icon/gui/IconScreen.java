package dev.icon.gui;

import dev.icon.config.ClientSettings;
import dev.icon.core.Icon;
import dev.icon.core.Keybinds;
import dev.icon.module.Category;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * Hauptfenster, 860 x 520 Design-Einheiten. Glas-Rahmen, Seitenleiste links, Seite rechts.
 * Laesst sich an der Kopfzeile verschieben; Doppelklick dort setzt die Position zurueck.
 */
public final class IconScreen extends Screen {
	static final float W = 860, H = 520, SIDEBAR = 200, CONTENT_X = 224, PAD = 24, HEADER_H = 84;
	private static final float NAV_Y = 92, NAV_X = 14, NAV_GAP = 2, SECTION_GAP = 30, SEARCH_W = 220;
	private static final long BANNER_MS = 3500;

	enum Nav { MODULES, PROFILES, FRIENDS, MODS, CLIENT }

	private record NavItem(Nav nav, Category category, String label, Icons.Kind icon) {}

	private static Category lastCategory;
	private static Nav lastNav = Nav.MODULES;

	private final Canvas canvas = new Canvas();
	private final List<NavItem> navItems = new ArrayList<>();
	private final ModulesPage modulesPage;
	private final ProfilesPage profilesPage = new ProfilesPage(this);
	private final FriendsPage friendsPage = new FriendsPage(this);
	private final ModsPage modsPage = new ModsPage(this);
	private final ClientPage clientPage = new ClientPage(this);
	private final TextField search = new TextField("Suchen", 32);
	private final Hovers hovers = new Hovers();
	private final Anim open = new Anim(0, 200);
	private final Spring openScale = new Spring(260, 20);
	private final Spring pillY = new Spring(380, 26);
	private final Spring pillH = new Spring(380, 26);
	private final Ripples ripples = new Ripples();
	private final long born = System.nanoTime();
	private final Anim pageFade = new Anim(1, 200);
	private final Anim bannerAnim = new Anim(0, 180);
	private Nav nav;
	private boolean closing;
	private String tooltip, banner = "";
	private long bannerUntil;
	private double mouseX, mouseY;
	private boolean dragging;
	private double dragX, dragY;
	private float offX, offY;

	public IconScreen() {
		super(Component.translatable("screen.icon.title"));
		for (Category c : Category.values())
			if (!Icon.modules().in(c).isEmpty()) navItems.add(new NavItem(Nav.MODULES, c, c.displayName(), Icons.of(c)));
		navItems.add(new NavItem(Nav.PROFILES, null, "Profile", Icons.Kind.PROFILES));
		navItems.add(new NavItem(Nav.FRIENDS, null, "Freunde", Icons.Kind.FRIENDS));
		navItems.add(new NavItem(Nav.MODS, null, "Mods", Icons.Kind.MODS));
		navItems.add(new NavItem(Nav.CLIENT, null, "Einstellungen", Icons.Kind.SETTINGS));
		Category first = navItems.getFirst().category();
		Category start = lastCategory != null && !Icon.modules().in(lastCategory).isEmpty() ? lastCategory : first;
		modulesPage = new ModulesPage(this, start);
		nav = lastNav;
		search.h = 30;
		search.hint = "Strg+F";
		search.icon = Icons.Kind.SEARCH;
		search.onChange(this::onSearch);
		offX = Icon.client().windowX();
		offY = Icon.client().windowY();
		open.set(1);
		openScale.snap(0.92f);
		openScale.set(1);
		String problem = Icon.config().takeProblem();
		if (problem != null) showBanner(problem);
	}

	void setTooltip(String text) {
		if (text != null && !text.isEmpty()) tooltip = text;
	}

	/** Klick-Welle in einem Feld (Design-Koordinaten). */
	void ripple(double x, double y, float bx, float by, float bw, float bh) { ripples.add(x, y, bx, by, bw, bh); }

	void showBanner(String text) {
		banner = text;
		bannerUntil = System.currentTimeMillis() + BANNER_MS;
	}

	private Page page() {
		return switch (nav) {
			case MODULES -> modulesPage;
			case PROFILES -> profilesPage;
			case FRIENDS -> friendsPage;
			case MODS -> modsPage;
			case CLIENT -> clientPage;
		};
	}

	private void go(Nav n, Category c) {
		boolean changed = n != nav || (c != null && c != modulesPage.category());
		if (!changed) return;
		nav = n;
		if (c != null) modulesPage.setCategory(c);
		if (!search.text().isEmpty() && n != Nav.MODS && n != Nav.CLIENT) search.clear();
		page().search(search.text());
		pageFade.snap(0);
		pageFade.set(1);
	}

	private void onSearch(String q) {
		if (nav != Nav.MODS && nav != Nav.CLIENT && nav != Nav.MODULES && !q.isEmpty()) go(Nav.MODULES, null);
		page().search(q);
	}

	// --- Layout ---

	private void layout() {
		var win = minecraft.getWindow();
		int gs = win.getGuiScale();
		int step = UiScale.step((int) W, (int) H);
		float s = Fonts.STEPS[step];
		float pw = win.getWidth(), ph = win.getHeight();
		float maxX = Math.max(0, (pw - W * s) / 2 - 8), maxY = Math.max(0, (ph - H * s) / 2 - 8);
		offX = Math.max(-maxX / s, Math.min(maxX / s, offX));
		offY = Math.max(-maxY / s, Math.min(maxY / s, offY));
		float px = (pw - W * s) / 2 + offX * s, py = (ph - H * s) / 2 + offY * s;
		canvas.layout(step, px / gs, py / gs);
	}

	@Override protected void init() {
		layout();
	}

	/** Design-Koordinaten in GUI-Koordinaten (fuer Spieltests). */
	public double guiX(double x) { return canvas.fromX(x); }
	public double guiY(double y) { return canvas.fromY(y); }

	/** Mitte eines Eintrags der Seitenleiste (Design-Koordinaten), fuer Spieltests. */
	public float[] navCenter(String label) {
		for (int i = 0; i < navItems.size(); i++)
			if (navItems.get(i).label().equals(label)) return new float[] {SIDEBAR / 2, navTop(i) + navH() / 2};
		return null;
	}

	/** Mitte einer Modul-Karte (Design-Koordinaten) oder null, fuer Spieltests. */
	public float[] cardCenter(String moduleId) { return modulesPage.cardCenter(moduleId); }

	/** Erste Mod mit Einstellungen: {id, x, y} in Design-Koordinaten, fuer Spieltests. */
	public Object[] firstConfigurableMod() { return nav == Nav.MODS ? modsPage.firstConfigurable() : null; }

	/** Mitte einer Farbvorlage (Design-Koordinaten), fuer Spieltests. */
	public float[] presetCenter(String name) {
		for (var p : ClientSettings.Preset.values()) if (p.displayName().equals(name)) return clientPage.presetCenter(p);
		return null;
	}

	public boolean isClosing() { return closing; }

	/** Hoehe eines Eintrags; schrumpft, falls viele Kategorien nicht anders passen. */
	private float navH() {
		float avail = H - 64 - NAV_Y - SECTION_GAP;
		return Math.min(30, avail / navItems.size() - NAV_GAP);
	}

	private float navTop(int i) {
		float sep = 0;
		for (int j = 0; j < i; j++) if (navItems.get(j).nav() == Nav.MODULES && navItems.get(j + 1).nav() != Nav.MODULES) sep = SECTION_GAP;
		return NAV_Y + i * (navH() + NAV_GAP) + sep;
	}

	private int activeNav() {
		for (int i = 0; i < navItems.size(); i++) {
			NavItem n = navItems.get(i);
			if (n.nav() == nav && (nav != Nav.MODULES || n.category() == modulesPage.category())) return i;
		}
		return -1;
	}

	// --- Zeichnen ---

	@Override public void renderBackground(GuiGraphics g, int mx, int my, float delta) {
		if (minecraft.level == null) {
			super.renderBackground(g, mx, my, delta);
			return;
		}
		float o = open.get();
		if (Theme.glass() == ClientSettings.Glass.FULL && o > 0.3f) {
			try {
				renderBlurredBackground(g);
			} catch (IllegalStateException e) {
				// Eine andere Mod hat in diesem Bild schon weichgezeichnet: dann ohne Unschaerfe.
			}
		}
		g.fillGradient(0, 0, width, height, Theme.alpha(0xFF05040A, 0.30f * o), Theme.alpha(0xFF05040A, 0.55f * o));
	}

	@Override public void render(GuiGraphics g, int mouseXi, int mouseYi, float delta) {
		super.render(g, mouseXi, mouseYi, delta);
		layout();
		float o = open.get();
		if (closing && o <= 0.001f) {
			finishClose();
			return;
		}
		tooltip = null;
		double mx = canvas.toX(mouseXi), my = canvas.toY(mouseYi);
		this.mouseX = mx;
		this.mouseY = my;

		// Einblenden: Deckkraft und Feder-Skalierung um die Fenstermitte
		if (closing) openScale.set(0.95f);
		float sc = openScale.get();
		float cx = (float) canvas.fromX(W / 2), cy = (float) canvas.fromY(H / 2);
		g.pose().pushMatrix();
		g.pose().translate(cx, cy);
		g.pose().scale(sc, sc);
		g.pose().translate(-cx, -cy);
		canvas.begin(g);
		canvas.alpha = o;
		if (Theme.aurora() && Theme.glass() != ClientSettings.Glass.OFF) aurora(canvas);
		frame(canvas);
		sidebar(canvas, mx, my);
		header(canvas, mx, my);
		float pf = pageFade.get();
		canvas.alpha = o * pf;
		g.pose().pushMatrix();
		g.pose().translate(0, (1 - pf) * 8);
		page().render(canvas, CONTENT_X, HEADER_H, W - CONTENT_X - PAD, H - HEADER_H - PAD, mx, my - (1 - pf) * 8);
		g.pose().popMatrix();
		canvas.alpha = o;
		ripples.render(canvas);
		banner(canvas);
		if (tooltip != null && !dragging) tooltip(canvas, mx, my);
		canvas.end();
		g.pose().popMatrix();
	}

	/** Zwei weiche Farbflecken hinter dem Glas, die langsam wandern. */
	private void aurora(Canvas c) {
		float t = Anim.reduced() ? 0 : (System.nanoTime() - born) / 1e9f;
		float r = 230;
		float ax = W * 0.12f + (float) Math.sin(t * 0.21) * 70, ay = H * 0.18f + (float) Math.cos(t * 0.17) * 50;
		float bx = W * 0.88f + (float) Math.cos(t * 0.19) * 70, by = H * 0.86f + (float) Math.sin(t * 0.23) * 50;
		c.shadow(ax - r, ay - r, 2 * r, 2 * r, r, r * 0.9f, Theme.alpha(Theme.accentA(), 0.30f));
		c.shadow(bx - r, by - r, 2 * r, 2 * r, r, r * 0.9f, Theme.alpha(Theme.accentB(), 0.24f));
	}

	private void frame(Canvas c) {
		ClientSettings.Glass glass = Theme.glass();
		c.shadow(0, 16, W, H, Theme.R_WINDOW + 4, 48, 0x99000000);
		c.rect(0, 0, W, H, Theme.R_WINDOW + 4, Theme.alpha(Theme.tint(), Theme.windowAlpha()));
		if (glass != ClientSettings.Glass.OFF) {
			// Flüssiges Glas: Glanz oben, Lichtkante oben hell und unten schwach, innere zweite Kante
			c.gradientV(0, 0, W, 140, Theme.R_WINDOW + 4, 0x12FFFFFF, 0x00FFFFFF);
			c.corners(0, 0, W, H, Theme.R_WINDOW + 4, Theme.alpha(Theme.accentA(), 0.06f), 0x00000000, Theme.alpha(Theme.accentB(), 0.05f), 0x00000000);
			c.borderGradientV(0, 0, W, H, Theme.R_WINDOW + 4, 1, 0x59FFFFFF, 0x0FFFFFFF);
			c.borderGradientV(1, 1, W - 2, H - 2, Theme.R_WINDOW + 3, 1, 0x0FFFFFFF, 0x00FFFFFF);
		} else {
			c.border(0, 0, W, H, Theme.R_WINDOW + 4, 1, Theme.LINE);
		}
		c.gradientV(SIDEBAR, 24, 1, H - 48, 0, 0x00FFFFFF, 0x14FFFFFF);
		c.gradientV(SIDEBAR, H / 2, 1, H / 2 - 24, 0, 0x14FFFFFF, 0x00FFFFFF);
	}

	private void sidebar(Canvas c, double mx, double my) {
		// Logo: leuchtende Kugel + Name
		c.shadow(22, 24, 22, 22, 11, 12, Theme.alpha(Theme.accentA(), 0.6f));
		c.gradientV(22, 24, 22, 22, 11, Theme.accentA(), Theme.accentB());
		c.gradientV(25, 26, 16, 9, 5, 0x66FFFFFF, 0x00FFFFFF);
		c.text("Icon", 54, 24, Fonts.TITLE, Theme.TEXT);
		c.text("PvP-Training", 54, 40, Fonts.SMALL, Theme.FAINT);

		float nh = navH();
		int firstPage = -1;
		for (int i = 0; i < navItems.size(); i++) if (navItems.get(i).nav() != Nav.MODULES) { firstPage = i; break; }
		c.text("MODULE", NAV_X + 10, NAV_Y - 18, Fonts.SMALL, Theme.FAINT);
		if (firstPage >= 0) c.text("ALLGEMEIN", NAV_X + 10, navTop(firstPage) - 18, Fonts.SMALL, Theme.FAINT);

		// Flüssige Glas-Pille: gleitet per Feder und dehnt sich in der Bewegung
		int active = activeNav();
		if (active >= 0) {
			pillY.set(navTop(active));
			pillH.set(nh);
			float py = pillY.get();
			float stretch = Math.min(14, Math.abs(pillY.velocity()) * 0.02f);
			float ph = nh + stretch, pyc = py - stretch / 2;
			float pw = SIDEBAR - 2 * NAV_X;
			c.shadow(NAV_X, pyc + 2, pw, ph, 12, 14, Theme.alpha(Theme.accentA(), 0.28f));
			c.gradientH(NAV_X, pyc, pw, ph, 12, Theme.alpha(Theme.accentA(), 0.30f), Theme.alpha(Theme.accentB(), 0.12f));
			c.gradientV(NAV_X, pyc, pw, ph, 12, 0x1AFFFFFF, 0x03FFFFFF);
			c.borderGradientV(NAV_X, pyc, pw, ph, 12, 1, 0x4DFFFFFF, 0x0DFFFFFF);
		}
		for (int i = 0; i < navItems.size(); i++) {
			NavItem n = navItems.get(i);
			float y = navTop(i);
			boolean hover = Controls.in(mx, my, NAV_X, y, SIDEBAR - 2 * NAV_X, nh) && !dragging;
			float hv = hovers.get(n, hover);
			if (hv > 0.01f && i != active) c.rect(NAV_X, y, SIDEBAR - 2 * NAV_X, nh, 12, Theme.alpha(0x0DFFFFFF, hv));
			int col = i == active ? Theme.TEXT : Theme.mix(Theme.MUTED, Theme.TEXT, hv);
			Icons.draw(c, n.icon(), NAV_X + 12 + 2 * hv, y + (nh - 16) / 2, 16, col);
			c.text(n.label(), NAV_X + 40 + 2 * hv, y + (nh - Fonts.BODY.lineHeight()) / 2, Fonts.BODY, col);
		}

		// Fuss: aktives Profil und Panik-Taste
		float fy = H - 56;
		Controls.glass(c, NAV_X, fy, SIDEBAR - 2 * NAV_X, 40, 12, 0);
		c.rect(NAV_X + 12, fy + 16, 8, 8, 4, Theme.SUCCESS);
		c.text(c.fit(Icon.config().active(), SIDEBAR - 2 * NAV_X - 40, Fonts.LABEL), NAV_X + 28, fy + 7, Fonts.LABEL, Theme.TEXT);
		String panic = "Alles aus: " + Keybinds.panic.getTranslatedKeyMessage().getString();
		c.text(c.fit(panic, SIDEBAR - 2 * NAV_X - 40, Fonts.SMALL), NAV_X + 28, fy + 21, Fonts.SMALL, Theme.FAINT);
	}

	private String title() {
		if (nav == Nav.MODULES && modulesPage.searching()) return "Suche";
		return switch (nav) {
			case MODULES -> modulesPage.category().displayName();
			case PROFILES -> "Profile";
			case FRIENDS -> "Freunde";
			case MODS -> "Mods";
			case CLIENT -> "Einstellungen";
		};
	}

	private void header(Canvas c, double mx, double my) {
		c.text(title(), CONTENT_X, 24, Fonts.HEAD, Theme.TEXT);
		float subW = W - CONTENT_X - PAD - SEARCH_W - 16;
		c.text(c.fit(page().subtitle(), subW, Fonts.SMALL), CONTENT_X, 50, Fonts.SMALL, Theme.MUTED);
		search.x = W - PAD - SEARCH_W;
		search.y = 26;
		search.w = SEARCH_W;
		search.render(c, mx, my);
	}

	private void banner(Canvas c) {
		boolean show = System.currentTimeMillis() < bannerUntil;
		bannerAnim.set(show ? 1 : 0);
		float b = bannerAnim.get();
		if (b <= 0.01f || banner.isEmpty()) return;
		float old = c.alpha;
		c.alpha = old * b;
		float bw = Math.min(c.width(banner, Fonts.BODY) + 32, W - CONTENT_X - 2 * PAD);
		float bx = CONTENT_X + (W - CONTENT_X - PAD - bw) / 2, by = H - 52 + (1 - b) * 8;
		c.shadow(bx, by + 4, bw, 32, 16, 16, 0x80000000);
		c.rect(bx, by, bw, 32, 16, 0xF0211A30);
		c.border(bx, by, bw, 32, 16, 1, Theme.alpha(Theme.accentA(), 0.5f));
		c.textCenter(c.fit(banner, bw - 24, Fonts.BODY), bx + bw / 2, by + (32 - Fonts.BODY.lineHeight()) / 2, Fonts.BODY, Theme.TEXT);
		c.alpha = old;
	}

	private void tooltip(Canvas c, double mx, double my) {
		float maxW = 260, pad = 10;
		float tw = Math.min(maxW, c.width(tooltip, Fonts.SMALL) + 1);
		float th = c.wrapLines(tooltip, tw, Fonts.SMALL, 6) * Fonts.SMALL.lineHeight();
		float x = (float) mx + 14, y = (float) my + 12;
		if (x + tw + 2 * pad > W) x = (float) mx - tw - 2 * pad - 8;
		if (y + th + 2 * pad > H) y = H - th - 2 * pad;
		c.shadow(x, y + 3, tw + 2 * pad, th + 2 * pad, 10, 12, 0x90000000);
		c.rect(x, y, tw + 2 * pad, th + 2 * pad, 10, 0xF516111F);
		c.border(x, y, tw + 2 * pad, th + 2 * pad, 10, 1, 0x1FFFFFFF);
		c.wrap(tooltip, x + pad, y + pad, tw, Fonts.SMALL, Theme.TEXT, 6);
	}

	// --- Eingabe ---

	private long lastHeaderClick;

	@Override public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
		if (closing) return true;
		double mx = canvas.toX(e.x()), my = canvas.toY(e.y());
		Page p = page();
		if (p.capturesKeys() && !(p instanceof ProfilesPage) && !(p instanceof FriendsPage)) return p.mouseClicked(mx, my, e.button());
		if (search.mouseClicked(mx, my)) return true;
		if (e.button() == 0) {
			for (int i = 0; i < navItems.size(); i++) {
				if (Controls.in(mx, my, NAV_X, navTop(i), SIDEBAR - 2 * NAV_X, navH())) {
					NavItem n = navItems.get(i);
					ripple(mx, my, NAV_X, navTop(i), SIDEBAR - 2 * NAV_X, navH());
					go(n.nav(), n.category());
					return true;
				}
			}
			if (Controls.in(mx, my, 0, 0, search.x, 64) && !(mx < SIDEBAR && my > 60)) {
				long now = System.currentTimeMillis();
				if (now - lastHeaderClick < 300) {
					offX = offY = 0;
					Icon.client().setWindowOffset(0, 0);
					lastHeaderClick = 0;
					return true;
				}
				lastHeaderClick = now;
				dragging = true;
				dragX = e.x();
				dragY = e.y();
				return true;
			}
		}
		if (p.mouseClicked(mx, my, e.button())) return true;
		return super.mouseClicked(e, doubleClick);
	}

	@Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
		if (dragging) {
			int gs = minecraft.getWindow().getGuiScale();
			float s = canvas.scale;
			offX += (float) ((e.x() - dragX) * gs / s);
			offY += (float) ((e.y() - dragY) * gs / s);
			dragX = e.x();
			dragY = e.y();
			layout();
			return true;
		}
		return page().mouseDragged(canvas.toX(e.x()), canvas.toY(e.y())) || super.mouseDragged(e, dx, dy);
	}

	@Override public boolean mouseReleased(MouseButtonEvent e) {
		if (dragging) {
			dragging = false;
			Icon.client().setWindowOffset(offX, offY);
			return true;
		}
		page().mouseReleased();
		return super.mouseReleased(e);
	}

	@Override public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		return page().mouseScrolled(canvas.toX(mx), canvas.toY(my), sy);
	}

	@Override public boolean keyPressed(KeyEvent e) {
		if (closing) return true;
		if (search.focused()) {
			if (e.key() == GLFW.GLFW_KEY_ENTER || e.key() == GLFW.GLFW_KEY_KP_ENTER) {
				search.setFocused(false);
				return true;
			}
			return search.keyPressed(e);
		}
		Page p = page();
		if (p.capturesKeys()) return p.keyPressed(e);
		if (e.key() == GLFW.GLFW_KEY_F && ctrlDown(e)) {
			search.setFocused(true);
			return true;
		}
		if (Keybinds.openMenu.matches(e)) {
			onClose();
			return true;
		}
		if (p.keyPressed(e)) return true;
		if (e.key() == GLFW.GLFW_KEY_ESCAPE && !search.text().isEmpty()) {
			search.clear();
			return true;
		}
		return super.keyPressed(e);
	}

	private boolean ctrlDown(KeyEvent e) {
		var w = minecraft.getWindow();
		return e.hasControlDown() || com.mojang.blaze3d.platform.InputConstants.isKeyDown(w, GLFW.GLFW_KEY_LEFT_CONTROL)
				|| com.mojang.blaze3d.platform.InputConstants.isKeyDown(w, GLFW.GLFW_KEY_RIGHT_CONTROL);
	}

	@Override public boolean charTyped(CharacterEvent e) {
		if (search.focused()) return search.charTyped(e);
		return page().charTyped(e) || super.charTyped(e);
	}

	@Override public void onClose() {
		if (closing) return;
		closing = true;
		open.set(0);
		if (Anim.reduced()) finishClose();
	}

	private void finishClose() {
		super.onClose();
	}

	@Override public void removed() {
		lastCategory = modulesPage.category();
		lastNav = nav;
		modulesPage.mouseReleased();
		Icon.config().save();
		Icon.client().saveIfDirty();
	}

	@Override public boolean isPauseScreen() { return false; }
}
