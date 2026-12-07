package com.grailtrial.logic;

import com.grailtrial.fx.Disp;
import com.grailtrial.fx.Pal;
import com.grailtrial.fx.Quat;
import com.grailtrial.fx.Show;
import com.grailtrial.fx.Terrain;
import com.grailtrial.fx.Xf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.grailtrial.logic.Fx.*;

/**
 * Signature set-pieces: big, cinematic abilities built from the Show / Terrain engine.
 * Each one is a short script of timed steps; damage is always applied by the server, visuals are display entities.
 */
public final class Ults {
	private Ults() {}

	private static final String[] ROCK = {"stone", "cobblestone", "andesite", "dirt", "gravel", "deepslate", "tuff", "coarse_dirt"};

	/* ============================ the big sword beam ============================ */

	/**
	 * Holy-sword style finisher: a rune circle blooms underfoot, a halo spins behind you, a giant sword rises
	 * overhead and drops as the beam fires; the beam then carves a trench through the world.
	 */
	public static void swordBeam(Ctx c, String swordItem, double range, double radius, float dmg, int color, int charge) {
		Pal pal = Pal.of(color);
		ServerLevel l = c.level();
		Compat.sfxCharge(l, c.p().position());
		Vec3 feet = ground(c, c.p().position());
		Show.bars(c.p(), charge + 34);
		Show.tint(c.p(), color, charge + 8);
		Show.circle(l, feet.add(0, 0.06, 0), pal, 5.0, charge + 8, 14);
		Show.circle(l, feet.add(0, 0.09, 0), Pal.WHITE, 3.2, charge + 8, -22);
		Show.ring(l, feet.add(0, 0.12, 0), pal, 6.0, 0.8, charge);
		// halo behind the caster
		Vec3 look = c.p().getLookAngle();
		Disp halo = Show.circleFacing(l, c.p().getEyePosition().add(look.scale(-1.4)).add(0, 0.3, 0), look, pal, 4.2, charge + 8, 18);
		// giant sword overhead
		Disp sword = Disp.item(l, c.p().position().add(0, 3.6, 0), swordItem, Xf.item(0.3).rot(Quat.axis(0, 0, 1, Math.toRadians(45))), true);
		sword.anim(1, 8, Xf.item(6.5).rot(Quat.axis(0, 0, 1, Math.toRadians(45))));
		List<Disp> follow = new ArrayList<>(List.of(sword));
		List<Disp> haloList = List.of(halo);
		for (int t = 2; t <= charge; t += 2) {
			Sched.at(c.server(), t, () -> {
				if (gone(c)) return;
				Disp.moveAll(follow, c.p().position().add(0, 3.6 + Math.sin(System.nanoTime() * 1e-9 * 3) * 0.15, 0));
				Vec3 lk = c.p().getLookAngle();
				Disp.moveAll(haloList, c.p().getEyePosition().add(lk.scale(-1.4)).add(0, 0.3, 0));
			});
		}
		for (int t = 0; t < charge; t += 4) {
			final int tt = t;
			Sched.at(c.server(), t, () -> {
				if (gone(c)) return;
				Show.flare(l, c.p().position().add(0, 1.0, 0), pal, 1.5 + tt * 0.12, 6);
				Show.ring(l, feet.add(0, 0.12, 0), pal, 5.0, 0.6, 7);
				Show.shake(l, c.p().position(), 30, 0.15 + 0.5 * tt / Math.max(1, charge), 6);
				Compat.particle(l, ParticleTypes.END_ROD, c.p().position().add(0, 1.0, 0), 6, 1.4, 0.2);
			});
		}
		Sched.at(c.server(), charge, () -> {
			if (gone(c)) return;
			// sword slams down and bursts
			sword.anim(1, 3, Xf.item(8.5).rot(Quat.axis(0, 0, 1, Math.toRadians(45))).off(0, -1.2, 0));
			sword.kill(5);
			beam(c, range, radius, dmg, color, 0);
		});
	}

