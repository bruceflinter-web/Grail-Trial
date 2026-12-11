package com.grailtrial.logic;

import com.grailtrial.Config;
import com.grailtrial.fx.Disp;
import com.grailtrial.fx.Pal;
import com.grailtrial.fx.Quat;
import com.grailtrial.fx.Show;
import com.grailtrial.fx.Terrain;
import com.grailtrial.fx.Xf;
import com.grailtrial.logic.Fx.Ctx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Huge physical set-pieces: falling meteors, plunging colossal blades, a vortex that rips the ground up, tornadoes,
 * erupting spike fields, sky-falling blade storms, thrown lances, light pillars, a growing tree. They are built from
 * display entities and from the world's own blocks (so the terrain really is torn apart) - not from particles or beams.
 */
public final class Setpiece {
	private Setpiece() {}

	private static final Random R = new Random();

	/* ================================== helpers ================================== */

	static MinecraftServer sv(ServerLevel l) {
		return l.getServer();
	}

	static String bid(BlockState s) {
		return BuiltInRegistries.BLOCK.getKey(s.getBlock()).toString();
	}

	static Vec3 surf(ServerLevel l, Vec3 p) {
		Vec3 s = Terrain.surface(l, p.x, p.y, p.z, 24, 48);
		return s == null ? p : s;
	}

	static Vec3 lerp(Vec3 a, Vec3 b, double u) {
		return a.add(b.subtract(a).scale(u));
	}

	static Vec3 unit(double ang) {
		return new Vec3(Math.cos(ang), 0, Math.sin(ang));
	}

	static void snd(ServerLevel l, Vec3 at, String name, double vol, double pitch) {
		Cutscenes.sound(l, at, name, vol, pitch, 120);
	}

	static void dmg(Ctx c, Vec3 at, double r, float amount, double up) {
		for (LivingEntity e : Fx.around(c, at, r)) {
			Vec3 away = Fx.flat(Fx.mid(e).subtract(at));
			Fx.hit(c, e, amount, away.scale(0.9).add(0, up, 0));
		}
	}

	static boolean breakable(ServerLevel l, BlockPos p, BlockState s) {
		return !s.isAir() && s.getFluidState().isEmpty() && s.getDestroySpeed(l, p) >= 0 && l.getBlockEntity(p) == null;
	}

	/** The big finishing explosion: fireball, shock rings, a bowl-shaped crater, a trench ring and a debris storm. */
	public static void blast(Ctx c, Vec3 at, double rad, float dmg, Pal pal, double debrisShare) {
		ServerLevel l = c.level();
		Vec3 core = at.add(0, Math.min(6, rad * 0.4), 0);
		Show.flash(c.p(), 0xFFFFFF, 10);
		Show.slam(l, at, 120, pal.rgb());
		Show.shake(l, at, 100, 1.5, 50);
		Show.expandingSphere(l, core, pal, rad * 0.9, 5, 3, 12, 18);
		Show.expandingSphere(l, core, Pal.WHITE, rad * 0.55, 4, 2, 9, -24);
		for (int k = 0; k < 3; k++) {
			final int kk = k;
			Sched.at(sv(l), 1 + k * 3, () -> Show.ring(l, at.add(0, 0.2, 0), kk == 1 ? Pal.WHITE : pal, 1, rad * (1.5 + kk * 0.6), 12));
		}
		snd(l, at, "boom_huge", 6.0, 0.9);
		snd(l, at, "shatter", 3.0, 0.8);
		Sched.at(sv(l), 5, () -> {
			snd(l, at, "crack", 5.0, 0.8);
			snd(l, at, "debris", 4.0, 0.9);
		});
		dmg(c, at, rad * 1.2, dmg, 0.6);
		if (!Terrain.enabled()) return;
		int deb = (int) (Config.get().finisherDebris * debrisShare);
		Terrain.carve(l, c.p().getUUID(), Terrain.sphere(at.add(0, -rad * 0.28, 0), rad), at, 0.22, 1.15, deb);
		Terrain.ringTrench(l, c.p().getUUID(), at, rad + 10, 10);
		Terrain.fling(l, at, rad + 8, (int) (110 * debrisShare), 1.1);
	}

	/** Trench carved forward in sweeping steps, throwing debris sideways and hurting anything in it. */
	public static void trench(Ctx c, Vec3 from, Vec3 dir, double len, double r, int ticks, float dmg) {
		ServerLevel l = c.level();
		Vec3 d = Fx.flat(dir).normalize();
		int steps = Math.max(2, (int) (len / (r * 0.9)));
		for (int k = 0; k <= steps; k++) {
			final int kk = k;
			Sched.at(sv(l), 1 + k * ticks / steps, () -> {
				Vec3 p = surf(l, from.add(d.scale(len * kk / steps)));
				Terrain.carve(l, c.p().getUUID(), Terrain.sphere(p.add(0, -r * 0.4, 0), r), p, 0.2, 0.9, 14);
				dmg(c, p, r + 1.5, dmg, 0.7);
				if (kk % 3 == 0) Show.shake(l, p, 60, 0.7, 8);
			});
		}
	}

	/* ================================== meteor ================================== */

