package com.grailtrial.logic;

import com.grailtrial.Config;
import com.grailtrial.fx.Disp;
import com.grailtrial.fx.Pal;
import com.grailtrial.fx.Quat;
import com.grailtrial.fx.Show;
import com.grailtrial.fx.Terrain;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Building blocks for abilities. Everything here runs on the server thread; visuals are vanilla particles
 * (sent to all nearby players) so every player in a multiplayer / Essential world sees every cast.
 * Animation = scheduling these steps across several ticks via {@link Sched}.
 */
public final class Fx {
	private Fx() {}

	public record Ctx(ServerPlayer p, ServerLevel level, MinecraftServer server) {}

	/* ================================ helpers ================================ */

	static ParticleOptions dust(int rgb, float size) {
		return new DustParticleOptions(rgb & 0xFFFFFF, size);
	}

	static Vec3 flat(Vec3 v) {
		Vec3 f = new Vec3(v.x, 0, v.z);
		return f.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : f.normalize();
	}

	static Vec3 mid(LivingEntity e) {
		return e.position().add(0, e.getBbHeight() * 0.5, 0);
	}

	static boolean gone(Ctx c) {
		return c.p().isRemoved() || !c.p().isAlive();
	}

	/** Two vectors perpendicular to dir (and each other), for drawing rings around a direction. */
	static Vec3[] basis(Vec3 dir) {
		Vec3 up = Math.abs(dir.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
		Vec3 right = dir.cross(up).normalize();
		Vec3 up2 = right.cross(dir).normalize();
		return new Vec3[]{right, up2};
	}

	static boolean valid(Ctx c, LivingEntity e) {
		if (e == c.p() || !e.isAlive() || String.valueOf(e.getType()).contains("armor_stand")) return false;
		if (e instanceof Player pl) {
			if (!Config.get().allowPvP) return false;
			if (pl.isSpectator() || pl.isCreative()) return false;
		}
		return true;
	}

	public static List<LivingEntity> around(Ctx c, Vec3 center, double r) {
		AABB box = new AABB(center.x - r - 1, center.y - r - 1, center.z - r - 1, center.x + r + 1, center.y + r + 1, center.z + r + 1);
		return c.level().getEntitiesOfClass(LivingEntity.class, box, e -> {
			double reach = r + e.getBbWidth() * 0.5;
			return valid(c, e) && mid(e).distanceToSqr(center) <= reach * reach;
		});
	}

	static void hit(Ctx c, LivingEntity e, float dmg, Vec3 knock) {
		if (dmg > 0) Compat.hurt(c.level(), c.p(), e, dmg);
		if (knock != null) Compat.push(e, knock);
	}

	/* ============================== shared helpers ============================== */

	static Vec3 hand(Ctx c) {
		return c.p().getEyePosition().add(c.p().getLookAngle().scale(1.3)).add(0, -0.45, 0);
	}

	/** Keep effect entities glued to the caster for a while. */
	static void follow(Ctx c, List<Disp> list, int ticks, double yOff) {
		for (int t = 2; t <= ticks; t += 2) {
			Sched.at(c.server(), t, () -> {
				if (!gone(c)) Disp.moveAll(list, c.p().position().add(0, yOff, 0));
			});
		}
	}

	static Vec3 ground(Ctx c, Vec3 p) {
		Vec3 s = Terrain.surface(c.level(), p.x, p.y, p.z, 2, 10);
		return s == null ? p : s;
	}

	static double distToSeg(Vec3 p, Vec3 a, Vec3 b) {
		Vec3 ab = b.subtract(a);
		double l2 = ab.lengthSqr();
		double t = l2 < 1e-9 ? 0 : Math.max(0, Math.min(1, p.subtract(a).dot(ab) / l2));
		return p.distanceTo(a.add(ab.scale(t)));
	}

	/** Everything within {@code r} of the segment a->b. */
	static List<LivingEntity> alongSegment(Ctx c, Vec3 a, Vec3 b, double r) {
		AABB box = new AABB(Math.min(a.x, b.x) - r - 1, Math.min(a.y, b.y) - r - 1, Math.min(a.z, b.z) - r - 1,
				Math.max(a.x, b.x) + r + 1, Math.max(a.y, b.y) + r + 1, Math.max(a.z, b.z) + r + 1);
		return c.level().getEntitiesOfClass(LivingEntity.class, box,
				e -> valid(c, e) && distToSeg(mid(e), a, b) <= r + e.getBbWidth() * 0.5);
	}

	/** A big explosion at a point: crater, debris, shockwave rings, flash. Used by projectiles and slams. */
	public static void impact(Ctx c, Vec3 at, double radius, float dmg, int color, boolean crater) {
		Pal pal = Pal.of(color);
		ServerLevel l = c.level();
		Compat.sfxSmash(l, at);
		Vec3 g = ground(c, at);
		boolean onGround = g.y >= at.y - 2.5;
		Vec3 base = onGround ? g : at;
		Show.flare(l, at.add(0, Math.min(1.0, radius * 0.3), 0), pal, radius * 2.8, 10);
		Show.ring(l, base.add(0, 0.12, 0), pal, radius * 0.25, radius * 1.4, 8);
		Sched.at(c.server(), 3, () -> Show.ring(l, base.add(0, 0.12, 0), Pal.WHITE, radius * 0.2, radius * 1.1, 8));
		if (radius >= 3) Show.circle(l, base.add(0, 0.08, 0), pal, radius * 1.1, 26, 20);
		Show.shake(l, at, 30 + radius * 4, Math.min(2.2, 0.35 + radius * 0.14), 10 + (int) radius * 2);
		Compat.particle(l, ParticleTypes.EXPLOSION_EMITTER, at, 1, 0, 0);
		if (crater && radius >= 1.6 && Terrain.enabled()) {
			double cr = Math.min(8.0, radius * 0.9);
			Terrain.carve(l, c.p().getUUID(), Terrain.sphere(base.add(0, -cr * 0.35, 0), cr), base, 0.22, 0.65 + radius * 0.06);
			Terrain.fling(l, base, radius * 1.4, 10 + (int) (radius * 3), 0.6 + radius * 0.07);
		}
		for (LivingEntity e : around(c, at, radius)) {
			hit(c, e, dmg, flat(mid(e).subtract(at)).scale(0.8 + radius * 0.08).add(0, 0.45, 0));
		}
	}

	/* ============================ visual flourishes ============================ */

	/** Charge-up: ground magic circle, a swelling orb at the hand, converging sparks, screen tint. */
	public static void charge(Ctx c, int color, int ticks) {
		Pal pal = Pal.of(color);
		ServerLevel l = c.level();
		Compat.sfxCharge(l, c.p().position());
		Vec3 feet = c.p().position();
		Show.circle(l, ground(c, feet).add(0, 0.06, 0), pal, 2.6 + ticks * 0.05, ticks + 4, 16);
		if (ticks >= 8) {
			List<Disp> orb = Show.sphere(l, hand(c), pal, 0.7 + ticks * 0.015, ticks + 2, 30);
			for (int t = 1; t <= ticks; t += 2) {
				Sched.at(c.server(), t, () -> {
					if (!gone(c)) Disp.moveAll(orb, hand(c));
				});
			}
		}
		Show.tint(c.p(), color, ticks + 6);
		if (ticks >= 18) Show.bars(c.p(), ticks + 30);
		for (int t = 0; t < ticks; t++) {
			final int tt = t;
			Sched.at(c.server(), t, () -> {
				if (gone(c)) return;
				Vec3 hnd = hand(c);
				Vec3[] b = basis(c.p().getLookAngle());
				double rad = 2.0 * (1.0 - (double) tt / ticks) + 0.12;
				for (int i = 0; i < 5; i++) {
					double a = tt * 0.8 + i * Math.PI * 2 / 5;
					Vec3 pt = hnd.add(b[0].scale(Math.cos(a) * rad)).add(b[1].scale(Math.sin(a) * rad));
					Compat.particle(c.level(), dust(color, 1.2f), pt, 1, 0.0, 0);
				}
				if (tt % 4 == 0) Compat.particle(c.level(), ParticleTypes.END_ROD, c.p().position().add(0, 0.2, 0), 3, 0.9, 0.15);
				if (tt % 8 == 0) Show.shake(l, c.p().position(), 24, 0.12 + 0.35 * tt / ticks, 6);
			});
		}
	}

	/** Orbiting wire-sphere and ground circle that follow the caster. */
	public static void aura(Ctx c, int color, int ticks) {
		Pal pal = Pal.of(color);
		ServerLevel l = c.level();
		List<Disp> parts = new ArrayList<>(Show.wireSphere(l, c.p().position().add(0, 1.0, 0), pal, 1.5, ticks, 18));
		parts.add(Show.circle(l, c.p().position().add(0, 0.06, 0), pal, 2.0, ticks, -14));
		List<Disp> low = new ArrayList<>(parts);
		for (int t = 2; t <= ticks; t += 2) {
			Sched.at(c.server(), t, () -> {
				if (gone(c)) return;
				Vec3 p = c.p().position();
				for (int i = 0; i < parts.size() - 1; i++) parts.get(i).moveTo(p.add(0, 1.0, 0));
				parts.get(parts.size() - 1).moveTo(p.add(0, 0.06, 0));
			});
		}
		Show.pillar(l, c.p().position(), pal, 4.5, 0.5, 4, Math.max(2, ticks / 3), 8);
		Show.flare(l, c.p().position().add(0, 1.0, 0), pal, 3.5, 12);
		Compat.sfxBuff(l, c.p().position());
	}

	/** Shielding dome: large wire-sphere, ground circle, rising motes. Static so allies can stand in it. */
	public static void dome(Ctx c, int color) {
		Pal pal = Pal.of(color);
		ServerLevel l = c.level();
		Vec3 o = ground(c, c.p().position());
		Compat.sfxHoly(l, o);
		Show.wireSphere(l, o.add(0, 1.2, 0), pal, 3.4, 70, 10);
		Show.circle(l, o.add(0, 0.06, 0), pal, 3.4, 70, 10);
		Show.circle(l, o.add(0, 0.09, 0), Pal.WHITE, 2.2, 70, -16);
		Show.pillar(l, o, pal, 6, 0.8, 5, 30, 12);
		Show.ring(l, o.add(0, 0.1, 0), pal, 0.5, 4.2, 10);
		Show.flare(l, o.add(0, 1.2, 0), pal, 5, 14);
		Compat.particle(l, ParticleTypes.END_ROD, o.add(0, 1, 0), 24, 1.2, 0.05);
	}

	/* ================================= attacks ================================= */

	/** Instant cone damage with a giant sweeping crescent. */
	public static void slash(Ctx c, double range, double arcDeg, float dmg, double knock, int color) {
		Pal pal = Pal.of(color);
		Compat.sfxSlash(c.level(), c.p().position());
		Vec3 eye = c.p().getEyePosition();
		Vec3 fwd = flat(c.p().getLookAngle());
		double cos = Math.cos(Math.toRadians(arcDeg / 2));
		Vec3 centre = c.p().position().add(0, 1.1, 0);
		double tilt = (c.level().getRandom().nextBoolean() ? 1 : -1) * (10 + c.level().getRandom().nextInt(35));
		Show.slash(c.level(), centre, fwd, range * 1.05, Math.max(120, arcDeg), tilt, pal);
		Sched.at(c.server(), 1, () -> Show.slash(c.level(), centre.add(0, 0.15, 0), fwd, range * 0.8, Math.max(120, arcDeg), tilt * -0.6, Pal.WHITE));
		for (LivingEntity e : around(c, c.p().position(), range + 1)) {
			Vec3 to = mid(e).subtract(eye);
			if (to.length() > range + 0.8) continue;
			if (flat(to).dot(fwd) < cos) continue;
			hit(c, e, dmg, fwd.scale(knock).add(0, 0.3, 0));
			Show.flare(c.level(), mid(e), pal, 2.2, 8);
		}
		int n = 5;
		for (int i = 0; i < n; i++) {
			final double ang = Math.toRadians(-arcDeg / 2 + arcDeg * i / (n - 1));
			Sched.at(c.server(), i, () -> {
				Vec3 d = fwd.yRot((float) ang);
				Compat.particle(c.level(), ParticleTypes.SWEEP_ATTACK, eye.add(d.scale(range * 0.75)).add(0, -0.4, 0), 1, 0, 0);
			});
		}
		if (range >= 5) Show.shake(c.level(), c.p().position(), 20, 0.25, 6);
	}

	/**
	 * Giant beam. Layered energy column, muzzle circles, a trench carved through everything in its path,
	 * blocks thrown up, and an impact crater where it ends.
	 */
	public static void beam(Ctx c, double range, double radius, float dmg, int color, int chargeTicks) {
		if (chargeTicks > 0) charge(c, color, chargeTicks);
		Sched.at(c.server(), Math.max(0, chargeTicks), () -> {
			if (gone(c)) return;
			Pal pal = Pal.of(color);
			ServerLevel l = c.level();
			Vec3 dir = c.p().getLookAngle();
			double lead = Math.min(7.0, 1.0 + radius * 2.2 * 0.45);
			Vec3 start = c.p().getEyePosition().add(dir.scale(lead)).add(0, -0.35, 0);
			boolean big = radius >= 1.8;
			Vec3 end = big && Terrain.enabled()
					? start.add(dir.scale(range))
					: Compat.rayEnd(l, c.p(), start, dir, range);
			double len = end.subtract(start).length();
			double w = radius * 2.2;
			int hold = big ? 14 : 5;
			Compat.sfxSonic(l, start);
			if (big) Compat.sfxRumble(l, start);
			Show.beam(l, start, dir, len, w, pal, 4, hold, 10);
			Show.flash(c.p(), 0xFFFFFF, 6);
			Show.shake(l, start, 60, big ? 1.4 + radius * 0.2 : 0.3, big ? 30 : 6);

			// damage along the beam, progressively as it shoots out
			Set<LivingEntity> hits = new HashSet<>();
			final double perTick = Math.max(10, len / 4);
			int chunks = (int) Math.ceil(len / perTick);
			for (int k = 0; k < chunks; k++) {
				final int kk = k;
				Sched.at(c.server(), k, () -> {
					Vec3 a = start.add(dir.scale(kk * perTick));
					Vec3 b = start.add(dir.scale(Math.min(len, (kk + 1) * perTick)));
					for (LivingEntity e : alongSegment(c, a, b, radius)) {
						if (hits.add(e)) {
							hit(c, e, dmg, dir.scale(1.1).add(0, 0.4, 0));
							Show.flare(l, mid(e), pal, 3.0, 10);
						}
					}
				});
			}
			// destruction: trench + impact crater
			if (big && Terrain.enabled()) {
				double cr = Math.min(6.0, radius * 1.15);
				Terrain.carve(l, c.p().getUUID(), Terrain.tunnel(start, end, cr), start, 0.035, 1.0);
				Sched.at(c.server(), 5, () -> {
					Vec3 stop = Compat.rayEnd(l, c.p(), start, dir, len);
					impact(c, stop, Math.min(9.0, radius * 1.9), dmg * 0.5f, color, true);
				});
			} else {
				Sched.at(c.server(), 3, () -> impact(c, end, Math.max(1.5, radius * 1.4), 0f, color, false));
			}
			Sched.at(c.server(), 2, () -> {
				for (double d = 0; d <= len; d += 3.0) {
					Compat.particle(l, ParticleTypes.END_ROD, start.add(dir.scale(d)), 2, radius * 0.5, 0.05);
				}
			});
		});
	}

	/** Expanding shockwave around the caster: rings, a torn trench, flung blocks. */
	public static void nova(Ctx c, double radius, float dmg, double knock, int color) {
		Pal pal = Pal.of(color);
		ServerLevel l = c.level();
		Vec3 o = c.p().position();
		Vec3 g = ground(c, o);
		Compat.sfxBlast(l, o);
		Show.circle(l, g.add(0, 0.07, 0), pal, radius * 0.95, 30, 22);
		Show.ring(l, g.add(0, 0.12, 0), pal, 0.5, radius * 1.05, 9);
		Sched.at(c.server(), 3, () -> Show.ring(l, g.add(0, 0.14, 0), Pal.WHITE, 0.5, radius * 0.9, 8));
		Sched.at(c.server(), 5, () -> Show.ring(l, g.add(0, 0.16, 0), pal, 0.5, radius * 0.7, 8));
		Show.flare(l, o.add(0, 1.0, 0), pal, radius * 1.6, 12);
		Show.pillar(l, g, pal, radius * 1.2, 1.4, 3, 4, 8);
		Show.shake(l, o, 28 + radius * 3, Math.min(1.6, 0.3 + radius * 0.1), 12);
		if (radius >= 5) {
			Terrain.ringTrench(l, c.p().getUUID(), g, radius * 0.9, Math.max(3, (int) (radius / 1.6)));
		}
		Terrain.fling(l, g, radius, 8 + (int) (radius * 2.5), 0.5 + radius * 0.05);
		Compat.particle(l, ParticleTypes.EXPLOSION, o.add(0, 0.4, 0), 2, radius * 0.25, 0);
		Set<LivingEntity> hits = new HashSet<>();
		int steps = Math.max(3, (int) Math.ceil(radius / 1.25));
		for (int k = 1; k <= steps; k++) {
			final double r = radius * k / steps;
			Sched.at(c.server(), k - 1, () -> {
				for (LivingEntity e : around(c, o, r + 0.8)) {
					if (hits.add(e)) {
						hit(c, e, dmg, flat(mid(e).subtract(o)).scale(knock).add(0, 0.4, 0));
						Show.flare(l, mid(e), pal, 2.0, 8);
					}
				}
			});
		}
	}

	/** Burst of speed that damages anything run through, leaving light-trail afterimages. */
	public static void dash(Ctx c, double power, float dmg, int color) {
		Pal pal = Pal.of(color);
		ServerLevel l = c.level();
		Compat.sfxDash(l, c.p().position());
		Vec3 dir = flat(c.p().getLookAngle());
		Vec3 start = c.p().position().add(0, 1.0, 0);
		Show.circleFacing(l, start.add(dir.scale(0.8)), dir, pal, 2.2, 10, 40);
		Show.flare(l, start, pal, 3.2, 8);
		Compat.push(c.p(), dir.scale(power).add(0, 0.12, 0));
		Set<LivingEntity> hits = new HashSet<>();
		for (int i = 1; i <= 8; i++) {
			final int ii = i;
			Sched.at(c.server(), i, () -> {
				if (gone(c)) return;
				Vec3 p = c.p().position().add(0, 0.9, 0);
				Show.flare(l, p, pal, 2.4, 7);
				if (ii % 2 == 0) Show.ring(l, c.p().position().add(0, 0.1, 0), pal, 0.4, 2.4, 6);
				Compat.particle(l, ParticleTypes.CLOUD, p, 3, 0.25, 0.02);
				if (dmg > 0) {
					for (LivingEntity e : around(c, p, 1.9)) {
						if (hits.add(e)) {
							hit(c, e, dmg, dir.scale(0.8).add(0, 0.3, 0));
							Show.flare(l, mid(e), Pal.WHITE, 2.6, 8);
						}
					}
				}
			});
		}
		Sched.at(c.server(), 8, () -> {
			Vec3 e = c.p().position().add(0, 1.0, 0);
			Show.slash(l, e, dir, 3.4, 150, 0, pal);
			Show.line(l, start, e, pal, 0.9, 10);
		});
	}

	/** Jump forward and crash down: a crater, flung blocks and shockwaves when you land. */
	public static void leapSlam(Ctx c, double up, double fwd, double radius, float dmg, int color) {
		Pal pal = Pal.of(color);
		ServerLevel l = c.level();
		Compat.sfxDash(l, c.p().position());
		Vec3 dir = flat(c.p().getLookAngle());
		Show.circle(l, ground(c, c.p().position()).add(0, 0.06, 0), pal, 2.6, 18, 25);
		Show.ring(l, c.p().position().add(0, 0.1, 0), pal, 0.4, 3.2, 8);
		Terrain.fling(l, c.p().position(), 2.5, 10, 0.5);
		Compat.effect(c.p(), MobEffects.RESISTANCE, 100, 3);
		Compat.push(c.p(), dir.scale(fwd).add(0, up, 0));
		final boolean[] landed = {false};
		for (int i = 4; i <= 60; i++) {
			Sched.at(c.server(), i, () -> {
				if (landed[0] || gone(c)) return;
				if (i0(c)) {
					Show.flare(l, c.p().position().add(0, 0.8, 0), pal, 2.2, 6);
				}
				if (Compat.onGround(c.p())) {
					landed[0] = true;
					impact(c, c.p().position(), radius, dmg, color, true);
				}
			});
		}
	}

	private static boolean i0(Ctx c) {
		return !gone(c);
	}

	/** A travelling projectile: light-spear for pierce shots, glowing orb for explosive ones. */
	public static void bolt(Ctx c, double speed, double range, float dmg, double hitRadius, double blastRadius,
							boolean pierce, int color) {
		Compat.sfxShoot(c.level(), c.p().position());
		Vec3 dir = c.p().getLookAngle();
		boltDir(c, dir, speed, range, dmg, hitRadius, blastRadius, pierce, color);
	}

	/** Several bolts fanned across an arc. */
	public static void fan(Ctx c, int count, double spreadDeg, double speed, double range, float dmg,
						   double hitRadius, double blastRadius, boolean pierce, int color) {
		Compat.sfxShoot(c.level(), c.p().position());
		Vec3 base = c.p().getLookAngle();
		for (int i = 0; i < count; i++) {
			double off = count == 1 ? 0 : -spreadDeg / 2 + spreadDeg * i / (count - 1);
			boltDir(c, base.yRot((float) Math.toRadians(off)), speed, range, dmg, hitRadius, blastRadius, pierce, color);
		}
	}

	private static List<Disp> boltVisual(Ctx c, Vec3 start, Vec3 dir, Pal pal, double hr, double br, boolean pierce) {
		ServerLevel l = c.level();
		List<Disp> v = new ArrayList<>();
		if (br > 0) {
			double r = Math.max(0.5, Math.min(1.8, br * 0.38));
			v.addAll(Show.sphere(l, start, pal, r, 400, 40));
		} else {
			Quat look = Quat.look(dir);
			double w = Math.max(0.28, hr * 0.32);
			double len = 3.6;
			Disp core = Disp.block(l, start, "white_concrete", com.grailtrial.fx.Xf.bar(w * 0.4, w * 0.4, len).rot(look).anchor(.5, .5, .5));
			Disp body = Disp.block(l, start, pal.solid(), com.grailtrial.fx.Xf.bar(w * 0.8, w * 0.8, len * 0.96).rot(look).anchor(.5, .5, .5));
			Disp halo = Disp.block(l, start, pal.glass(), com.grailtrial.fx.Xf.bar(w * 1.9, w * 1.9, len * 1.1).rot(look).anchor(.5, .5, .5));
			v.add(core);
			v.add(body);
			v.add(halo);
			v.add(Show.circleFacing(l, start, dir, pal, 1.5, 400, 40));
		}
		return v;
	}

	private static void boltDir(Ctx c, Vec3 dir, double speed, double range, float dmg, double hr, double br,
								boolean pierce, int color) {
		Vec3 start = c.p().getEyePosition().add(dir.scale(0.8)).add(0, -0.2, 0);
		Pal pal = Pal.of(color);
		List<Disp> vis = boltVisual(c, start, dir, pal, hr, br, pierce);
		Show.flare(c.level(), start, pal, 2.5, 8);
		stepBolt(c, start, dir, speed, range, dmg, hr, br, pierce, color, new HashSet<>(), 0, vis);
	}

	private static void stepBolt(Ctx c, Vec3 pos, Vec3 dir, double speed, double remaining, float dmg, double hr,
								 double br, boolean pierce, int color, Set<LivingEntity> hits, int depth, List<Disp> vis) {
		Pal pal = Pal.of(color);
		if (remaining <= 0 || depth > 240) {
			Disp.killAll(vis, 1);
			if (br > 0) impact(c, pos, br, dmg, color, true);
			return;
		}
		Vec3 next = pos.add(dir.scale(speed));
		Vec3 wall = Compat.rayEnd(c.level(), c.p(), pos, dir, speed);
		boolean blocked = wall.distanceToSqr(next) > 1.0E-4;
		Vec3 target = blocked ? wall : next;
		Disp.moveAll(vis, target);
		if (depth % 2 == 0) Show.flare(c.level(), pos, pal, 1.3, 6);
		boolean impact = blocked;
		for (LivingEntity e : around(c, target, hr)) {
			if (!hits.add(e)) continue;
			if (br <= 0) {
				hit(c, e, dmg, dir.scale(0.8).add(0, 0.25, 0));
				Show.flare(c.level(), mid(e), Pal.WHITE, 2.6, 8);
			}
			if (!pierce) impact = true;
		}
		if (impact) {
			Disp.killAll(vis, 1);
			if (br > 0) impact(c, target, br, dmg, color, true);
			else {
				Show.flare(c.level(), target, pal, 3.0, 10);
				Show.ring(c.level(), target, pal, 0.3, 2.2, 6);
				if (blocked && Terrain.enabled()) {
					Terrain.carve(c.level(), c.p().getUUID(), Terrain.sphere(target.add(dir.scale(0.6)), 1.4), target, 0.3, 0.5);
				}
				Compat.particle(c.level(), ParticleTypes.CRIT, target, 12, 0.3, 0.2);
			}
			return;
		}
		final Vec3 np = target;
		final double rem = remaining - speed;
		Sched.later(c.server(), 1, () -> stepBolt(c, np, dir, speed, rem, dmg, hr, br, pierce, color, hits, depth + 1, vis));
	}

	/** Rain of light-spears from golden gates in the sky onto the spot you look at; they stab into the ground. */
	public static void volley(Ctx c, int count, float dmg, double area, int color) {
		Pal pal = Pal.of(color);
		ServerLevel l = c.level();
		Vec3 center = Compat.rayEnd(l, c.p(), c.p().getEyePosition(), c.p().getLookAngle(), 34);
		Compat.sfxGate(l, c.p().position());
		RandomSource rnd = l.getRandom();
		Vec3 down = new Vec3(0, -1, 0);
		int gates = Math.max(4, Math.min(9, count / 3));
		for (int i = 0; i < gates; i++) {
			double a = i * Math.PI * 2 / gates;
			Vec3 gp = center.add(Math.cos(a) * area * 0.55, 13 + rnd.nextInt(3), Math.sin(a) * area * 0.55);
			Show.circleFacing(l, gp, down, pal, 2.4 + rnd.nextDouble(), 52, i % 2 == 0 ? 20 : -20);
			Show.flare(l, gp, pal, 3.5, 12);
		}
		Show.circle(l, center.add(0, 0.08, 0), pal, area + 1, 56, 10);
		Show.tint(c.p(), color, 18);
		int span = 34;
		Set<LivingEntity> seen = new HashSet<>();
		for (int i = 0; i < count; i++) {
			double a = rnd.nextDouble() * Math.PI * 2;
			double r = Math.sqrt(rnd.nextDouble()) * area;
			final Vec3 gd = center.add(Math.cos(a) * r, 0, Math.sin(a) * r);
			final Vec3 ground = ground(c, gd.add(0, 6, 0));
			int delay = 6 + (int) ((long) i * span / Math.max(1, count));
			Sched.at(c.server(), delay, () -> {
				Vec3 top = ground.add(0, 15, 0);
				Quat look = Quat.look(down);
				Disp core = Disp.block(l, top, "white_concrete", com.grailtrial.fx.Xf.bar(0.12, 0.12, 4.2).rot(look));
				Disp halo = Disp.block(l, top, pal.glass(), com.grailtrial.fx.Xf.bar(0.5, 0.5, 4.8).rot(look));
				core.anim(1, 3, com.grailtrial.fx.Xf.bar(0.22, 0.22, 4.2).rot(look).off(0, -13, 0));
				halo.anim(1, 3, com.grailtrial.fx.Xf.bar(0.5, 0.5, 4.8).rot(look).off(0, -13, 0));
				core.kill(34);
				halo.kill(34);
				Sched.at(c.server(), 4, () -> {
					Show.flare(l, ground.add(0, 0.5, 0), pal, 3.0, 8);
					Show.ring(l, ground.add(0, 0.1, 0), pal, 0.3, 2.6, 6);
					Compat.particle(l, ParticleTypes.EXPLOSION, ground.add(0, 0.4, 0), 1, 0.1, 0);
					if (Terrain.enabled()) {
						Terrain.carve(l, c.p().getUUID(), Terrain.sphere(ground.add(0, -0.6, 0), 1.7), ground, 0.35, 0.6);
					}
					for (LivingEntity e : around(c, ground.add(0, 0.5, 0), 2.3)) {
						hit(c, e, dmg, new Vec3(0, 0.45, 0));
					}
				});
			});
		}
		Show.shake(l, center, 40, 0.5, 36);
	}

	/** Telegraphed pillar of light from the sky: a huge column, shockwaves and a crater. */
	public static void sky(Ctx c, double reach, double radius, float dmg, int color, int delayTicks) {
		Pal pal = Pal.of(color);
		ServerLevel l = c.level();
		Vec3 aim = Compat.rayEnd(l, c.p(), c.p().getEyePosition(), c.p().getLookAngle(), reach);
		Vec3 center = ground(c, aim.add(0, 1, 0));
		Compat.sfxCharge(l, center);
		Show.circle(l, center.add(0, 0.07, 0), pal, radius * 1.4, delayTicks + 10, 22);
		Show.circle(l, center.add(0, 0.09, 0), Pal.WHITE, radius * 0.8, delayTicks + 10, -30);
		Show.tint(c.p(), color, delayTicks);
		for (int t = 0; t < delayTicks; t += 4) {
			final int tt = t;
			Sched.at(c.server(), t, () -> {
				Show.ring(l, center.add(0, 0.12, 0), pal, radius * 1.5, radius * 0.4, 5);
				Show.flare(l, center.add(0, 2 + tt * 0.2, 0), pal, 1.5 + tt * 0.1, 6);
			});
		}
		Sched.at(c.server(), delayTicks, () -> {
			Compat.sfxThunder(l, center);
			Compat.sfxSonic(l, center);
			Show.pillar(l, center.add(0, -0.5, 0), pal, 60, radius * 1.7, 3, 12, 12);
			Show.flash(c.p(), 0xFFFFFF, 6);
			impact(c, center.add(0, 0.4, 0), radius * 1.15, dmg, color, true);
			Show.shake(l, center, 60, 1.2, 24);
		});
	}

	/** Spikes burst from the ground in front of the caster. */
	public static void erupt(Ctx c, double radius, int count, float dmg, int color) {
		Pal pal = Pal.of(color);
		ServerLevel l = c.level();
		Vec3 center = ground(c, c.p().position().add(flat(c.p().getLookAngle()).scale(radius * 0.7)));
		Compat.sfxBlast(l, center);
		Show.circle(l, center.add(0, 0.07, 0), pal, radius * 1.1, 40, 18);
		Show.ring(l, center.add(0, 0.12, 0), pal, 0.5, radius * 1.2, 8);
		Show.spikes(l, center, radius, count * 2, 5.5, "pointed_dripstone", 30);
		Show.spikes(l, center, radius * 0.8, count, 3.5, pal.glass(), 26);
		Terrain.fling(l, center, radius, 14, 0.7);
		Show.shake(l, center, 40, 0.8, 16);
		RandomSource rnd = l.getRandom();
		for (int i = 0; i < count; i++) {
			double a = rnd.nextDouble() * Math.PI * 2;
			double r = Math.sqrt(rnd.nextDouble()) * radius;
			final Vec3 pt = center.add(Math.cos(a) * r, 0, Math.sin(a) * r);
			Sched.at(c.server(), 2 + i * 2, () -> {
				Show.flare(l, pt.add(0, 0.8, 0), pal, 2.4, 7);
				if (Terrain.enabled()) Terrain.carve(l, c.p().getUUID(), Terrain.sphere(pt.add(0, -0.5, 0), 1.3), pt, 0.3, 0.5);
				for (LivingEntity e : around(c, pt.add(0, 0.5, 0), 2.0)) {
					hit(c, e, dmg, new Vec3(0, 0.9, 0));
				}
			});
		}
	}

	/* ============================== movement / control ============================== */

	public static void blink(Ctx c, double dist, int color) {
		Pal pal = Pal.of(color);
		ServerLevel l = c.level();
		Vec3 start = c.p().position();
		Vec3 eye = c.p().getEyePosition();
		Vec3 dir = c.p().getLookAngle();
		Vec3 end = Compat.rayEnd(l, c.p(), eye, dir, dist);
		boolean clear = end.subtract(eye).length() >= dist - 0.01;
		Vec3 dest = (clear ? end : end.subtract(dir.scale(0.6))).subtract(0, c.p().getEyeHeight(), 0);
		for (int i = 0; i < 5; i++) {
			if (Compat.fits(l, c.p(), dest)) break;
			dest = dest.add(0, 0.5, 0);
		}
		Show.circle(l, ground(c, start).add(0, 0.06, 0), pal, 2.2, 14, 40);
		Show.flare(l, start.add(0, 1, 0), pal, 3.5, 10);
		Show.line(l, start.add(0, 1, 0), dest.add(0, 1, 0), pal, 0.7, 12);
		Compat.particle(l, ParticleTypes.PORTAL, start.add(0, 1, 0), 40, 0.4, 0.5);
		Compat.sfxBlink(l, start);
		Compat.teleport(c.p(), dest);
		final Vec3 d2 = dest;
		Show.circle(l, ground(c, d2).add(0, 0.06, 0), pal, 2.2, 14, -40);
		Show.flare(l, d2.add(0, 1, 0), pal, 3.5, 10);
		Show.ring(l, d2.add(0, 0.1, 0), pal, 0.3, 2.8, 7);
		Compat.particle(l, ParticleTypes.PORTAL, d2.add(0, 1, 0), 40, 0.4, 0.5);
		Compat.sfxBlink(l, d2);
	}

	/** Black-hole pull: a dark orb above you drags everything nearby into a spiral. */
	public static void pull(Ctx c, double radius, double strength, int color) {
		Pal pal = Pal.of(color);
		ServerLevel l = c.level();
		Vec3 o = c.p().position().add(0, 1, 0);
		Compat.sfxGate(l, o);
		Show.sphere(l, o.add(0, 1.6, 0), Pal.DARK, 1.1, 26, 70);
		Show.flare(l, o.add(0, 1.6, 0), pal, 4, 12);
		Show.circle(l, ground(c, c.p().position()).add(0, 0.07, 0), pal, radius, 26, 30);
		for (int k = 0; k < 3; k++) {
			Sched.at(c.server(), 1 + k * 3, () -> Show.ring(l, ground(c, c.p().position()).add(0, 0.12, 0), pal, radius, 0.6, 9));
		}
		for (LivingEntity e : around(c, o, radius)) {
			Vec3 to = o.subtract(mid(e));
			if (to.lengthSqr() < 0.25) continue;
			Compat.push(e, to.normalize().scale(strength).add(0, 0.2, 0));
			Show.line(l, o.add(0, 1.6, 0), mid(e), pal, 0.35, 10);
		}
		Show.shake(l, o, 20, 0.3, 14);
	}

	public static void stun(Ctx c, double radius, int seconds, int color) {
		Pal pal = Pal.of(color);
		ServerLevel l = c.level();
		Vec3 o = c.p().position();
		Compat.sfxThunder(l, o);
		Show.ring(l, ground(c, o).add(0, 0.12, 0), pal, 0.5, radius, 8);
		for (LivingEntity e : around(c, o, radius)) {
			Compat.effect(e, MobEffects.SLOWNESS, seconds * 20, 4);
			Compat.effect(e, MobEffects.WEAKNESS, seconds * 20, 1);
			Compat.effect(e, MobEffects.GLOWING, seconds * 20, 0);
			Show.circle(l, ground(c, e.position()).add(0, 0.07, 0), pal, 1.5, Math.min(seconds * 20, 100), 30);
			Show.pillar(l, e.position(), pal, 3.2, 0.35, 3, Math.min(seconds * 20, 100) - 14, 8);
			Compat.particle(l, dust(color, 1.6f), mid(e), 14, 0.5, 0.05);
		}
		Compat.particle(l, ParticleTypes.ELECTRIC_SPARK, o.add(0, 1, 0), 40, radius * 0.4, 0.4);
	}

	/* ============================== buffs / debuffs ============================== */

	public static void self(Ctx c, Holder<MobEffect> effect, int seconds, int amp) {
		Compat.effect(c.p(), effect, seconds * 20, amp);
	}

	public static void team(Ctx c, double radius, Holder<MobEffect> effect, int seconds, int amp) {
		Compat.sfxBuff(c.level(), c.p().position());
		for (ServerPlayer sp : c.level().players()) {
			if (!sp.isSpectator() && sp.distanceToSqr(c.p()) <= radius * radius) {
				Compat.effect(sp, effect, seconds * 20, amp);
				Compat.particle(c.level(), ParticleTypes.HAPPY_VILLAGER, sp.position().add(0, 1, 0), 10, 0.5, 0.1);
			}
		}
	}

	public static void foes(Ctx c, double radius, Holder<MobEffect> effect, int seconds, int amp) {
		for (LivingEntity e : around(c, c.p().position(), radius)) {
			Compat.effect(e, effect, seconds * 20, amp);
			Compat.particle(c.level(), ParticleTypes.WITCH, mid(e), 8, 0.4, 0.05);
		}
	}

	public static void burn(Ctx c, double radius, int seconds) {
		for (LivingEntity e : around(c, c.p().position(), radius)) {
			Compat.ignite(e, seconds);
		}
	}

	public static void heal(Ctx c, float amount) {
		c.p().heal(amount);
		Compat.particle(c.level(), ParticleTypes.HEART, c.p().position().add(0, 1.4, 0), 8, 0.5, 0.05);
	}
}
