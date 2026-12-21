package dev.icon.gui;

import java.util.function.Consumer;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;

/** Eingabefeld (Text anhaengen, Ruecktaste, Enter, Esc). */
final class TextField {
	float x, y, w, h = 30;
	private final String placeholder;
	private final int maxLength;
	private String text = "";
	private boolean focused;
	private final Anim focus = new Anim(0, 160);
	private final Anim hover = new Anim(0, 150);
	private Consumer<String> onSubmit = s -> {};
	private Consumer<String> onChange = s -> {};
	String hint = "";
	Icons.Kind icon;

	TextField(String placeholder, int maxLength) {
		this.placeholder = placeholder;
		this.maxLength = maxLength;
	}

	void onSubmit(Consumer<String> c) { onSubmit = c; }
	void onChange(Consumer<String> c) { onChange = c; }
	String text() { return text; }
	boolean focused() { return focused; }

	void setFocused(boolean f) {
		focused = f;
		focus.set(f ? 1 : 0);
	}

	void set(String t) {
		text = t;
		onChange.accept(text);
	}

	void clear() { set(""); }

	void render(Canvas c, double mx, double my) {
		hover.set(inside(mx, my) ? 1 : 0);
		float f = focus.get();
		float r = Math.min(h / 2, 12);
		if (f > 0.01f) c.shadow(x, y, w, h, r, 10, Theme.alpha(Theme.accentA(), 0.3f * f));
		c.rect(x, y, w, h, r, Theme.mix(Theme.mix(0x0DFFFFFF, 0x14FFFFFF, hover.get()), 0x1AFFFFFF, f));
		c.borderGradientV(x, y, w, h, r, 1, Theme.mix(0x26FFFFFF, Theme.alpha(Theme.accentA(), 0.9f), f), Theme.mix(0x0AFFFFFF, Theme.alpha(Theme.accentB(), 0.6f), f));
		float ty = y + (h - Fonts.BODY.lineHeight()) / 2;
		float pad = 10;
		if (icon != null) {
			Icons.draw(c, icon, x + 10, y + (h - 14) / 2, 14, Theme.mix(Theme.MUTED, Theme.TEXT, f));
			pad = 30;
		}
		c.scissor(x + pad - 2, y, w - pad - 6, h);
		if (text.isEmpty()) {
			c.text(placeholder, x + pad, ty, Fonts.BODY, Theme.FAINT);
		} else {
			float tw = c.width(text, Fonts.BODY);
			float shift = Math.max(0, tw - (w - pad - 14));
			c.text(text, x + pad - shift, ty, Fonts.BODY, Theme.TEXT);
		}
		if (focused && (System.currentTimeMillis() / 530) % 2 == 0) {
			float cx = x + pad + Math.min(c.width(text, Fonts.BODY), w - pad - 14);
			c.rect(cx, y + 8, 1.5f, h - 16, 0.75f, Theme.TEXT);
		}
		c.endScissor();
		if (!hint.isEmpty() && text.isEmpty() && !focused) c.textRight(hint, x + w - 10, ty, Fonts.SMALL, Theme.FAINT);
	}

	boolean inside(double mx, double my) {
		return mx >= x && my >= y && mx < x + w && my < y + h;
	}

	boolean mouseClicked(double mx, double my) {
		setFocused(inside(mx, my));
		return focused;
	}

	boolean keyPressed(KeyEvent e) {
		if (!focused) return false;
		switch (e.key()) {
			case GLFW.GLFW_KEY_BACKSPACE -> {
				if (!text.isEmpty()) set(e.hasControlDown() ? "" : text.substring(0, text.length() - 1));
			}
			case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> onSubmit.accept(text.trim());
			case GLFW.GLFW_KEY_ESCAPE -> {
				if (!text.isEmpty()) clear(); else setFocused(false);
			}
			default -> {}
		}
		return true;
	}

	boolean charTyped(CharacterEvent e) {
		if (!focused) return false;
		if (e.isAllowedChatCharacter() && text.length() < maxLength) set(text + e.codepointAsString());
		return true;
	}
}
