package dev.icon.gui;

/** Tooltip mit kurzer Verzoegerung und weichem Einblenden. Pro Bild neu setzen. */
final class Tooltip {
	private static final long DELAY_MS = 280;
	private final Anim anim = new Anim(0, 140);
	private String text, shown;
	private long since;

	/** Vor dem Zeichnen eines Bildes. */
	void clear() { text = null; }

	void set(String t) {
		if (t != null && !t.isEmpty()) text = t;
	}

	/** Zeichnet am Mauszeiger, innerhalb von {@code w x h}. */
	void render(Canvas c, double mx, double my, float w, float h, boolean suppressed) {
		long now = System.currentTimeMillis();
		if (text == null || suppressed) {
			shown = null;
			anim.snap(0);
			return;
		}
		if (!text.equals(shown)) {
			shown = text;
			since = now;
			anim.snap(0);
		}
		if (now - since < DELAY_MS && !Anim.reduced()) return;
		anim.set(1);
		float a = anim.get();
		float old = c.alpha;
		c.alpha = old * a;
		float maxW = 260, pad = 10;
		float tw = Math.min(maxW, c.width(text, Fonts.SMALL) + 1);
		float th = c.wrapLines(text, tw, Fonts.SMALL, 6) * Fonts.SMALL.lineHeight();
		float x = (float) mx + 14, y = (float) my + 14 + (1 - a) * 4;
		if (x + tw + 2 * pad > w) x = (float) mx - tw - 2 * pad - 8;
		if (y + th + 2 * pad > h) y = h - th - 2 * pad;
		c.shadow(x, y + 4, tw + 2 * pad, th + 2 * pad, 10, 14, 0x99000000);
		c.rect(x, y, tw + 2 * pad, th + 2 * pad, 10, Theme.mix(Theme.tint(), 0xFF26262C, 0.7f));
		c.border(x, y, tw + 2 * pad, th + 2 * pad, 10, 1, 0x1FFFFFFF);
		c.wrap(text, x + pad, y + pad, tw, Fonts.SMALL, Theme.TEXT, 6);
		c.alpha = old;
	}
}
