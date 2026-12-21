package dev.icon.hud;

import dev.icon.core.Icon;
import dev.icon.gui.Anim;
import dev.icon.gui.Canvas;
import dev.icon.gui.Fonts;
import dev.icon.gui.Theme;
import dev.icon.gui.UiScale;
import dev.icon.module.Module;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;

/** Kurze Hinweise unten rechts, wenn ein Modul an- oder ausgeht. */
public final class Toasts {
	private static final long LIFE_MS = 1800;
	private static final int MAX = 4;
	private static final float W = 190, H = 38, GAP = 8, MARGIN = 16;

	private static final class Toast {
		final Module module;
		boolean on;
		long until;
		final Anim in = new Anim(0, 220);
		final Anim y = new Anim(-1, 200);

		Toast(Module m) { module = m; }
	}

	private static final List<Toast> toasts = new ArrayList<>();
	private static final Canvas canvas = new Canvas();

	private Toasts() {}

	public static void register() {
		Icon.modules().onToggle(Toasts::push);
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(Icon.MOD_ID, "toasts"), Toasts::render);
	}

	private static void push(Module m) {
		if (!Icon.client().toasts.get()) return;
		Toast t = null;
		for (Toast x : toasts) if (x.module == m) t = x;
		if (t == null) {
			t = new Toast(m);
			toasts.add(t);
			if (toasts.size() > MAX) toasts.removeFirst();
		}
		t.on = m.isEnabled();
		t.until = System.currentTimeMillis() + LIFE_MS;
		t.in.set(1);
	}

	private static void render(GuiGraphics g, DeltaTracker delta) {
		if (toasts.isEmpty()) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.options.hideGui) return;
		long now = System.currentTimeMillis();
		toasts.removeIf(t -> now > t.until && t.in.get() <= 0.001f);
		int step = UiScale.step(220, 160);
		canvas.layout(step, 0, 0);
		float sw = (float) canvas.toX(g.guiWidth()), sh = (float) canvas.toY(g.guiHeight());
		canvas.begin(g);
		float y = sh - MARGIN;
		for (int i = toasts.size() - 1; i >= 0; i--) {
			Toast t = toasts.get(i);
			if (now > t.until) t.in.set(0);
			float a = t.in.get();
			y -= H;
			if (t.y.target() == -1) t.y.snap(y);
			t.y.set(y);
			float x = sw - MARGIN - W + (1 - a) * 24;
			canvas.alpha = a;
			draw(canvas, t, x, t.y.get());
			y -= GAP;
		}
		canvas.alpha = 1;
		canvas.end();
	}

	private static void draw(Canvas c, Toast t, float x, float y) {
		c.shadow(x, y + 3, W, H, 12, 14, 0x80000000);
		c.rect(x, y, W, H, 12, Theme.alpha(Theme.BG, 0.9f));
		c.borderGradientV(x, y, W, H, 12, 1, 0x33FFFFFF, 0x0DFFFFFF);
		if (t.on) c.gradientV(x + 12, y + 11, 4, 16, 2, Theme.accentA(), Theme.accentB());
		else c.rect(x + 12, y + 11, 4, 16, 2, Theme.TRACK);
		c.text(c.fit(t.module.name(), W - 80, Fonts.LABEL), x + 26, y + (H - Fonts.LABEL.lineHeight()) / 2, Fonts.LABEL, Theme.TEXT);
		c.textRight(t.on ? "an" : "aus", x + W - 14, y + (H - Fonts.SMALL.lineHeight()) / 2 + 1, Fonts.SMALL, t.on ? Theme.mix(Theme.accentB(), Theme.TEXT, 0.3f) : Theme.MUTED);
	}
}