	/** A rock the size of a house falls out of the sky along a diagonal and detonates. */
	public static void meteor(Ctx c, Vec3 target, String shell, String core, double size, int fall, double crater, float dmg, Pal pal) {
		ServerLevel l = c.level();
		Vec3 dir = unit(R.nextDouble() * Math.PI * 2);
		Vec3 start = target.add(dir.scale(38)).add(0, 70, 0);
		Vec3 end = target.add(0, size * 0.4, 0);
		List<Disp> parts = new ArrayList<>();
		List<Vec3> offs = new ArrayList<>();
		parts.add(Disp.block(l, start, core, Xf.cube(size).rot(Quat.axis(1, 1, 0, .5))));
		parts.get(0).anim(1, fall, Xf.cube(size).rot(Quat.axis(1, .4, .2, 7)));
		offs.add(Vec3.ZERO);
		for (int i = 0; i < 16; i++) {
			Vec3 o = new Vec3(R.nextDouble() - .5, R.nextDouble() - .5, R.nextDouble() - .5).normalize().scale(size * (0.45 + R.nextDouble() * 0.3));
			double sc = size * (0.3 + R.nextDouble() * 0.4);
			Quat q = Quat.axis(R.nextDouble(), R.nextDouble(), R.nextDouble(), R.nextDouble() * 3);
			Disp d = Disp.block(l, start.add(o), i % 3 == 0 ? core : shell, Xf.cube(sc).rot(q));
			d.anim(1, fall, Xf.cube(sc).rot(Quat.axis(R.nextDouble(), 1, R.nextDouble(), 4 + R.nextDouble() * 4)));
			parts.add(d);
			offs.add(o);
		}
		snd(l, target, "whoosh", 3.0, 0.6);
		for (int k = 1; k <= fall / 2; k++) {
			final int kk = k;
			Sched.at(sv(l), k * 2, () -> {
				double u = Math.pow(kk * 2.0 / fall, 1.5);
				Vec3 p = lerp(start, end, u);
				for (int i = 0; i < parts.size(); i++) parts.get(i).moveTo(p.add(offs.get(i)));
				for (int i = 0; i < 4; i++) {
					Vec3 tp = p.add(dir.scale(2 + i * 2.5)).add(0, 1.5 + i * 2, 0).add((R.nextDouble() - .5) * size, (R.nextDouble() - .5) * size, (R.nextDouble() - .5) * size);
					Disp t = Disp.block(l, tp, i % 2 == 0 ? "magma_block" : shell, Xf.cube(size * 0.45));
					t.anim(1, 10, Xf.cube(0.05));
					t.kill(12);
				}
				Show.shake(l, p, 90, 0.2 + u * 0.6, 4);
			});
		}
		Sched.at(sv(l), fall, () -> {
			for (Disp d : parts) d.killNow();
			blast(c, target, crater, dmg, pal, 1.0);
			Show.pillar(l, target, pal, crater * 2.2, crater * 0.35, 4, 8, 14);
		});
	}

	/* ================================== colossal blade ================================== */

	/** A sword the size of a tower plunges point-first, cracks a canyon and stands in the crater before shattering. */
	public static void giantBlade(Ctx c, Vec3 target, Vec3 dir, String item, double scale, float dmg, Pal pal, double canyon, int stay) {
		ServerLevel l = c.level();
		Vec3 d = Fx.flat(dir).normalize();
		double yaw = Math.atan2(d.x, d.z);
		Quat tipDown = Quat.axis(0, 1, 0, yaw).mul(Quat.axis(0, 0, 1, Math.toRadians(225)));
		Vec3 rest = target.add(0, scale * 0.62, 0);
		Vec3 start = rest.add(0, 78, 0);
		Disp sword = Disp.item(l, start, item, Xf.item(scale).rot(tipDown), false);
		Show.circle(l, target.add(0, 0.1, 0), pal, scale * 0.5, 26, 20);
		snd(l, target, "whoosh", 3.0, 0.5);
		for (int k = 1; k <= 5; k++) {
			final int kk = k;
			Sched.at(sv(l), k * 2, () -> {
				sword.moveTo(lerp(start, rest, Math.pow(kk / 5.0, 2.0)));
				Show.shake(l, target, 90, 0.2 + kk * 0.1, 4);
			});
		}
		Sched.at(sv(l), 10, () -> {
			blast(c, target, 13, dmg, pal, 1.0);
			trench(c, target.subtract(d.scale(canyon * 0.5)), d, canyon, 5.5, 12, dmg * 0.5f);
			Terrain.ringTrench(l, c.p().getUUID(), target, 34, 14);
			snd(l, target, "impact_gold", 4.0, 0.7);
		});
		Sched.at(sv(l), 10 + stay, () -> {
			sword.anim(1, 4, Xf.item(scale * 1.08).rot(tipDown));
			sword.kill(6);
			Show.flare(l, rest, pal, scale * 0.6, 8);
			Terrain.fling(l, target, 22, 60, 1.0);
			snd(l, target, "shatter", 4.0, 0.7);
		});
	}

	/* ================================== vortex ================================== */

	/** A dark sphere opens overhead and drags the ground up into a spiral, then collapses in a titanic blast. */
	public static void vortex(Ctx c, Vec3 center, double rad, double height, int dur, String coreBlock, Pal pal, float dmg, int blocks) {
		ServerLevel l = c.level();
		Vec3 coreP = center.add(0, height, 0);
		Show.expandingSphere(l, coreP, pal, 5.2, dur - 8, 6, 10, 26);
		Show.circle(l, center.add(0, 0.1, 0), pal, rad, dur + 6, 18);
		snd(l, center, "charge_dark", 3.0, 0.8);
		record Bit(Disp d, double r0, double a0, double y0, double spd) {}
		List<Bit> bits = new ArrayList<>();
		Set<BlockPos> take = new HashSet<>();
		for (int i = 0; i < blocks; i++) {
			double a = R.nextDouble() * Math.PI * 2, r = 2 + Math.sqrt(R.nextDouble()) * rad;
			Vec3 s = surf(l, center.add(Math.cos(a) * r, 0, Math.sin(a) * r));
			BlockPos bp = BlockPos.containing(s.x, s.y - 0.5, s.z);
			BlockState st = l.getBlockState(bp);
			if (!breakable(l, bp, st) || !take.add(bp)) continue;
			Disp d = Disp.block(l, Vec3.atCenterOf(bp), bid(st), Xf.cube(0.95));
			double sc = 0.9 + R.nextDouble() * 1.1;
			d.anim(1, dur, Xf.cube(sc).rot(Quat.axis(R.nextDouble(), R.nextDouble(), R.nextDouble(), 6 + R.nextDouble() * 8)));
			bits.add(new Bit(d, r, a, s.y - center.y, 0.2 + R.nextDouble() * 0.25));
		}
		Terrain.carve(l, c.p().getUUID(), take, center, 0, 0, 0);
		for (int k = 1; k <= dur / 2; k++) {
			final int kk = k;
			Sched.at(sv(l), 3 + k * 2, () -> {
				double u = kk * 2.0 / dur;
				for (Bit b : bits) {
					double r = b.r0 * Math.pow(1 - u, 0.85) + 1.2;
					double a = b.a0 + b.spd * kk * 2 * (0.6 + u * 1.4);
					double y = b.y0 + (height - b.y0) * Math.pow(u, 1.5);
					b.d.moveTo(center.add(Math.cos(a) * r, y, Math.sin(a) * r));
				}
				if (kk % 4 == 0) {
					Show.shake(l, center, 80, 0.3 + u * 0.7, 8);
					dmg(c, center, rad * 0.6, dmg * 0.08f, 0.5);
					for (LivingEntity e : Fx.around(c, center, rad)) {
						Vec3 pull = center.add(0, height * 0.4, 0).subtract(Fx.mid(e)).normalize().scale(0.35);
						Compat.push(e, pull);
					}
				}
			});
		}
		Sched.at(sv(l), 3 + dur + 2, () -> {
			for (Bit b : bits) b.d.killNow();
			blast(c, center, 20, dmg, pal, 1.0);
			Show.expandingSphere(l, coreP, pal, 15, 4, 2, 12, 20);
			Terrain.fling(l, center, 26, 140, 1.3);
		});
	}

