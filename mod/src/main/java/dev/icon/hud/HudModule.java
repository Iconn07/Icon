package dev.icon.hud;

import dev.icon.gui.Canvas;
import dev.icon.gui.Theme;
import dev.icon.module.Category;
import dev.icon.module.Module;
import dev.icon.setting.HudPos;
import dev.icon.setting.ModeSetting;
import dev.icon.setting.NumberSetting;
import dev.icon.setting.PosSetting;

/**
 * Basis aller HUD-Elemente. Frei nutzbar (kein Kampfvorteil), Position wird im Profil gespeichert.
 * Gezeichnet wird in Design-Einheiten ab (0, 0); {@link Hud} legt das Element an seine Stelle.
 */
public abstract class HudModule extends Module {
	public final ModeSetting<HudSize> size;
	public final NumberSetting background;
	public final PosSetting pos;

	/** Groesse in Design-Einheiten, gesetzt von {@link #measure}. */
	protected float w, h;

	/** Zuletzt gezeichnete Lage in Bildschirm-Pixeln (fuer den Editor). */
	float px, py, pw, ph;

	public final float screenX() { return px; }
	public final float screenY() { return py; }
	public final float screenW() { return pw; }
	public final float screenH() { return ph; }

	protected HudModule(String id, String name, String description, HudPos defaultPos) {
		super(id, name, description, Category.HUD, false);
		size = add(new ModeSetting<>("size", "Größe", "Größe dieses Elements. Im HUD-Editor auch mit dem Mausrad.", HudSize.S100));
		background = add(new NumberSetting("background", "Hintergrund", "Deckkraft des Hintergrunds. 0 % = nur Text.", 60, 0, 100, 5, " %"));
		pos = add(new PosSetting("pos", defaultPos));
	}

	/**
	 * Berechnet {@link #w} und {@link #h}. Gibt {@code false} zurueck, wenn es gerade nichts anzuzeigen gibt.
	 * Mit {@code sample = true} (nur im Editor) wird ein Beispiel gezeigt.
	 */
	protected abstract boolean measure(Canvas c, boolean sample);

	/** Zeichnet ab (0, 0) mit der zuletzt gemessenen Groesse. */
	protected abstract void draw(Canvas c, boolean sample);

	/** Horizontaler Anker (0 links, 0,5 Mitte, 1 rechts), z. B. fuer Textausrichtung. */
	protected final float anchorX() { return pos.get().ax(); }

	/** Vertikaler Anker (0 oben, 0,5 Mitte, 1 unten). */
	protected final float anchorY() { return pos.get().ay(); }

	/** Hintergrund-Farbe mit eingestellter Deckkraft. */
	protected final int bg() {
		return Theme.withAlpha(Theme.BG, 0.78f * background.floatValue() / 100f);
	}

	/** Standard-Kachel: abgerundet, Hintergrund nach Einstellung, feiner Rand. */
	protected final void panel(Canvas c, float x, float y, float pw, float ph, float r) {
		float b = background.floatValue() / 100f;
		if (b <= 0) return;
		c.rect(x, y, pw, ph, r, bg());
		c.border(x, y, pw, ph, r, 1, Theme.withAlpha(0xFFFFFFFF, 0.07f * b));
	}
}