	/* ============================ travelling ground wave ============================ */

	/** An upright crescent that races forward over the ground, tearing a trench and launching everything it hits. */
	public static void groundWave(Ctx c, int color, double length, double halfWidth, float dmg, double speed, boolean ignite) {
		Pal pal = Pal.of(color);
		ServerLevel l = c.level();
		Compat.sfxSlash(l, c.p().position());
		Compat.sfxBlast(l, c.p().position());
		Vec3 dir = flat(c.p().getLookAngle());
		Vec3 start = c.p().position().add(dir.scale(1.5));
		double sc = halfWidth * 1.7 / 0.42;
		Quat look = Quat.look(dir);
		Disp outer = Disp.item(l, ground(c, start).add(0, halfWidth * 0.5, 0), pal.item("slash"), Xf.item(sc * 0.3).rot(look), false);
		Disp inner = Disp.item(l, ground(c, start).add(0, halfWidth * 0.5, 0), Pal.WHITE.item("slash"), Xf.item(sc * 0.2).rot(look), false);
		outer.anim(1, 3, Xf.item(sc).rot(look));
		inner.anim(1, 3, Xf.item(sc * 0.78).rot(look));
		List<Disp> vis = List.of(outer, inner);
		Show.circleFacing(l, start.add(0, 1.2, 0), dir, pal, halfWidth * 1.3, 10, 40);
		Show.shake(l, start, 30, 0.7, 12);
		Set<LivingEntity> hits = new HashSet<>();
		int steps = (int) Math.ceil(length / speed);
		for (int i = 1; i <= steps; i++) {
			final int ii = i;
			Sched.at(c.server(), i, () -> {
				Vec3 p = start.add(dir.scale(ii * speed));
				Vec3 g = ground(c, p.add(0, 3, 0));
				Disp.moveAll(vis, new Vec3(p.x, g.y + halfWidth * 0.55, p.z));
				if (Terrain.enabled()) {
					Terrain.carve(l, c.p().getUUID(), Terrain.sphere(new Vec3(p.x, g.y - 0.2, p.z), Math.max(1.4, halfWidth * 0.6)), p, 0.18, 0.55);
				}
				if (ii % 2 == 0) Show.ring(l, new Vec3(p.x, g.y + 0.1, p.z), pal, 0.4, halfWidth * 1.2, 5);
				for (LivingEntity e : around(c, new Vec3(p.x, g.y + 1.2, p.z), halfWidth * 1.1 + 0.6)) {
					if (hits.add(e)) {
						hit(c, e, dmg, dir.scale(1.0).add(0, 0.7, 0));
						if (ignite) Compat.ignite(e, 5);
						Show.flare(l, mid(e), pal, 3.0, 9);
					}
				}
				if (ii == steps) {
					outer.anim(1, 3, Xf.item(sc * 0.1).rot(look));
					inner.anim(1, 3, Xf.item(sc * 0.1).rot(look));
					outer.kill(4);
					inner.kill(4);
					Show.flare(l, p.add(0, 1, 0), pal, halfWidth * 3, 8);
				}
			});
		}
	}

	/* ============================ spear / drill that tunnels ============================ */

