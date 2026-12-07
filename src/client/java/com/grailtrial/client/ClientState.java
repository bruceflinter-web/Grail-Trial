package com.grailtrial.client;

import com.grailtrial.data.Servant;
import com.grailtrial.data.Servants;

/** Client-side mirror of what the server told us. Purely cosmetic: the server is authoritative. */
public final class ClientState {
	private ClientState() {}

	public static String servantId = "";
	public static final long[] CD_END = new long[8];
	public static final long[] CD_START = new long[8];
	/** When a cooldown finished, for the "ready" pulse on the HUD. */
	public static final long[] READY_PULSE = new long[8];

	public static long bannerMs = 0;
	public static int bannerSlot = -1;

	public static Servant servant() {
		return servantId.isEmpty() ? null : Servants.get(servantId);
	}

	public static void setServant(String id) {
		servantId = id == null ? "" : id;
		for (int i = 0; i < 8; i++) {
			CD_END[i] = 0;
			CD_START[i] = 0;
		}
		bannerSlot = -1;
	}

	public static void startCooldown(int slot, int ticks) {
		if (slot < 0 || slot >= 8) return;
		long now = System.currentTimeMillis();
		CD_START[slot] = now;
		CD_END[slot] = now + ticks * 50L;
	}

	public static void banner(int slot) {
		bannerSlot = slot;
		bannerMs = System.currentTimeMillis();
	}

	/** 1.0 right after casting, falling to 0.0 when ready. */
	public static float cdFraction(int slot) {
		if (slot < 0 || slot >= 8) return 0f;
		long now = System.currentTimeMillis();
		if (CD_END[slot] <= now) return 0f;
		long total = Math.max(1, CD_END[slot] - CD_START[slot]);
		return (CD_END[slot] - now) / (float) total;
	}

	public static double cdSeconds(int slot) {
		if (slot < 0 || slot >= 8) return 0;
		return Math.max(0, CD_END[slot] - System.currentTimeMillis()) / 1000.0;
	}

	public static void reset() {
		setServant("");
	}
}
