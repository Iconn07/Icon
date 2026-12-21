package dev.icon.hud;

import dev.icon.core.Icon;
import dev.icon.gui.Canvas;
import dev.icon.gui.UiScale;
import dev.icon.module.Category;
import dev.icon.module.Module;
import dev.icon.setting.HudPos;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;

/** Zeichnet alle laufenden HUD-Elemente an ihrer gespeicherten Position (unter dem Chat). */
public final class Hud {
	private static final List<HudModule> elements = new ArrayList<>();
	private static final Canvas canvas = new Canvas();
	/** Der HUD-Editor zeichnet selbst; solange er offen ist, bleibt das normale HUD aus. */
	private static boolean editorOpen;

	private Hud() {}

	public static void register() {
		for (Module m : Icon.modules().in(Category.HUD)) if (m instanceof HudModule h) elements.add(h);
		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath(Icon.MOD_ID, "hud"), Hud::render);
		// Vanilla-Effekte nur ausblenden, solange die eigene Effekt-Anzeige das will
		HudElementRegistry.replaceElement(VanillaHudElements.STATUS_EFFECTS, vanilla -> (g, delta) -> {
			for (HudModule m : elements) if (m instanceof dev.icon.module.hud.EffectsHud e && e.hidesVanilla()) return;
			vanilla.render(g, delta);
		});
	}

	public static List<HudModule> elements() { return Collections.unmodifiableList(elements); }

	public static void setEditorOpen(boolean open) { editorOpen = open; }

	/**
	 * Pixel pro Referenz-Pixel. Folgt der GUI-Skalierung von Minecraft wie das normale HUD
	 * (Skalierung 2 = 1,5), damit Icon-Anzeigen neben Herzen und Hotbar passend gross sind.
	 */
	public static float unit() {
		return Math.max(0.75f, Minecraft.getInstance().getWindow().getGuiScale() * 0.75f);
	}

	public static boolean editorOpen() { return editorOpen; }

	/** Skalierungsstufe fuer ein Element: die naechste Stufe, fuer die es gerasterte Schrift gibt. */
	public static int step(HudModule m) {
		return UiScale.nearestStep(unit() * m.size.get().factor);
	}

	private static void render(GuiGraphics g, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		if (editorOpen || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen() || mc.player == null) return;
		for (int i = 0; i < elements.size(); i++) {
			HudModule m = elements.get(i);
			if (m.isRunning()) draw(g, m, false);
		}
	}

	/**
	 * Misst und zeichnet ein Element an seiner Position. Im Editor ({@code editor = true}) wird ein Beispiel
	 * gezeigt, wenn es gerade nichts anzuzeigen gibt. Gibt zurueck, ob etwas gezeichnet wurde.
	 */
	public static boolean draw(GuiGraphics g, HudModule m, boolean editor) {
		int step = step(m);
		canvas.layout(step, 0, 0);
		boolean sample = false;
		if (!m.measure(canvas, false)) {
			if (!editor) return false;
			sample = true;
			if (!m.measure(canvas, true)) return false;
		}
		place(m, step);
		int gs = Minecraft.getInstance().getWindow().getGuiScale();
		canvas.begin(g, step, m.px / gs, m.py / gs);
		m.draw(canvas, sample);
		canvas.alpha = 1;
		canvas.end();
		return true;
	}

	/** Rechnet die Lage in Pixeln aus den gespeicherten Werten. */
	static void place(HudModule m, int step) {
		var win = Minecraft.getInstance().getWindow();
		float s = UiScale.stepScale(step);
		m.pw = (float) Math.ceil(m.w * s);
		m.ph = (float) Math.ceil(m.h * s);
		HudPos p = m.pos.get();
		m.px = HudLayout.x(p, win.getWidth(), m.pw, unit());
		m.py = HudLayout.y(p, win.getHeight(), m.ph, unit());
	}

	/** Speichert eine neue linke obere Ecke (Pixel). */
	public static void moveTo(HudModule m, float x, float y) {
		var win = Minecraft.getInstance().getWindow();
		m.pos.set(HudLayout.fromTopLeft(x, y, win.getWidth(), win.getHeight(), m.pw, m.ph, unit()));
		m.px = HudLayout.x(m.pos.get(), win.getWidth(), m.pw, unit());
		m.py = HudLayout.y(m.pos.get(), win.getHeight(), m.ph, unit());
	}
}