	/** A huge light-spear that bores a tunnel through whatever it meets, then detonates. */
	public static void drill(Ctx c, int color, double speed, double range, float dmg, double radius, double blast, int charge) {
		Pal pal = Pal.of(color);
		ServerLevel l = c.level();
		if (charge > 0) charge(c, color, charge);
		Sched.at(c.server(), charge, () -> {
			if (gone(c)) return;
			Compat.sfxShoot(l, c.p().position());
			Compat.sfxSonic(l, c.p().position());
			Vec3 dir = c.p().getLookAngle();
			Vec3 start = c.p().getEyePosition().add(dir.scale(1.2)).add(0, -0.3, 0);
			Quat look = Quat.look(dir);
			double w = Math.max(0.5, radius * 0.7);
			double len = 5.0 + radius * 2;
			List<Disp> vis = new ArrayList<>();
			vis.add(Disp.block(l, start, "white_concrete", Xf.bar(w * 0.4, w * 0.4, len).rot(look).anchor(.5, .5, .5)));
			vis.add(Disp.block(l, start, pal.solid(), Xf.bar(w * 0.9, w * 0.9, len * 0.95).rot(look).anchor(.5, .5, .5)));
			vis.add(Disp.block(l, start, pal.glass(), Xf.bar(w * 2.0, w * 2.0, len * 1.05).rot(look).anchor(.5, .5, .5)));
			Disp head = Show.circleFacing(l, start.add(dir.scale(len * 0.5)), dir, pal, radius * 1.8, 300, 60);
			vis.add(head);
			Show.flare(l, start, pal, radius * 3, 10);
			Show.flash(c.p(), 0xFFFFFF, 4);
			Show.shake(l, start, 40, 0.8, 14);
			Set<LivingEntity> hits = new HashSet<>();
			stepDrill(c, start, dir, speed, range, dmg, radius, blast, color, vis, hits, 0);
		});
	}

	private static void stepDrill(Ctx c, Vec3 pos, Vec3 dir, double speed, double remaining, float dmg, double radius,
								  double blast, int color, List<Disp> vis, Set<LivingEntity> hits, int depth) {
		ServerLevel l = c.level();
		Pal pal = Pal.of(color);
		boolean tunnel = Terrain.enabled();
		Vec3 next = pos.add(dir.scale(speed));
		Vec3 wall = Compat.rayEnd(l, c.p(), pos, dir, speed + 0.5);
		boolean blocked = !tunnel && wall.distanceToSqr(next) > 1.0E-3;
		Vec3 target = blocked ? wall : next;
		Disp.moveAll(vis, target);
		if (tunnel) Terrain.carve(l, c.p().getUUID(), Terrain.sphere(target, radius), target, 0.12, 0.7);
		if (depth % 2 == 0) Show.ring(l, target, pal, 0.3, radius * 2.2, 5);
		for (LivingEntity e : around(c, target, radius + 0.8)) {
			if (hits.add(e)) {
				hit(c, e, dmg, dir.scale(1.0).add(0, 0.4, 0));
				Show.flare(l, mid(e), Pal.WHITE, 3.2, 9);
			}
		}
		double rem = remaining - speed;
		if (blocked || rem <= 0 || depth > 120) {
			Disp.killAll(vis, 1);
			if (blast > 0) impact(c, target, blast, dmg * 0.6f, color, true);
			return;
		}
		Sched.later(c.server(), 1, () -> stepDrill(c, target, dir, speed, rem, dmg, radius, blast, color, vis, hits, depth + 1));
	}

	/* ============================ spinning boulder ============================ */

