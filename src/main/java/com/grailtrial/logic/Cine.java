package com.grailtrial.logic;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Cutscene camera director: builds scripted shots and ships them to the client, which flies its own third-person camera.
 */
public final class Cine {
	private Cine() {}

	public record Cam(Vec3 pos, Vec3 look) {}

	public interface Shot {
		int ticks();

		Cam at(double u);
	}

	/* ------------------------------ shot builders ------------------------------ */

	private static double ease(double u) {
		double s = u * u * (3 - 2 * u);
		return 0.45 * u + 0.55 * s;
	}

	private static Vec3 lerp(Vec3 a, Vec3 b, double u) {
		return a.add(b.subtract(a).scale(u));
	}

	/** Straight dolly / crane move, the look target also slides from {@code l0} to {@code l1}. */
	public static Shot line(int ticks, Vec3 p0, Vec3 p1, Vec3 l0, Vec3 l1) {
		return new Shot() {
			public int ticks() { return ticks; }

			public Cam at(double u) {
				double e = ease(u);
				return new Cam(lerp(p0, p1, e), lerp(l0, l1, e));
			}
		};
	}

	/** Orbit around {@code center}; angles in radians (0 = +X), radius and height are interpolated. */
	public static Shot orbit(int ticks, Vec3 center, double r0, double r1, double a0, double a1, double h0, double h1,
							 Vec3 look0, Vec3 look1) {
		return new Shot() {
			public int ticks() { return ticks; }

			public Cam at(double u) {
				double e = ease(u);
				double r = r0 + (r1 - r0) * e, a = a0 + (a1 - a0) * e, h = h0 + (h1 - h0) * e;
				return new Cam(center.add(Math.cos(a) * r, h, Math.sin(a) * r), lerp(look0, look1, e));
			}
		};
	}

	public static int total(List<Shot> shots) {
		int n = 0;
		for (Shot s : shots) n += s.ticks();
		return n;
	}

	/* ------------------------------ playback ------------------------------ */

	/**
	 * Samples the shots once per tick and sends them to the player. The CLIENT then forces third person and flies
	 * its own camera along them (smoothly blended in and out), so the player's body never moves - it just plays
	 * the attack animation while the camera works around it. Returns the cutscene length in ticks.
	 */
	public static int play(ServerPlayer p, ServerLevel level, List<Shot> shots) {
		if (shots.isEmpty() || p.connection == null) return 0;
		if (!net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.canSend(p, com.grailtrial.net.Net.CutsceneS2C.TYPE)) return 0;
		int total = total(shots);
		java.util.ArrayList<Float> frames = new java.util.ArrayList<>(total * 6);
		for (Shot shot : shots) {
			for (int i = 0; i < shot.ticks(); i++) {
				double u = shot.ticks() <= 1 ? 1 : i / (double) (shot.ticks() - 1);
				Cam c = shot.at(u);
				frames.add((float) c.pos().x);
				frames.add((float) c.pos().y);
				frames.add((float) c.pos().z);
				frames.add((float) c.look().x);
				frames.add((float) c.look().y);
				frames.add((float) c.look().z);
			}
		}
		net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, new com.grailtrial.net.Net.CutsceneS2C(total, frames));
		return total;
	}
}