	/* ================================== tornado ================================== */

	/** A column of ripped-up blocks that spirals forward carving a path. */
	public static void tornado(Ctx c, Vec3 from, Vec3 dir, double travel, double height, int dur, String matA, String matB, Pal pal, float dmg) {
		ServerLevel l = c.level();
		Vec3 d = Fx.flat(dir).normalize();
		int levels = 11, per = 11;
		record Bit(Disp d, int lvl, double a0) {}
		List<Bit> bits = new ArrayList<>();
		for (int lv = 0; lv < levels; lv++) {
			for (int i = 0; i < per; i++) {
				double sc = 0.9 + R.nextDouble() * 0.8 + lv * 0.08;
				Disp b = Disp.block(l, from, (lv + i) % 3 == 0 ? matB : matA, Xf.cube(sc).rot(Quat.axis(R.nextDouble(), R.nextDouble(), R.nextDouble(), R.nextDouble() * 6)));
				b.anim(1, dur, Xf.cube(sc).rot(Quat.axis(R.nextDouble(), 1, R.nextDouble(), 8 + R.nextDouble() * 6)));
				bits.add(new Bit(b, lv, i * Math.PI * 2 / per + lv * 0.5));
			}
		}
		snd(l, from, "charge_thunder", 3.0, 0.7);
		Vec3 base0 = surf(l, from);
		for (int k = 1; k <= dur / 2; k++) {
			final int kk = k;
			Sched.at(sv(l), k * 2, () -> {
				double u = kk * 2.0 / dur;
				Vec3 ctr = surf(l, base0.add(d.scale(travel * u)));
				double grow = Math.min(1, u * 5);
				for (Bit b : bits) {
					double frac = b.lvl / (double) (levels - 1);
					double r = (1.3 + frac * 7.0) * grow;
					double a = b.a0 + kk * 0.75;
					b.d.moveTo(ctr.add(Math.cos(a) * r, 0.5 + frac * height * grow, Math.sin(a) * r));
				}
				if (kk % 2 == 0) {
					Terrain.carve(l, c.p().getUUID(), Terrain.sphere(ctr.add(0, -1.5, 0), 4.2), ctr, 0.3, 1.0, 10);
					Show.shake(l, ctr, 70, 0.6, 6);
				}
				if (kk % 3 == 0) {
					for (LivingEntity e : Fx.around(c, ctr.add(0, height * 0.4, 0), 8)) {
						Fx.hit(c, e, dmg / 6f, new Vec3((R.nextDouble() - .5) * 1.4, 0.9, (R.nextDouble() - .5) * 1.4));
					}
				}
			});
		}
		Sched.at(sv(l), dur + 2, () -> {
			for (Bit b : bits) {
				Vec3 p = Vec3.ZERO;
				b.d.anim(1, 4, Xf.cube(0.05));
				b.d.kill(5);
			}
			Vec3 end = surf(l, base0.add(d.scale(travel)));
			blast(c, end, 15, dmg, pal, 0.8);
		});
	}

	/* ================================== spike fields ================================== */

	/** Giant spires erupt out of the ground in an expanding wave, tearing it open, then crumble. */
	public static void rise(Ctx c, Vec3 center, double radius, int count, double hMin, double hMax, double wMin, double wMax,
							String mat, String glow, int hold, float dmg, double lean) {
		ServerLevel l = c.level();
		for (int i = 0; i < count; i++) {
			double ang = R.nextDouble() * Math.PI * 2, dist = Math.sqrt(R.nextDouble()) * radius;
			Vec3 base = surf(l, center.add(Math.cos(ang) * dist, 0, Math.sin(ang) * dist));
			double h = hMin + R.nextDouble() * (hMax - hMin), w = wMin + R.nextDouble() * (wMax - wMin);
			Quat tilt = Quat.axis(R.nextDouble() - .5, 0, R.nextDouble() - .5, (R.nextDouble() - .5) * lean);
			int delay = (int) (dist * 0.55) + R.nextInt(4);
			boolean g = glow != null && R.nextInt(5) == 0;
			Xf low = new Xf(new Vec3(w, 0.05, w), tilt, new Vec3(.5, 0, .5), Vec3.ZERO);
			Disp d = Disp.block(l, base.add(0, -1, 0), g ? glow : mat, low);
			d.anim(1 + delay, 4, new Xf(new Vec3(w, h, w), tilt, new Vec3(.5, 0, .5), Vec3.ZERO));
			d.anim(hold + delay, 6, new Xf(new Vec3(w * 0.3, 0.05, w * 0.3), tilt, new Vec3(.5, 0, .5), Vec3.ZERO));
			d.kill(hold + delay + 8);
			Sched.at(sv(l), 1 + delay, () -> {
				Terrain.carve(l, c.p().getUUID(), Terrain.sphere(base.add(0, -0.4, 0), w * 1.1 + 0.6), base, 0.3, 0.8, 4);
				dmg(c, base, w + 1.8, dmg, 1.3);
				if (R.nextInt(4) == 0) {
					snd(l, base, "crack", 2.0, 0.8 + R.nextDouble() * 0.4);
					Show.shake(l, base, 60, 0.45, 6);
				}
			});
			Sched.at(sv(l), hold + delay, () -> Terrain.fling(l, base, 3, 3, 0.5));
		}
	}

	/* ================================== falling storm ================================== */