	/** Rips up blocks, packs them into a spinning boulder in front of you and hurls it through the terrain. */
	public static void boulder(Ctx c, int color, double radius, double range, float dmg, double blast, int windup) {
		Pal pal = Pal.of(color);
		ServerLevel l = c.level();
		RandomSource rnd = l.getRandom();
		Compat.sfxCharge(l, c.p().position());
		Vec3 feet = ground(c, c.p().position());
		Show.circle(l, feet.add(0, 0.06, 0), pal, 4.0, windup + 6, 20);
		Show.shake(l, feet, 30, 0.5, windup);
		Terrain.fling(l, feet, 7, 26, 0.9);
		Show.tint(c.p(), color, windup);
		List<Disp> rocks = new ArrayList<>();
		Vec3 spawn = c.p().getEyePosition().add(c.p().getLookAngle().scale(3.2)).add(0, -0.6, 0);
		for (int i = 0; i < 18; i++) {
			Vec3 off = new Vec3(rnd.nextDouble() - .5, rnd.nextDouble() - .5, rnd.nextDouble() - .5).normalize().scale(radius * (0.2 + rnd.nextDouble() * 0.8));
			double sz = 0.9 + rnd.nextDouble() * 1.1;
			Quat q0 = Quat.axis(rnd.nextDouble() - .5, rnd.nextDouble() - .5, rnd.nextDouble() - .5, rnd.nextDouble() * 3);
			Disp d = Disp.block(l, spawn, ROCK[rnd.nextInt(ROCK.length)], Xf.cube(0.1).off(off.x, off.y, off.z).rot(q0));
			d.anim(2 + rnd.nextInt(6), windup, Xf.cube(sz).off(off.x, off.y, off.z).rot(q0));
			rocks.add(d);
		}
		List<Disp> core = Show.sphere(l, spawn, pal, radius * 0.9, windup + 200, 40);
		rocks.addAll(core);
		for (int t = 2; t <= windup; t += 2) {
			Sched.at(c.server(), t, () -> {
				if (gone(c)) return;
				Disp.moveAll(rocks, c.p().getEyePosition().add(c.p().getLookAngle().scale(3.2)).add(0, -0.6, 0));
			});
		}
		Sched.at(c.server(), windup, () -> {
			if (gone(c)) return;
			Compat.sfxRumble(l, c.p().position());
			Vec3 dir = c.p().getLookAngle();
			Vec3 start = c.p().getEyePosition().add(dir.scale(3.2)).add(0, -0.6, 0);
			Show.shake(l, start, 40, 1.0, 12);
			Set<LivingEntity> hits = new HashSet<>();
			stepDrill(c, start, dir, 1.8, range, dmg, radius, blast, color, rocks, hits, 0);
			// keep the rocks tumbling while they fly
			for (int t = 0; t < 60; t += 10) {
				Sched.at(c.server(), t + 1, () -> {
					for (Disp d : rocks) {
						d.anim(1, 10, Xf.cube(1.1).rot(Quat.axis(rnd.nextDouble() - .5, rnd.nextDouble() - .5, rnd.nextDouble() - .5, rnd.nextDouble() * 6)));
					}
				});
			}
		});
	}

	/* ============================ black hole ============================ */

