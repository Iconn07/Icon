package dev.icon.module;

import dev.icon.core.Access;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** Haelt alle Module, wertet Tasten aus und startet/stoppt Module nach der Freigabe-Pruefung. */
public final class ModuleManager {
	private final Map<String, Module> byId = new LinkedHashMap<>();
	private final List<Module> modules = new ArrayList<>();
	private Runnable changeListener = () -> {};
	private Predicate<Module> access = Access::mayRun;

	public void register(Module m) {
		if (byId.putIfAbsent(m.id(), m) != null) throw new IllegalStateException("Modul doppelt: " + m.id());
		modules.add(m);
		m.onChange(() -> changeListener.run());
	}

	/** Module, deren Aufgabe eine installierte Mod schon erledigt, starten aus und bekommen einen Hinweis. */
	public void applyCompat(Predicate<String> isModLoaded) {
		for (Module m : modules) {
			if (m.coveredByModId() != null && isModLoaded.test(m.coveredByModId())) m.markCovered(m.coveredByName());
		}
	}

	public List<Module> all() { return Collections.unmodifiableList(modules); }

	public Module get(String id) { return byId.get(id); }

	public List<Module> in(Category c) {
		List<Module> out = new ArrayList<>();
		for (Module m : modules) if (m.category() == c) out.add(m);
		return out;
	}

	public void onChange(Runnable listener) {
		this.changeListener = listener;
		for (Module m : modules) m.onChange(listener);
	}

	/** Meldet jedes Ein- oder Ausschalten (fuer Toasts). */
	private final List<java.util.function.Consumer<Module>> toggleListeners = new ArrayList<>();

	public void onToggle(java.util.function.Consumer<Module> listener) {
		toggleListeners.add(listener);
		for (Module m : modules) m.onToggle(x -> toggleListeners.forEach(l -> l.accept(x)));
	}

	/** Nur fuer Tests: andere Freigabe-Regel. */
	void setAccess(Predicate<Module> access) { this.access = access; }

	/** Tasten pro Tick. {@code down} meldet, ob die Taste eines Moduls gerade gedrueckt ist. */
	public void handleBinds(Predicate<Module> down, Map<Module, Boolean> lastDown) {
		for (Module m : modules) {
			if (!m.bind().get().isBound()) {
				m.setHeld(false);
				continue;
			}
			boolean d = down.test(m);
			boolean was = Boolean.TRUE.equals(lastDown.put(m, d));
			if (m.bindMode().get() == BindMode.HOLD) m.setHeld(d);
			else if (d && !was) m.toggle();
		}
	}

	/** Alle Tasten losgelassen (z. B. Menue offen). */
	public void releaseAll() {
		for (Module m : modules) m.setHeld(false);
	}

	/** Start/Stopp anhand von Wunsch und Freigabe, danach Tick fuer laufende Module. */
	public void tick() {
		for (Module m : modules) m.setRunning(m.wantsToRun() && access.test(m));
		for (Module m : modules) if (m.isRunning()) m.onTick();
	}

	/** Taste "Alles aus". Anzeigen (HUD) bleiben an, sie geben keinen Vorteil. */
	public void disableAll() {
		for (Module m : modules) {
			if (m.category() == Category.HUD) continue;
			m.setEnabled(false);
			m.setHeld(false);
			m.setRunning(false);
		}
	}
}
