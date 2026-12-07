package com.grailtrial.client;

import com.grailtrial.data.Servant;
import com.grailtrial.data.Servants;

/** Client-side mirror of what the server told us. Purely cosmetic: the server is authoritative. */
public final class ClientState {
	private ClientState() {}

	public static String servantId = "";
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
			CD_LEFT[i] = 0;
			CD_TOTAL[i] = 1;
		}
		bannerSlot = -1;
	}

	/** Cooldowns count client ticks, so pausing or server lag slows them exactly like the server's own tick-based timer. */
	public static final int[] CD_LEFT = new int[8];
	public static final int[] CD_TOTAL = new int[8];

	public static void startCooldown(int slot, int ticks) {
		if (slot < 0 || slot >= 8) return;
		CD_LEFT[slot] = Math.max(0, ticks);
		CD_TOTAL[slot] = Math.max(1, ticks);
	}

	public static void tickCooldowns() {
		for (int i = 0; i < 8; i++) {
			if (CD_LEFT[i] > 0 && --CD_LEFT[i] == 0) READY_PULSE[i] = System.currentTimeMillis();
		}
	}

	public static void banner(int slot) {
		bannerSlot = slot;
		bannerMs = System.currentTimeMillis();
	}

	/** 1.0 right after casting, falling to 0.0 when ready. */
	public static float cdFraction(int slot) {
		if (slot < 0 || slot >= 8 || CD_LEFT[slot] <= 0) return 0f;
		return CD_LEFT[slot] / (float) Math.max(1, CD_TOTAL[slot]);
	}

	public static double cdSeconds(int slot) {
		if (slot < 0 || slot >= 8) return 0;
		return CD_LEFT[slot] / 20.0;
	}

	public static void reset() {
		setServant("");
	}
}