	/**
	 * A storm of weapons (item displays) or stone lances (block bars) falling from the sky and stabbing in. Each one
	 * leaves a small crater; they stay for {@code stay} ticks and can all go off together.
	 */
	public static void fall(Ctx c, Vec3 center, double radius, int count, int dur, boolean isItem, String[] ids, double size,
							double craterR, int stay, float dmg, Pal pal) {
		ServerLevel l = c.level();
		for (int i = 0; i < count; i++) {
			final int idx = i;
			int delay = (int) (dur * (i / (double) count)) + R.nextInt(3);
			Sched.at(sv(l), 1 + delay, () -> {
				double ang = R.nextDouble() * Math.PI * 2, dist = Math.sqrt(R.nextDouble()) * radius;
				Vec3 ground = surf(l, center.add(Math.cos(ang) * dist, 0, Math.sin(ang) * dist));
				Vec3 drift = unit(R.nextDouble() * 6.28).scale(6);
				String id = ids[idx % ids.length];
				double yaw = R.nextDouble() * 6.28;
				Quat q;
				Disp d;
				Vec3 rest, start;
				if (isItem) {
					q = Quat.axis(0, 1, 0, yaw).mul(Quat.axis(0, 0, 1, Math.toRadians(225)));
					rest = ground.add(0, size * 0.45, 0);
					start = rest.add(drift).add(0, 48, 0);
					d = Disp.item(l, start, id, Xf.item(size).rot(q), false);
				} else {
					q = Quat.ID;
					rest = ground.add(0, size * 1.6, 0);
					start = rest.add(drift).add(0, 48, 0);
					d = Disp.block(l, start, id, Xf.cube(size * 0.5, size * 3.2, size * 0.5).rot(q));
				}
				for (int k = 1; k <= 3; k++) {
					final int kk = k;
					Sched.at(sv(l), k * 2, () -> d.moveTo(lerp(start, rest, kk / 3.0)));
				}
				Sched.at(sv(l), 6, () -> {
					Terrain.carve(l, c.p().getUUID(), Terrain.sphere(ground.add(0, -craterR * 0.3, 0), craterR), ground, 0.25, 0.9, 6);
					dmg(c, ground, craterR + 2, dmg, 0.9);
					Show.ring(l, ground.add(0, 0.2, 0), pal, 0.5, craterR * 2.2, 6);
					Show.shake(l, ground, 60, 0.5, 6);
					if (R.nextInt(3) == 0) snd(l, ground, "debris", 2.5, 0.9 + R.nextDouble() * 0.4);
				});
				d.kill(6 + stay);
			});
		}
	}

	/* ================================== thrown lance ================================== */

	/** A lance the size of a pine tree is hurled along a high arc and impales the ground. */
	public static void lance(Ctx c, Vec3 from, Vec3 target, String item, double scale, int flight, float dmg, Pal pal, int spikes) {
		ServerLevel l = c.level();
		Vec3 start = from.add(0, 3, 0);
		Disp d = Disp.item(l, start, item, Xf.item(scale).rot(Quat.fromTo(new Vec3(1, 1, 0).normalize(), target.subtract(start).normalize())), false);
		snd(l, from, "whip", 3.0, 0.7);
		for (int k = 1; k <= flight / 2; k++) {
			final int kk = k;
			Sched.at(sv(l), k * 2, () -> {
				double u = kk * 2.0 / flight;
				Vec3 p = lerp(start, target.add(0, scale * 0.3, 0), u).add(0, Math.sin(u * Math.PI) * 9, 0);
				Vec3 nxt = lerp(start, target.add(0, scale * 0.3, 0), Math.min(1, u + 0.06)).add(0, Math.sin(Math.min(1, u + 0.06) * Math.PI) * 9, 0);
				d.moveTo(p);
				d.anim(1, 2, Xf.item(scale).rot(Quat.fromTo(new Vec3(1, 1, 0).normalize(), nxt.subtract(p).normalize().add(0, 1e-3, 0))));
				for (int i = 0; i < 3; i++) {
					Disp t = Disp.block(l, p.add((R.nextDouble() - .5) * 2, (R.nextDouble() - .5) * 2, (R.nextDouble() - .5) * 2), pal.glow(), Xf.cube(1.2));
					t.anim(1, 8, Xf.cube(0.05));
					t.kill(10);
				}
			});
		}
		Sched.at(sv(l), flight + 1, () -> {
			blast(c, target, 14, dmg, pal, 1.0);
			if (spikes > 0) rise(c, target, 24, spikes, 8, 20, 1.4, 3.0, "blackstone", pal.glow(), 40, dmg * 0.2f, 0.3);
			Sched.at(sv(l), 50, d::killNow);
		});
	}

	/* ================================== pillar ================================== */

	/** A stack of rotating slabs of solid material rises to the clouds while shock rings tear the ground outward. */
	public static void pillar(Ctx c, Vec3 at, double width, double height, String matA, String matB, int hold, float dmg, Pal pal) {
		ServerLevel l = c.level();
		int layers = 12;
		double lh = height / layers;
		snd(l, at, "charge_holy", 3.0, 0.9);
		List<Disp> all = new ArrayList<>();
		for (int i = 0; i < layers; i++) {
			final int ii = i;
			double w = width * (1 - 0.35 * i / layers);
			Quat q0 = Quat.axis(0, 1, 0, i * 0.45);
			Disp d = Disp.block(l, at.add(0, i * lh, 0), i % 2 == 0 ? matA : matB, new Xf(new Vec3(w, 0.05, w), q0, new Vec3(.5, 0, .5), Vec3.ZERO));
			d.anim(1 + i, 5, new Xf(new Vec3(w, lh * 1.04, w), q0, new Vec3(.5, 0, .5), Vec3.ZERO));
			double ang = i * 0.45;
			for (int t = 8; t < hold; t += 6) {
				ang += 0.5 * (i % 2 == 0 ? 1 : -1);
				d.anim(t + i, 6, new Xf(new Vec3(w, lh * 1.04, w), Quat.axis(0, 1, 0, ang), new Vec3(.5, 0, .5), Vec3.ZERO));
			}
			d.anim(hold, 8, new Xf(new Vec3(0.05, lh * 1.04, 0.05), Quat.ID, new Vec3(.5, 0, .5), Vec3.ZERO));
			d.kill(hold + 10);
			all.add(d);
		}
		blast(c, at, 16, dmg, pal, 1.0);
		for (int k = 1; k <= 3; k++) {
			final int kk = k;
			Sched.at(sv(l), k * 8, () -> {
				Terrain.ringTrench(l, c.p().getUUID(), at, 16 + kk * 9, 10);
				Show.ring(l, at.add(0, 0.2, 0), kk % 2 == 0 ? Pal.WHITE : pal, 2, 20 + kk * 12, 12);
				dmg(c, at, 18 + kk * 8, dmg * 0.3f, 0.8);
				Show.shake(l, at, 100, 1.0, 20);
			});
		}
	}

