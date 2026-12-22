package dev.icon.setting;

/** Eine Taste oder Maustaste. {@link #NONE} = nicht belegt. */
public record Bind(int code, boolean mouse) {
	public static final Bind NONE = new Bind(-1, false);

	public static Bind key(int glfwKey) { return new Bind(glfwKey, false); }
	public static Bind mouse(int glfwButton) { return new Bind(glfwButton, true); }

	public boolean isBound() { return code >= 0; }
}
