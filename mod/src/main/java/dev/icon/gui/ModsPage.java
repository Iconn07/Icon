package dev.icon.gui;

import com.mojang.blaze3d.platform.NativeImage;
import dev.icon.core.Icon;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/** Installierte Mods mit Symbol. Hat eine Mod Einstellungen (ueber Mod Menu), oeffnet ein Klick sie. */
final class ModsPage implements Page {
	private static final float ROW = 52, GAP = 8;
	private final IconScreen screen;
	private final Hovers hovers = new Hovers();
	private final Scroll scroll = new Scroll();
	private final List<Entry> mods = new ArrayList<>();
	private String query = "";
	private float x, y, w, h;

	private record Icon2(Identifier id, int w, int h) {}

	private static final class Entry {
		final ModMetadata meta;
		final ModContainer container;
		boolean iconLoaded;
		Icon2 icon;
		Boolean hasConfig;

		Entry(ModContainer c) {
			container = c;
			meta = c.getMetadata();
		}
	}

	/** Bereits geladene Symbole bleiben fuer die ganze Sitzung registriert. */
	private static final Map<String, Icon2> ICONS = new HashMap<>();

	ModsPage(IconScreen screen) {
		this.screen = screen;
		for (ModContainer c : FabricLoader.getInstance().getAllMods()) {
			ModMetadata m = c.getMetadata();
			if (m.getType().equals("builtin") || c.getContainingMod().isPresent()) continue;
			mods.add(new Entry(c));
		}
		// Mods mit Einstellungen zuerst, dann alphabetisch
		mods.sort(Comparator.comparing((Entry e) -> !hasConfig(e)).thenComparing(e -> e.meta.getName().toLowerCase(Locale.ROOT)));
	}

	@Override public void search(String q) {
		query = q.trim().toLowerCase(Locale.ROOT);
		scroll.reset();
	}

	private List<Entry> visible() {
		if (query.isEmpty()) return mods;
		List<Entry> out = new ArrayList<>();
		for (Entry e : mods)
			if (e.meta.getName().toLowerCase(Locale.ROOT).contains(query) || e.meta.getId().contains(query)) out.add(e);
		return out;
	}

	@Override public String subtitle() {
		long n = mods.stream().filter(ModsPage::hasConfig).count();
		if (n == 0) return mods.size() + " Mods installiert  ·  Keine Mod bietet hier Einstellungen an (Mod Menu installieren)";
		return mods.size() + " Mods installiert, " + n + " mit Einstellungen  ·  Klick öffnet sie, Esc führt zurück";
	}

	/** Fuer Spieltests: Mitte der ersten Mod mit Einstellungen (Design-Koordinaten) und ihre ID. */
	Object[] firstConfigurable() {
		List<Entry> list = visible();
		float cw = (w - GAP) / 2;
		for (int i = 0; i < list.size(); i++)
			if (hasConfig(list.get(i)))
				return new Object[] {list.get(i).meta.getId(), x + (i % 2) * (cw + GAP) + cw / 2, y + (i / 2) * (ROW + GAP) - scroll.get() + ROW / 2};
		return null;
	}

	@Override public void render(Canvas c, float x, float y, float w, float h, double mx, double my) {
		this.x = x; this.y = y; this.w = w; this.h = h;
		List<Entry> list = visible();
		float cw = (w - GAP) / 2;
		int rows = (list.size() + 1) / 2;
		scroll.setMax(rows * (ROW + GAP) - GAP - h);
		float sc = scroll.get();
		c.scissor(x - 4, y - 2, w + 8, h + 4);
		if (list.isEmpty()) c.text("Nichts gefunden.", x, y, Fonts.BODY, Theme.MUTED);
		for (int i = 0; i < list.size(); i++) {
			Entry e = list.get(i);
			float rx = x + (i % 2) * (cw + GAP), ry = y + (i / 2) * (ROW + GAP) - sc;
			if (ry + ROW < y || ry > y + h) continue;
			boolean hover = Controls.in(mx, my, rx, ry, cw, ROW) && my >= y && my < y + h;
			Controls.row(c, rx, ry, cw, ROW, hovers.get(e, hover), false);
			Icon2 icon = icon(e);
			float is = 32, ix = rx + 10, iy = ry + (ROW - is) / 2;
			if (icon != null) c.image(icon.id(), ix, iy, is, is, icon.w(), icon.h());
			else {
				c.gradientV(ix, iy, is, is, 8, Theme.alpha(Theme.accentA(), 0.5f), Theme.alpha(Theme.accentB(), 0.5f));
				c.textCenter(e.meta.getName().substring(0, 1).toUpperCase(Locale.ROOT), ix + is / 2, iy + 9, Fonts.LABEL, Theme.TEXT);
			}
			float tx = ix + is + 12, tw = cw - (tx - rx) - 12;
			boolean cfg = hasConfig(e);
			float chipW = cfg ? c.width("Einstellungen", Fonts.SMALL) + 12 + 8 : 0;
			String name = c.fit(e.meta.getName(), Math.max(40, tw - chipW - 40), Fonts.LABEL);
			float nw = c.text(name, tx, ry + 9, Fonts.LABEL, Theme.TEXT);
			c.text(c.fit(e.meta.getVersion().getFriendlyString(), tw - nw - chipW - 8, Fonts.SMALL), tx + nw + 6, ry + 10, Fonts.SMALL, Theme.FAINT);
			String desc = e.meta.getDescription().replace('\n', ' ');
			c.text(c.fit(desc.isEmpty() ? e.meta.getId() : desc, tw, Fonts.SMALL), tx, ry + 28, Fonts.SMALL, Theme.MUTED);
			if (cfg) Controls.chip(c, rx + cw - 10 - (chipW - 8), ry + 8, "Einstellungen",
					hover ? Theme.alpha(Theme.accentA(), 0.45f) : Theme.alpha(Theme.accentA(), 0.2f), Theme.TEXT);
			if (hover && cfg) screen.setTooltip("Einstellungen von " + e.meta.getName() + " öffnen");
		}
		c.endScissor();
	}