	/** A dark singularity that rips surface blocks into orbit, drags everything in, then collapses violently. */
	public static void blackHole(Ctx c, double radius, double reach, int ticks, float dmg, int color) {
		Pal pal = Pal.of(color);
		ServerLevel l = c.level();
		RandomSource rnd = l.getRandom();
		Vec3 aim = Compat.rayEnd(l, c.p(), c.p().getEyePosition(), c.p().getLookAngle(), reach);
		Vec3 g = ground(c, aim.add(0, 1, 0));
		Vec3 center = g.add(0, 3.5, 0);
		Compat.sfxGate(l, center);
		Show.bars(c.p(), ticks + 20);
		Show.tint(c.p(), 0x6A2CC0, ticks);
		Show.circle(l, g.add(0, 0.07, 0), pal, radius, ticks + 6, 16);
		Show.circle(l, g.add(0, 0.1, 0), Pal.DARK, radius * 0.6, ticks + 6, -24);
		Show.sphere(l, center, Pal.DARK, 2.4, ticks + 6, 80);
		Show.circle(l, center, pal, 6.0, ticks + 6, 40);
		Show.flare(l, center, pal, 8, 16);
		// ripped-up blocks orbiting inward
		int count = 46;
		List<Disp> rocks = new ArrayList<>();
		double[] ang = new double[count], rad = new double[count], hgt = new double[count], spd = new double[count];
		for (int i = 0; i < count; i++) {
			double a = rnd.nextDouble() * Math.PI * 2;
			double r = 2 + Math.sqrt(rnd.nextDouble()) * (radius - 1.5);
			Vec3 s = Terrain.surface(l, center.x + Math.cos(a) * r, g.y, center.z + Math.sin(a) * r, 3, 6);
			String blk = ROCK[rnd.nextInt(ROCK.length)];
			if (s != null) {
				BlockState st = l.getBlockState(BlockPos.containing(s.x, s.y - 0.5, s.z));
				blk = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(st.getBlock()).toString();
			}
			ang[i] = a;
			rad[i] = r;
			hgt[i] = s == null ? g.y : s.y;
			spd[i] = 0.12 + rnd.nextDouble() * 0.1;
			Vec3 start = new Vec3(center.x + Math.cos(a) * r, hgt[i] + 0.4, center.z + Math.sin(a) * r);
			Quat q = Quat.axis(rnd.nextDouble() - .5, rnd.nextDouble() - .5, rnd.nextDouble() - .5, rnd.nextDouble() * 3);
			double sz = 0.6 + rnd.nextDouble() * 0.7;
			Disp d = Disp.block(l, start, blk, Xf.cube(sz).rot(q));
			d.anim(2, ticks, Xf.cube(sz * 0.7).rot(Quat.axis(1, 1, 0.3, 6 + rnd.nextDouble() * 6)));
			rocks.add(d);
		}
		for (int t = 2; t <= ticks; t += 2) {
			final int tt = t;
			Sched.at(c.server(), t, () -> {
				double k = (double) tt / ticks;
				for (int i = 0; i < rocks.size(); i++) {
					ang[i] += spd[i] * 2.0 * (1 + k * 2);
					double r = rad[i] * (1.0 - k * 0.92);
					double y = hgt[i] + 0.4 + (center.y - hgt[i]) * Math.min(1.0, k * 1.6) + Math.sin(ang[i] * 2) * 0.5;
					rocks.get(i).moveTo(new Vec3(center.x + Math.cos(ang[i]) * r, y, center.z + Math.sin(ang[i]) * r));
				}
				// gravity well
				for (LivingEntity e : around(c, center, radius + 4)) {
					Vec3 to = center.subtract(mid(e));
					double d = Math.max(1.0, to.length());
					Compat.push(e, to.normalize().scale(Math.min(1.1, 3.2 / d)).add(0, 0.05, 0));
					if (tt % 10 == 0) hit(c, e, dmg * 0.08f, null);
				}
				if (tt % 6 == 0) {
					Show.ring(l, g.add(0, 0.12, 0), pal, radius, 1.0, 8);
					Show.shake(l, center, 30, 0.2 + 0.6 * k, 8);
					Compat.particle(l, ParticleTypes.PORTAL, center, 30, 1.2, 0.8);
				}
			});
		}
		Sched.at(c.server(), ticks, () -> {
			for (Disp d : rocks) d.killNow();
			Show.flash(c.p(), 0xFFFFFF, 7);
			Show.shake(l, center, 50, 1.8, 24);
			Show.expandingSphere(l, center, pal, radius * 0.5, 4, 2, 6, 40);
			Compat.sfxSonic(l, center);
			impact(c, g.add(0, 0.5, 0), radius * 0.6, dmg, color, true);
		});
	}

	/* ============================ supernova ============================ */

