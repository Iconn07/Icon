package dev.icon.gui;

import dev.icon.config.ClientSettings;
import dev.icon.core.Icon;
import dev.icon.core.Keybinds;
import dev.icon.module.Category;
import dev.icon.module.Module;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * Hauptfenster, 860 x 520 Design-Einheiten: ruhige dunkle Flaeche, Seitenleiste links, Seite rechts.
 * Laesst sich an der Kopfzeile verschieben; Doppelklick dort setzt die Position zurueck.
 */
public final class IconScreen extends Screen {
	static final float W = 860, H = 520, SIDEBAR = 200, CONTENT_X = 224, PAD = 24, HEADER_H = 88;
	private static final float NAV_X = 12, NAV_TOP = 74, NAV_GAP = 2, LABEL_H = 26, SEARCH_W = 220, FOOT_H = 52;
	private static final long BANNER_MS = 3500, TOOLTIP_DELAY_MS = 280;

	enum Nav { HOME, MODULES, PLAYER, PROFILES, FRIENDS, MODS, CLIENT }

	private record NavItem(Nav nav, Category category, String label, Icons.Kind icon) {}

	private static Category lastCategory;
	private static Nav lastNav = Nav.HOME;

	/** Gestaffeltes Einblenden der Karten (neu bei jedem Seitenwechsel). */
	final Enter enter = new Enter();

	private final Canvas canvas = new Canvas();
	private final List<NavItem> navItems = new ArrayList<>();
	private final float[] navYs;
	private float navH, moduleLabelY = -1, generalLabelY = -1;
	private final HomePage homePage = new HomePage(this);
	private final ModulesPage modulesPage;
	private final PlayerPage playerPage = new PlayerPage(this);
	private final ProfilesPage profilesPage = new ProfilesPage(this);
	private final FriendsPage friendsPage = new FriendsPage(this);
	private final ModsPage modsPage = new ModsPage(this);
	private final ClientPage clientPage = new ClientPage(this);
	private final TextField search = new TextField("Suchen", 32);
	private final Hovers hovers = new Hovers();
	private final Anim open = new Anim(0, 220);
	private final Spring openScale = new Spring(240, 22);
	private final Spring pillY = new Spring(380, 28);
	private final Ripples ripples = new Ripples();
	private final long born = System.nanoTime();
	private final Anim pageFade = new Anim(1, 180);
	private final Anim bannerAnim = new Anim(0, 180);
	private final Anim tooltipAnim = new Anim(0, 140);
	private final String version;
	private Nav nav;
	private boolean closing;
	private String tooltip, shownTooltip, banner = "";
	private long bannerUntil, tooltipSince;
	private boolean dragging;
	private double dragX, dragY;
	private float offX, offY;

