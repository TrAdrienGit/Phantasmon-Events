package com.mystaria.events.hub;

/**
 * Tells when the backend connection comes back (BUG-15, 2026-12-13): after a cut, the backend has forgotten what this
 * client watched or subscribed to, so the mirror hubs must ask again. Pure, so it can be tested without Minecraft.
 */
public final class Reconnection {

	private boolean connected;

	/** Fed every tick with the connection state; true once, on the tick it goes from down to up. */
	public boolean cameBack(boolean connectedNow) {
		boolean back = connectedNow && !connected;
		connected = connectedNow;
		return back;
	}
}
