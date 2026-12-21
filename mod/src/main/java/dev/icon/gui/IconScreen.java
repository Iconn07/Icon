package dev.icon.gui;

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

/**
 * Hauptfenster: 860x520 Fenster-Einheiten, auf kleinen Bildschirmen verkleinert.
 * Links Navigation, rechts die aktive Seite. Das volle Design folgt in Phase 3.
 */
public final class IconScreen extends Screen {
	static final int W = 860, H = 520, SIDEBAR = 168, PAD = 16;
	private static final long BANNER_MS = 3500;

	private enum Nav { MODULES, PROFILES, FRIENDS }

	private static Category lastCategory;
	private static Nav lastNav = Nav.MODULES;

	private final List<Category> categories = new ArrayList<>();
	private final ModulesPage modulesPage;
	private final ProfilesPage profilesPage = new ProfilesPage(this);
	private final FriendsPage friendsPage = new FriendsPage(this);
	private Nav nav;
	private float scale = 1;
	private int ox, oy;
	private String tooltip, banner;
	private long bannerUntil;

	public IconScreen() {
		super(Component.translatable("screen.icon.title"));
		for (Category c : Category.values()) if (!Icon.modules().in(c).isEmpty()) categories.add(c);
		Category start = lastCategory != null && categories.contains(lastCategory) ? lastCategory : categories.getFirst();
		modulesPage = new ModulesPage(this, start);
		nav = lastNav;
		String problem = Icon.config().takeProblem();
		if (problem != null) showBanner(problem);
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
		};
	}

	@Override protected void init() {
		scale = Math.min(1f, Math.min((width - 16f) / W, (height - 16f) / H));
		ox = Math.round((width - W * scale) / 2);
		oy = Math.round((height - H * scale) / 2);
	}

	/** Fenster-Koordinaten in GUI-Koordinaten (fuer Spieltests). */
	public double guiX(double windowX) { return ox + windowX * scale; }
	public double guiY(double windowY) { return oy + windowY * scale; }

	private double lx(double mx) { return (mx - ox) / scale; }
	private double ly(double my) { return (my - oy) / scale; }

	@Override public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		super.render(g, mouseX, mouseY, delta);
		tooltip = null;
		double mx = lx(mouseX), my = ly(mouseY);
		g.pose().pushMatrix();
		g.pose().translate(ox, oy);
		g.pose().scale(scale, scale);

		Ui.rect(g, 0, 0, W, H, Theme.BACKGROUND);
		Ui.rect(g, 0, 0, SIDEBAR, H, Theme.SIDEBAR);
		Ui.rect(g, SIDEBAR, 0, 1, H, Theme.LINE);
		g.fillGradient(0, 0, W, 2, Theme.ACCENT_A, Theme.ACCENT_B);
		renderSidebar(g, mx, my);

		int px = SIDEBAR + PAD, py = PAD + 20;
		Ui.text(g, header(), px, PAD, Theme.TEXT);
		Ui.textRight(g, "Profil: " + Icon.config().active(), W - PAD, PAD, Theme.MUTED);
		page().render(g, px, py, W - SIDEBAR - 2 * PAD, H - py - PAD - 18, mx, my);

		if (banner != null && System.currentTimeMillis() < bannerUntil) {
			int bw = Ui.font().width(banner) + 16;
			int bx = SIDEBAR + (W - SIDEBAR - bw) / 2, by = H - PAD - 14;
			Ui.rect(g, bx, by, bw, 16, 0xE0221A33);
			Ui.textCentered(g, banner, bx + bw / 2, by + 4, Theme.TEXT);
		}
		g.pose().popMatrix();

		if (tooltip != null) g.setTooltipForNextFrame(font, font.split(Component.literal(tooltip), 220), mouseX, mouseY);
	}

	private String header() {
		return switch (nav) {
			case MODULES -> modulesPage.category().displayName();
			case PROFILES -> "Profile";
			case FRIENDS -> "Freunde";
		};
	}

	private void renderSidebar(GuiGraphics g, double mx, double my) {
		Ui.text(g, "Icon", PAD, PAD, Theme.TEXT);
		int y = PAD + 24;
		for (Category c : categories) {
			navItem(g, c.displayName(), y, nav == Nav.MODULES && modulesPage.category() == c, mx, my);
			y += 20;
		}
		y += 8;
		Ui.rect(g, PAD, y, SIDEBAR - 2 * PAD, 1, Theme.LINE);
		y += 9;
		navItem(g, "Profile", y, nav == Nav.PROFILES, mx, my);
		navItem(g, "Freunde", y + 20, nav == Nav.FRIENDS, mx, my);
		Ui.text(g, "Alles aus: " + Keybinds.panic.getTranslatedKeyMessage().getString(), PAD, H - PAD - 8, Theme.MUTED);
	}

	private void navItem(GuiGraphics g, String label, int y, boolean active, double mx, double my) {
		boolean hover = Ui.inside(mx, my, 8, y - 4, SIDEBAR - 16, 18);
		if (active || hover) Ui.rect(g, 8, y - 4, SIDEBAR - 16, 18, active ? Theme.CARD_SELECTED : Theme.CARD);
		if (active) Ui.rect(g, 8, y - 4, 2, 18, Theme.ACCENT_B);
		Ui.text(g, label, PAD + 4, y + 1, active ? Theme.TEXT : Theme.MUTED);
	}

	private boolean sidebarClick(double mx, double my) {
		if (mx >= SIDEBAR) return false;
		int y = PAD + 24;
		for (Category c : categories) {
			if (Ui.inside(mx, my, 8, y - 4, SIDEBAR - 16, 18)) {
				nav = Nav.MODULES;
				modulesPage.setCategory(c);
				return true;
			}
			y += 20;
		}
		y += 17;
		if (Ui.inside(mx, my, 8, y - 4, SIDEBAR - 16, 18)) nav = Nav.PROFILES;
		else if (Ui.inside(mx, my, 8, y + 16, SIDEBAR - 16, 18)) nav = Nav.FRIENDS;
		return true;
	}

	@Override public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
		double mx = lx(e.x()), my = ly(e.y());
		if (!page().capturesKeys() && e.button() == 0 && sidebarClick(mx, my)) return true;
		return page().mouseClicked(mx, my, e.button()) || super.mouseClicked(e, doubleClick);
	}

	@Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
		return page().mouseDragged(lx(e.x()), ly(e.y())) || super.mouseDragged(e, dx, dy);
	}

	@Override public boolean mouseReleased(MouseButtonEvent e) {
		page().mouseReleased();
		return super.mouseReleased(e);
	}

	@Override public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		return page().mouseScrolled(lx(mx), ly(my), sy);
	}

	@Override public boolean keyPressed(KeyEvent e) {
		Page p = page();
		if (p.capturesKeys()) return p.keyPressed(e);
		if (Keybinds.openMenu.matches(e)) {
			onClose();
			return true;
		}
		return p.keyPressed(e) || super.keyPressed(e);
	}

	@Override public boolean charTyped(CharacterEvent e) {
		return page().charTyped(e) || super.charTyped(e);
	}

	@Override public void removed() {
		lastCategory = modulesPage.category();
		lastNav = nav;
		Icon.config().save();
	}

	@Override public boolean isPauseScreen() { return false; }
}