	public IconScreen() {
		super(Component.translatable("screen.icon.title"));
		navItems.add(new NavItem(Nav.HOME, null, "Start", Icons.Kind.HOME));
		for (Category c : Category.values())
			if (!Icon.modules().in(c).isEmpty()) navItems.add(new NavItem(Nav.MODULES, c, c.displayName(), Icons.of(c)));
		navItems.add(new NavItem(Nav.PROFILES, null, "Profile", Icons.Kind.PROFILES));
		navItems.add(new NavItem(Nav.FRIENDS, null, "Freunde", Icons.Kind.FRIENDS));
		navItems.add(new NavItem(Nav.MODS, null, "Mods", Icons.Kind.MODS));
		navItems.add(new NavItem(Nav.CLIENT, null, "Einstellungen", Icons.Kind.SETTINGS));
		navYs = new float[navItems.size()];
		layoutNav();
		Category first = navItems.get(1).category();
		Category start = lastCategory != null && !Icon.modules().in(lastCategory).isEmpty() ? lastCategory : first;
		modulesPage = new ModulesPage(this, start);
		nav = lastNav;
		version = FabricLoader.getInstance().getModContainer(Icon.MOD_ID).map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("");
		search.h = 32;
		search.hint = "Strg+F";
		search.icon = Icons.Kind.SEARCH;
		search.onChange(this::onSearch);
		offX = Icon.client().windowX();
		offY = Icon.client().windowY();
		open.set(1);
		openScale.snap(0.96f);
		openScale.set(1);
		page().onShow();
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
			case HOME -> homePage;
			case MODULES -> modulesPage;
			case PLAYER -> playerPage;
			case PROFILES -> profilesPage;
			case FRIENDS -> friendsPage;
			case MODS -> modsPage;
			case CLIENT -> clientPage;
		};
	}

	/** Seite wechseln; {@code c} waehlt die Kategorie bei Modulen. */
	void go(Nav n, Category c) {
		boolean changed = n != nav || (c != null && c != modulesPage.category());
		if (!changed) return;
		nav = n;
		if (c != null) modulesPage.setCategory(c);
		if (!search.text().isEmpty() && n != Nav.MODS && n != Nav.CLIENT) search.clear();
		page().search(search.text());
		page().onShow();
		pageFade.snap(0);
		pageFade.set(1);
		enter.restart();
		Sounds.click(1f);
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

	/** Positionen der Seitenleiste: Start, Abschnitt "Module", Abschnitt "Allgemein". Schrumpft bei vielen Kategorien. */
	private void layoutNav() {
		int n = navItems.size();
		float bottom = H - FOOT_H - 24;
		navH = Math.min(30, (bottom - NAV_TOP - 2 * LABEL_H) / n - NAV_GAP);
		float y = NAV_TOP;
		for (int i = 0; i < n; i++) {
			Nav cur = navItems.get(i).nav(), prev = i > 0 ? navItems.get(i - 1).nav() : null;
			if (cur == Nav.MODULES && prev != Nav.MODULES) {
				moduleLabelY = y + 10;
				y += LABEL_H;
			} else if (cur != Nav.MODULES && prev == Nav.MODULES) {
				generalLabelY = y + 10;
				y += LABEL_H;
			}
			navYs[i] = y;
			y += navH + NAV_GAP;
		}
	}

	@Override protected void init() {
		layout();
	}

	/** Design-Koordinaten in GUI-Koordinaten (fuer Spieltests). */
	public double guiX(double x) { return canvas.fromX(x); }
	public double guiY(double y) { return canvas.fromY(y); }

	/** Mitte eines Eintrags der Seitenleiste (Design-Koordinaten), fuer Spieltests. "Statistik" ist die Spielerkarte unten. */
	public float[] navCenter(String label) {
		if (label.equals("Statistik")) return new float[] {SIDEBAR / 2, footY() + FOOT_H / 2};
		for (int i = 0; i < navItems.size(); i++)
			if (navItems.get(i).label().equals(label)) return new float[] {SIDEBAR / 2, navYs[i] + navH / 2};
		return null;
	}

	/** Mitte des Kopfes einer Modul-Karte (Design-Koordinaten) oder null, fuer Spieltests. */
	public float[] cardCenter(String moduleId) { return modulesPage.cardCenter(moduleId); }

	/** Aufgeklapptes Modul oder null, fuer Spieltests. */
	public String expandedModule() { return nav == Nav.MODULES ? modulesPage.expandedId() : null; }

	/** Erste Mod mit Einstellungen: {id, x, y} in Design-Koordinaten, fuer Spieltests. */
	public Object[] firstConfigurableMod() { return nav == Nav.MODS ? modsPage.firstConfigurable() : null; }

	/** Mitte eines Farbpunkts (Design-Koordinaten), fuer Spieltests. */
	public float[] presetCenter(String name) {
		for (var p : ClientSettings.Preset.values()) if (p.displayName().equals(name)) return clientPage.presetCenter(p);
		return null;
	}

	/** Mitte des Bedienelements einer Icon-Einstellung (Design-Koordinaten), fuer Spieltests. */
	public float[] clientControlCenter(String id) { return nav == Nav.CLIENT ? clientPage.controlCenter(id) : null; }

	public boolean isClosing() { return closing; }

	private float footY() { return H - FOOT_H - 14; }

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
		g.fillGradient(0, 0, width, height, Theme.alpha(0xFF05040A, 0.35f * o), Theme.alpha(0xFF05040A, 0.6f * o));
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

		// Einblenden: Deckkraft und Feder-Skalierung um die Fenstermitte
		if (closing) openScale.set(0.97f);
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
		Page p = page();
		canvas.alpha = o * pageFade.get();
		float ph = H - HEADER_H - PAD;
		if (p.staggered()) p.render(canvas, CONTENT_X, HEADER_H, W - CONTENT_X - PAD, ph, mx, my);
		else {
			enter.begin(canvas, 0);
			p.render(canvas, CONTENT_X, HEADER_H, W - CONTENT_X - PAD, ph, mx, my);
			enter.end(canvas);
		}
		canvas.alpha = o;
		ripples.render(canvas);
		banner(canvas);
		tooltip(canvas, mx, my);
		canvas.end();
		g.pose().popMatrix();
	}

	/** Zwei weiche Farbflecken hinter dem Glas, die langsam wandern (Einstellung "Leuchten"). */
	private void aurora(Canvas c) {
		float t = Anim.reduced() ? 0 : (System.nanoTime() - born) / 1e9f;
		float r = 230;
		float ax = W * 0.12f + (float) Math.sin(t * 0.21) * 70, ay = H * 0.18f + (float) Math.cos(t * 0.17) * 50;
		float bx = W * 0.88f + (float) Math.cos(t * 0.19) * 70, by = H * 0.86f + (float) Math.sin(t * 0.23) * 50;
		c.shadow(ax - r, ay - r, 2 * r, 2 * r, r, r * 0.9f, Theme.alpha(Theme.accentA(), 0.26f));
		c.shadow(bx - r, by - r, 2 * r, 2 * r, r, r * 0.9f, Theme.alpha(Theme.accentB(), 0.2f));
	}

	private void frame(Canvas c) {
		float r = Theme.R_WINDOW + 4;
		c.shadow(0, 18, W, H, r, 52, 0xA6000000);
		c.rect(0, 0, W, H, r, Theme.alpha(Theme.tint(), Theme.windowAlpha()));
		// Seitenleiste etwas dunkler, rechts gerade Kante
		c.scissor(0, 0, SIDEBAR, H);
		c.rect(0, 0, SIDEBAR + 2 * r, H, r, 0x1F000000);
		c.endScissor();
		c.rect(SIDEBAR, 0, 1, H, 0, 0x0FFFFFFF);
		if (Theme.glass() != ClientSettings.Glass.OFF) {
			c.gradientV(0, 0, W, 120, r, 0x0AFFFFFF, 0x00FFFFFF);
			c.borderGradientV(0, 0, W, H, r, 1, 0x40FFFFFF, 0x0DFFFFFF);
		} else {
			c.border(0, 0, W, H, r, 1, Theme.LINE);
		}
	}

	private void sidebar(Canvas c, double mx, double my) {
		// Logo: abgerundetes Quadrat mit "i" aus zwei Formen, daneben Name und Version
		float lx = 20, ly = 22, ls = 30;
		c.shadow(lx, ly + 3, ls, ls, 9, 12, Theme.alpha(Theme.accentA(), 0.45f));
		c.gradientV(lx, ly, ls, ls, 9, Theme.accentB(), Theme.accentA());
		c.gradientV(lx, ly, ls, ls / 2, 9, 0x2EFFFFFF, 0x00FFFFFF);
		int glyph = Theme.onAccent();
		c.rect(lx + ls / 2 - 2.5f, ly + 7, 5, 5, 2.5f, glyph);
		c.rect(lx + ls / 2 - 2.5f, ly + 14, 5, 10, 2.5f, glyph);
		c.text("Icon", lx + ls + 11, ly + 1, Fonts.TITLE, Theme.TEXT);
		c.text("Version " + version, lx + ls + 11, ly + 18, Fonts.SMALL, Theme.FAINT);

		if (moduleLabelY >= 0) c.caps("Module", NAV_X + 12, moduleLabelY, Theme.FAINT);
		if (generalLabelY >= 0) c.caps("Allgemein", NAV_X + 12, generalLabelY, Theme.FAINT);

		// Aktiver Eintrag: ruhige Pille mit Akzentstrich, gleitet per Feder
		int active = activeNav();
		float iw = SIDEBAR - 2 * NAV_X;
		if (active >= 0) {
			pillY.set(navYs[active]);
			float py = pillY.get();
			float stretch = Math.min(12, Math.abs(pillY.velocity()) * 0.02f);
			float ph = navH + stretch, pyc = py - stretch / 2;
			c.rect(NAV_X, pyc, iw, ph, 10, 0x14FFFFFF);
			c.borderGradientV(NAV_X, pyc, iw, ph, 10, 1, 0x1AFFFFFF, 0x05FFFFFF);
			c.gradientV(NAV_X + 1, pyc + ph / 2 - 7, 3, 14, 1.5f, Theme.accentB(), Theme.accentA());
		}
		for (int i = 0; i < navItems.size(); i++) {
			NavItem n = navItems.get(i);
			float y = navYs[i];
			boolean hover = Controls.in(mx, my, NAV_X, y, iw, navH) && !dragging;
			float hv = hovers.get(n, hover);
			boolean act = i == active;
			if (hv > 0.01f && !act) c.rect(NAV_X, y, iw, navH, 10, Theme.alpha(0x0AFFFFFF, hv));
			int col = act ? Theme.TEXT : Theme.mix(Theme.MUTED, Theme.TEXT, hv);
			int iconCol = act ? Theme.mix(Theme.accentB(), Theme.TEXT, 0.25f) : col;
			float ix = NAV_X + 12 + (act ? 0 : 2 * hv);
			Icons.draw(c, n.icon(), ix, y + (navH - 16) / 2, 16, iconCol);
			c.text(n.label(), ix + 26, y + (navH - Fonts.BODY.lineHeight()) / 2, Fonts.BODY, col);
			if (n.nav() == Nav.MODULES) {
				int on = 0;
				for (Module m : Icon.modules().in(n.category())) if (m.isEnabled()) on++;
				if (on > 0) c.textRight(String.valueOf(on), NAV_X + iw - 12, y + (navH - Fonts.SMALL.lineHeight()) / 2, Fonts.SMALL, act ? Theme.MUTED : Theme.FAINT);
			}
		}

		// Fuss: eigener Spieler, Klick oeffnet die Statistik
		float fy = footY();
		boolean fh = Controls.in(mx, my, NAV_X, fy, iw, FOOT_H) && !dragging;
		float fv = hovers.get("foot", fh);
		Controls.glass(c, NAV_X, fy, iw, FOOT_H, 12, fv);
		if (nav == Nav.PLAYER) c.border(NAV_X, fy, iw, FOOT_H, 12, 1, Theme.alpha(Theme.accentA(), 0.6f));
		float hs = 30, hy = fy + (FOOT_H - hs) / 2;
		Heads.drawSelf(c, NAV_X + 11, hy, hs);
		c.rect(NAV_X + 11 + hs - 8, hy + hs - 8, 11, 11, 5.5f, 0xFF121214);
		c.rect(NAV_X + 11 + hs - 6, hy + hs - 6, 7, 7, 3.5f, Theme.SUCCESS);
		float tx = NAV_X + 11 + hs + 11;
		c.text(c.fit(Heads.selfName(), iw - (tx - NAV_X) - 24, Fonts.LABEL), tx, fy + 11, Fonts.LABEL, Theme.TEXT);
		c.text("Statistik ansehen", tx, fy + 28, Fonts.SMALL, Theme.mix(Theme.FAINT, Theme.MUTED, fv));
		Controls.arrow(c, NAV_X + iw - 14 + 2 * fv, fy + FOOT_H / 2, 1, Theme.mix(Theme.FAINT, Theme.TEXT, fv));
	}

	private String title() {
		if (nav == Nav.MODULES && modulesPage.searching()) return "Suche";
		String t = page().title();
		if (t != null) return t;
		return switch (nav) {
			case MODULES -> modulesPage.category().displayName();
			case PROFILES -> "Profile";
			case FRIENDS -> "Freunde";
			case MODS -> "Mods";
			case CLIENT -> "Einstellungen";
			default -> "";
		};
	}

	private void header(Canvas c, double mx, double my) {
		float old = c.alpha;
		c.alpha = old * pageFade.get();
		float shift = (1 - pageFade.get()) * 6;
		float maxW = W - CONTENT_X - PAD - SEARCH_W - 20;
		c.text(c.fit(title(), maxW, Fonts.HERO), CONTENT_X, 22 + shift, Fonts.HERO, Theme.TEXT);
		c.text(c.fit(page().subtitle(), maxW, Fonts.SMALL), CONTENT_X, 53 + shift, Fonts.SMALL, Theme.MUTED);
		c.alpha = old;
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
		float bw = Math.min(c.width(banner, Fonts.BODY) + 40, W - CONTENT_X - 2 * PAD);
		float bx = CONTENT_X + (W - CONTENT_X - PAD - bw) / 2, by = H - 54 + (1 - b) * 10;
		c.shadow(bx, by + 5, bw, 34, 17, 18, 0x99000000);
		c.rect(bx, by, bw, 34, 17, Theme.mix(Theme.tint(), 0xFF2A2A30, 0.6f));
		c.border(bx, by, bw, 34, 17, 1, 0x26FFFFFF);
		c.rect(bx + 14, by + 14, 6, 6, 3, Theme.accentA());
		c.text(c.fit(banner, bw - 44, Fonts.BODY), bx + 28, by + (34 - Fonts.BODY.lineHeight()) / 2, Fonts.BODY, Theme.TEXT);
		c.alpha = old;
	}

	/** Tooltip erscheint nach kurzer Verzoegerung und blendet weich ein. */
	private void tooltip(Canvas c, double mx, double my) {
		long now = System.currentTimeMillis();
		if (tooltip == null || dragging) {
			shownTooltip = null;
			tooltipAnim.snap(0);
			return;
		}
		if (!tooltip.equals(shownTooltip)) {
			shownTooltip = tooltip;
			tooltipSince = now;
			tooltipAnim.snap(0);
		}
		if (now - tooltipSince < TOOLTIP_DELAY_MS && !Anim.reduced()) return;
		tooltipAnim.set(1);
		float a = tooltipAnim.get();
		float old = c.alpha;
		c.alpha = old * a;
		float maxW = 260, pad = 10;
		float tw = Math.min(maxW, c.width(tooltip, Fonts.SMALL) + 1);
		float th = c.wrapLines(tooltip, tw, Fonts.SMALL, 6) * Fonts.SMALL.lineHeight();
		float x = (float) mx + 14, y = (float) my + 14 + (1 - a) * 4;
		if (x + tw + 2 * pad > W) x = (float) mx - tw - 2 * pad - 8;
		if (y + th + 2 * pad > H) y = H - th - 2 * pad;
		c.shadow(x, y + 4, tw + 2 * pad, th + 2 * pad, 10, 14, 0x99000000);
		c.rect(x, y, tw + 2 * pad, th + 2 * pad, 10, Theme.mix(Theme.tint(), 0xFF26262C, 0.7f));
		c.border(x, y, tw + 2 * pad, th + 2 * pad, 10, 1, 0x1FFFFFFF);
		c.wrap(tooltip, x + pad, y + pad, tw, Fonts.SMALL, Theme.TEXT, 6);
		c.alpha = old;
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
			float iw = SIDEBAR - 2 * NAV_X;
			for (int i = 0; i < navItems.size(); i++) {
				if (Controls.in(mx, my, NAV_X, navYs[i], iw, navH)) {
					NavItem n = navItems.get(i);
					ripple(mx, my, NAV_X, navYs[i], iw, navH);
					go(n.nav(), n.category());
					return true;
				}
			}
			if (Controls.in(mx, my, NAV_X, footY(), iw, FOOT_H)) {
				ripple(mx, my, NAV_X, footY(), iw, FOOT_H);
				go(Nav.PLAYER, null);
				return true;
			}
			if (Controls.in(mx, my, CONTENT_X - 24, 0, search.x - CONTENT_X + 20, HEADER_H - 16) || Controls.in(mx, my, 0, 0, SIDEBAR, 64)) {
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
