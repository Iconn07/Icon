package dev.icon.gui;

import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

/**
 * Inter in fuenf Stilen, jeweils fuer jede Skalierungsstufe passend gerastert.
 * So entspricht ein Glyphen-Pixel genau einem Bildschirm-Pixel.
 */
public enum Fonts {
	SMALL("small", 9), BODY("body", 10), LABEL("label", 10), TITLE("title", 13), HEAD("head", 17),
	/** Seitentitel und Kennzahlen. */
	HERO("hero", 22),
	/** Grosse Zahlen (Ring, FPS). */
	NUMBER("number", 30);

	/** Eigene Klasse, weil Enum-Konstruktoren vor den statischen Feldern des Enums laufen. */
	static final class Steps {
		static final float[] VALUES = {0.75f, 1f, 1.25f, 1.5f, 2f, 2.5f, 3f};
		static final String[] TAGS = {"075", "100", "125", "150", "200", "250", "300"};
	}

	static final float[] STEPS = Steps.VALUES;

	final float size;
	private final Style[] styles = new Style[Steps.VALUES.length];

	Fonts(String name, float size) {
		this.size = size;
		for (int i = 0; i < Steps.VALUES.length; i++) {
			FontDescription d = new FontDescription.Resource(Identifier.fromNamespaceAndPath("icon", name + "_" + Steps.TAGS[i]));
			styles[i] = Style.EMPTY.withFont(d);
		}
	}

	Style style(int stepIndex) { return styles[stepIndex]; }

	/** Abstand von der Oberkante der Textzeile bis zur Grundlinie (Design-Einheiten). */
	public float ascent() { return Math.round(size * 0.94f); }

	/** Hoehe einer Textzeile. */
	public float lineHeight() { return Math.round(size * 1.25f); }
}
