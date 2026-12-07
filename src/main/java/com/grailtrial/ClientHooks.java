package com.grailtrial;

/**
 * Tiny bridge so common code (the item) can trigger client-only UI without referencing client classes.
 * The client entrypoint replaces this at startup. On a dedicated server it stays a no-op.
 */
public final class ClientHooks {
	private ClientHooks() {}

	public static volatile Runnable openServantSelect = () -> {};
}
