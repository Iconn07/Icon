package dev.icon.module.render;

import dev.icon.core.Input;
import dev.icon.module.Category;
import dev.icon.module.Module;
import dev.icon.setting.Bind;
import dev.icon.setting.BoolSetting;
import dev.icon.setting.KeySetting;
import dev.icon.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/** Zoomt, solange die Zoom-Taste gehalten wird. Weiche Bewegung nach echter Zeit. */
public final class Zoom extends Module {
	private static Zoom instance;
	private static final double SMOOTH_TIME_MS = 60; // Zeitkonstante, ca. 200 ms bis zum Ziel

	private final KeySetting key = add(new KeySetting("zoom_key", "Zoom-Taste", "Gedrückt halten zum Zoomen.", Bind.key(GLFW.GLFW_KEY_C)));
	private final NumberSetting factor = add(new NumberSetting("factor", "Faktor", "Wie stark gezoomt wird.", 4, 1.5, 20, 0.5, "x"));
	private final BoolSetting smooth = add(new BoolSetting("smooth", "Weich", "Zoom gleitet statt zu springen.", true));
	private final BoolSetting scroll = add(new BoolSetting("scroll", "Mausrad", "Mausrad ändert den Zoom, solange gezoomt wird.", true));
	private final BoolSetting slowMouse = add(new BoolSetting("slow_mouse", "Maus anpassen", "Maus wird beim Zoomen entsprechend langsamer.", true));

	private boolean zooming;
	private double scrollFactor = -1;
	private double current = 1;
	private long lastFrameNs;

	public Zoom() {
		super("zoom", "Zoom", "Vergrößert die Sicht, solange die Zoom-Taste gehalten wird.", Category.RENDER, false);
		coveredBy("zoomify", "Zoomify");
		instance = this;
	}

	@Override protected void onTick() {
		boolean down = Minecraft.getInstance().screen == null && Input.isDown(key.get());
		if (zooming && !down) scrollFactor = -1;
		zooming = down;
	}

	@Override protected void onDeactivate() {
		zooming = false;
		scrollFactor = -1;
	}

	private double target() {
		if (!zooming) return 1;
		return scrollFactor > 0 ? scrollFactor : factor.get();
	}

	/** Aus dem Mixin, einmal pro Frame. */
	public static float modifyFov(float fov) {
		Zoom z = instance;
		if (z == null) return fov;
		long now = System.nanoTime();
		double dtMs = z.lastFrameNs == 0 ? 0 : Math.min(100, (now - z.lastFrameNs) / 1e6);
		z.lastFrameNs = now;
		double t = z.isRunning() ? z.target() : 1;
		if (!z.smooth.get() || dtMs == 0) z.current = t;
		else z.current += (t - z.current) * (1 - Math.exp(-dtMs / SMOOTH_TIME_MS));
		if (Math.abs(z.current - t) < 0.001) z.current = t;
		return z.current == 1 ? fov : (float) (fov / z.current);
	}

	/** Faktor fuer die Mausbewegung. */
	public static double mouseScale() {
		Zoom z = instance;
		return z != null && z.isRunning() && z.slowMouse.get() && z.current > 1 ? 1 / z.current : 1;
	}

	/** Mausrad beim Zoomen: aendert den Faktor und blockiert den Hotbar-Wechsel. */
	public static boolean onScroll(int steps) {
		Zoom z = instance;
		if (z == null || !z.isRunning() || !z.zooming || !z.scroll.get() || steps == 0) return false;
		double base = z.scrollFactor > 0 ? z.scrollFactor : z.factor.get();
		z.scrollFactor = Math.max(z.factor.min(), Math.min(z.factor.max(), base * Math.pow(1.25, steps)));
		return true;
	}
}
