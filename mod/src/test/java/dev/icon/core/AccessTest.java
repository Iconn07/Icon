package dev.icon.core;

import static org.junit.jupiter.api.Assertions.*;

import dev.icon.core.Access.State;
import dev.icon.module.TestModule;
import java.net.InetAddress;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class AccessTest {
	@AfterEach void leave() { Access.onLeave(); }

	@Test void freeModulesRunEverywhereInWorld() {
		assertFalse(Access.mayRun(false, "sprint", State.NO_WORLD, Set.of()));
		for (State s : new State[] {State.SINGLEPLAYER, State.LOCAL_SERVER, State.REMOTE})
			assertTrue(Access.mayRun(false, "sprint", s, Set.of()));
	}

	@Test void restrictedOnlyLocalOrGranted() {
		assertTrue(Access.mayRun(true, "auto_mace", State.SINGLEPLAYER, Set.of()));
		assertTrue(Access.mayRun(true, "auto_mace", State.LOCAL_SERVER, Set.of()));
		assertFalse(Access.mayRun(true, "auto_mace", State.REMOTE, Set.of()));
		assertFalse(Access.mayRun(true, "auto_mace", State.REMOTE, Set.of("kill_aura")));
		assertTrue(Access.mayRun(true, "auto_mace", State.REMOTE, Set.of("auto_mace")));
		assertFalse(Access.mayRun(true, "auto_mace", State.NO_WORLD, Set.of("auto_mace")));
	}

	@Test void loopbackIsLocalServer() throws Exception {
		Access.onJoin(false, InetAddress.getByName("127.0.0.1"));
		assertEquals(State.LOCAL_SERVER, Access.state());
		Access.onJoin(false, InetAddress.getByName("::1"));
		assertEquals(State.LOCAL_SERVER, Access.state());
	}

	@Test void foreignAddressIsRemote() throws Exception {
		Access.onJoin(false, InetAddress.getByAddress(new byte[] {(byte) 203, 0, 113, 7}));
		assertEquals(State.REMOTE, Access.state());
	}

	@Test void grantsAreClearedOnLeaveAndRejoin() throws Exception {
		TestModule m = new TestModule("auto_mace", true);
		Access.onJoin(false, InetAddress.getByAddress(new byte[] {(byte) 203, 0, 113, 7}));
		assertTrue(Access.isBlocked(m));
		Access.setGrants(Set.of("auto_mace"));
		assertTrue(Access.mayRun(m));
		assertFalse(Access.isBlocked(m));
		Access.onLeave();
		assertFalse(Access.mayRun(m));
		Access.onJoin(false, InetAddress.getByAddress(new byte[] {(byte) 203, 0, 113, 7}));
		assertFalse(Access.mayRun(m));
	}
}
