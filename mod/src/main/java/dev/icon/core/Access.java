package dev.icon.core;

import dev.icon.module.Module;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.HashSet;
import java.util.Set;

/**
 * Die einzige Stelle, die entscheidet, ob geschuetzte Module laufen duerfen.
 * Erlaubt: Singleplayer, Server auf diesem PC, oder Freigabe durch IconLab.
 */
public final class Access {
	public enum State {
		/** Nicht in einer Welt. */
		NO_WORLD,
		/** Singleplayer (auch eigene LAN-Welt). */
		SINGLEPLAYER,
		/** Server laeuft auf diesem PC. */
		LOCAL_SERVER,
		/** Fremder Server; nur Module mit Freigabe durch IconLab. */
		REMOTE
	}

	public static final String NOT_GRANTED_HINT = "Server hat Icon nicht freigegeben";

	private static State state = State.NO_WORLD;
	private static final Set<String> grants = new HashSet<>();

	private Access() {}

	public static State state() { return state; }

	/** Darf das Modul jetzt laufen? */
	public static boolean mayRun(Module m) {
		return mayRun(m.restricted(), m.id(), state, grants);
	}

	/** Im Menue ausgrauen? (Nur auf fremden Servern ohne Freigabe.) */
	public static boolean isBlocked(Module m) {
		return m.restricted() && state == State.REMOTE && !grants.contains(m.id());
	}

	static boolean mayRun(boolean restricted, String id, State state, Set<String> grants) {
		if (state == State.NO_WORLD) return false;
		if (!restricted) return true;
		return switch (state) {
			case SINGLEPLAYER, LOCAL_SERVER -> true;
			case REMOTE -> grants.contains(id);
			case NO_WORLD -> false;
		};
	}

	/** Beim Betreten einer Welt einmal bestimmen. {@code remote} ist null im Singleplayer. */
	static void onJoin(boolean singleplayer, InetAddress remote) {
		grants.clear();
		if (singleplayer) state = State.SINGLEPLAYER;
		else state = remote != null && isThisMachine(remote) ? State.LOCAL_SERVER : State.REMOTE;
	}

	static void onLeave() {
		state = State.NO_WORLD;
		grants.clear();
	}

	/** Freigaben vom IconLab-Plugin (Phase 5). Gelten bis zum Verlassen des Servers. */
	static void setGrants(Set<String> ids) {
		grants.clear();
		grants.addAll(ids);
	}

	/** True, wenn die Adresse zu diesem Rechner gehoert (Loopback oder eigene Netzwerkkarte). */
	static boolean isThisMachine(InetAddress a) {
		if (a.isLoopbackAddress() || a.isAnyLocalAddress()) return true;
		try {
			return NetworkInterface.getByInetAddress(a) != null;
		} catch (SocketException e) {
			return false;
		}
	}
}
