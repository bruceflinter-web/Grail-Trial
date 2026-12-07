package com.grailtrial.data;

import com.grailtrial.logic.Fx;

/**
 * One castable ability. {@code cast} runs on the SERVER only (damage, movement, particles).
 * Name/description/colour are shared so the client can draw the wheel and HUD.
 */
public record Ability(String id, String name, String desc, int cooldownTicks, int color, Cast cast) {

	@FunctionalInterface
	public interface Cast {
		void run(Fx.Ctx ctx);
	}

	/** Up to two letters for the HUD slot. */
	public String initials() {
		String[] parts = name.replaceAll("[^A-Za-z0-9 ]", "").trim().split("\\s+");
		if (parts.length == 0 || parts[0].isEmpty()) return "?";
		if (parts.length == 1) return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
		return ("" + parts[0].charAt(0) + parts[1].charAt(0)).toUpperCase();
	}
}
