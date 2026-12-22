package dev.icon.gui;

import com.mojang.blaze3d.platform.Window;
import dev.icon.core.Icon;
import net.minecraft.client.Minecraft;

/** Waehlt die Skalierungsstufe (Bildschirm-Pixel pro Design-Einheit) unabhaengig von der GUI-Skalierung. */
public final class UiScale {
	private UiScale() {}

	/** Index in {@link Fonts#STEPS} fuer ein Fenster, das {@code w x h} Design-Einheiten braucht. */
	public static int step(int w, int h) {
		Window win = Minecraft.getInstance().getWindow();
		int pw = win.getWidth(), ph = win.getHeight();
		// Unter 1,0 wird Text schwer lesbar: kleiner nur, wenn der Platz fehlt oder der Nutzer es so einstellt
		float wanted = Math.max(ph / 1080f, 1f) * (Icon.client() != null ? Icon.client().size.get().percent / 100f : 1f);
		int best = 0;
		for (int i = 0; i < Fonts.STEPS.length; i++) {
			float s = Fonts.STEPS[i];
			if (s <= Math.max(wanted, Fonts.STEPS[0]) + 0.01f && w * s <= pw - 24 && h * s <= ph - 24) best = i;
		}
		return best;
	}

	/** Naechste Stufe zu einem gewuenschten Faktor (fuer HUD-Elemente). */
	public static int nearestStep(float wanted) {
		int best = 0;
		for (int i = 1; i < Fonts.STEPS.length; i++)
			if (Math.abs(Fonts.STEPS[i] - wanted) < Math.abs(Fonts.STEPS[best] - wanted) - 0.001f) best = i;
		return best;
	}

	/** Bildschirm-Pixel pro Design-Einheit einer Stufe. */
	public static float stepScale(int step) { return Fonts.STEPS[step]; }
}