	/* ================================== tree ================================== */

	/** A colossal blossoming tree bursts out of the earth, splitting the ground, and rains petals. */
	public static void tree(Ctx c, Vec3 at, double height, float dmg, Pal pal) {
		ServerLevel l = c.level();
		snd(l, at, "charge_magic", 3.0, 0.9);
		blast(c, at, 12, dmg, pal, 0.8);
		Disp trunk = Disp.block(l, at.add(0, -2, 0), "cherry_log", new Xf(new Vec3(3.6, 0.1, 3.6), Quat.ID, new Vec3(.5, 0, .5), Vec3.ZERO));
		trunk.anim(2, 14, new Xf(new Vec3(3.6, height, 3.6), Quat.ID, new Vec3(.5, 0, .5), Vec3.ZERO));
		trunk.anim(150, 20, new Xf(new Vec3(0.2, height, 0.2), Quat.ID, new Vec3(.5, 0, .5), Vec3.ZERO));
		trunk.kill(172);
		for (int i = 0; i < 7; i++) {
			double a = i * Math.PI * 2 / 7;
			Vec3 dir = new Vec3(Math.cos(a), 0.55, Math.sin(a)).normalize();
			Disp b = Disp.block(l, at.add(0, height * 0.55, 0), "cherry_log", Xf.bar(1.4, 1.4, 0.1).rot(Quat.look(dir)));
			b.anim(10 + i, 10, Xf.bar(1.4, 1.4, height * 0.55).rot(Quat.look(dir)));
			b.anim(150, 20, Xf.bar(0.1, 0.1, 0.1).rot(Quat.look(dir)));
			b.kill(172);
		}
		for (int i = 0; i < 16; i++) {
			double a = i * Math.PI * 2 / 16 + R.nextDouble() * 0.3, r = R.nextDouble() * height * 0.35;
			Vec3 p = at.add(Math.cos(a) * r, height + R.nextDouble() * height * 0.25, Math.sin(a) * r);
			double s = height * (0.28 + R.nextDouble() * 0.2);
			Quat q = Quat.axis(R.nextDouble(), R.nextDouble(), R.nextDouble(), R.nextDouble() * 6);
			Disp lf = Disp.block(l, p, i % 4 == 0 ? "pink_concrete" : "cherry_leaves", Xf.cube(0.2).rot(q));
			lf.anim(14 + i, 16, Xf.cube(s).rot(q));
			lf.anim(150, 20, Xf.cube(0.2).rot(q));
			lf.kill(172);
		}
		for (int k = 1; k <= 60; k++) {
			final int kk = k;
			Sched.at(sv(l), 20 + kk * 2, () -> {
				for (int j = 0; j < 3; j++) {
					double a = R.nextDouble() * 6.28, r = R.nextDouble() * height * 0.8;
					Vec3 p = at.add(Math.cos(a) * r, height * 0.9 + R.nextDouble() * 6, Math.sin(a) * r);
					Disp pt = Disp.block(l, p, R.nextBoolean() ? "pink_concrete" : "pink_wool", Xf.cube(0.35).rot(Quat.axis(R.nextDouble(), R.nextDouble(), R.nextDouble(), 2)));
					Vec3 fin = p.add(R.nextDouble() * 8 - 4, -height * 0.9 - 4, R.nextDouble() * 8 - 4);
					for (int s = 1; s <= 5; s++) {
						final int ss = s;
						Sched.at(sv(l), s * 3, () -> pt.moveTo(lerp(p, fin, ss / 5.0)));
					}
					pt.kill(17);
				}
			});
		}
		rise(c, at, 16, 22, 10, 22, 1.6, 2.8, "cherry_log", "pink_concrete", 90, dmg * 0.15f, 0.3);
	}

	/* ================================== crossing cuts ================================== */

	/** Giant crescent slashes that cross over the target; each splits the ground along its line. */
	public static void cuts(Ctx c, Vec3 target, Vec3 fwd, double[] anglesDeg, int gap, double len, float dmg, Pal pal, boolean vertical) {
		ServerLevel l = c.level();
		Vec3 f = Fx.flat(fwd).normalize();
		for (int i = 0; i < anglesDeg.length; i++) {
			final int ii = i;
			Sched.at(sv(l), 1 + i * gap, () -> {
				double a = Math.toRadians(anglesDeg[ii]);
				Vec3 d = new Vec3(f.x * Math.cos(a) - f.z * Math.sin(a), 0, f.x * Math.sin(a) + f.z * Math.cos(a));
				Vec3 from = target.subtract(d.scale(len * 0.5));
				Show.slash(l, target.add(0, 5, 0).subtract(d.scale(len * 0.35)), d, len * 0.32, 150, vertical ? 90 : 20 + 25 * (ii % 2), pal);
				snd(l, target, "whip", 3.0, 0.7 + 0.15 * ii);
				trench(c, from, d, len, 4.2, 8, dmg);
				Show.shake(l, target, 90, 1.0, 14);
				Show.ring(l, target.add(0, 0.2, 0), pal, 1, 18, 8);
			});
		}
		Sched.at(sv(l), 1 + anglesDeg.length * gap + 8, () -> blast(c, target, 12, dmg, pal, 0.7));
	}

	/* ================================== Excalibur Morgan ================================== */

