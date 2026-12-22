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

/** Kurze Hinweise oben in der Mitte, wenn ein Modul an- oder ausgeht. */
public final class Toasts {
	private static final long LIFE_MS = 1800;
	private static final int MAX = 4;
	private static final float H = 34, GAP = 6, MARGIN = 14;

	private static final class Toast {
		final Module module;
		boolean on;
		long until;
		final Anim in = new Anim(0, 220);
		final Anim y = new Anim(-1, 220);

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
		if (mc.options.hideGui || Hud.editorOpen()) return;
		long now = System.currentTimeMillis();
		toasts.removeIf(t -> now > t.until && t.in.get() <= 0.001f);
		int step = UiScale.step(220, 160);
		canvas.layout(step, 0, 0);
		float sw = (float) canvas.toX(g.guiWidth());
		canvas.begin(g);
		// oben in der Mitte, neue Hinweise schieben die alten nach unten
		float y = MARGIN;
		for (int i = toasts.size() - 1; i >= 0; i--) {
			Toast t = toasts.get(i);
			if (now > t.until) t.in.set(0);
			float a = t.in.get();
			if (t.y.target() == -1) t.y.snap(y - 10);
			t.y.set(y);
			canvas.alpha = a;
			draw(canvas, t, sw / 2, t.y.get() - (1 - a) * 10);
			y += (H + GAP) * a;
		}
		canvas.alpha = 1;
		canvas.end();
	}

	private static void draw(Canvas c, Toast t, float cx, float y) {
		String name = t.module.name(), state = t.on ? "an" : "aus";
		float sw = c.width(state, Fonts.SMALL) + 14;
		float w = 12 + 8 + 9 + c.width(name, Fonts.LABEL) + 12 + sw + 8;
		float x = cx - w / 2, r = H / 2;
		c.shadow(x, y + 4, w, H, r, 16, 0x80000000);
		c.rect(x, y, w, H, r, Theme.withAlpha(Theme.tint(), 0.92f));
		c.borderGradientV(x, y, w, H, r, 1, 0x33FFFFFF, 0x0AFFFFFF);
		float dy = y + H / 2 - 4;
		if (t.on) {
			c.shadow(x + 12, dy, 8, 8, 4, 6, Theme.alpha(Theme.accentA(), 0.7f));
			c.gradientV(x + 12, dy, 8, 8, 4, Theme.accentB(), Theme.accentA());
		} else c.rect(x + 12, dy, 8, 8, 4, Theme.TRACK);
		c.text(name, x + 29, y + (H - Fonts.LABEL.lineHeight()) / 2, Fonts.LABEL, Theme.TEXT);
		float chipX = x + w - 8 - sw, chipY = y + (H - 18) / 2;
		c.rect(chipX, chipY, sw, 18, 9, t.on ? Theme.alpha(Theme.accentA(), 0.22f) : 0x14FFFFFF);
		c.textCenter(state, chipX + sw / 2, chipY + (18 - Fonts.SMALL.lineHeight()) / 2 + 0.5f, Fonts.SMALL,
				t.on ? Theme.mix(Theme.accentB(), Theme.TEXT, 0.4f) : Theme.MUTED);
	}
}