	@Override public boolean mouseClicked(double mx, double my, int button) {
		if (button != 0 || my < y || my >= y + h) return false;
		List<Entry> list = visible();
		float cw = (w - GAP) / 2, sc = scroll.get();
		for (int i = 0; i < list.size(); i++) {
			float rx = x + (i % 2) * (cw + GAP), ry = y + (i / 2) * (ROW + GAP) - sc;
			if (!Controls.in(mx, my, rx, ry, cw, ROW)) continue;
			Entry e = list.get(i);
			if (!hasConfig(e)) {
				screen.showBanner(modMenu() ? e.meta.getName() + " hat keine Einstellungen" : "Mod Menu ist nicht installiert");
				return true;
			}
			Screen s = configScreen(e.meta.getId(), screen);
			if (s != null) Minecraft.getInstance().setScreen(s);
			else screen.showBanner("Einstellungen konnten nicht geöffnet werden");
			return true;
		}
		return false;
	}

	@Override public boolean mouseScrolled(double mx, double my, double amount) {
		scroll.by(amount);
		return true;
	}

	// --- Symbole ---

	private static Icon2 icon(Entry e) {
		if (e.iconLoaded) return e.icon;
		e.iconLoaded = true;
		String id = e.meta.getId();
		if (ICONS.containsKey(id)) return e.icon = ICONS.get(id);
		Optional<String> path = e.meta.getIconPath(64);
		if (path.isEmpty()) return null;
		Optional<Path> file = e.container.findPath(path.get());
		if (file.isEmpty()) return null;
		try (InputStream in = Files.newInputStream(file.get())) {
			NativeImage img = NativeImage.read(in);
			String safe = id.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_.-]", "_");
			Identifier tex = Identifier.fromNamespaceAndPath(Icon.MOD_ID, "modicon/" + safe);
			Minecraft.getInstance().getTextureManager().register(tex, new DynamicTexture(() -> "Icon mod icon " + id, img));
			e.icon = new Icon2(tex, img.getWidth(), img.getHeight());
		} catch (Exception ex) {
			Icon.LOG.debug("Symbol von {} nicht lesbar: {}", id, ex.toString());
			e.icon = null;
		}
		ICONS.put(id, e.icon);
		return e.icon;
	}

	// --- Mod Menu (optional, per Reflection, keine feste Abhaengigkeit) ---

	private static Method hasConfig, getConfig;
	private static boolean lookedUp;

	private static boolean modMenu() {
		if (!lookedUp) {
			lookedUp = true;
			if (FabricLoader.getInstance().isModLoaded("modmenu")) {
				try {
					Class<?> mm = Class.forName("com.terraformersmc.modmenu.ModMenu");
					hasConfig = mm.getMethod("hasConfigScreen", String.class);
					getConfig = mm.getMethod("getConfigScreen", String.class, Screen.class);
				} catch (ReflectiveOperationException | LinkageError ex) {
					Icon.LOG.warn("Mod Menu gefunden, Schnittstelle aber anders: {}", ex.toString());
					hasConfig = getConfig = null;
				}
			}
		}
		return hasConfig != null && getConfig != null;
	}

	private static boolean hasConfig(Entry e) {
		if (e.hasConfig != null) return e.hasConfig;
		boolean r = false;
		if (!e.meta.getId().equals(Icon.MOD_ID)) {
			if (modMenu()) {
				try {
					r = (Boolean) hasConfig.invoke(null, e.meta.getId());
				} catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
					r = false;
				}
			}
			if (!r) r = entrypointFactory(e.meta.getId()) != null;
		}
		return e.hasConfig = r;
	}

	private static Screen configScreen(String id, Screen parent) {
		if (modMenu()) {
			try {
				Screen s = (Screen) getConfig.invoke(null, id, parent);
				if (s != null) return s;
			} catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
				Icon.LOG.warn("Mod Menu konnte Einstellungen von {} nicht öffnen: {}", id, ex.toString());
			}
		}
		Object factory = entrypointFactory(id);
		if (factory == null) return null;
		try {
			Method create = factory.getClass().getMethod("create", Screen.class);
			create.setAccessible(true);
			return (Screen) create.invoke(factory, parent);
		} catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
			Icon.LOG.warn("Einstellungen von {} nicht geöffnet: {}", id, ex.toString());
			return null;
		}
	}

	/**
	 * Ersatzweg: die "modmenu"-Einstiegspunkte der Mods direkt fragen. Das ist dieselbe
	 * Schnittstelle, die Mod Menu nutzt; die Klassen dafuer gibt es nur, wenn Mod Menu installiert ist.
	 */
	private static Object entrypointFactory(String id) {
		if (!FabricLoader.getInstance().isModLoaded("modmenu")) return null;
		try {
			for (var c : FabricLoader.getInstance().getEntrypointContainers("modmenu", Object.class)) {
				if (!c.getProvider().getMetadata().getId().equals(id)) continue;
				Object api = c.getEntrypoint();
				Method m = api.getClass().getMethod("getModConfigScreenFactory");
				m.setAccessible(true);
				Object f = m.invoke(api);
				if (f != null) return f;
			}
		} catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
			Icon.LOG.debug("modmenu-Einstieg von {} nicht nutzbar: {}", id, ex.toString());
		}
		return null;
	}
}
