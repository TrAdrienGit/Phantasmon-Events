package com.mystaria.events.hub;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ReconnectionTest {

	@Test
	void firesOnceWhenTheConnectionComesBack() {
		Reconnection reconnection = new Reconnection();
		assertTrue(reconnection.cameBack(true), "first connection");
		assertFalse(reconnection.cameBack(true));
		assertFalse(reconnection.cameBack(false), "cut");
		assertFalse(reconnection.cameBack(false));
		assertTrue(reconnection.cameBack(true), "back after the cut");
		assertFalse(reconnection.cameBack(true));
	}

	@Test
	void neverFiresWhileDown() {
		Reconnection reconnection = new Reconnection();
		for (int i = 0; i < 5; i++) {
			assertFalse(reconnection.cameBack(false));
		}
	}
}
