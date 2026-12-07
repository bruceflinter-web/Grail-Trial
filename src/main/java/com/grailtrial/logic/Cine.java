package com.grailtrial.logic;

import com.grailtrial.GrailTrial;
import com.grailtrial.fx.Disp;
import net.minecraft.network.protocol.game.ClientboundSetCameraPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Cutscene camera director. A hidden armor stand is flown along scripted shots and the player's camera is attached
 * to it with the vanilla "set camera" packet, so it works on any server and with Essential - no client code needed.
 * Whatever happens, the camera is handed back to the player at the end.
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

	private static double yawOf(Vec3 d) {
		return Math.toDegrees(Math.atan2(-d.x, d.z));
	}

	private static double pitchOf(Vec3 d) {
		return -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
	}

	/** Starts the shots now. Returns the number of ticks the cutscene lasts (0 if it could not start). */
	public static int play(ServerPlayer p, ServerLevel level, List<Shot> shots) {
		if (shots.isEmpty() || p.connection == null) return 0;
		int total = total(shots);
		Cam first = shots.get(0).at(0);
		UUID id = UUID.randomUUID();
		long m = id.getMostSignificantBits(), l = id.getLeastSignificantBits();
		Vec3 d0 = first.look().subtract(first.pos());
		Disp.run(level, String.format(Locale.ROOT,
				"summon minecraft:armor_stand %.3f %.3f %.3f {UUID:[I;%d,%d,%d,%d],Invisible:1b,NoGravity:1b,Marker:1b,Silent:1b,"
						+ "Invulnerable:1b,Tags:[\"gt_cam\"],Rotation:[%.2ff,%.2ff]}",
				first.pos().x, first.pos().y, first.pos().z, (int) (m >> 32), (int) m, (int) (l >> 32), (int) l,
				(float) yawOf(d0), (float) pitchOf(d0)));
		var server = level.getServer();
		boolean[] attached = {false};
		double[] lastYaw = {yawOf(d0)};
		Runnable release = () -> {
			try {
				if (attached[0] && p.connection != null) p.connection.send(new ClientboundSetCameraPacket(p));
			} catch (Throwable t) {
				GrailTrial.LOGGER.warn("camera release failed", t);
			}
			attached[0] = false;
			Disp.run(level, "kill " + id);
		};
		int tick = 0;
		for (Shot shot : shots) {
			for (int i = 0; i < shot.ticks(); i++) {
				final int at = tick++;
				final Shot sh = shot;
				final double u = shot.ticks() <= 1 ? 1 : i / (double) (shot.ticks() - 1);
				Sched.at(server, Math.max(1, at), () -> {
					try {
						if (p.isRemoved() || !p.isAlive()) {
							release.run();
							return;
						}
						Entity cam = level.getEntity(id);
						if (cam == null) return;
						if (!attached[0] && at >= 1) {
							p.connection.send(new ClientboundSetCameraPacket(cam));
							attached[0] = true;
						}
						Cam c = sh.at(u);
						Vec3 d = c.look().subtract(c.pos());
						double yaw = yawOf(d);
						while (yaw - lastYaw[0] > 180) yaw -= 360;
						while (yaw - lastYaw[0] < -180) yaw += 360;
						lastYaw[0] = yaw;
						Disp.run(level, String.format(Locale.ROOT, "tp %s %.3f %.3f %.3f %.2f %.2f",
								id, c.pos().x, c.pos().y, c.pos().z, yaw, pitchOf(d)));
					} catch (Throwable t) {
						GrailTrial.LOGGER.warn("cutscene tick failed", t);
						release.run();
					}
				});
			}
		}
		Sched.at(server, total + 1, release);
		Sched.at(server, total + 20, release); // belt and braces
		return total;
	}
}