	/** Marks the target with a column of light, then detonates a vast expanding star: huge crater, huge knockback. */
	public static void supernova(Ctx c, double radius, double reach, float dmg, int color, int charge) {
		Pal pal = Pal.of(color);
		ServerLevel l = c.level();
		Vec3 aim = Compat.rayEnd(l, c.p(), c.p().getEyePosition(), c.p().getLookAngle(), reach);
		Vec3 g = ground(c, aim.add(0, 1, 0));
		Compat.sfxCharge(l, g);
		Show.bars(c.p(), charge + 40);
		Show.tint(c.p(), color, charge);
		Show.circle(l, g.add(0, 0.07, 0), pal, radius * 0.9, charge + 8, 12);
		Show.circle(l, g.add(0, 0.1, 0), Pal.WHITE, radius * 0.5, charge + 8, -20);
		Show.pillar(l, g, pal, 70, 0.9, 6, charge, 6);
		for (int t = 0; t < charge; t += 5) {
			final int tt = t;
			Sched.at(c.server(), t, () -> {
				Show.ring(l, g.add(0, 0.12, 0), pal, radius * 0.9, 1.0, 8);
				Show.flare(l, g.add(0, 3 + tt * 0.25, 0), pal, 2 + tt * 0.15, 8);
				Show.shake(l, g, 60, 0.15 + 0.9 * tt / Math.max(1, charge), 8);
			});
		}
		Sched.at(c.server(), charge, () -> {
			Vec3 mid = g.add(0, radius * 0.45, 0);
			Compat.sfxSonic(l, g);
			Compat.sfxRumble(l, g);
			Show.flash(c.p(), 0xFFFFFF, 12);
			for (var pl : l.players()) if (pl.position().distanceTo(g) < radius * 3) Show.flash(pl, 0xFFFFFF, 8);
			Show.expandingSphere(l, mid, pal, radius, 10, 6, 12, 30);
			Show.pillar(l, g.add(0, -1, 0), pal, 90, radius * 0.5, 3, 12, 14);
			for (int i = 0; i < 3; i++) {
				final int ii = i;
				Sched.at(c.server(), i * 3, () -> Show.ring(l, g.add(0, 0.15 + ii * 0.05, 0), ii == 1 ? Pal.WHITE : pal, 1.0, radius * 2.2, 12));
			}
			Show.shake(l, g, 90, 3.0, 40);
			Compat.particle(l, ParticleTypes.EXPLOSION_EMITTER, mid, 3, radius * 0.3, 0);
			if (Terrain.enabled()) {
				double cr = Math.min(14.0, radius * 0.85);
				Terrain.carve(l, c.p().getUUID(), Terrain.sphere(g.add(0, -cr * 0.3, 0), cr), g, 0.1, 1.6);
				Terrain.ringTrench(l, c.p().getUUID(), g, Math.min(20, radius * 1.5), 8);
			}
			Terrain.fling(l, g, radius, 60, 1.5);
			for (LivingEntity e : around(c, mid, radius * 1.3)) {
				double d = mid.distanceTo(mid(e)) / (radius * 1.3);
				hit(c, e, (float) (dmg * (1.0 - d * 0.5)), flat(mid(e).subtract(g)).scale(2.2).add(0, 1.0, 0));
				Compat.ignite(e, 6);
			}
		});
	}

	/* ============================ lightning storm ============================ */

	/** Columns of lightning crash down around a point, each with its own flash, crater and blast. */
	public static void lightningStorm(Ctx c, int color, double radius, int strikes, float dmg, boolean aroundSelf) {
		Pal pal = Pal.of(color);
		ServerLevel l = c.level();
		RandomSource rnd = l.getRandom();
		Vec3 centre = aroundSelf ? c.p().position() : Compat.rayEnd(l, c.p(), c.p().getEyePosition(), c.p().getLookAngle(), 34);
		Vec3 g = ground(c, centre.add(0, 2, 0));
		Compat.sfxThunder(l, g);
		Show.circle(l, g.add(0, 0.07, 0), pal, radius + 1, strikes * 3 + 16, 20);
		Show.tint(c.p(), color, 20);
		for (int i = 0; i < strikes; i++) {
			double a = rnd.nextDouble() * Math.PI * 2;
			double r = Math.sqrt(rnd.nextDouble()) * radius;
			Vec3 spot = ground(c, g.add(Math.cos(a) * r, 3, Math.sin(a) * r));
			int delay = 6 + i * 3 + rnd.nextInt(3);
			Sched.at(c.server(), delay - 4, () -> Show.ring(l, spot.add(0, 0.1, 0), pal, 1.8, 0.4, 5));
			Sched.at(c.server(), delay, () -> {
				Compat.sfxThunder(l, spot);
				Show.pillar(l, spot.add(0, -0.5, 0), pal, 50, 1.3, 2, 4, 6);
				Show.flare(l, spot.add(0, 1, 0), Pal.WHITE, 4.5, 8);
				Show.shake(l, spot, 40, 0.5, 8);
				impact(c, spot.add(0, 0.5, 0), 3.2, dmg, color, true);
			});
		}
	}

