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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

/**
 * Hauptfenster, 860 x 520 Design-Einheiten. Glas-Rahmen, Seitenleiste links, Seite rechts.
 * Laesst sich an der Kopfzeile verschieben; Doppelklick dort setzt die Position zurueck.
 */
public final class IconScreen extends Screen {
	static final float W = 860, H = 520, SIDEBAR = 196, CONTENT_X = 220, PAD = 24, HEADER_H = 76;
	private static final float NAV_Y = 60, NAV_H = 28, NAV_GAP = 2, SEARCH_W = 210;
	private static final long BANNER_MS = 3500;

	enum Nav { MODULES, PROFILES, FRIENDS, MODS, CLIENT }

	private record NavItem(Nav nav, Category category, String label, ItemStack icon) {}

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
	private final Anim open = new Anim(0, 220);
	private final Anim pageFade = new Anim(1, 200);
	private final Anim navY = new Anim(-1, 200);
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
			if (!Icon.modules().in(c).isEmpty()) navItems.add(new NavItem(Nav.MODULES, c, c.displayName(), new ItemStack(icon(c))));
		navItems.add(new NavItem(Nav.PROFILES, null, "Profile", new ItemStack(Items.WRITABLE_BOOK)));
		navItems.add(new NavItem(Nav.FRIENDS, null, "Freunde", new ItemStack(Items.PLAYER_HEAD)));
		navItems.add(new NavItem(Nav.MODS, null, "Mods", new ItemStack(Items.CRAFTING_TABLE)));
		navItems.add(new NavItem(Nav.CLIENT, null, "Einstellungen", new ItemStack(Items.COMPARATOR)));
		Category first = navItems.getFirst().category();
		Category start = lastCategory != null && !Icon.modules().in(lastCategory).isEmpty() ? lastCategory : first;
		modulesPage = new ModulesPage(this, start);
		nav = lastNav;
		search.h = 30;
		search.hint = "Strg+F";
		search.onChange(this::onSearch);
		offX = Icon.client().windowX();
		offY = Icon.client().windowY();
		open.set(1);
		String problem = Icon.config().takeProblem();
		if (problem != null) showBanner(problem);
	}

	private static Item icon(Category c) {
		return switch (c) {
			case MACE -> Items.MACE;
			case ELYTRA -> Items.ELYTRA;
			case TOTEM -> Items.TOTEM_OF_UNDYING;
			case SPEAR -> Items.IRON_SPEAR;
			case COMBAT -> Items.DIAMOND_SWORD;
			case CRYSTAL -> Items.END_CRYSTAL;
			case MOVEMENT -> Items.FEATHER;
			case RENDER -> Items.ENDER_EYE;
			case COSMETIC -> Items.PINK_DYE;
			case HUD -> Items.COMPASS;
		};
	}

	void setTooltip(String text) {
		if (text != null && !text.isEmpty()) tooltip = text;
	}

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
			if (navItems.get(i).label().equals(label)) return new float[] {SIDEBAR / 2, navTop(i) + NAV_H / 2};
		return null;
	}

	/** Mitte einer Modul-Karte (Design-Koordinaten) oder null, fuer Spieltests. */
	public float[] cardCenter(String moduleId) { return modulesPage.cardCenter(moduleId); }

	/** Erste Mod mit Einstellungen: {id, x, y} in Design-Koordinaten, fuer Spieltests. */
	public Object[] firstConfigurableMod() { return nav == Nav.MODS ? modsPage.firstConfigurable() : null; }

	public boolean isClosing() { return closing; }

	private float navTop(int i) {
		float sep = 0;
		for (int j = 0; j < i; j++) if (navItems.get(j).nav() == Nav.MODULES && navItems.get(j + 1).nav() != Nav.MODULES) sep = 17;
		return NAV_Y + i * (NAV_H + NAV_GAP) + sep;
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
		if (Theme.glass() == ClientSettings.Glass.FULL && o > 0.5f) {
			try {
				renderBlurredBackground(g);
			} catch (IllegalStateException e) {
				// Eine andere Mod hat in diesem Bild schon weichgezeichnet: dann ohne Unschaerfe.
			}
		}
		g.fillGradient(0, 0, width, height, Theme.alpha(0xFF07050C, 0.35f * o), Theme.alpha(0xFF07050C, 0.55f * o));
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

		// Einblenden: Deckkraft und Groesse 96 % -> 100 % um die Fenstermitte
		float sc = 0.96f + 0.04f * o;
		float cx = (float) canvas.fromX(W / 2), cy = (float) canvas.fromY(H / 2);
		g.pose().pushMatrix();
		g.pose().translate(cx, cy);
		g.pose().scale(sc, sc);
		g.pose().translate(-cx, -cy);
		canvas.begin(g);
		canvas.alpha = o;
		frame(canvas);
		sidebar(canvas, mx, my);
		header(canvas, mx, my);
		float pf = pageFade.get();
		canvas.alpha = o * pf;
		g.pose().pushMatrix();
		g.pose().translate(0, (1 - pf) * 6);
		page().render(canvas, CONTENT_X, HEADER_H, W - CONTENT_X - PAD, H - HEADER_H - PAD, mx, my - (1 - pf) * 6);
		g.pose().popMatrix();
		canvas.alpha = o;
		banner(canvas);
		if (tooltip != null && !dragging) tooltip(canvas, mx, my);
		canvas.end();
		g.pose().popMatrix();
	}

	private void frame(Canvas c) {
		ClientSettings.Glass glass = Theme.glass();
		float bgAlpha = switch (glass) {
			case FULL -> 0.72f;
			case REDUCED -> 0.88f;
			case OFF -> 0.97f;
		};
		c.shadow(0, 10, W, H, Theme.R_WINDOW, 40, 0x90000000);
		c.rect(0, 0, W, H, Theme.R_WINDOW, Theme.alpha(Theme.BG, bgAlpha));
		if (glass != ClientSettings.Glass.OFF) {
			// Lichtkante: oben hell, unten schwach, dazu ein Hauch Akzent
			c.corners(0, 0, W, H, Theme.R_WINDOW, Theme.alpha(Theme.accentA(), 0.07f), Theme.alpha(Theme.accentB(), 0.03f), 0x00000000, Theme.alpha(Theme.accentA(), 0.03f));
			c.gradientV(0, 0, W, 90, Theme.R_WINDOW, 0x0EFFFFFF, 0x00FFFFFF);
			c.borderGradientV(0, 0, W, H, Theme.R_WINDOW, 1, 0x40FFFFFF, 0x0DFFFFFF);
		} else {
			c.border(0, 0, W, H, Theme.R_WINDOW, 1, Theme.LINE);
		}
		// Seitenleiste als schwebende Flaeche
		c.rect(8, 8, SIDEBAR - 16, H - 16, 12, 0x08FFFFFF);
	}

	private void sidebar(Canvas c, double mx, double my) {
		// Logo: Verlaufs-Punkt + Name
		c.shadow(22, 22, 18, 18, 9, 8, Theme.alpha(Theme.accentA(), 0.5f));
		c.gradientV(22, 22, 18, 18, 9, Theme.accentA(), Theme.accentB());
		c.rect(28, 28, 6, 6, 3, 0xE6FFFFFF);
		c.text("Icon", 48, 23, Fonts.TITLE, Theme.TEXT);

		int active = activeNav();
		if (active >= 0) {
			float target = navTop(active);
			if (navY.target() == -1) navY.snap(target);
			navY.set(target);
			float ay = navY.get();
			c.gradientH(16, ay, SIDEBAR - 32, NAV_H, Theme.R_CONTROL, Theme.alpha(Theme.accentA(), 0.24f), Theme.alpha(Theme.accentB(), 0.10f));
			c.rect(16, ay + 7, 3, NAV_H - 14, 1.5f, Theme.accentB());
		}
		for (int i = 0; i < navItems.size(); i++) {
			NavItem n = navItems.get(i);
			float y = navTop(i);
			boolean hover = Controls.in(mx, my, 16, y, SIDEBAR - 32, NAV_H) && !dragging;
			float hv = hovers.get(n, hover);
			if (hv > 0.01f && i != active) c.rect(16, y, SIDEBAR - 32, NAV_H, Theme.R_CONTROL, Theme.alpha(0x0FFFFFFF, hv));
			if (i > 0 && n.nav() != Nav.MODULES && navItems.get(i - 1).nav() == Nav.MODULES)
				c.rect(24, y - 10, SIDEBAR - 48, 1, 0, Theme.LINE);
			c.item(n.icon(), 26, y + 6, 16);
			c.text(n.label(), 52, y + (NAV_H - Fonts.BODY.lineHeight()) / 2, Fonts.BODY, i == active ? Theme.TEXT : Theme.mix(Theme.MUTED, Theme.TEXT, hv));
		}
		String panic = "Alles aus: " + Keybinds.panic.getTranslatedKeyMessage().getString();
		c.text(c.fit(panic, SIDEBAR - 48, Fonts.SMALL), 24, H - 36, Fonts.SMALL, Theme.FAINT);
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
		c.text(title(), CONTENT_X, 20, Fonts.HEAD, Theme.TEXT);
		float subW = W - CONTENT_X - PAD - SEARCH_W - 16;
		String sub = page().subtitle();
		if (nav != Nav.PROFILES) sub = sub.isEmpty() ? "Profil: " + Icon.config().active() : sub;
		c.text(c.fit(sub, subW, Fonts.SMALL), CONTENT_X, 46, Fonts.SMALL, Theme.MUTED);
		search.x = W - PAD - SEARCH_W;
		search.y = 20;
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
				if (Controls.in(mx, my, 16, navTop(i), SIDEBAR - 32, NAV_H)) {
					NavItem n = navItems.get(i);
					go(n.nav(), n.category());
					return true;
				}
			}
			if (Controls.in(mx, my, 0, 0, search.x, 56)) {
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
