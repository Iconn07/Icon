package dev.icon.module;

import dev.icon.setting.Bind;
import dev.icon.setting.KeySetting;
import dev.icon.setting.ModeSetting;
import dev.icon.setting.Setting;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Basis aller Module.
 * {@code enabled} ist der Wunsch des Nutzers (wird gespeichert),
 * {@code running} ist der tatsaechliche Zustand nach der Freigabe-Pruefung.
 */
public abstract class Module {
	private final String id;
	private final String name;
	private final String description;
	private final Category category;
	private final boolean restricted;
	private final List<Setting<?>> settings = new ArrayList<>();
	private final KeySetting bind;
	private final ModeSetting<BindMode> bindMode;

	private boolean defaultEnabled;
	private boolean enabled;
	private boolean held;
	private boolean running;
	private String compatHint;
	private String coveredByModId, coveredByName;
	private Runnable changeListener = () -> {};

	protected Module(String id, String name, String description, Category category, boolean restricted) {
		this.id = id;
		this.name = name;
		this.description = description;
		this.category = category;
		this.restricted = restricted;
		this.bind = new KeySetting("bind", "Taste", "Taste für dieses Modul. Mittelklick auf die Karte belegt sie.", Bind.NONE);
		this.bindMode = new ModeSetting<>("bind_mode", "Tastenmodus", "Umschalten: Taste schaltet an/aus. Halten: aktiv, solange gedrückt.", BindMode.TOGGLE);
		settings.add(bind);
		settings.add(bindMode);
	}

	/** Neue Einstellung anlegen (in der Reihenfolge, in der sie im Menue erscheint). */
	protected final <S extends Setting<?>> S add(S setting) {
		settings.add(settings.size() - 2, setting);
		return setting;
	}

	/** Modul ist standardmaessig an. */
	protected final void enabledByDefault() {
		defaultEnabled = true;
		enabled = true;
	}

	/** Diese Mod kann dasselbe; ist sie installiert, startet das Modul ausgeschaltet. */
	protected final void coveredBy(String modId, String displayName) {
		coveredByModId = modId;
		coveredByName = displayName;
	}

	final String coveredByModId() { return coveredByModId; }
	final String coveredByName() { return coveredByName; }

	/** Eine andere Mod kann dasselbe: Modul ist standardmaessig aus, mit Hinweis. */
	final void markCovered(String otherModName) {
		defaultEnabled = false;
		enabled = false;
		compatHint = otherModName + " ist installiert und kann das schon.";
	}

	public final String id() { return id; }
	public final String name() { return name; }
	public final String description() { return description; }
	public final Category category() { return category; }
	public final boolean restricted() { return restricted; }
	public final List<Setting<?>> settings() { return Collections.unmodifiableList(settings); }
	public final KeySetting bind() { return bind; }
	public final ModeSetting<BindMode> bindMode() { return bindMode; }
	public final String compatHint() { return compatHint; }
	public final boolean defaultEnabled() { return defaultEnabled; }

	public final boolean isEnabled() { return enabled; }
	public final boolean isRunning() { return running; }

	/** Was der Nutzer will: im Haltemodus die Taste, sonst der Schalter. */
	final boolean wantsToRun() { return bindMode.get() == BindMode.HOLD ? held : enabled; }

	public final void setEnabled(boolean value) {
		if (enabled == value) return;
		enabled = value;
		changeListener.run();
		toggleListener.accept(this);
	}

	public final void toggle() { setEnabled(!enabled); }

	final void setHeld(boolean value) { held = value; }

	final void setRunning(boolean value) {
		if (running == value) return;
		running = value;
		if (value) onActivate(); else onDeactivate();
	}

	private java.util.function.Consumer<Module> toggleListener = m -> {};

	final void onToggle(java.util.function.Consumer<Module> listener) { this.toggleListener = listener; }

	final void onChange(Runnable listener) {
		this.changeListener = listener;
		for (Setting<?> s : settings) s.onChange(listener);
	}

	/** Setzt alles auf Standard (inkl. an/aus). */
	public final void resetAll() {
		for (Setting<?> s : settings) s.reset();
		setEnabled(defaultEnabled);
	}

	/** Wird aufgerufen, wenn das Modul tatsaechlich startet. */
	protected void onActivate() {}

	/** Wird aufgerufen, wenn das Modul stoppt (aus, Taste los, Freigabe weg, Welt verlassen). */
	protected void onDeactivate() {}

	/** Jeder Client-Tick, nur solange das Modul laeuft. */
	protected void onTick() {}
}