	/* ============================ the long rush ============================ */

	/** Charge forward tearing a trench with you, ending in a detonation. */
	public static void rampage(Ctx c, int color, double power, float dmg, double blast) {
		Pal pal = Pal.of(color);
		ServerLevel l = c.level();
		Compat.sfxRoar(l, c.p().position());
		Vec3 dir = flat(c.p().getLookAngle());
		Show.circleFacing(l, c.p().position().add(0, 1.0, 0).add(dir.scale(1.0)), dir, pal, 3.2, 14, 40);
		Compat.effect(c.p(), MobEffects.RESISTANCE, 80, 3);
		Compat.push(c.p(), dir.scale(power).add(0, 0.1, 0));
		Show.tint(c.p(), color, 14);
		Set<LivingEntity> hits = new HashSet<>();
		for (int i = 1; i <= 14; i++) {
			final int ii = i;
			Sched.at(c.server(), i, () -> {
				if (gone(c)) return;
				Vec3 p = c.p().position();
				Vec3 front = p.add(dir.scale(1.8)).add(0, 1.0, 0);
				Show.flare(l, p.add(0, 1, 0), pal, 3.4, 7);
				if (ii % 2 == 0) Show.ring(l, p.add(0, 0.12, 0), pal, 0.5, 3.4, 6);
				if (Terrain.enabled()) Terrain.carve(l, c.p().getUUID(), Terrain.sphere(front, 2.0), p, 0.18, 0.6);
				Show.shake(l, p, 20, 0.35, 4);
				for (LivingEntity e : around(c, front, 2.8)) {
					if (hits.add(e)) {
						hit(c, e, dmg, dir.scale(1.2).add(0, 0.5, 0));
						Show.flare(l, mid(e), Pal.WHITE, 3.0, 8);
					}
				}
			});
		}
		Sched.at(c.server(), 15, () -> {
			if (!gone(c)) impact(c, c.p().position().add(dir.scale(2.2)), blast, dmg * 0.6f, color, true);
		});
	}

	/* ============================ guardian ward ============================ */

	/** A bloom of huge rune-circles in front of you: heavy absorption and resistance. */
	public static void ward(Ctx c, int color, int petals, int seconds) {
		Pal pal = Pal.of(color);
		ServerLevel l = c.level();
		Compat.sfxHoly(l, c.p().position());
		Vec3 dir = flat(c.p().getLookAngle());
		Vec3 centre = c.p().position().add(0, 1.4, 0).add(dir.scale(2.4));
		Vec3 right = dir.cross(new Vec3(0, 1, 0)).normalize();
		Vec3 up = new Vec3(0, 1, 0);
		Show.circleFacing(l, centre, dir, Pal.WHITE, 1.2, seconds * 20, 30);
		for (int i = 0; i < petals; i++) {
			double a = i * Math.PI * 2 / petals;
			Vec3 off = right.scale(Math.cos(a) * 1.9).add(up.scale(Math.sin(a) * 1.9));
			Show.circleFacing(l, centre.add(off), dir, pal, 1.3, seconds * 20, i % 2 == 0 ? 22 : -22);
		}
		for (int k = 0; k < 3; k++) {
			Show.circleFacing(l, centre.add(dir.scale(0.4 * (k + 1))), dir, pal, 3.6 + k * 0.5, seconds * 20, k % 2 == 0 ? 14 : -18);
		}
		Show.flare(l, centre, pal, 6, 14);
		Show.shake(l, centre, 20, 0.3, 8);
	}
}