	/**
	 * The corrupted holy sword: a black greatsword is raised over the head while dark mana and red lightning gather on
	 * its tip, then it is brought down and a colossal black wave of light with red-violet cracks tears across the land.
	 */
	public static void morgan(Ctx c, Vec3 o, Vec3 dir, float dmg) {
		ServerLevel l = c.level();
		Vec3 f = Fx.flat(dir).normalize();
		Vec3 up = new Vec3(0, 1, 0);
		Vec3 hoverAt = o.add(0, 7.5, 0).add(f.scale(0.5));
		Quat upRot = Quat.axis(0, 0, 1, Math.toRadians(45));
		Disp sword = Disp.item(l, hoverAt, "minecraft:netherite_sword", Xf.item(0.5).rot(upRot), false);
		sword.anim(1, 10, Xf.item(11).rot(upRot));
		Vec3 tip = o.add(0, 14, 0).add(f.scale(0.5));
		Vec3 ground = surf(l, o).add(0, 0.08, 0);
		snd(l, o, "charge_dark", 3.5, 0.75);
		snd(l, o, "choir_dark", 2.5, 0.8);
		Show.circle(l, ground, Pal.DARK, 8, 40, 14);
		Show.circle(l, ground.add(0, 0.04, 0), Pal.RED, 5.2, 40, -22);
		Show.expandingSphere(l, tip, Pal.DARK, 5.5, 26, 6, 6, 30);
		for (int k = 2; k < 28; k += 3) {
			Sched.at(sv(l), k, () -> {
				double a = R.nextDouble() * Math.PI * 2;
				Vec3 g = surf(l, o.add(Math.cos(a) * (3 + R.nextDouble() * 8), 0, Math.sin(a) * (3 + R.nextDouble() * 8)));
				Show.line(l, tip, g.add(0, 0.2, 0), R.nextBoolean() ? Pal.RED : Pal.PURPLE, 0.28, 4);
				Show.shake(l, o, 60, 0.35, 5);
			});
		}
		Sched.at(sv(l), 28, () -> {
			Vec3 org = o.add(0, 3.6, 0).add(f.scale(3));
			Quat fwd = Quat.fromTo(new Vec3(1, 1, 0).normalize(), f);
			sword.anim(1, 3, Xf.item(12).rot(fwd));
			sword.moveTo(org.add(f.scale(1)));
			sword.kill(40);
			Show.flash(c.p(), 0x1A0030, 8);
			Show.shake(l, o, 110, 1.8, 60);
			snd(l, o, "boom_huge", 6.0, 0.7);
			Compat.sfxSonic(l, o);
			Show.slash(l, org.add(f.scale(2)), f, 13, 160, 90, Pal.DARK);
			Show.beam(l, org, f, 72, 17, Pal.DARK, 5, 28, 14);
			Show.beam(l, org.add(0, 0.2, 0), f, 72, 8, Pal.RED, 5, 28, 14);
			trench(c, o.add(f.scale(5)), f, 72, 8.0, 22, dmg);
			Terrain.ringTrench(l, c.p().getUUID(), o, 24, 10);
			for (int k = 1; k <= 4; k++) {
				final int kk = k;
				Sched.at(sv(l), kk * 5, () -> {
					Vec3 e = surf(l, o.add(f.scale(kk * 17)));
					Show.ring(l, e.add(0, 0.2, 0), kk % 2 == 0 ? Pal.RED : Pal.DARK, 1, 16, 8);
					Terrain.fling(l, e, 14, 30, 1.3);
				});
			}
			Sched.at(sv(l), 26, () -> {
				Vec3 end = surf(l, o.add(f.scale(72)));
				blast(c, end, 24, dmg, Pal.DARK, 1.0);
				snd(l, end, "thunder", 5.0, 0.7);
			});
		});
	}


	public enum After { FIRE, ICE, HOLY, VOID, THUNDER, FLORA, STONE }

	public static void incinerate(Ctx c, Vec3 at, double rad) {
		aftermath(c, at, rad, After.FIRE);
	}

