package dev.icon.gui;

import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;

/** Einfaches Eingabefeld (Text anhaengen, Ruecktaste, Enter). */
public final class TextField {
	public int x, y, w, h = 18;
	private final String placeholder;
	private final int maxLength;
	private String text = "";
	private boolean focused;
	private Consumer<String> onSubmit = s -> {};

	public TextField(String placeholder, int maxLength) {
		this.placeholder = placeholder;
		this.maxLength = maxLength;
	}

	public void onSubmit(Consumer<String> c) { onSubmit = c; }
	public String text() { return text; }
	public void clear() { text = ""; }
	public boolean focused() { return focused; }
	public void setFocused(boolean f) { focused = f; }

	public void render(GuiGraphics g, double mx, double my) {
		boolean hover = Ui.inside(mx, my, x, y, w, h);
		Ui.rect(g, x, y, w, h, focused || hover ? Theme.CARD_HOVER : Theme.CARD);
		if (focused) Ui.rect(g, x, y + h - 1, w, 1, Theme.ACCENT_A);
		String shown = text.isEmpty() && !focused ? placeholder : text;
		int color = text.isEmpty() ? Theme.MUTED : Theme.TEXT;
		String visible = shown;
		while (Ui.font().width(visible) > w - 12 && !visible.isEmpty()) visible = visible.substring(1);
		Ui.text(g, visible, x + 4, y + (h - 8) / 2, color);
		if (focused && (System.currentTimeMillis() / 500) % 2 == 0) {
			int cx = x + 4 + (text.isEmpty() ? 0 : Ui.font().width(visible));
			Ui.rect(g, cx, y + 4, 1, h - 8, Theme.TEXT);
		}
	}

	public boolean mouseClicked(double mx, double my) {
		focused = Ui.inside(mx, my, x, y, w, h);
		return focused;
	}

	public boolean keyPressed(KeyEvent e) {
		if (!focused) return false;
		switch (e.key()) {
			case GLFW.GLFW_KEY_BACKSPACE -> {
				if (!text.isEmpty()) text = e.hasControlDown() ? "" : text.substring(0, text.length() - 1);
			}
			case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> onSubmit.accept(text.trim());
			case GLFW.GLFW_KEY_ESCAPE -> focused = false;
			default -> { return e.key() != GLFW.GLFW_KEY_ESCAPE; }
		}
		return true;
	}

	public boolean charTyped(CharacterEvent e) {
		if (!focused || !e.isAllowedChatCharacter() || text.length() >= maxLength) return focused;
		text += e.codepointAsString();
		return true;
	}
}
