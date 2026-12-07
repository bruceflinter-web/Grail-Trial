package com.grailtrial.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Scripted attack animations layered over the vanilla player animation (raise-and-slam, lunge, sweeping slash, cast,
 * bow draw, crouch-and-burst, arms wide, whirl). The server only says which pose to play and for how long.
 * Keyframe columns: u, rightArm xyz, leftArm xyz, bodyY, bodyX, headX, rightLeg x, leftLeg x.
 */
public final class PoseAnim {
	private PoseAnim() {}

	public static final int RAISE = 0, THRUST = 1, SLASH = 2, CAST = 3, AIM = 4, CROUCH = 5, SPREAD = 6, SPIN = 7;

	private static final double PI = Math.PI;

	private static final double[][][] KEYS = {
			// RAISE: lift the weapon overhead, hold, slam down
			{{0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0}, {.30, -3.0, 0, -.15, -3.0, 0, .15, 0, -.25, -.3, 0, 0}, {.55, -3.05, 0, -.15, -3.05, 0, .15, 0, -.3, -.35, 0, 0},
					{.64, -.5, 0, 0, -.5, 0, 0, 0, .7, .2, -.6, .4}, {.85, -.55, 0, 0, -.55, 0, 0, 0, .65, .2, -.6, .4}, {1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0}},
			// THRUST: draw back, lunge forward
			{{0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0}, {.30, .5, -.8, .2, -1.2, .5, 0, -.8, 0, 0, .3, -.3}, {.50, .55, -.85, .2, -1.25, .5, 0, -.85, 0, 0, .3, -.3},
					{.58, -1.55, 0, 0, -.9, .3, 0, .6, .15, 0, .5, -.5}, {.85, -1.55, 0, 0, -.9, .3, 0, .55, .15, 0, .5, -.5}, {1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0}},
			// SLASH: wide horizontal sweep
			{{0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0}, {.25, -1.7, -1.3, 0, -1.2, -.8, 0, -.9, 0, 0, .2, -.2}, {.50, -1.6, 1.4, 0, -1.3, 1.1, 0, .9, .1, 0, -.2, .2},
					{.75, -1.6, 1.4, 0, -1.3, 1.1, 0, .9, .1, 0, -.2, .2}, {1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0}},
			// CAST: one hand forward, one raised
			{{0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0}, {.25, -1.5, 0, 0, -2.9, 0, -.4, 0, -.1, -.4, 0, 0}, {.8, -1.6, 0, 0, -3.0, 0, -.5, 0, -.12, -.45, 0, 0}, {1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0}},
			// AIM: bow draw and release
			{{0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0}, {.30, -1.45, .9, 0, -1.57, .1, 0, -.5, 0, 0, .15, -.15}, {.70, -1.45, 1.1, 0, -1.57, .1, 0, -.55, 0, 0, .15, -.15},
					{.78, -1.2, .6, 0, -1.57, .1, 0, -.4, 0, 0, .15, -.15}, {1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0}},
			// CROUCH: coil low, burst open
			{{0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0}, {.30, .8, 0, .3, .8, 0, -.3, 0, .8, -.5, .5, -.3}, {.55, .85, 0, .3, .85, 0, -.3, 0, .85, -.5, .5, -.3},
					{.64, -.3, 0, 1.4, -.3, 0, -1.4, 0, -.2, -.3, -.2, .2}, {.85, -.3, 0, 1.4, -.3, 0, -1.4, 0, -.2, -.3, -.2, .2}, {1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0}},
			// SPREAD: arms wide, head up
			{{0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0}, {.30, -.15, 0, 1.35, -.15, 0, -1.35, 0, -.1, -.4, 0, 0}, {.85, -.2, 0, 1.4, -.2, 0, -1.4, 0, -.12, -.45, 0, 0}, {1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0}},
			// SPIN: two full turns with arms out
			{{0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0}, {.12, -.2, 0, 1.3, -.2, 0, -1.3, 0, 0, 0, 0, 0}, {.70, -.2, 0, 1.3, -.2, 0, -1.3, 4 * PI, 0, 0, 0, 0},
					{.85, -1.5, 0, 0, -1.5, 0, 0, 4 * PI, .1, 0, 0, 0}, {1, 0, 0, 0, 0, 0, 0, 4 * PI, 0, 0, 0, 0}},
	};

	private record Active(long start, int pose, int ticks) {}

	private static final Map<UUID, Active> ACTIVE = new HashMap<>();

	public static void play(String uuid, int pose, int ticks) {
		try {
			Minecraft mc = Minecraft.getInstance();
			if (mc.level == null || pose < 0 || pose >= KEYS.length) return;
			ACTIVE.put(UUID.fromString(uuid), new Active(mc.level.getGameTime(), pose, Math.max(4, ticks)));
		} catch (IllegalArgumentException ignored) {
		}
	}

	public static void reset() {
		ACTIVE.clear();
	}

	private static double smooth(double u) {
		u = Math.max(0, Math.min(1, u));
		return u * u * (3 - 2 * u);
	}

	/** Applies the active pose (if any) to a freshly animated player model. */
	public static void apply(PlayerModel m, UUID who) {
		Active a = ACTIVE.get(who);
		if (a == null) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) return;
		double t = mc.level.getGameTime() - a.start + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		double u = t / a.ticks;
		if (u >= 1.0) {
			ACTIVE.remove(who);
			return;
		}
		if (u < 0) return;
		double[][] k = KEYS[a.pose];
		int i = 0;
		while (i < k.length - 2 && u > k[i + 1][0]) i++;
		double[] p = k[i], q = k[i + 1];
		double f = smooth((u - p[0]) / Math.max(1e-6, q[0] - p[0]));
		double[] v = new double[12];
		for (int c = 1; c < 12; c++) v[c] = p[c] + (q[c] - p[c]) * f;
		double w = Math.min(smooth(u / 0.10), smooth((1 - u) / 0.12));
		m.rightArm.xRot = (float) lerp(m.rightArm.xRot, v[1], w);
		m.rightArm.yRot = (float) lerp(m.rightArm.yRot, v[2] + v[7], w);
		m.rightArm.zRot = (float) lerp(m.rightArm.zRot, v[3], w);
		m.leftArm.xRot = (float) lerp(m.leftArm.xRot, v[4], w);
		m.leftArm.yRot = (float) lerp(m.leftArm.yRot, v[5] + v[7], w);
		m.leftArm.zRot = (float) lerp(m.leftArm.zRot, v[6], w);
		m.body.yRot = (float) lerp(m.body.yRot, v[7], w);
		m.body.xRot = (float) lerp(m.body.xRot, v[8], w);
		m.head.xRot = (float) lerp(m.head.xRot, v[9], w);
		m.head.yRot = (float) lerp(m.head.yRot, v[7] * 0.0, w);
		m.rightLeg.xRot = (float) lerp(m.rightLeg.xRot, v[10], w);
		m.leftLeg.xRot = (float) lerp(m.leftLeg.xRot, v[11], w);
		if (a.pose == SPIN) {
			m.rightLeg.yRot = (float) lerp(m.rightLeg.yRot, v[7], w);
			m.leftLeg.yRot = (float) lerp(m.leftLeg.yRot, v[7], w);
		}
	}

	private static double lerp(double a, double b, double w) {
		return a + (b - a) * w;
	}
}