	/** What a finished blast leaves behind: ground repainted to suit the element, lingering particles, status on the living. */
	public static void aftermath(Ctx c, Vec3 at, double rad, After kind) {
		ServerLevel l = c.level();
		var B = net.minecraft.world.level.block.Blocks.class;
		java.util.List<BlockState> pal = switch (kind) {
			case FIRE -> bl("magma_block", "blackstone", "basalt", "coal_block", "netherrack", "crying_obsidian");
			case ICE -> bl("packed_ice", "blue_ice", "snow_block", "powder_snow", "white_concrete", "light_blue_concrete");
			case HOLY -> bl("quartz_block", "glowstone", "white_concrete", "sea_lantern", "gold_block", "smooth_quartz");
			case VOID -> bl("obsidian", "crying_obsidian", "black_concrete", "purple_concrete", "amethyst_block", "deepslate");
			case THUNDER -> bl("copper_block", "waxed_oxidized_copper", "lightning_rod", "yellow_concrete", "blackstone", "gilded_blackstone");
			case FLORA -> bl("moss_block", "pink_terracotta", "pink_concrete_powder", "cherry_leaves", "mud", "azalea_leaves");
			case STONE -> bl("deepslate", "cobbled_deepslate", "tuff", "blackstone", "basalt", "gravel");
		};
		net.minecraft.core.particles.ParticleOptions fx1 = switch (kind) {
			case FIRE -> net.minecraft.core.particles.ParticleTypes.FLAME;
			case ICE -> net.minecraft.core.particles.ParticleTypes.SNOWFLAKE;
			case HOLY -> net.minecraft.core.particles.ParticleTypes.END_ROD;
			case VOID -> net.minecraft.core.particles.ParticleTypes.PORTAL;
			case THUNDER -> net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK;
			case FLORA -> net.minecraft.core.particles.ParticleTypes.CHERRY_LEAVES;
			case STONE -> net.minecraft.core.particles.ParticleTypes.CLOUD;
		};
		net.minecraft.core.particles.ParticleOptions fx2 = switch (kind) {
			case FIRE -> net.minecraft.core.particles.ParticleTypes.LAVA;
			case ICE -> net.minecraft.core.particles.ParticleTypes.CLOUD;
			case HOLY -> net.minecraft.core.particles.ParticleTypes.GLOW;
			case VOID -> net.minecraft.core.particles.ParticleTypes.REVERSE_PORTAL;
			case THUNDER -> net.minecraft.core.particles.ParticleTypes.FIREWORK;
			case FLORA -> net.minecraft.core.particles.ParticleTypes.CHERRY_LEAVES;
			case STONE -> net.minecraft.core.particles.ParticleTypes.POOF;
		};
		// runs after the crater has mostly opened; works on the surface crust, never a full sphere of positions
		final int settle = rad >= 30 ? 70 : 40;
		if (kind == After.FIRE) {
			Sched.at(sv(l), settle - 6, () -> Terrain.transform(l, c.p().getUUID(), Terrain.crust(l, at, rad * 2.1, 3), Setpiece::melt));
		}
		Sched.at(sv(l), settle, () -> {
			double in = kind == After.FIRE ? 0.55 : 0.85, out = kind == After.FIRE ? 0.22 : 0.45;
			Terrain.paint(l, c.p().getUUID(), Terrain.crust(l, at, rad * 1.25, 3), pal, in);
			Terrain.paint(l, c.p().getUUID(), Terrain.crust(l, at, rad * 1.7, 2), pal, out);
		});
		if (kind == After.FIRE) {
			Sched.at(sv(l), settle + 6, () -> {
				for (int i = 0; i < Math.min(220, (int) (rad * 7)); i++) {
					double a = R.nextDouble() * Math.PI * 2, d = rad * (0.4 + R.nextDouble() * 1.5);
					Vec3 g = surf(l, at.add(Math.cos(a) * d, 0, Math.sin(a) * d));
					BlockPos bp = BlockPos.containing(g.x, g.y, g.z);
					if (l.getBlockState(bp).isAir() && !l.getBlockState(bp.below()).isAir()) l.setBlock(bp, net.minecraft.world.level.block.Blocks.FIRE.defaultBlockState(), 2);
				}
			});
		}
		Sched.at(sv(l), 2, () -> {
			var box = new net.minecraft.world.phys.AABB(at, at).inflate(rad * 2.0, rad * 2.0, rad * 2.0);
			for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, box)) {
				if (e == c.p()) continue;
				if (kind == After.FIRE) e.setRemainingFireTicks(240);
				else if (kind == After.ICE) e.setTicksFrozen(e.getTicksRequiredToFreeze() + 300);
			}
		});
		for (int k = 0; k < 14; k++) {
			final int kk = k;
			Sched.at(sv(l), 4 + k * 5, () -> {
				for (int j = 0; j < 4; j++) {
					double a = R.nextDouble() * Math.PI * 2, d = rad * R.nextDouble() * 1.4;
					Vec3 pt = at.add(Math.cos(a) * d, 0.5 + R.nextDouble() * rad * 0.4, Math.sin(a) * d);
					Compat.particle(l, fx1, pt, 12, 2.0, 0.08);
					Compat.particle(l, fx2, pt, 5, 1.5, 0.0);
				}
				if (kk % 3 == 0 && (kind == After.FIRE || kind == After.THUNDER)) dmg(c, at, rad * 1.3, 3f, 0.2);
			});
		}
	}

	/** What the fireball does to a block: sand fuses to glass, soil chars, stone cooks into magma and basalt, wood coals. */
	static BlockState melt(BlockState st) {
		var b = st.getBlock();
		String id = BuiltInRegistries.BLOCK.getKey(b).getPath();
		double r = R.nextDouble();
		String to = null;
		if (id.equals("sand") || id.equals("red_sand") || id.endsWith("sandstone")) to = r < 0.9 ? "glass" : "magma_block";
		else if (id.equals("gravel")) to = r < 0.5 ? "basalt" : "blackstone";
		else if (id.equals("clay")) to = "terracotta";
		else if (id.equals("grass_block") || id.equals("dirt") || id.equals("podzol") || id.equals("mycelium") || id.equals("coarse_dirt") || id.equals("rooted_dirt") || id.equals("dirt_path") || id.equals("farmland") || id.equals("mud") || id.equals("moss_block"))
			to = r < 0.12 ? "magma_block" : r < 0.55 ? "coarse_dirt" : r < 0.8 ? "coal_block" : "netherrack";
		else if (id.equals("stone") || id.equals("andesite") || id.equals("diorite") || id.equals("granite") || id.equals("tuff") || id.equals("cobblestone") || id.equals("mossy_cobblestone") || id.startsWith("deepslate") || id.equals("calcite") || id.equals("dripstone_block"))
			to = r < 0.3 ? "magma_block" : r < 0.6 ? "blackstone" : r < 0.85 ? "basalt" : "obsidian";
		else if (id.contains("snow") || id.contains("ice")) to = "air";
		else if (id.endsWith("leaves") || id.endsWith("_log") || id.endsWith("_wood") || id.endsWith("planks")) to = id.endsWith("leaves") ? "air" : (r < 0.7 ? "coal_block" : "air");
		if (to == null) return null;
		var nb = BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.withDefaultNamespace(to));
		return nb == null ? null : nb.defaultBlockState();
	}

	private static java.util.List<BlockState> bl(String... ids) {
		java.util.List<BlockState> out = new java.util.ArrayList<>();
		for (String id : ids) {
			var b = BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.withDefaultNamespace(id));
			if (b != null) out.add(b.defaultBlockState());
		}
		if (out.isEmpty()) out.add(net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
		return out;
	}

	/** A finished explosion stage: big blast, element aftermath and a screen slam. */
	public static void stage(Ctx c, Vec3 at0, double rad, float dmg, Pal pal, After kind, int rgb) {
		// keep every crater and repaint well clear of the caster so the ground they stand on survives
		Vec3 cp = c.p().position();
		Vec3 flat = new Vec3(at0.x - cp.x, 0, at0.z - cp.z);
		double need = rad * 2.0 + 16;
		Vec3 at = at0;
		if (flat.length() < need) at = Fx.ground(c, new Vec3(cp.x, at0.y, cp.z).add((flat.length() < 1 ? Fx.flat(c.p().getLookAngle()) : flat.normalize()).scale(need)));
		blast(c, at, rad, dmg, pal, rad >= 30 ? 1.0 : 0.6);
		aftermath(c, at, rad, kind);
		Show.slam(c.level(), at, 220, rgb);
		ServerLevel lv = c.level();
		final Vec3 fa = at;
		Cutscenes.sound(lv, fa, "boom_huge", 6.0, 0.55, 240);
		Cutscenes.sound(lv, fa, "minecraft:entity.generic.explode", 6.0, 0.5, 240);
		Cutscenes.sound(lv, fa, "minecraft:entity.generic.explode", 6.0, 0.35, 240);
		Show.shake(lv, fa, 240, 1.2 + rad / 30.0, 40);
		// the sound of a far blast arrives late, then rolls
		Sched.at(sv(lv), 14, () -> Cutscenes.sound(lv, c.p().position(), "minecraft:entity.lightning_bolt.thunder", 5.0, 0.5, 260));
		Sched.at(sv(lv), 30, () -> Cutscenes.sound(lv, c.p().position(), "debris", 4.0, 0.5, 200));
		// cook-off: secondary detonations and collapsing debris for several seconds
		int n = (int) Math.min(10, 3 + rad / 8);
		for (int i = 0; i < n; i++) {
			final int ii = i;
			Sched.at(sv(lv), 18 + i * 9, () -> {
				Vec3 q = fa.add((R.nextDouble() - 0.5) * rad * 1.6, 0, (R.nextDouble() - 0.5) * rad * 1.6);
				Terrain.fling(lv, q, rad * 0.5, 22, 0.9);
				Cutscenes.sound(lv, q, ii % 2 == 0 ? "minecraft:entity.generic.explode" : "crack", 4.0, 0.6 + R.nextDouble() * 0.3, 200);
				Show.shake(lv, fa, 200, 0.6, 10);
			});
		}
	}

	public static final double MORGAN_DIST = 180;

	/** Distances of the four explosion stages along the beam. */
	private static final double[] STAGE = {42, 88, 132, MORGAN_DIST};
	private static final double[] STAGE_R = {20, 26, 34, 46};
	private static final int[] STAGE_T = {34, 43, 52, 62};

	/**
	 * Saber Alter's Excalibur Morgan after the reference clip. The sword itself is drawn on the client (GlowFx) and
	 * animated there: drawn up, charged with a spiralling energy blade, then cut down so the blade falls into a beam.
	 * Four explosions follow along the beam. Nothing near the caster is carved.
	 */
	public static void morganAlter(Ctx c, Vec3 o, Vec3 dir, float dmg) {
		ServerLevel l = c.level();
		Vec3 f = Fx.flat(dir).normalize();
		Vec3 ground = surf(l, o).add(0, 0.08, 0);
		Vec3 hands = o.add(0, 2.5, 0);
		snd(l, o, "charge_dark", 3.5, 0.7);
		snd(l, o, "choir_dark", 2.5, 0.8);
		Show.circle(l, ground, Pal.DARK, 6, 44, 14);
		Show.circle(l, ground.add(0, 0.04, 0), Pal.RED, 4.2, 44, -22);
		Show.circle(l, ground.add(0, 0.08, 0), Pal.PURPLE, 2.4, 44, 30);
		Show.glow(l, Show.GLOW_MORGAN, ground, f, 170, 0);
		for (int k = 1; k < 24; k += 2) {
			Sched.at(sv(l), com.grailtrial.net.Net.T(k), () -> {
				Vec3 a = hands.add((R.nextDouble() - 0.5) * 3, R.nextDouble() * 7, (R.nextDouble() - 0.5) * 3);
				Show.line(l, hands, a, R.nextBoolean() ? Pal.PURPLE : Pal.RED, 0.1, 3);
				Show.shake(l, o, 50, 0.3, 4);
			});
		}
		Sched.at(sv(l), com.grailtrial.net.Net.T(24), () -> Cutscenes.sendPose(l, c.p(), 2, com.grailtrial.net.Net.T(30)));
		Sched.at(sv(l), com.grailtrial.net.Net.T(26), () -> {
			snd(l, o, "boom_huge", 6.0, 0.6);
			Compat.sfxSonic(l, o);
			Show.slam(l, o, 200, 0xFF1040);
			Show.shake(l, o, 160, 1.8, 90);
			dmg(c, o.add(f.scale(60)), 60, dmg, 1.0);
			trench(c, o.add(f.scale(26)), f, MORGAN_DIST - 26, 8.0, com.grailtrial.net.Net.T(40), dmg);
		});
		for (int i = 0; i < STAGE.length; i++) {
			final int ii = i;
			Sched.at(sv(l), com.grailtrial.net.Net.T(STAGE_T[i]), () -> {
				Vec3 p = surf(l, o.add(f.scale(STAGE[ii])));
				blast(c, p, STAGE_R[ii], dmg, ii % 2 == 0 ? Pal.RED : Pal.PURPLE, ii == 3 ? 1.0 : 0.6);
				aftermath(c, p, STAGE_R[ii], After.FIRE);
				Show.glow(l, Show.GLOW_MORGAN + 1, p, f, 80, (int) (STAGE_R[ii] * 2.2));
				Show.slam(l, p, 200, ii % 2 == 0 ? 0xFF1040 : 0xB020FF);
				snd(l, p, ii == 3 ? "thunder" : "boom_huge", 6.0, 0.7 + ii * 0.05);
				if (ii == 3) {
					// three-part finale: flash fireball -> shockwave dome -> mountain-high column of fire
					Sched.at(sv(l), com.grailtrial.net.Net.T(0), () -> Show.glow(l, Show.GLOW_MORGAN + 1, p, f, 60, (int) (STAGE_R[3] * 1.1)));
					Sched.at(sv(l), com.grailtrial.net.Net.T(8), () -> {
						Show.glow(l, Show.GLOW_MORGAN + 1, p, f, 80, (int) (STAGE_R[3] * 3.4));
						Show.slam(l, p, 220, 0xFF6020);
						snd(l, p, "boom_huge", 6.0, 0.6);
						Show.shake(l, p, 200, 2.2, 80);
					});
					Sched.at(sv(l), com.grailtrial.net.Net.T(18), () -> {
						Show.glow(l, Show.GLOW_MORGAN + 2, p, f, 110, (int) STAGE_R[3]);
						Show.slam(l, p, 220, 0xFFB030);
						snd(l, p, "thunder", 6.0, 0.5);
						Terrain.fling(l, p, STAGE_R[3] + 20, 200, 1.6);
					});
					Show.spikes(l, p, 30, 28, 12, "obsidian", 50);
					for (int k = 0; k < 4; k++) {
						final int kk = k;
						Sched.at(sv(l), com.grailtrial.net.Net.T(3 + kk * 4), () -> Show.ring(l, p.add(0, 0.2, 0), kk % 2 == 0 ? Pal.RED : Pal.PURPLE, 4, 40 + kk * 16, 14));
					}
				}
			});
		}
	}
}
