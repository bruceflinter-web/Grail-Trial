package com.grailtrial.logic;

import com.grailtrial.Config;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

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

	/* ============================ visual flourishes ============================ */

	/** Swirling energy converges on the caster's hands before a big attack. */
	public static void charge(Ctx c, int color, int ticks) {
		Compat.sfxCharge(c.level(), c.p().position());
		for (int t = 0; t < ticks; t++) {
			final int tt = t;
			Sched.at(c.server(), t, () -> {
				if (gone(c)) return;
				Vec3 look = c.p().getLookAngle();
				Vec3 hand = c.p().getEyePosition().add(look.scale(1.2)).add(0, -0.3, 0);
				Vec3[] b = basis(look);
				double rad = 1.6 * (1.0 - (double) tt / ticks) + 0.12;
				int pts = 9;
				for (int i = 0; i < pts; i++) {
					double a = tt * 0.8 + i * Math.PI * 2 / pts;
					Vec3 pt = hand.add(b[0].scale(Math.cos(a) * rad)).add(b[1].scale(Math.sin(a) * rad));
					Compat.particle(c.level(), dust(color, 1.2f), pt, 1, 0.0, 0);
				}
				Compat.particle(c.level(), ParticleTypes.END_ROD, hand, 1, 0.1, 0.02);
				if (tt % 6 == 0) Compat.particle(c.level(), ParticleTypes.ENCHANT, c.p().position().add(0, 1, 0), 12, 0.6, 0.4);
			});
		}
	}

	/** Rotating ring that follows the caster. */
	public static void aura(Ctx c, int color, int ticks) {
		for (int t = 0; t < ticks; t += 2) {
			final int tt = t;
			Sched.at(c.server(), t, () -> {
				if (gone(c)) return;
				Vec3 o = c.p().position();
				double y = (tt % 24) / 24.0 * 2.0;
				for (int i = 0; i < 10; i++) {
					double a = tt * 0.35 + i * Math.PI * 2 / 10;
					Compat.particle(c.level(), dust(color, 1.1f), o.add(Math.cos(a) * 0.95, y, Math.sin(a) * 0.95), 1, 0, 0);
				}
			});
		}
	}

	/** A shimmering dome of light, used by shield / healing abilities. */
	public static void dome(Ctx c, int color) {
		Compat.sfxHoly(c.level(), c.p().position());
		Vec3 o = c.p().position();
		for (int k = 0; k < 6; k++) {
			final double yy = 0.2 + k * 0.38;
			final double rr = Math.sqrt(Math.max(0.05, 1.0 - Math.pow((yy - 1.0) / 1.25, 2))) * 1.5;
			Sched.at(c.server(), k, () -> {
				for (int i = 0; i < 18; i++) {
					double a = i * Math.PI * 2 / 18;
					Compat.particle(c.level(), dust(color, 1.4f), o.add(Math.cos(a) * rr, yy, Math.sin(a) * rr), 1, 0, 0);
				}
			});
		}
		Compat.particle(c.level(), ParticleTypes.END_ROD, o.add(0, 1, 0), 16, 0.6, 0.05);
	}

	/* ================================= attacks ================================= */

	/** Instant cone damage with a swept arc of particles. */
	public static void slash(Ctx c, double range, double arcDeg, float dmg, double knock, int color) {
		Compat.sfxSlash(c.level(), c.p().position());
		Vec3 eye = c.p().getEyePosition();
		Vec3 fwd = flat(c.p().getLookAngle());
		double cos = Math.cos(Math.toRadians(arcDeg / 2));
		for (LivingEntity e : around(c, c.p().position(), range + 1)) {
			Vec3 to = mid(e).subtract(eye);
			if (to.length() > range + 0.8) continue;
			if (flat(to).dot(fwd) < cos) continue;
			hit(c, e, dmg, fwd.scale(knock).add(0, 0.3, 0));
		}
		int n = 5;
		for (int i = 0; i < n; i++) {
			final double ang = Math.toRadians(-arcDeg / 2 + arcDeg * i / (n - 1));
			Sched.at(c.server(), i, () -> {
				Vec3 d = fwd.yRot((float) ang);
				for (double r = range * 0.3; r <= range; r += Math.max(0.35, range * 0.12)) {
					Compat.particle(c.level(), dust(color, 1.5f), eye.add(d.scale(r)).add(0, -0.5, 0), 1, 0.03, 0);
				}
				Compat.particle(c.level(), ParticleTypes.SWEEP_ATTACK, eye.add(d.scale(range * 0.75)).add(0, -0.4, 0), 1, 0, 0);
			});
		}
	}

	/** Long beam that visibly travels outward, hitting everything it touches once. */
	public static void beam(Ctx c, double range, double radius, float dmg, int color, int chargeTicks) {
		if (chargeTicks > 0) charge(c, color, chargeTicks);
		Sched.at(c.server(), Math.max(0, chargeTicks), () -> {
			if (gone(c)) return;
			Compat.sfxBeam(c.level(), c.p().position());
			Vec3 start = c.p().getEyePosition().add(0, -0.25, 0);
			Vec3 dir = c.p().getLookAngle();
			Vec3 end = Compat.rayEnd(c.level(), c.p(), start, dir, range);
			double len = end.subtract(start).length();
			Vec3[] b = basis(dir);
			Set<LivingEntity> hits = new HashSet<>();
			final double perTick = 7.0;
			int chunks = Math.max(1, (int) Math.ceil(len / perTick));
			for (int k = 0; k < chunks; k++) {
				final int kk = k;
				Sched.at(c.server(), k, () -> {
					double from = kk * perTick;
					double to = Math.min(len, (kk + 1) * perTick);
					for (double d = from; d <= to; d += 0.5) {
						Vec3 pt = start.add(dir.scale(d));
						Compat.particle(c.level(), dust(color, 2.4f), pt, 2, radius * 0.18, 0);
						Compat.particle(c.level(), ParticleTypes.END_ROD, pt, 1, radius * 0.4, 0.01);
						double a = d * 1.4;
						Vec3 spiral = pt.add(b[0].scale(Math.cos(a) * radius * 0.8)).add(b[1].scale(Math.sin(a) * radius * 0.8));
						Compat.particle(c.level(), dust(color, 1.2f), spiral, 1, 0, 0);
						for (LivingEntity e : around(c, pt, radius)) {
							if (hits.add(e)) hit(c, e, dmg, dir.scale(0.9).add(0, 0.3, 0));
						}
					}
					if (kk == chunks - 1) {
						Compat.particle(c.level(), ParticleTypes.EXPLOSION, end, 3, radius * 0.6, 0);
						Compat.particle(c.level(), dust(color, 3.0f), end, 24, radius, 0.1);
						Compat.sfxBlast(c.level(), end);
					}
				});
			}
		});
	}

	/** Expanding shockwave ring around the caster. */
	public static void nova(Ctx c, double radius, float dmg, double knock, int color) {
		Vec3 o = c.p().position();
		Compat.sfxBlast(c.level(), o);
		Set<LivingEntity> hits = new HashSet<>();
		int steps = Math.max(3, (int) Math.ceil(radius / 1.25));
		for (int k = 1; k <= steps; k++) {
			final double r = radius * k / steps;
			Sched.at(c.server(), k - 1, () -> {
				int pts = (int) Math.min(90, 14 + r * 10);
				for (int i = 0; i < pts; i++) {
					double a = i * Math.PI * 2 / pts;
					Vec3 pt = o.add(Math.cos(a) * r, 0.15, Math.sin(a) * r);
					Compat.particle(c.level(), dust(color, 1.7f), pt, 1, 0.05, 0);
					if (i % 3 == 0) Compat.particle(c.level(), ParticleTypes.END_ROD, pt.add(0, 0.2, 0), 1, 0.05, 0.02);
				}
				for (LivingEntity e : around(c, o, r + 0.8)) {
					if (hits.add(e)) hit(c, e, dmg, flat(mid(e).subtract(o)).scale(knock).add(0, 0.35, 0));
				}
			});
		}
	}

	/** Burst of speed that damages anything run through. */
	public static void dash(Ctx c, double power, float dmg, int color) {
		Compat.sfxDash(c.level(), c.p().position());
		Vec3 dir = flat(c.p().getLookAngle());
		Compat.push(c.p(), dir.scale(power).add(0, 0.12, 0));
		Set<LivingEntity> hits = new HashSet<>();
		for (int i = 1; i <= 8; i++) {
			Sched.at(c.server(), i, () -> {
				if (gone(c)) return;
				Vec3 p = c.p().position().add(0, 0.9, 0);
				for (int j = 0; j < 6; j++) {
					Compat.particle(c.level(), dust(color, 1.4f), p.add(dir.scale(-0.25 * j)), 1, 0.25, 0);
				}
				Compat.particle(c.level(), ParticleTypes.CLOUD, p, 2, 0.2, 0.01);
				if (dmg > 0) {
					for (LivingEntity e : around(c, p, 1.8)) {
						if (hits.add(e)) hit(c, e, dmg, dir.scale(0.7).add(0, 0.3, 0));
					}
				}
			});
		}
	}

	/** Jump forward and crash down with a shockwave when you land. */
	public static void leapSlam(Ctx c, double up, double fwd, double radius, float dmg, int color) {
		Compat.sfxDash(c.level(), c.p().position());
		Vec3 dir = flat(c.p().getLookAngle());
		Compat.push(c.p(), dir.scale(fwd).add(0, up, 0));
		final boolean[] landed = {false};
		for (int i = 4; i <= 60; i++) {
			Sched.at(c.server(), i, () -> {
				if (landed[0] || gone(c)) return;
				Compat.particle(c.level(), dust(color, 1.5f), c.p().position().add(0, 0.5, 0), 3, 0.25, 0);
				if (Compat.onGround(c.p())) {
					landed[0] = true;
					nova(c, radius, dmg, 1.2, color);
				}
			});
		}
	}

	/** A travelling projectile (spear throw, arrow, magic bolt) simulated tick by tick. */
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

	private static void boltDir(Ctx c, Vec3 dir, double speed, double range, float dmg, double hr, double br,
								boolean pierce, int color) {
		Vec3 start = c.p().getEyePosition().add(dir.scale(0.8)).add(0, -0.2, 0);
		stepBolt(c, start, dir, speed, range, dmg, hr, br, pierce, color, new HashSet<>(), 0);
	}

	private static void stepBolt(Ctx c, Vec3 pos, Vec3 dir, double speed, double remaining, float dmg, double hr,
								 double br, boolean pierce, int color, Set<LivingEntity> hits, int depth) {
		if (remaining <= 0 || depth > 240) {
			if (br > 0) blast(c, pos, br, dmg, color);
			return;
		}
		Vec3 next = pos.add(dir.scale(speed));
		Vec3 wall = Compat.rayEnd(c.level(), c.p(), pos, dir, speed);
		boolean blocked = wall.distanceToSqr(next) > 1.0E-4;
		Vec3 target = blocked ? wall : next;
		for (int i = 0; i < 4; i++) {
			Vec3 q = pos.add(target.subtract(pos).scale(i / 4.0));
			Compat.particle(c.level(), dust(color, 1.8f), q, 1, 0.05, 0);
			if (i % 2 == 0) Compat.particle(c.level(), ParticleTypes.END_ROD, q, 1, 0.04, 0.01);
		}
		boolean impact = blocked;
		for (LivingEntity e : around(c, target, hr)) {
			if (!hits.add(e)) continue;
			if (br <= 0) hit(c, e, dmg, dir.scale(0.8).add(0, 0.25, 0));
			if (!pierce) impact = true;
		}
		if (impact) {
			if (br > 0) blast(c, target, br, dmg, color);
			else Compat.particle(c.level(), ParticleTypes.CRIT, target, 12, 0.3, 0.2);
			return;
		}
		final Vec3 np = target;
		final double rem = remaining - speed;
		Sched.later(c.server(), 1, () -> stepBolt(c, np, dir, speed, rem, dmg, hr, br, pierce, color, hits, depth + 1));
	}

	static void blast(Ctx c, Vec3 at, double radius, float dmg, int color) {
		Compat.sfxBlast(c.level(), at);
		Compat.particle(c.level(), ParticleTypes.EXPLOSION, at, 2, radius * 0.3, 0);
		Compat.particle(c.level(), dust(color, 2.6f), at, 40, radius * 0.5, 0.1);
		Compat.particle(c.level(), ParticleTypes.END_ROD, at, 20, radius * 0.5, 0.15);
		for (LivingEntity e : around(c, at, radius)) {
			hit(c, e, dmg, flat(mid(e).subtract(at)).scale(0.8).add(0, 0.4, 0));
		}
	}

	/** Rain of projectiles falling from the sky onto the spot you are looking at. */
	public static void volley(Ctx c, int count, float dmg, double area, int color) {
		Vec3 center = Compat.rayEnd(c.level(), c.p(), c.p().getEyePosition(), c.p().getLookAngle(), 30);
		Compat.sfxGate(c.level(), c.p().position());
		RandomSource rnd = c.level().getRandom();
		for (int i = 0; i < 14; i++) {
			double a = i * Math.PI * 2 / 14;
			Compat.particle(c.level(), dust(color, 2.0f), center.add(Math.cos(a) * area * 0.6, 13, Math.sin(a) * area * 0.6), 2, 0.2, 0);
		}
		int span = 36;
		for (int i = 0; i < count; i++) {
			double a = rnd.nextDouble() * Math.PI * 2;
			double r = Math.sqrt(rnd.nextDouble()) * area;
			final Vec3 ground = center.add(Math.cos(a) * r, 0, Math.sin(a) * r);
			int delay = 2 + (int) ((long) i * span / Math.max(1, count));
			Sched.at(c.server(), delay, () -> {
				for (int s = 0; s < 4; s++) {
					final int ss = s;
					Sched.at(c.server(), s, () -> {
						Vec3 q = ground.add(0, 12 - ss * 3.0, 0);
						for (int j = 0; j < 4; j++) {
							Compat.particle(c.level(), dust(color, 1.5f), q.add(0, -j * 0.7, 0), 1, 0.02, 0);
						}
						Compat.particle(c.level(), ParticleTypes.END_ROD, q, 1, 0.05, 0);
					});
				}
				Sched.at(c.server(), 4, () -> {
					Compat.particle(c.level(), ParticleTypes.EXPLOSION, ground.add(0, 0.4, 0), 1, 0.1, 0);
					Compat.particle(c.level(), dust(color, 2.0f), ground.add(0, 0.4, 0), 10, 0.5, 0.08);
					for (LivingEntity e : around(c, ground.add(0, 0.5, 0), 2.0)) {
						hit(c, e, dmg, new Vec3(0, 0.35, 0));
					}
				});
			});
		}
	}

	/** Telegraphed strike from above at the spot you look at. */
	public static void sky(Ctx c, double reach, double radius, float dmg, int color, int delayTicks) {
		Vec3 aim = Compat.rayEnd(c.level(), c.p(), c.p().getEyePosition(), c.p().getLookAngle(), reach);
		Vec3 center = Compat.rayEnd(c.level(), c.p(), aim.add(0, 1, 0), new Vec3(0, -1, 0), 24);
		Compat.sfxCharge(c.level(), center);
		for (int t = 0; t < delayTicks; t += 2) {
			final int tt = t;
			Sched.at(c.server(), t, () -> {
				double rr = radius * (0.35 + 0.65 * tt / Math.max(1, delayTicks));
				for (int i = 0; i < 24; i++) {
					double a = tt * 0.3 + i * Math.PI * 2 / 24;
					Compat.particle(c.level(), dust(color, 1.2f), center.add(Math.cos(a) * rr, 0.15, Math.sin(a) * rr), 1, 0, 0);
				}
			});
		}
		Sched.at(c.server(), delayTicks, () -> {
			Compat.sfxThunder(c.level(), center);
			for (int y = 0; y < 18; y++) {
				Compat.particle(c.level(), dust(color, 2.8f), center.add(0, y, 0), 3, radius * 0.18, 0);
				Compat.particle(c.level(), ParticleTypes.END_ROD, center.add(0, y, 0), 1, radius * 0.25, 0.02);
			}
			Compat.particle(c.level(), ParticleTypes.EXPLOSION, center.add(0, 0.5, 0), 3, radius * 0.4, 0);
			for (LivingEntity e : around(c, center, radius)) {
				hit(c, e, dmg, new Vec3(0, 0.7, 0));
			}
		});
	}

	/** Pillars erupt from the ground in front of the caster. */
	public static void erupt(Ctx c, double radius, int count, float dmg, int color) {
		Vec3 center = c.p().position().add(flat(c.p().getLookAngle()).scale(radius * 0.6));
		Compat.sfxBlast(c.level(), center);
		RandomSource rnd = c.level().getRandom();
		for (int i = 0; i < count; i++) {
			double a = rnd.nextDouble() * Math.PI * 2;
			double r = Math.sqrt(rnd.nextDouble()) * radius;
			final Vec3 pt = center.add(Math.cos(a) * r, 0, Math.sin(a) * r);
			Sched.at(c.server(), 1 + i * 2, () -> {
				for (int k = 0; k < 8; k++) {
					double ka = k * Math.PI / 4;
					Compat.particle(c.level(), dust(color, 1.2f), pt.add(Math.cos(ka) * 0.9, 0.1, Math.sin(ka) * 0.9), 1, 0, 0);
				}
				Sched.at(c.server(), 6, () -> {
					for (int y = 0; y < 6; y++) {
						Compat.particle(c.level(), dust(color, 2.2f), pt.add(0, y * 0.7, 0), 3, 0.25, 0);
					}
					Compat.particle(c.level(), ParticleTypes.END_ROD, pt.add(0, 1, 0), 6, 0.3, 0.1);
					for (LivingEntity e : around(c, pt.add(0, 0.5, 0), 1.9)) {
						hit(c, e, dmg, new Vec3(0, 0.9, 0));
					}
				});
			});
		}
	}

	/* ============================== movement / control ============================== */

	public static void blink(Ctx c, double dist, int color) {
		Vec3 start = c.p().position();
		Vec3 eye = c.p().getEyePosition();
		Vec3 dir = c.p().getLookAngle();
		Vec3 end = Compat.rayEnd(c.level(), c.p(), eye, dir, dist);
		boolean clear = end.subtract(eye).length() >= dist - 0.01;
		Vec3 dest = (clear ? end : end.subtract(dir.scale(0.6))).subtract(0, c.p().getEyeHeight(), 0);
		for (int i = 0; i < 5; i++) {
			if (Compat.fits(c.level(), c.p(), dest)) break;
			dest = dest.add(0, 0.5, 0);
		}
		Compat.particle(c.level(), ParticleTypes.PORTAL, start.add(0, 1, 0), 40, 0.4, 0.5);
		Compat.particle(c.level(), dust(color, 2.0f), start.add(0, 1, 0), 18, 0.4, 0.05);
		Compat.sfxBlink(c.level(), start);
		Compat.teleport(c.p(), dest);
		Compat.particle(c.level(), ParticleTypes.PORTAL, dest.add(0, 1, 0), 40, 0.4, 0.5);
		Compat.particle(c.level(), dust(color, 2.0f), dest.add(0, 1, 0), 18, 0.4, 0.05);
		Compat.sfxBlink(c.level(), dest);
	}

	/** Drag everything nearby toward the caster in a spiral. */
	public static void pull(Ctx c, double radius, double strength, int color) {
		Vec3 o = c.p().position().add(0, 1, 0);
		Compat.sfxGate(c.level(), o);
		for (LivingEntity e : around(c, o, radius)) {
			Vec3 to = o.subtract(mid(e));
			if (to.lengthSqr() < 0.25) continue;
			Compat.push(e, to.normalize().scale(strength).add(0, 0.2, 0));
		}
		for (int t = 0; t < 8; t++) {
			final int tt = t;
			Sched.at(c.server(), t, () -> {
				double rr = radius * (1.0 - tt / 8.0);
				for (int i = 0; i < 12; i++) {
					double a = tt * 0.6 + i * Math.PI * 2 / 12;
					Compat.particle(c.level(), dust(color, 1.3f), o.add(Math.cos(a) * rr, -0.4 + tt * 0.1, Math.sin(a) * rr), 1, 0, 0);
				}
			});
		}
	}

	public static void stun(Ctx c, double radius, int seconds, int color) {
		Vec3 o = c.p().position();
		Compat.sfxThunder(c.level(), o);
		for (LivingEntity e : around(c, o, radius)) {
			Compat.effect(e, MobEffects.SLOWNESS, seconds * 20, 4);
			Compat.effect(e, MobEffects.WEAKNESS, seconds * 20, 1);
			Compat.effect(e, MobEffects.GLOWING, seconds * 20, 0);
			Compat.particle(c.level(), dust(color, 1.6f), mid(e), 14, 0.5, 0.05);
		}
		Compat.particle(c.level(), ParticleTypes.ELECTRIC_SPARK, o.add(0, 1, 0), 40, radius * 0.4, 0.4);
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
