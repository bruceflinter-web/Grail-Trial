package com.grailtrial.logic;

import com.grailtrial.fx.Pal;
import com.grailtrial.fx.Script;
import com.grailtrial.fx.Show;
import com.grailtrial.logic.Fx.Ctx;
import com.grailtrial.logic.Setpiece.After;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

import java.util.Random;

/**
 * Scripted finishers. Each is a choreographed animation (client-rendered through {@link Script}) plus staged server
 * explosions that leave element-specific aftermath. Local frame: x right, y up, z forward, origin at the caster.
 */
final class Finale {
	private Finale() {}

	private static final Random R = new Random();
	private static final float D = 45f;

	private static void at(Ctx c, int delay, Runnable r) {
		Sched.at(c.server(), com.grailtrial.net.Net.T(delay), () -> {
			if (!c.p().isRemoved() && c.p().isAlive()) r.run();
		});
	}

	private static void trench(Ctx c, Vec3 from, Vec3 dir, double len, double r, int ticks, float dmg) {
		Setpiece.trench(c, from, dir, len, r, com.grailtrial.net.Net.T(ticks), dmg);
	}

	private static Vec3 ground(Ctx c, Vec3 o, Vec3 f, double fwd, double right) {
		Vec3 rt = new Vec3(-f.z, 0, f.x);
		return Setpiece.surf(c.level(), o.add(f.scale(fwd)).add(rt.scale(-right)));
	}

	private static double dist(Vec3 o, Vec3 at, Vec3 f) {
		return Math.max(24, at.subtract(o).dot(f));
	}

	/* ===================================== ARTORIA LINE ===================================== */

	/** Excalibur: the sword gathers dawn light in a rising spiral, then a vast golden crescent cuts the land and a sun rises over the impact. */
	static void artoria(Ctx c, Vec3 at, Vec3 f, Vec3 o) {
		ServerLevel l = c.level();
		double dz = Finishers.reach("artoria", dist(o, at, f));
		Vec3 end = ground(c, o, f, dz, 0);
		Script s = new Script(l, o, f);
		int GOLD = 0xFFD45A, WHITE = 0xFFF6D0;
		s.sword(0, 62, 0, 1.4, 0.4, 0, -0.8, 0.6, 2.4, GOLD).dirTo(0, 1, 0.05).at(0, 1.4, 0.4).to(0, 2.7, 0.2).grow(2, 6);
		s.sword(26, 62, 0, 2.7, 0.2, 0, 1, 0.05, 2.4, GOLD).dirTo(0, 0.1, 1).to(0, 1.7, 1.3).grow(0, 8);
		s.helix(2, 28, 0, 3, 0.2, 0, 1, 0, 5, 0.9, 3, 5, GOLD, 0.9).s0(0.5, 26).s1(2.2, 1.0).grow(4, 6);
		s.ring(4, 34, 0, 0.15, 0, 3, 14, 0.4, WHITE, 0.8).dir(0, 1, 0);
		s.ring(8, 38, 0, 0.2, 0, 2, 9, 0.3, GOLD, 0.8);
		s.scatter(4, 34, 0, 3, 0, 60, 6, 0.12, 0, 1, 0, 14, WHITE, 0.9).grow(4, 8);
		// the cut: a golden crescent as tall as a tower sweeping away, plus a flat wave across the ground
		s.arc(27, 56, 0, 2, 4, 1, 0, 0, 10, 4, -80, 80, GOLD, 0.95).s0(10, 70).s1(3, 14).at(0, 2, 4).to(0, 8, dz * 0.6).grow(3, 12);
		s.arc(29, 56, 0, 0.4, 4, 0, 1, 0, 8, 2.4, -60, 60, WHITE, 0.9).s0(8, 90).s1(2, 10).at(0, 0.4, 4).to(0, 0.4, dz * 0.7).dir(0, 1, 0).dirTo(0, 1, 0).grow(3, 12);
		s.tube(27, 58, 0, 2, 1, 0, 0.02, 1, 40, 2.4, GOLD, 0.9).s0(10, dz).s1(1.2, 5).grow(3, 12);
		// the sun rises over the impact
		s.sphere(40, 80, 0, -2, dz, 3, 26, 0xFFE9A0, 0.8).at(0, -4, dz).to(0, 26, dz).grow(8, 20);
		s.burst(42, 78, 0, 20, dz, 40, 70, 1.4, GOLD, 0.9).s0(10, 80).grow(2, 20);
		s.tube(44, 82, 0, 0, dz, 0, 1, 0, 40, 4, WHITE, 0.9).s0(10, 160).s1(3, 9).at(0, 0, dz).grow(6, 20);
		s.ring(44, 80, 0, 1, dz, 4, 60, 1.4, GOLD, 0.8);
		s.ring(50, 86, 0, 1.5, dz, 4, 85, 1.0, WHITE, 0.7);
		s.play();
		Cutscenes.sendPose(l, c.p(), 2, 30);
		at(c, 26, () -> {
			Cutscenes.sound(l, o, "boom_huge", 5, 0.8, 120);
			Show.slam(l, o, 200, 0xFFD45A);
			trench(c, o.add(f.scale(24)), f, dz - 28, 7.0, 36, D);
		});
		at(c, 44, () -> Setpiece.stage(c, end, 38, D, Pal.GOLD, After.HOLY, 0xFFD45A));
		at(c, 56, () -> Setpiece.stage(c, ground(c, o, f, dz * 0.55, 8), 18, D * 0.6f, Pal.WHITE, After.HOLY, 0xFFFFFF));
	}

	/** Rhongomyniad: a spear of light forms in the sky, aims, and is hurled; a tower of white light stands where it lands. */
	static void lancer(Ctx c, Vec3 at, Vec3 f, Vec3 o) {
		ServerLevel l = c.level();
		double dz = Finishers.reach("artoria_lancer", dist(o, at, f));
		Vec3 end = ground(c, o, f, dz, 0);
		Script s = new Script(l, o, f);
		int W = 0xFFFFFF, SKY = 0xBFE8FF, GOLD = 0xFFE27A;
		s.cone(0, 34, 0, 9, 0, 0, 1, 0, 6, 0.4, SKY, 0.9).s0(4, 34).s1(0.3, 1.6).dirTo(0, 0.1, 1).to(0, 10, 2).grow(8, 4);
		s.ring(2, 30, 0, 9, 0, 1, 5, 0.25, GOLD, 0.8).to(0, 9, 2).dir(0, 0, 1).dirTo(0, 0, 1);
		s.helix(4, 32, 0, 9, 0, 0, 0.05, 1, 30, 1.6, 4, 3, W, 0.7).at(0, 9, 0).dir(0, 0.05, 1);
		s.burst(14, 36, 0, 9, 4, 28, 8, 0.1, W, 0.9);
		// the throw: the lance becomes a streak of light to the target
		s.cone(34, 60, 0, 10, 2, 0, 0.02, 1, 34, 1.7, W, 1).at(0, 10, 2).to(0, 1, dz).dirTo(0, -0.05, 1).s0(34, 70).grow(0, 10);
		s.tube(34, 62, 0, 10, 2, 0, -0.03, 1, 10, 0.8, SKY, 0.8).at(0, 10, 2).to(0, 1, dz - 30).s0(10, dz).grow(0, 14);
		// landing: white tower, ring detonations
		s.tube(52, 100, 0, 0, dz, 0, 1, 0, 30, 3, W, 0.95).at(0, 0, dz).s0(30, 260).s1(3, 11).grow(6, 26);
		s.tube(52, 100, 0, 0, dz, 0, 1, 0, 30, 1.5, GOLD, 0.8).at(0, 0, dz).s0(30, 260).s1(2, 18).grow(6, 26);
		for (int k = 0; k < 4; k++) s.ring(52 + k * 5, 90, 0, 1 + k * 0.5, dz, 3, 70 + k * 12, 1.4 - k * 0.2, k % 2 == 0 ? W : SKY, 0.85);
		s.cracks(52, 100, 0, 0.1, dz, 18, 60, 0.7, GOLD, 0.9);
		s.play();
		Cutscenes.sendPose(l, c.p(), 1, 26);
		at(c, 34, () -> {
			Cutscenes.sound(l, o, "whoosh", 4, 1.2, 100);
			Show.shake(l, o, 100, 1.2, 40);
		});
		at(c, 52, () -> {
			Setpiece.stage(c, end, 40, D, Pal.WHITE, After.HOLY, 0xFFFFFF);
			Show.glow(l, Show.GLOW_MORGAN + 1, end, f, 70, 80);
			Cutscenes.sound(l, end, "thunder", 6, 0.8, 140);
		});
		at(c, 60, () -> trench(c, o.add(f.scale(26)), f, dz - 30, 5.0, 14, D * 0.6f));
	}

	/** Lily: a ring of golden swords hangs in the sky and falls in volleys, each stabbing the ground in a bloom of petals. */
	static void lily(Ctx c, Vec3 at, Vec3 f, Vec3 o) {
		ServerLevel l = c.level();
		double dz = Finishers.reach("artoria_lily", dist(o, at, f));
		int GOLD = 0xFFD45A, ROSE = 0xFFC0D8;
		Script s = new Script(l, o, f);
		for (int i = 0; i < 18; i++) {
			double ang = i * Math.PI * 2 / 18 + R.nextDouble() * 0.2, rad = 6 + R.nextDouble() * 22 + (i % 3) * 6;
			double x = Math.cos(ang) * rad, z = dz + Math.sin(ang) * rad;
			int t0 = 4 + i, drop = 30 + (i % 6) * 5;
			s.sword(t0, t0 + drop + 14, x, 44 + R.nextDouble() * 10, z, 0, -1, 0, 5.2, GOLD).at(x, 44, z).to(x, 0.4, z).dirTo(0, -1, 0).grow(6, 6);
			s.tube(t0 + 4, t0 + drop + 6, x, 44, z, 0, -1, 0, 8, 0.25, GOLD, 0.6).at(x, 52, z).to(x, 8, z).s0(8, 40).grow(2, 6);
			s.ring(t0 + drop, t0 + drop + 18, x, 0.2, z, 0.5, 6, 0.3, 0xFFFFFF, 0.9);
			s.scatter(t0 + drop, t0 + drop + 30, x, 1, z, 14, 2, 0.15, 0, 1, 0, 6, ROSE, 0.9).grow(1, 10);
		}
		s.dome(60, 120, 0, 0, dz, 4, 34, GOLD, 0.45).grow(10, 30);
		s.tube(70, 120, 0, 0, dz, 0, 1, 0, 20, 2.4, 0xFFFFFF, 0.9).s0(20, 120).s1(2.4, 6).grow(6, 20);
		s.play();
		Cutscenes.sendPose(l, c.p(), 0, 70);
		for (int w = 0; w < 4; w++) {
			final int ww = w;
			at(c, 34 + w * 10, () -> {
				Vec3 g = ground(c, o, f, dz + (ww - 1.5) * 9, (ww % 2 == 0 ? -1 : 1) * 8);
				Setpiece.stage(c, g, 13 + ww * 2, D * 0.5f, Pal.GOLD, After.HOLY, 0xFFD45A);
			});
		}
		at(c, 76, () -> Setpiece.stage(c, ground(c, o, f, dz, 0), 26, D, Pal.WHITE, After.HOLY, 0xFFFFFF));
	}

	/** Clarent Blood Arthur: stolen-sword lightning. Three red crescents in three planes, a rain of bolts, a black-red beam. */
	static void mordred(Ctx c, Vec3 at, Vec3 f, Vec3 o) {
		ServerLevel l = c.level();
		double dz = Finishers.reach("mordred", dist(o, at, f));
		Vec3 end = ground(c, o, f, dz, 0);
		int RED = 0xFF1830, BLK = 0x3A0010, WH = 0xFFE0E0;
		Script s = new Script(l, o, f);
		s.sword(0, 40, 0.4, 1.2, 0.5, 0.3, -0.5, 0.8, 2.0, RED).to(0.4, 2.4, 0.4).dirTo(0.1, 1, 0.1).grow(2, 6);
		for (int i = 0; i < 9; i++) s.bolt(2 + i, 22 + i, R.nextDouble() * 6 - 3, 40, R.nextDouble() * 6 - 3, 0, -1, 0, 40, 3, i % 2 == 0 ? RED : WH, 0.9).seed(i * 17).grow(1, 4);
		s.helix(0, 34, 0, 0.1, 0, 0, 1, 0, 6, 1.4, 3, 4, RED, 0.9).s0(1, 24);
		// three slashes: vertical, diagonal left, diagonal right, each bigger than the last
		s.arc(30, 52, 0, 3, 3, 1, 0, 0, 8, 3.5, -70, 70, RED, 0.95).s0(8, 60).s1(3, 11).at(0, 3, 3).to(0, 6, dz * 0.5).grow(3, 12);
		s.arc(34, 56, 0, 3, 3, 0.7, 0.7, 0, 8, 3.5, -70, 70, WH, 0.9).s0(8, 66).s1(3, 11).at(0, 3, 3).to(0, 6, dz * 0.55).grow(3, 12);
		s.arc(38, 60, 0, 3, 3, -0.7, 0.7, 0, 8, 3.5, -70, 70, RED, 0.95).s0(8, 72).s1(3, 12).at(0, 3, 3).to(0, 6, dz * 0.6).grow(3, 12);
		s.tube(40, 76, 0, 1.6, 2, 0, 0, 1, 20, 3, BLK, 0.7).s0(20, dz).s1(3, 9).grow(3, 14);
		s.tube(40, 76, 0, 1.6, 2, 0, 0, 1, 20, 1.6, RED, 0.9).s0(20, dz).s1(1.6, 5).grow(3, 14);
		for (int k = 0; k < 8; k++) s.bolt(44 + k * 3, 60 + k * 3, 0, 1.6, 4 + k * dz / 9, 0, 1, 0.1, 26, 5, WH, 0.9).seed(k * 7);
		s.sphere(60, 96, 0, 6, dz, 4, 34, RED, 0.7).grow(8, 20);
		s.cracks(58, 100, 0, 0.1, dz, 22, 70, 0.8, RED, 0.9);
		s.ring(60, 96, 0, 1, dz, 5, 80, 1.3, WH, 0.8);
		s.play();
		Cutscenes.sendPose(l, c.p(), 2, 30);
		at(c, 30, () -> {
			Cutscenes.sound(l, o, "boom_huge", 5, 1.0, 120);
			Show.slam(l, o, 200, 0xFF1830);
			trench(c, o.add(f.scale(24)), f, dz - 28, 7.0, 34, D);
		});
		for (int k = 0; k < 3; k++) {
			final int kk = k;
			at(c, 44 + k * 7, () -> Setpiece.stage(c, ground(c, o, f, dz * (0.35 + kk * 0.3), (kk - 1) * 6), 18 + kk * 7, D * 0.7f, Pal.RED, After.FIRE, 0xFF1830));
		}
		at(c, 62, () -> Setpiece.stage(c, end, 40, D, Pal.RED, After.FIRE, 0xFF1830));
	}

	/* ===================================== NERO LINE ===================================== */

	/** Aestus Domus Aurea: a golden theatre rises ring by ring out of the earth, roses fall, the emperor's sun detonates over the stage. */
	static void nero(Ctx c, Vec3 at, Vec3 f, Vec3 o) {
		ServerLevel l = c.level();
		double dz = Finishers.reach("nero", dist(o, at, f));
		Vec3 end = ground(c, o, f, dz, 0);
		int GOLD = 0xFFC83A, RED = 0xFF3050, ROSE = 0xFF6A8A;
		Script s = new Script(l, o, f);
		s.sword(0, 40, 0.3, 1.0, 0.4, 0.4, -0.5, 0.8, 2.2, GOLD).to(0.3, 2.4, 0.5).dirTo(0, 0.4, 1).grow(2, 6);
		// theatre: 3 rings of columns climbing out of the ground
		for (int ring = 0; ring < 3; ring++) {
			int n = 10 + ring * 4;
			double rad = 12 + ring * 9;
			for (int i = 0; i < n; i++) {
				double a = i * Math.PI * 2 / n;
				double x = Math.cos(a) * rad, z = dz + Math.sin(a) * rad;
				int t0 = 8 + ring * 6 + i % 4;
				s.tube(t0, 90, x, -2, z, 0, 1, 0, 1, 1.0 + ring * 0.2, GOLD, 0.9).s0(1, 22 + ring * 6).grow(10, 14);
				s.ring(t0 + 6, 90, x, 12 + ring * 3, z, 1.8, 1.8, 0.35, 0xFFFFFF, 0.8).grow(4, 12);
			}
			s.ring(10 + ring * 6, 90, 0, 0.4, dz, rad * 0.2, rad, 0.8, ring % 2 == 0 ? GOLD : RED, 0.8);
		}
		s.disc(8, 90, 0, 0.12, dz, 4, 40, 0xFF4020, 0.45).grow(14, 20);
		s.dome(30, 90, 0, 0, dz, 6, 36, GOLD, 0.3).grow(14, 24);
		s.scatter(10, 90, 0, 14, dz, 220, 24, 0.18, 0, -1, 0, -14, ROSE, 0.9).s0(26).extra(220, -14);
		// finale: central sun
		s.sphere(46, 96, 0, 8, dz, 2, 22, 0xFFE9A0, 0.85).grow(6, 22);
		s.tube(46, 96, 0, 0, dz, 0, 1, 0, 20, 4, GOLD, 0.9).s0(20, 200).s1(4, 14).grow(5, 22);
		s.burst(48, 94, 0, 10, dz, 36, 80, 1.6, GOLD, 0.9).s0(10, 90);
		s.play();
		Cutscenes.sendPose(l, c.p(), 6, 70);
		for (int k = 0; k < 3; k++) {
			final int kk = k;
			at(c, 20 + kk * 8, () -> Setpiece.stage(c, ground(c, o, f, dz + Math.cos(kk * 2.1) * 14, Math.sin(kk * 2.1) * 14), 16 + kk * 3, D * 0.6f, Pal.GOLD, After.FIRE, 0xFFC83A));
		}
		at(c, 48, () -> Setpiece.stage(c, end, 36, D, Pal.ORANGE, After.FIRE, 0xFF8A3A));
	}

	/** Fax Caelestis: a spinning funnel of petals travels across the land and blooms into a giant flower of light where it ends. */
	static void bride(Ctx c, Vec3 at, Vec3 f, Vec3 o) {
		ServerLevel l = c.level();
		double dz = Finishers.reach("nero_bride", dist(o, at, f));
		Vec3 end = ground(c, o, f, dz, 0);
		int PINK = 0xFF8FC0, WH = 0xFFF0F6, DEEP = 0xFF4F90;
		Script s = new Script(l, o, f);
		s.sword(0, 28, 0.3, 1.2, 0.4, 0.4, -0.5, 0.8, 2.0, PINK).to(0.1, 2.0, 0.5).dirTo(0, 0.1, 1).grow(2, 6);
		s.ring(0, 30, 0, 0.15, 0, 3, 12, 0.3, PINK, 0.8);
		// funnel drifts forward, growing
		s.funnel(10, 70, 0, 0, 5, 14, 3, 1, 7, PINK, 0.8).s0(14, 40).s1(3, 14).at(0, 0, 5).to(0, 0, dz).grow(8, 14);
		s.funnel(12, 70, 0, 0, 5, 12, 2, 0.8, 5, WH, 0.6).s0(12, 34).s1(2, 10).at(0, 0, 5).to(0, 0, dz).grow(8, 14);
		s.scatter(10, 78, 0, 6, 5, 160, 10, 0.16, 0, 0.6, 1, 0, PINK, 0.9).at(0, 6, 5).to(0, 6, dz).s0(10, 26).extra(160, 18);
		s.scatter(10, 78, 0, 6, 5, 80, 8, 0.2, 0, 0.5, 1, 0, WH, 0.9).at(0, 6, 5).to(0, 8, dz).s0(8, 22).extra(80, 22).seed(5);
		// bloom: 8 giant petals around a glowing heart
		for (int i = 0; i < 8; i++) {
			double a = i * Math.PI / 4;
			double dx = Math.cos(a), dzz = Math.sin(a);
			s.cone(58, 100, 0, 2, dz, dx, 0.6, dzz, 26, 8, i % 2 == 0 ? PINK : DEEP, 0.85).s0(2, 30).s1(1, 9).grow(8, 20).dirTo(dx, 0.1, dzz);
		}
		s.sphere(58, 100, 0, 5, dz, 2, 16, WH, 0.9).grow(6, 20);
		s.ring(60, 100, 0, 1, dz, 4, 70, 1.2, PINK, 0.8);
		s.ring(66, 104, 0, 1.4, dz, 4, 90, 1.0, WH, 0.7);
		s.play();
		Cutscenes.sendPose(l, c.p(), 7, 48);
		at(c, 10, () -> Cutscenes.sound(l, o, "whoosh", 3, 1.3, 90));
		for (int k = 1; k <= 3; k++) {
			final int kk = k;
			at(c, 18 + kk * 12, () -> Setpiece.stage(c, ground(c, o, f, dz * kk / 4.0, 0), 14 + kk * 4, D * 0.5f, Pal.PINK, After.FLORA, 0xFF8FC0));
		}
		at(c, 60, () -> Setpiece.stage(c, end, 38, D, Pal.PINK, After.FLORA, 0xFF8FC0));
	}

	/** Meteor: a burning rock hauled out of orbit, its tail a mile long; the impact is a four-part detonation. */
	static void meteor(Ctx c, Vec3 at, Vec3 f, Vec3 o) {
		ServerLevel l = c.level();
		double dz = Finishers.reach("nero_caster", dist(o, at, f));
		Vec3 end = ground(c, o, f, dz, 0);
		int ORG = 0xFF7A20, YEL = 0xFFD060, WH = 0xFFF2D0;
		Script s = new Script(l, o, f);
		s.sword(0, 32, 0.3, 1.0, 0.5, 0.4, -0.4, 0.8, 2.2, ORG).to(0.3, 2.6, 0.5).dirTo(0, 1, 0.1).grow(2, 6);
		s.ring(0, 30, 0, 0.15, 0, 3, 11, 0.3, ORG, 0.8);
		// the meteor on a slanted fall; plasma tail and shed rock
		double sx = -110, sy = 200, sz = dz - 170;
		s.sphere(20, 66, 0, sy, sz, 14, 14, ORG, 0.9).at(sx, sy, sz).to(0, 10, dz).grow(6, 4);
		s.sphere(20, 66, 0, sy, sz, 9, 9, YEL, 0.95).at(sx, sy, sz).to(0, 10, dz).grow(6, 4);
		s.sphere(20, 66, 0, sy, sz, 5, 5, WH, 1).at(sx, sy, sz).to(0, 10, dz).grow(6, 4);
		s.tube(20, 70, sx, sy, sz, 1, 0.9, -0.1, 140, 9, ORG, 0.8).at(sx, sy, sz).to(0, 10, dz).s0(140, 300).dir(-0.5, 0.9, -0.5).dirTo(-0.5, 0.9, -0.5).grow(4, 6);
		s.tube(20, 70, sx, sy, sz, -0.5, 0.9, -0.5, 100, 4.5, YEL, 0.9).at(sx, sy, sz).to(0, 10, dz).s0(100, 240).grow(4, 6);
		s.scatter(20, 72, 0, sy, sz, 90, 14, 0.5, -0.5, 0.9, -0.5, 0, 0xFF5010, 0.9).at(sx, sy, sz).to(0, 10, dz).s0(14, 30).extra(90, 40);
		// impact: flash, fireball, shock column, ash ring
		s.sphere(64, 96, 0, 6, dz, 4, 34, WH, 0.95).grow(3, 22);
		s.sphere(66, 100, 0, 6, dz, 4, 52, ORG, 0.6).grow(4, 26);
		s.tube(68, 112, 0, 0, dz, 0, 1, 0, 20, 8, ORG, 0.85).s0(20, 190).s1(8, 20).grow(6, 30);
		s.ring(66, 104, 0, 1, dz, 4, 100, 2.0, YEL, 0.85);
		s.ring(74, 112, 0, 2, dz, 4, 130, 1.6, ORG, 0.7);
		s.cracks(64, 112, 0, 0.1, dz, 26, 80, 1.0, ORG, 0.9);
		s.play();
		Cutscenes.sendPose(l, c.p(), 3, 60);
		at(c, 40, () -> Cutscenes.sound(l, o, "whoosh", 5, 0.6, 140));
		at(c, 64, () -> {
			Setpiece.stage(c, end, 40, D, Pal.ORANGE, After.FIRE, 0xFF7A20);
			Show.shake(l, end, 220, 2.4, 100);
			Cutscenes.sound(l, end, "boom_huge", 6, 0.6, 150);
		});
		at(c, 70, () -> Setpiece.stage(c, ground(c, end, f, 14, 14), 22, D * 0.5f, Pal.RED, After.FIRE, 0xFFB030));
		at(c, 76, () -> Setpiece.stage(c, ground(c, end, f, -16, -12), 22, D * 0.5f, Pal.RED, After.FIRE, 0xFFB030));
	}

	/* ============================================ batch 2 ============================================ */

	private static void tower(Script s, int t0, int t1, double x, double z, double h, double w, int rgb) {
		s.tube(t0, t1, x, 0, z, 0, 1, 0, 6, w * 0.5, rgb, 0.7).s0(6, h).s1(w * 0.5, w).grow(6, 14);
		s.tube(t0, t1, x, 0, z, 0, 1, 0, 6, w * 0.2, 0xFFFFFF, 0.9).s0(6, h).s1(w * 0.2, w * 0.4).grow(6, 14);
	}

	private static void pose(Ctx c, int pose, int ticks) {
		Cutscenes.sendPose(c.level(), c.p(), pose, com.grailtrial.net.Net.T(ticks));
	}

	/** Musashi: space itself is cut: crossing blade-lines in white and cyan, a black tear, ground scarred by long straight cuts. */
	static void musashi(Ctx c, Vec3 at, Vec3 f, Vec3 o) {
		ServerLevel l = c.level();
		double dz = Finishers.reach("musashi", dist(o, at, f));
		Vec3 end = ground(c, o, f, dz, 0);
		int CY = 0x9FF0FF, WH = 0xFFFFFF;
		Script s = new Script(l, o, f);
		s.sword(0, 30, 0.5, 1.3, 0.4, 0.2, -0.2, 1, 1.9, CY).to(0.6, 1.4, 0.8).dirTo(1, 0, 0.1).grow(2, 4);
		s.sword(0, 30, -0.5, 1.2, 0.4, -0.2, -0.2, 1, 1.9, CY).to(-0.6, 1.4, 0.8).dirTo(-1, 0, 0.1).grow(2, 4);
		double[][] pl = {{1, 0, 0}, {0.7, 0.7, 0}, {-0.7, 0.7, 0}, {0, 0.3, 1}, {0.4, 1, 0.5}, {-0.4, 1, -0.5}};
		for (int i = 0; i < pl.length; i++) {
			s.arc(30 + i * 3, 46 + i * 3, 0, 4 + (i % 3) * 3, dz, pl[i][0], pl[i][1], pl[i][2], 20, 3, -75, 75, i % 2 == 0 ? CY : WH, 0.95).s0(20, 90).s1(2, 7).grow(2, 8);
		}
		s.tube(46, 90, 0, 8, dz, 0.3, 1, 0.1, 30, 0.8, 0x000000, 0.9).s0(30, 150).s1(0.8, 2.6).grow(4, 20);
		s.tube(46, 90, 0, 8, dz, 0.3, 1, 0.1, 30, 0.35, CY, 0.95).s0(30, 150).grow(4, 20);
		s.cracks(48, 100, 0, 0.1, dz, 14, 110, 0.7, CY, 0.9);
		s.burst(48, 80, 0, 8, dz, 50, 40, 0.5, WH, 0.9);
		s.ring(50, 90, 0, 8, dz, 3, 55, 0.7, WH, 0.8).dir(0.3, 1, 0.1);
		s.play();
		pose(c, 2, 36);
		for (int k = 0; k < 4; k++) {
			final int kk = k;
			at(c, 32 + k * 4, () -> {
				double a = kk * Math.PI / 4;
				Vec3 dir = new Vec3(Math.cos(a) * f.x - Math.sin(a) * f.z, 0, Math.cos(a) * f.z + Math.sin(a) * f.x);
				trench(c, end.subtract(dir.scale(46)), dir, 92, 3.2, 10, D * 0.5f);
			});
		}
		at(c, 50, () -> Setpiece.stage(c, end, 30, D, Pal.WHITE, After.STONE, 0xBFF4FF));
	}

	/** Gate of Babylon then Enuma Elish: a field of golden gates opens, a barrage falls, then a spiral of red-gold drills through everything. */
	static void gilgamesh(Ctx c, Vec3 at, Vec3 f, Vec3 o) {
		ServerLevel l = c.level();
		double dz = Finishers.reach("gilgamesh", dist(o, at, f));
		Vec3 end = ground(c, o, f, dz, 0);
		int GOLD = 0xFFC83A, RED = 0xFF2030, WH = 0xFFF2C0;
		Script s = new Script(l, o, f);
		for (int i = 0; i < 30; i++) {
			double x = (i % 10 - 4.5) * 9, y = 26 + (i / 10) * 11 + R.nextDouble() * 4, z = dz * 0.2 + (i / 10) * 6 - 6;
			int t0 = 2 + i;
			s.ring(t0, 70, x, y, z, 0.2, 3.6, 0.3, GOLD, 0.95).dir(0, 0.3, 1).grow(4, 10);
			s.disc(t0, 70, x, y, z, 0.2, 3.2, WH, 0.5).dir(0, 0.3, 1).grow(4, 10);
			double tx = (R.nextDouble() - 0.5) * 30, tz = dz + (R.nextDouble() - 0.5) * 30;
			s.cone(t0 + 8, t0 + 30, x, y, z, 0, -0.3, 1, 4, 0.5, GOLD, 1).at(x, y, z).to(tx, 1, tz).dirTo(tx - x, 1 - y, tz - z).s0(4, 9).grow(0, 4);
			s.tube(t0 + 8, t0 + 34, x, y, z, 0, -0.3, 1, 8, 0.2, GOLD, 0.6).at(x, y, z).to(tx, 1, tz).dir(tx - x, 1 - y, tz - z).dirTo(tx - x, 1 - y, tz - z).s0(8, 30).grow(0, 6);
			s.ring(t0 + 30, t0 + 48, tx, 0.2, tz, 0.5, 7, 0.3, WH, 0.9);
		}
		// Enuma Elish: three counter-rotating cylinders
		s.sphere(50, 100, 0, 3, 3, 0.5, 6, RED, 0.8).grow(6, 10);
		s.helix(54, 100, 0, 3, 3, 0, 0.02, 1, 40, 3.2, 3, 4, RED, 0.9).s0(40, dz).grow(4, 12);
		s.helix(54, 100, 0, 3, 3, 0, 0.02, 1, 40, 1.6, 3, -6, GOLD, 0.9).s0(40, dz).grow(4, 12);
		s.tube(54, 100, 0, 3, 3, 0, 0.02, 1, 40, 2.2, WH, 0.95).s0(40, dz).s1(2.2, 3.4).grow(4, 12);
		s.sphere(78, 120, 0, 8, dz, 4, 38, RED, 0.7).grow(6, 24);
		s.tube(80, 130, 0, 0, dz, 0, 1, 0, 20, 5, GOLD, 0.9).s0(20, 220).s1(5, 14).grow(6, 24);
		s.cracks(78, 130, 0, 0.1, dz, 24, 90, 0.9, RED, 0.9);
		s.ring(80, 120, 0, 1, dz, 4, 100, 1.5, GOLD, 0.8);
		s.play();
		pose(c, 6, 90);
		for (int w = 0; w < 5; w++) {
			final int ww = w;
			at(c, 34 + w * 7, () -> Setpiece.stage(c, ground(c, o, f, dz + (ww - 2) * 11, (ww % 2 == 0 ? -1 : 1) * 14), 15 + ww, D * 0.4f, Pal.GOLD, After.HOLY, 0xFFC83A));
		}
		at(c, 58, () -> trench(c, o.add(f.scale(24)), f, dz - 28, 6.5, 22, D));
		at(c, 78, () -> Setpiece.stage(c, end, 42, D, Pal.RED, After.FIRE, 0xFF2030));
	}

	/** Gilgamesh (Caster): the heavens open. Nested golden rings turn overhead, a lapis-and-gold cyclone drops, lightning follows. */
	static void gilCaster(Ctx c, Vec3 at, Vec3 f, Vec3 o) {
		ServerLevel l = c.level();
		double dz = Finishers.reach("gilgamesh_caster", dist(o, at, f));
		Vec3 end = ground(c, o, f, dz, 0);
		int GOLD = 0xFFC83A, LAP = 0x3A5CFF, WH = 0xFFFFFF;
		Script s = new Script(l, o, f);
		for (int k = 0; k < 4; k++) {
			s.ring(2 + k * 3, 90, 0, 60 + k * 10, dz, 14 + k * 10, 14 + k * 10, 0.9, k % 2 == 0 ? GOLD : LAP, 0.9).dir(0, 1, 0).dirTo(0.5 * (k + 1), 1, 0.3).grow(10, 12);
			s.ring(2 + k * 3, 90, 0, 60 + k * 10, dz, 10 + k * 8, 10 + k * 8, 0.35, WH, 0.8).dir(0.4, 1, 0).dirTo(-0.6, 1, 0.5 * k).grow(10, 12);
		}
		s.funnel(30, 100, 0, 0, dz, 90, 6, 30, 12, GOLD, 0.8).s0(10, 90).s1(6, 36).grow(14, 18);
		s.funnel(34, 100, 0, 0, dz, 80, 4, 20, 9, LAP, 0.8).s0(10, 80).s1(4, 26).grow(14, 18);
		for (int i = 0; i < 12; i++) s.bolt(40 + i * 3, 52 + i * 3, dz * 0 + Math.cos(i) * 16, 100, dz + Math.sin(i) * 16, 0, -1, 0, 100, 9, i % 2 == 0 ? WH : LAP, 0.95).seed(i * 5);
		s.sphere(66, 110, 0, 6, dz, 4, 30, GOLD, 0.8).grow(4, 24);
		s.ring(66, 110, 0, 1, dz, 4, 95, 1.6, LAP, 0.85);
		s.ring(72, 114, 0, 1.4, dz, 4, 120, 1.2, GOLD, 0.8);
		s.scatter(30, 110, 0, 2, dz, 160, 34, 0.3, 0, 1, 0, 40, GOLD, 0.9);
		s.play();
		pose(c, 6, 80);
		for (int k = 0; k < 3; k++) {
			final int kk = k;
			at(c, 40 + kk * 8, () -> Setpiece.stage(c, ground(c, o, f, dz + Math.cos(kk * 2.1) * 20, Math.sin(kk * 2.1) * 20), 16 + kk * 3, D * 0.5f, Pal.BLUE, After.THUNDER, 0x3A5CFF));
		}
		at(c, 66, () -> Setpiece.stage(c, end, 40, D, Pal.GOLD, After.THUNDER, 0xFFC83A));
	}

	/** Child Gilgamesh: a tight crown of small gates and a rapid-fire flurry of blades, each landing in a bright spark. */
	static void gilChild(Ctx c, Vec3 at, Vec3 f, Vec3 o) {
		ServerLevel l = c.level();
		double dz = Finishers.reach("gilgamesh_child", dist(o, at, f));
		Vec3 end = ground(c, o, f, dz, 0);
		int GOLD = 0xFFC83A, WH = 0xFFFFFF;
		Script s = new Script(l, o, f);
		for (int i = 0; i < 40; i++) {
			double a = i * 0.5, rad = 5 + (i % 5) * 1.6;
			double x = Math.cos(a) * rad, y = 8 + (i % 8) * 1.4, z = 3 + Math.sin(a) * rad;
			double tx = (R.nextDouble() - 0.5) * 22, tz = dz + (R.nextDouble() - 0.5) * 22;
			int t0 = 2 + i;
			s.ring(t0, t0 + 30, x, y, z, 0.2, 1.4, 0.15, GOLD, 0.95).dir(0, 0, 1).grow(3, 6);
			s.sword(t0 + 5, t0 + 28, x, y, z, 0, 0, 1, 2.2, GOLD).at(x, y, z).to(tx, 0.5, tz).dir(0, 0, 1).dirTo(tx - x, -y, tz - z).grow(1, 3);
			s.burst(t0 + 26, t0 + 40, tx, 0.6, tz, 8, 3, 0.12, WH, 0.9);
		}
		s.sphere(46, 80, 0, 5, dz, 2, 16, GOLD, 0.8).grow(4, 16);
		s.tube(46, 80, 0, 0, dz, 0, 1, 0, 10, 2, WH, 0.9).s0(10, 90).s1(2, 5).grow(4, 16);
		s.ring(46, 80, 0, 1, dz, 3, 40, 1.0, GOLD, 0.8);
		s.play();
		pose(c, 6, 60);
		for (int w = 0; w < 4; w++) {
			final int ww = w;
			at(c, 18 + w * 7, () -> Setpiece.stage(c, ground(c, o, f, dz + (ww - 1.5) * 8, (ww - 1.5) * 8), 11 + ww, D * 0.4f, Pal.GOLD, After.HOLY, 0xFFC83A));
		}
		at(c, 48, () -> Setpiece.stage(c, end, 24, D * 0.8f, Pal.WHITE, After.HOLY, 0xFFFFFF));
	}

	/**
	 * Unlimited Blade Works as a reality marble: the sky burns amber and fills with turning black gears, hundreds of swords
	 * push up out of a barren field, three volleys fall from the gears, and the planted blades detonate in a chain.
	 */
	static void ubw(Ctx c, Vec3 at, Vec3 f, Vec3 o) {
		ServerLevel l = c.level();
		double dz = Finishers.reach("emiya", dist(o, at, f));
		Vec3 end = ground(c, o, f, dz, 0);
		int ORG = 0xFF8A30, STEEL = 0xCFE0FF, FIRE = 0xFF4A10, DARK = 0x1A0600, AMB = 0xFFB040, RED = 0xB02010;
		double cz = dz * 0.55;

		Script sky = new Script(l, o, f);
		sky.sphere(0, 135, 0, 0, cz, 210, 210, FIRE, 0.36).grow(26, 30);
		sky.sphere(10, 135, 0, 0, cz, 190, 190, AMB, 0.18).grow(30, 30);
		sky.disc(0, 135, 0, 0.15, cz, 30, dz * 0.9 + 40, FIRE, 0.22).grow(30, 30);
		sky.scatter(8, 135, 0, 5, cz, 200, 70, 0.16, 0, 1, 0, 40, ORG, 0.9);
		for (int i = 0; i < 11; i++) {
			double gx = (i % 2 == 0 ? -1 : 1) * (22 + (i % 4) * 16 + i * 2), gz = 26 + i * (dz + 60) / 11.0, gy = 48 + (i % 5) * 14;
			double rad = 16 + (i % 4) * 11;
			double nx = -gx * 0.3, ny = 14 - gy, nz = -34 - gz;   // faces back toward the caster so the wheels are seen square-on
			int t0 = 2 + i * 2;
			sky.disc(t0, 135, gx, gy, gz, rad * 0.95, rad * 0.95, DARK, 0.55).dir(nx, ny, nz).grow(14, 24);
			sky.gear(t0, 135, gx, gy, gz, nx, ny, nz, rad, 12 + (i % 5) * 3, (i % 2 == 0 ? 1 : -1) * (0.03 + 0.01 * (i % 3)), i % 3 == 0 ? AMB : ORG, 0.92).grow(14, 24);
		}
		sky.play();

		// the field of swords: three batches so the whole plain fills in
		for (int batch = 0; batch < 3; batch++) {
			Script sw = new Script(l, o, f);
			for (int i = 0; i < 150; i++) {
				double x = (R.nextDouble() - 0.5) * 130, z = -12 + R.nextDouble() * (dz + 62);
				if (x * x + z * z < 49) continue;
				double len = 4 + R.nextDouble() * 5.5;
				int t0 = 6 + batch * 6 + R.nextInt(30);
				int col = R.nextDouble() < 0.55 ? STEEL : R.nextDouble() < 0.6 ? ORG : RED;
				double lean = 0.14;
				sw.sword(t0, 135, x, -len, z, 0, 1, 0, len, col).at(x, -len + 0.5, z).to(x, 0.4 + R.nextDouble() * 0.6, z)
						.dir((R.nextDouble() - 0.5) * lean * 2, 1, (R.nextDouble() - 0.5) * lean * 2).grow(3, 22);
			}
			sw.play();
		}

		// three volleys falling from the gears
		for (int w = 0; w < 3; w++) {
			Script v = new Script(l, o, f);
			for (int i = 0; i < 52; i++) {
				double x = (R.nextDouble() - 0.5) * 100, z = cz + (R.nextDouble() - 0.5) * (dz + 40);
				double sx = x + (R.nextDouble() - 0.5) * 30, sz = z - 18 - R.nextDouble() * 12;
				if (x * x + (z - 0) * (z - 0) < 100) continue;
				int t0 = 38 + w * 16 + i / 3;
				double len = 3.5 + R.nextDouble() * 3;
				v.sword(t0, t0 + 15, sx, 100, sz, x - sx, -100, z - sz, len, i % 2 == 0 ? STEEL : ORG).at(sx, 100, sz).to(x, 1.2, z).dir(x - sx, -100, z - sz).grow(0, 3);
				v.tube(t0, t0 + 15, sx, 100, sz, x - sx, -100, z - sz, 14, 0.07, AMB, 0.55).at(sx, 100, sz).to(x, 1.2, z).dir(x - sx, -100, z - sz).s0(14, 4).grow(0, 3);
				v.burst(t0 + 14, t0 + 26, x, 1.0, z, 8, 4, 0.12, AMB, 0.9);
			}
			v.play();
		}

		// the planted blades go off one after another, then the heart of the field
		Script fin = new Script(l, o, f);
		for (int i = 0; i < 9; i++) {
			double x = (R.nextDouble() - 0.5) * 60, z = cz + (R.nextDouble() - 0.5) * (dz * 0.9);
			int t0 = 72 + i * 3;
			fin.sphere(t0, t0 + 22, x, 3, z, 2, 6 + R.nextDouble() * 4, AMB, 0.9).grow(2, 12);
			fin.sphere(t0, t0 + 24, x, 3, z, 3, 10 + R.nextDouble() * 5, FIRE, 0.6).grow(3, 14);
			fin.ring(t0, t0 + 18, x, 0.8, z, 3, 26, 0.7, ORG, 0.8);
		}
		fin.sphere(96, 140, 0, 8, dz, 4, 22, 0xFFF0C0, 0.85).grow(3, 22);
		fin.sphere(98, 144, 0, 8, dz, 5, 32, FIRE, 0.55).grow(4, 26);
		fin.ring(98, 140, 0, 1, dz, 4, 100, 1.8, ORG, 0.85);
		fin.play();

		pose(c, 4, 100);
		for (int w = 0; w < 9; w++) {
			final int ww = w;
			at(c, 42 + w * 5, () -> Setpiece.stage(c, ground(c, o, f, dz * 0.25 + ww * dz * 0.08, Math.cos(ww * 2.1) * 34), 10 + (ww % 3) * 2, D * 0.3f, Pal.ORANGE, After.FIRE, 0xFF8A30));
		}
		for (int w = 0; w < 3; w++) {
			final int ww = w;
			at(c, 70 + w * 8, () -> Setpiece.stage(c, ground(c, o, f, dz * (0.45 + 0.2 * ww), (ww - 1) * 26), 22, D * 0.6f, Pal.ORANGE, After.FIRE, 0xFF8A30));
		}
		at(c, 96, () -> Setpiece.stage(c, end, 40, D, Pal.ORANGE, After.FIRE, 0xFF4A10));
	}

	/** Emiya (Assassin): fast, cold, nearly silent - eight short shadow cuts snap in and out around the target. */
	static void shadow(Ctx c, Vec3 at, Vec3 f, Vec3 o) {
		ServerLevel l = c.level();
		double dz = Finishers.reach("emiya_assassin", dist(o, at, f));
		Vec3 end = ground(c, o, f, dz, 0);
		int VIO = 0x7A30D0, WH = 0xFFFFFF, BLK = 0x120020;
		Script s = new Script(l, o, f);
		s.sword(0, 20, 0.5, 1.3, 0.4, 0.3, -0.2, 1, 1.6, VIO).to(0.6, 1.5, 0.8).dirTo(1, 0.2, 0).grow(1, 3);
		s.sword(0, 20, -0.5, 1.3, 0.4, -0.3, -0.2, 1, 1.6, VIO).to(-0.6, 1.5, 0.8).dirTo(-1, 0.2, 0).grow(1, 3);
		s.disc(8, 70, 0, 0.1, dz, 3, 30, BLK, 0.7).grow(6, 16);
		for (int i = 0; i < 10; i++) {
			double nx = Math.cos(i * 0.9), ny = Math.sin(i * 1.7), nz = Math.cos(i * 2.3);
			int t0 = 22 + i * 3;
			s.arc(t0, t0 + 9, 0, 3, dz, nx, ny, nz, 12 + (i % 3) * 4, 2.2, -90, 90, i % 2 == 0 ? WH : VIO, 0.95).s0(10, 26).s1(1.5, 5).grow(1, 4);
			s.burst(t0 + 1, t0 + 8, 0, 3, dz, 14, 9, 0.18, WH, 0.9);
		}
		s.sphere(54, 86, 0, 3, dz, 2, 18, BLK, 0.85).grow(4, 16);
		s.ring(54, 86, 0, 3, dz, 3, 44, 0.7, VIO, 0.85).dir(0.2, 1, 0);
		s.cracks(54, 90, 0, 0.1, dz, 16, 60, 0.5, VIO, 0.9);
		s.play();
		pose(c, 2, 50);
		for (int k = 0; k < 4; k++) {
			final int kk = k;
			at(c, 24 + kk * 8, () -> Setpiece.stage(c, ground(c, o, f, dz + Math.cos(kk * 1.6) * 12, Math.sin(kk * 1.6) * 12), 11 + kk, D * 0.35f, Pal.DARK, After.VOID, 0x7A30D0));
		}
		at(c, 54, () -> Setpiece.stage(c, end, 26, D, Pal.PURPLE, After.VOID, 0x7A30D0));
	}

	/** Emiya Alter: swords turn black and red and spiral into a hole; crying obsidian spires tear out of the floor. */
	static void ubwAlter(Ctx c, Vec3 at, Vec3 f, Vec3 o) {
		ServerLevel l = c.level();
		double dz = Finishers.reach("emiya_alter", dist(o, at, f));
		Vec3 end = ground(c, o, f, dz, 0);
		int RED = 0xE01030, BLK = 0x180018, PUR = 0x8030D0;
		Script s = new Script(l, o, f);
		for (int i = 0; i < 40; i++) {
			double ang = i * 0.55, h = 6 + i * 1.3;
			double rad = 30 - i * 0.55;
			int t0 = 6 + i;
			double x0 = Math.cos(ang) * rad, z0 = dz + Math.sin(ang) * rad;
			s.sword(t0, t0 + 40, x0, h, z0, 0, -1, 0, 4.5, i % 2 == 0 ? RED : PUR).at(x0, h, z0).to(Math.cos(ang + 1.2) * (rad * 0.2), 0.5, dz + Math.sin(ang + 1.2) * rad * 0.2).dir(-Math.sin(ang), -0.4, Math.cos(ang)).dirTo(0, -1, 0).grow(4, 6);
		}
		s.funnel(10, 100, 0, 0, dz, 40, 28, 2, 10, RED, 0.7).s0(10, 40).grow(14, 16);
		s.sphere(10, 100, 0, 6, dz, 1, 10, BLK, 0.95).grow(10, 16);
		for (int i = 0; i < 14; i++) {
			double a = i * Math.PI * 2 / 14, rad = 22 + (i % 3) * 9;
			s.cone(46 + i, 100, Math.cos(a) * rad, -2, dz + Math.sin(a) * rad, 0, 1, 0, 2, 3, i % 2 == 0 ? RED : PUR, 0.95).s0(2, 26 + (i % 4) * 6).s1(3, 5).grow(6, 14);
		}
		s.sphere(80, 120, 0, 6, dz, 4, 34, RED, 0.75).grow(4, 24);
		s.ring(80, 120, 0, 1, dz, 4, 90, 1.6, PUR, 0.85);
		s.cracks(78, 130, 0, 0.1, dz, 22, 90, 0.9, RED, 0.9);
		s.play();
		pose(c, 7, 90);
		for (int k = 0; k < 4; k++) {
			final int kk = k;
			at(c, 40 + kk * 9, () -> Setpiece.stage(c, ground(c, o, f, dz + Math.cos(kk * 1.6) * 22, Math.sin(kk * 1.6) * 22), 14 + kk * 2, D * 0.4f, Pal.RED, After.VOID, 0xE01030));
		}
		at(c, 80, () -> Setpiece.stage(c, end, 38, D, Pal.DARK, After.VOID, 0xE01030));
	}

	/** Gae Bolg: a cursed spear is thrown from far overhead in a curve, red lightning wrapped around it, and it never misses. */
	static void gaeBolg(Ctx c, Vec3 at, Vec3 f, Vec3 o) {
		ServerLevel l = c.level();
		double dz = Finishers.reach("cu_chulainn", dist(o, at, f));
		Vec3 end = ground(c, o, f, dz, 0);
		int RED = 0xFF1830, BLK = 0x300008, WH = 0xFFE0E0;
		Script s = new Script(l, o, f);
		s.cone(0, 26, 0.3, 1.0, 0.5, 0.2, -0.4, 0.9, 5, 0.25, RED, 1).to(0.2, 2.2, 0.6).dirTo(0, 0.6, 1).s0(5).grow(2, 4);
		s.cone(24, 48, 0, 8, 2, 0, 0.3, 1, 28, 1.4, RED, 1).at(0, 14, 2).to(0, 20, dz * 0.4).dir(0, 0.4, 1).dirTo(0, -0.2, 1).grow(0, 4);
		s.cone(48, 66, 0, 20, dz * 0.4, 0, -0.2, 1, 28, 1.4, RED, 1).at(0, 20, dz * 0.4).to(0, 0.4, dz).dir(0, -0.2, 1).dirTo(0, -0.9, 0.3).grow(0, 3);
		s.helix(24, 66, 0, 14, 2, 0, 0.3, 1, 30, 2.4, 3, 3, WH, 0.9).at(0, 14, 2).to(0, 0.4, dz).dir(0, 0.3, 1).dirTo(0, -0.9, 0.3).grow(0, 4);
		s.tube(24, 66, 0, 14, 2, 0, 0.1, 1, 20, 0.5, BLK, 0.7).at(0, 14, 2).to(0, 0.4, dz).dir(0, 0.1, 1).dirTo(0, -0.5, 1).s0(20, 120).grow(0, 6);
		s.sphere(64, 100, 0, 3, dz, 2, 20, RED, 0.85).grow(3, 16);
		s.burst(64, 96, 0, 3, dz, 30, 40, 0.5, WH, 0.9);
		s.ring(64, 100, 0, 1, dz, 3, 60, 1.0, RED, 0.8);
		s.cracks(64, 110, 0, 0.1, dz, 18, 70, 0.8, RED, 0.9);
		for (int i = 0; i < 6; i++) s.bolt(66 + i * 3, 80 + i * 3, 0, 40, dz, Math.cos(i), -1, Math.sin(i), 50, 6, WH, 0.9).seed(i);
		s.play();
		pose(c, 1, 30);
		at(c, 24, () -> Cutscenes.sound(l, o, "whoosh", 4, 1.3, 120));
		at(c, 62, () -> Setpiece.stage(c, end, 34, D, Pal.RED, After.FIRE, 0xFF1830));
		at(c, 70, () -> Setpiece.stage(c, ground(c, end, f, 24, 0), 20, D * 0.5f, Pal.RED, After.FIRE, 0xFF1830));
	}

	/** Cu Chulainn (Alter): the spear is not thrown; the ground erupts in rows of black-red thorns racing toward the target. */
	static void thorns(Ctx c, Vec3 at, Vec3 f, Vec3 o) {
		ServerLevel l = c.level();
		double dz = Finishers.reach("cu_chulainn_alter", dist(o, at, f));
		Vec3 end = ground(c, o, f, dz, 0);
		int RED = 0xE01020, BLK = 0x200010, PUR = 0x7020A0;
		Script s = new Script(l, o, f);
		for (int row = 0; row < 14; row++) {
			double z = 14 + row * (dz - 10) / 13.0;
			for (int col = -3; col <= 3; col++) {
				double x = col * 7 + (row % 2) * 3.5;
				int t0 = 8 + row * 3 + Math.abs(col);
				double h = 14 + row * 1.5 + R.nextDouble() * 8;
				s.cone(t0, t0 + 50, x, -2, z, col * 0.05, 1, 0.15, 2, 2.6, (row + col) % 2 == 0 ? RED : PUR, 0.95).s0(2, h).s1(2.6, 3.6).grow(4, 20);
			}
			s.ring(8 + row * 3, 8 + row * 3 + 22, 0, 0.3, z, 3, 38, 0.9, RED, 0.7);
		}
		s.sphere(60, 110, 0, 4, dz, 3, 30, BLK, 0.9).grow(4, 20);
		s.sphere(60, 110, 0, 4, dz, 3, 22, RED, 0.7).grow(4, 20);
		s.tube(62, 110, 0, 0, dz, 0, 1, 0, 20, 6, RED, 0.9).s0(20, 150).s1(6, 12).grow(5, 20);
		s.cracks(60, 110, 0, 0.1, dz, 22, 90, 0.9, RED, 0.9);
		s.play();
		pose(c, 5, 60);
		for (int i = -2; i <= 1; i++) {
			final int ii = i;
			Vec3 side = new Vec3(-f.z, 0, f.x);
			at(c, 12 + (i + 2) * 3, () -> trench(c, o.add(side.scale(ii * 7 + 3.5)).add(f.scale(24)), f, dz - 24, 3.4, 30, D * 0.6f));
		}
		at(c, 40, () -> Setpiece.stage(c, ground(c, o, f, dz * 0.6, 0), 20, D * 0.5f, Pal.RED, After.VOID, 0xE01020));
		at(c, 60, () -> Setpiece.stage(c, end, 34, D, Pal.RED, After.VOID, 0xE01020));
	}

	/** Wicker Man: a giant woven effigy stands up, the cage fills with fire, then the whole thing bursts. */
	static void wicker(Ctx c, Vec3 at, Vec3 f, Vec3 o) {
		ServerLevel l = c.level();
		double dz = Finishers.reach("cu_chulainn_caster", dist(o, at, f));
		Vec3 end = ground(c, o, f, dz, 0);
		int WOOD = 0x9A6A30, FIRE = 0xFF6A10, YEL = 0xFFD060;
		Script s = new Script(l, o, f);
		double H = 46;
		s.tube(6, 100, -5, -2, dz, 0, 1, 0, 1, 1.6, WOOD, 0.95).s0(1, H * 0.45).grow(12, 14);   // legs
		s.tube(8, 100, 5, -2, dz, 0, 1, 0, 1, 1.6, WOOD, 0.95).s0(1, H * 0.45).grow(12, 14);
		s.tube(10, 100, 0, H * 0.4, dz, 0, 1, 0, 1, 7, WOOD, 0.9).s0(1, H * 0.5).s1(7, 9).grow(14, 14);   // torso
		s.tube(14, 100, 0, H * 0.82, dz, 1, 0.1, 0, 1, 1.6, WOOD, 0.95).s0(1, 24).grow(10, 14);          // arms
		s.tube(14, 100, 0, H * 0.82, dz, -1, 0.1, 0, 1, 1.6, WOOD, 0.95).s0(1, 24).grow(10, 14);
		s.sphere(18, 100, 0, H * 0.95, dz, 1, 6, WOOD, 0.9).grow(8, 14);
		for (int k = 0; k < 8; k++) s.ring(10 + k, 100, 0, 6 + k * 5, dz, 7.5, 8.5, 0.5, WOOD, 0.9).grow(4, 14);
		s.funnel(30, 100, 0, 0, dz, 70, 12, 8, 10, FIRE, 0.75).s0(10, 70).grow(14, 18);
		s.funnel(36, 100, 0, 0, dz, 60, 6, 4, 8, YEL, 0.8).s0(10, 60).grow(14, 18);
		s.scatter(30, 100, 0, 10, dz, 260, 14, 0.25, 0, 1, 0, 40, FIRE, 0.95);
		s.sphere(76, 116, 0, 20, dz, 4, 40, YEL, 0.9).grow(4, 22);
		s.ring(76, 116, 0, 1, dz, 4, 100, 1.8, FIRE, 0.85);
		s.play();
		pose(c, 3, 70);
		at(c, 30, () -> Cutscenes.sound(l, end, "charge_fire", 4, 0.8, 140));
		for (int k = 0; k < 4; k++) {
			final int kk = k;
			at(c, 40 + kk * 8, () -> Setpiece.stage(c, ground(c, end, f, Math.cos(kk * 1.6) * 22, Math.sin(kk * 1.6) * 22), 14 + kk * 2, D * 0.4f, Pal.ORANGE, After.FIRE, 0xFF6A10));
		}
		at(c, 76, () -> Setpiece.stage(c, end, 40, D, Pal.ORANGE, After.FIRE, 0xFF6A10));
	}

	/** Scathach: a lane of rune circles opens ahead; the red-violet spear passes through every one and explodes in the last. */
	static void runeSpear(Ctx c, Vec3 at, Vec3 f, Vec3 o) {
		ServerLevel l = c.level();
		double dz = Finishers.reach("scathach", dist(o, at, f));
		Vec3 end = ground(c, o, f, dz, 0);
		int PUR = 0xB040FF, WH = 0xF0D0FF, RED = 0xFF2060;
		Script s = new Script(l, o, f);
		s.cone(0, 28, 0.3, 1.0, 0.5, 0.2, -0.4, 0.9, 5, 0.25, PUR, 1).to(0.2, 2.4, 0.6).dirTo(0, 0.5, 1).s0(5).grow(2, 4);
		for (int i = 0; i < 9; i++) {
			double z = 8 + i * (dz - 8) / 8.0;
			int t0 = 8 + i * 2;
			s.ring(t0, 90, 0, 3, z, 5 + i * 0.8, 5 + i * 0.8, 0.3, i % 2 == 0 ? PUR : WH, 0.95).dir(0, 0, 1).grow(5, 12);
			s.ring(t0, 90, 0, 3, z, 3.4 + i * 0.5, 3.4 + i * 0.5, 0.2, WH, 0.8).dir(0, 0, 1).grow(5, 12);
			s.burst(t0 + 2, t0 + 14, 0, 3, z, 10, 5, 0.12, WH, 0.9);
		}
		s.cone(36, 66, 0, 3, 2, 0, 0, 1, 26, 1.8, PUR, 1).at(0, 3, 2).to(0, 3, dz).s0(26, 40).grow(0, 6);
		s.helix(36, 66, 0, 3, 2, 0, 0, 1, 40, 3, 3, 6, WH, 0.9).at(0, 3, 2).to(0, 3, dz - 20).grow(0, 6);
		s.tube(36, 70, 0, 3, 2, 0, 0, 1, 10, 0.8, RED, 0.8).at(0, 3, 2).to(0, 3, dz - 40).s0(10, 120).grow(0, 8);
		s.sphere(64, 100, 0, 4, dz, 2, 26, PUR, 0.85).grow(3, 18);
		s.tube(64, 110, 0, 0, dz, 0, 1, 0, 20, 4, WH, 0.9).s0(20, 170).s1(4, 10).grow(4, 20);
		s.ring(64, 100, 0, 1, dz, 4, 80, 1.4, RED, 0.85);
		s.play();
		pose(c, 1, 30);
		at(c, 34, () -> Cutscenes.sound(l, o, "whoosh", 4, 1.1, 120));
		at(c, 40, () -> trench(c, o.add(f.scale(24)), f, dz - 28, 3.4, 20, D * 0.5f));
		at(c, 62, () -> Setpiece.stage(c, end, 34, D, Pal.PURPLE, After.VOID, 0xB040FF));
	}

	/** Scathach-Skadi: the ground freezes outward in a wave; ice spires burst upward ring on ring and a frost dome closes. */
	static void iceSpires(Ctx c, Vec3 at, Vec3 f, Vec3 o) {
		ServerLevel l = c.level();
		double dz = Finishers.reach("scathach_skadi", dist(o, at, f));
		Vec3 end = ground(c, o, f, dz, 0);
		int ICE = 0xA8E4FF, WH = 0xFFFFFF, DEEP = 0x4A90E0;
		Script s = new Script(l, o, f);
		s.sword(0, 26, 0.3, 1.1, 0.5, 0.3, -0.3, 1, 2.0, ICE).to(0.2, 2.4, 0.7).dirTo(0, 0.3, 1).grow(2, 4);
		s.disc(6, 100, 0, 0.08, dz * 0.5, 4, dz * 0.9, ICE, 0.35).grow(40, 20);
		for (int ring = 0; ring < 4; ring++) {
			int n = 8 + ring * 5;
			double rad = 8 + ring * 11;
			for (int i = 0; i < n; i++) {
				double a = i * Math.PI * 2 / n + ring * 0.3;
				double h = 10 + R.nextDouble() * 20 + ring * 4;
				int t0 = 20 + ring * 8 + i % 5;
				s.cone(t0, 100, Math.cos(a) * rad, -1, dz + Math.sin(a) * rad, (R.nextDouble() - 0.5) * 0.3, 1, (R.nextDouble() - 0.5) * 0.3, 1, 3.2 - ring * 0.3, i % 3 == 0 ? WH : ICE, 0.85).s0(1, h).grow(8, 18);
			}
			s.ring(18 + ring * 8, 90, 0, 0.3, dz, 2, rad + 6, 0.8, ICE, 0.8);
		}
		s.arc(40, 70, 0, 4, 6, 0, 1, 0, 8, 3, -60, 60, WH, 0.9).s0(8, dz * 0.8).s1(2, 8).at(0, 0.5, 6).to(0, 0.5, dz * 0.7).dir(0, 1, 0).grow(3, 14);
		s.dome(60, 120, 0, 0, dz, 4, 48, ICE, 0.35).grow(12, 30);
		s.scatter(20, 120, 0, 10, dz, 280, 50, 0.16, 0.2, -0.3, 0, 8, WH, 0.9);
		s.play();
		pose(c, 5, 70);
		at(c, 36, () -> trench(c, o.add(f.scale(24)), f, dz - 28, 5, 24, D * 0.6f));
		for (int k = 0; k < 3; k++) {
			final int kk = k;
			at(c, 38 + kk * 8, () -> Setpiece.stage(c, ground(c, o, f, dz + Math.cos(kk * 2.1) * 20, Math.sin(kk * 2.1) * 20), 16 + kk * 3, D * 0.5f, Pal.CYAN, After.ICE, 0xA8E4FF));
		}
		at(c, 62, () -> Setpiece.stage(c, end, 40, D, Pal.WHITE, After.ICE, 0xA8E4FF));
	}

	/** Bellerophon: a winged charge. A comet of white-blue light with two huge wings of arcs thunders across the land. */
	static void charge(Ctx c, Vec3 at, Vec3 f, Vec3 o) {
		ServerLevel l = c.level();
		double dz = Finishers.reach("medusa", dist(o, at, f));
		Vec3 end = ground(c, o, f, dz, 0);
		int CY = 0x60E0FF, WH = 0xFFFFFF, MAG = 0xD060FF;
		Script s = new Script(l, o, f);
		s.ring(0, 40, 0, 0.1, 0, 3, 14, 0.3, MAG, 0.8);
		s.sphere(20, 70, 0, 3, 3, 4, 4, WH, 0.95).at(0, 3, -2).to(0, 3, dz).grow(4, 6);
		s.sphere(20, 70, 0, 3, 3, 8, 8, CY, 0.6).at(0, 3, -2).to(0, 3, dz).grow(4, 6);
		s.arc(20, 70, 0, 3, 0, 0, 0, 1, 14, 5, -20, 160, CY, 0.9).at(0, 3, -2).to(0, 3, dz).dir(1, 0.5, 0).dirTo(1, 0.5, 0).grow(2, 8);
		s.arc(20, 70, 0, 3, 0, 0, 0, 1, 14, 5, 20, -160, CY, 0.9).at(0, 3, -2).to(0, 3, dz).dir(-1, 0.5, 0).dirTo(-1, 0.5, 0).grow(2, 8);
		s.tube(20, 72, 0, 3, -2, 0, 0, -1, 30, 3, MAG, 0.7).at(0, 3, -2).to(0, 3, dz).s0(30, 140).dir(0, 0, -1).dirTo(0, 0, -1).grow(2, 8);
		s.sphere(66, 110, 0, 5, dz, 3, 28, WH, 0.9).grow(3, 20);
		s.ring(66, 110, 0, 1, dz, 4, 90, 1.5, CY, 0.85);
		s.tube(66, 120, 0, 0, dz, 0, 1, 0, 20, 4, MAG, 0.9).s0(20, 150).s1(4, 11).grow(5, 22);
		s.play();
		pose(c, 1, 40);
		at(c, 20, () -> Cutscenes.sound(l, o, "whoosh", 5, 0.8, 140));
		at(c, 24, () -> trench(c, o.add(f.scale(24)), f, dz - 28, 4.8, 40, D));
		at(c, 64, () -> Setpiece.stage(c, end, 36, D, Pal.CYAN, After.THUNDER, 0x60E0FF));
	}

	/** Medusa (Lancer): a single colossal eye opens in the sky; its gaze is a grey cone that turns the land to stone. */
	static void gaze(Ctx c, Vec3 at, Vec3 f, Vec3 o) {
		ServerLevel l = c.level();
		double dz = Finishers.reach("medusa_lancer", dist(o, at, f));
		Vec3 end = ground(c, o, f, dz, 0);
		int GRN = 0x70FF90, GRY = 0xB0B8C0, WH = 0xFFFFFF;
		Script s = new Script(l, o, f);
		s.ring(8, 100, 0, 60, dz * 0.5, 4, 24, 1.4, GRN, 0.9).dir(0, -0.3, -1).grow(14, 14);
		s.ring(10, 100, 0, 60, dz * 0.5, 4, 16, 0.8, WH, 0.9).dir(0, -0.3, -1).grow(14, 14);
		s.sphere(14, 100, 0, 60, dz * 0.5, 1, 8, 0x000000, 0.95).grow(10, 14);
		s.sphere(18, 100, 0, 60, dz * 0.5, 1, 3, GRN, 1).grow(10, 14);
		s.cone(40, 90, 0, 60, dz * 0.5, 0, -0.7, 0.6, 90, 2, GRN, 0.7).s0(10, 110).s1(2, 40).dirTo(0, -0.8, 0.5).grow(10, 18);
		s.cone(44, 90, 0, 60, dz * 0.5, 0, -0.7, 0.6, 90, 1, WH, 0.9).s0(10, 110).s1(1, 18).dirTo(0, -0.8, 0.5).grow(10, 18);
		for (int i = 0; i < 16; i++) {
			double a = i * Math.PI * 2 / 16, r = 12 + (i % 4) * 8;
			s.cone(52 + i, 110, Math.cos(a) * r, -1, dz + Math.sin(a) * r, 0, 1, 0, 1, 2.4, GRY, 0.85).s0(1, 12 + (i % 5) * 4).grow(8, 18);
		}
		s.dome(60, 120, 0, 0, dz, 4, 40, GRY, 0.4).grow(14, 30);
		s.ring(60, 110, 0, 1, dz, 4, 80, 1.3, GRN, 0.8);
		s.play();
		pose(c, 6, 70);
		for (int k = 0; k < 3; k++) {
			final int kk = k;
			at(c, 44 + kk * 8, () -> Setpiece.stage(c, ground(c, o, f, dz + Math.cos(kk * 2.1) * 18, Math.sin(kk * 2.1) * 18), 14 + kk * 3, D * 0.4f, Pal.GREEN, After.STONE, 0x70FF90));
		}
		at(c, 62, () -> Setpiece.stage(c, end, 38, D, Pal.GREEN, After.STONE, 0x70FF90));
	}

	/** Medea (Caster): a tower of stacked magic circles fires crossing beams from every ring. */
	static void sigils(Ctx c, Vec3 at, Vec3 f, Vec3 o) {
		ServerLevel l = c.level();
		double dz = Finishers.reach("medea", dist(o, at, f));
		Vec3 end = ground(c, o, f, dz, 0);
		int PUR = 0xB060FF, MAG = 0xFF50D0, WH = 0xF0E0FF;
		Script s = new Script(l, o, f);
		for (int k = 0; k < 9; k++) {
			double y = 8 + k * 7;
			int t0 = 4 + k * 3;
			s.ring(t0, 100, 0, y, dz, 4 + k * 1.6, 4 + k * 1.6, 0.3, k % 2 == 0 ? PUR : MAG, 0.95).dir(0, 1, 0).grow(6, 12);
			s.ring(t0, 100, 0, y, dz, 2 + k * 0.9, 2 + k * 0.9, 0.2, WH, 0.9).dir(0.1, 1, 0).dirTo(0.1, 1, 0.6).grow(6, 12);
			s.tube(t0 + 8, t0 + 40, 0, y, dz, Math.cos(k * 2.2), -0.4, Math.sin(k * 2.2), 4, 0.5, k % 2 == 0 ? PUR : MAG, 0.9).s0(4, 70).grow(0, 10);
		}
		s.tube(10, 100, 0, 0, dz, 0, 1, 0, 6, 1.6, PUR, 0.8).s0(6, 90).s1(1.6, 3).grow(14, 14);
		s.sphere(60, 110, 0, 40, dz, 3, 30, MAG, 0.7).grow(4, 20);
		s.ring(60, 110, 0, 1, dz, 4, 90, 1.4, PUR, 0.85);
		s.scatter(10, 110, 0, 40, dz, 200, 30, 0.2, 0, 1, 0, 24, WH, 0.9);
		s.play();
		pose(c, 6, 70);
		for (int k = 0; k < 5; k++) {
			final int kk = k;
			at(c, 30 + kk * 6, () -> Setpiece.stage(c, ground(c, o, f, dz + Math.cos(kk * 1.3) * 26, Math.sin(kk * 1.3) * 26), 13 + kk, D * 0.35f, Pal.PURPLE, After.VOID, 0xB060FF));
		}
		at(c, 62, () -> Setpiece.stage(c, end, 36, D, Pal.PURPLE, After.VOID, 0xB060FF));
	}

	/** Merlin: a living tree of light unfolds from a seed, branches reaching, blossoms falling over everything. */
	static void bloomTree(Ctx c, Vec3 at, Vec3 f, Vec3 o) {
		ServerLevel l = c.level();
		double dz = Finishers.reach("merlin", dist(o, at, f));
		Vec3 end = ground(c, o, f, dz, 0);
		int PINK = 0xFFA0D0, GRN = 0x90FF90, WH = 0xFFFFFF, BARK = 0xE8D8F0;
		Script s = new Script(l, o, f);
		s.sphere(4, 30, 0, 1.5, dz, 0.5, 2, WH, 0.9).grow(4, 6);
		s.tube(18, 110, 0, -1, dz, 0, 1, 0, 1, 3, BARK, 0.9).s0(1, 80).s1(3, 5).grow(24, 20);
		for (int i = 0; i < 7; i++) {
			double a = i * Math.PI * 2 / 7, y = 36 + (i % 3) * 8;
			s.tube(36 + i * 3, 110, 0, y, dz, Math.cos(a), 0.6, Math.sin(a), 1, 1.4, BARK, 0.9).s0(1, 36).grow(12, 18);
			s.sphere(44 + i * 3, 110, Math.cos(a) * 34, y + 20, dz + Math.sin(a) * 34, 1, 11, i % 2 == 0 ? PINK : GRN, 0.7).grow(12, 20);
		}
		s.sphere(56, 110, 0, 84, dz, 1, 30, PINK, 0.65).grow(14, 20);
		s.scatter(40, 120, 0, 60, dz, 320, 50, 0.22, 0.15, -1, 0, 50, PINK, 0.95);
		s.scatter(40, 120, 0, 50, dz, 160, 40, 0.18, -0.1, -1, 0.1, 40, WH, 0.95).seed(9);
		s.ring(50, 110, 0, 0.5, dz, 3, 60, 1.0, GRN, 0.8);
		s.dome(70, 120, 0, 0, dz, 4, 50, WH, 0.22).grow(14, 30);
		s.play();
		pose(c, 6, 70);
		for (int k = 0; k < 4; k++) {
			final int kk = k;
			at(c, 40 + kk * 8, () -> Setpiece.stage(c, ground(c, o, f, dz + Math.cos(kk * 1.6) * 28, Math.sin(kk * 1.6) * 28), 14 + kk * 2, D * 0.35f, Pal.PINK, After.FLORA, 0xFFA0D0));
		}
		at(c, 64, () -> Setpiece.stage(c, end, 34, D, Pal.GREEN, After.FLORA, 0x90FF90));
	}

	/** Zabaniya: a black sphere hangs at the target like a second sun, then every spike of shadow strikes inward at once. */
	static void heart(Ctx c, Vec3 at, Vec3 f, Vec3 o) {
		ServerLevel l = c.level();
		double dz = Finishers.reach("hassan", dist(o, at, f));
		Vec3 end = ground(c, o, f, dz, 0);
		int BLK = 0x0A0010, PUR = 0x8030C0, RED = 0xFF2040;
		Script s = new Script(l, o, f);
		s.sphere(10, 90, 0, 14, dz, 0.5, 9, BLK, 0.98).grow(24, 14);
		s.sphere(12, 90, 0, 14, dz, 0.5, 11, PUR, 0.5).grow(24, 14);
		s.ring(16, 90, 0, 14, dz, 12, 12, 0.3, RED, 0.95).dir(0.3, 1, 0).dirTo(0.9, 1, 0.3).grow(10, 12);
		for (int i = 0; i < 28; i++) {
			double[] d = {Math.cos(i * 2.4) * Math.cos(i * 0.9), Math.sin(i * 0.9), Math.sin(i * 2.4) * Math.cos(i * 0.9)};
			s.cone(46 + (i % 6), 90, 0 + d[0] * 40, 14 + d[1] * 40, dz + d[2] * 40, -d[0], -d[1], -d[2], 8, 1.2, i % 2 == 0 ? PUR : RED, 0.95).at(d[0] * 40, 14 + d[1] * 40, dz + d[2] * 40).to(d[0] * 8, 14 + d[1] * 8, dz + d[2] * 8).s0(8, 30).grow(0, 6);
		}
		s.sphere(66, 110, 0, 14, dz, 8, 34, RED, 0.7).grow(3, 22);
		s.ring(66, 110, 0, 1, dz, 4, 80, 1.4, PUR, 0.85);
		s.cracks(66, 120, 0, 0.1, dz, 20, 70, 0.8, PUR, 0.9);
		s.play();
		pose(c, 3, 60);
		at(c, 60, () -> Setpiece.stage(c, end, 32, D, Pal.DARK, After.VOID, 0x8030C0));
		at(c, 68, () -> Setpiece.stage(c, ground(c, end, f, 18, 18), 16, D * 0.5f, Pal.PURPLE, After.VOID, 0xFF2040));
		at(c, 74, () -> Setpiece.stage(c, ground(c, end, f, 18, -18), 16, D * 0.5f, Pal.PURPLE, After.VOID, 0xFF2040));
	}

	/** Heracles: Nine Lives - a run of titanic slams. Each lands further out, shaking the world; the last splits it. */
	static void twelve(Ctx c, Vec3 at, Vec3 f, Vec3 o) {
		ServerLevel l = c.level();
		double dz = Finishers.reach("heracles", dist(o, at, f));
		Vec3 end = ground(c, o, f, dz, 0);
		int ORG = 0xFF9A30, WH = 0xFFF0D0, GRY = 0x707078;
		Script s = new Script(l, o, f);
		s.sword(0, 30, 0.5, 1.4, 0.5, 0.2, 0.3, 1, 4.2, ORG).to(0.4, 3.2, 0.5).dirTo(0, 1, 0.1).grow(2, 4);
		int n = 9;
		for (int i = 0; i < n; i++) {
			double z = 16 + i * (dz - 16) / (n - 1.0);
			int t0 = 14 + i * 5;
			s.cone(t0, t0 + 18, 0, 70, z, 0, -1, 0, 70, 3.2 + i * 0.6, GRY, 0.95).at(0, 70, z).to(0, 0, z).s0(70, 70).grow(0, 3);
			s.ring(t0 + 10, t0 + 34, 0, 0.4, z, 3, 26 + i * 4, 1.2, WH, 0.9);
			s.ring(t0 + 12, t0 + 40, 0, 0.8, z, 3, 34 + i * 5, 0.9, ORG, 0.8);
			s.cracks(t0 + 10, t0 + 70, 0, 0.1, z, 14, 30 + i * 6, 0.6, ORG, 0.9);
			s.scatter(t0 + 10, t0 + 46, 0, 2, z, 40, 10, 0.5, 0, 1, 0, 12, GRY, 0.95);
		}
		s.sphere(60, 110, 0, 6, dz, 4, 36, ORG, 0.7).grow(3, 22);
		s.tube(62, 120, 0, 0, dz, 0, 1, 0, 20, 7, GRY, 0.85).s0(20, 130).s1(7, 16).grow(6, 24);
		s.play();
		pose(c, 0, 70);
		for (int i = 0; i < n; i++) {
			final int ii = i;
			at(c, 24 + i * 5, () -> {
				Vec3 g = ground(c, o, f, 28 + ii * (dz - 28) / (n - 1.0), 0);
				Setpiece.stage(c, g, 11 + ii * 2.4, D * 0.5f, Pal.ORANGE, After.STONE, 0xFF9A30);
				Show.shake(l, g, 160, 1.4 + ii * 0.15, 20);
			});
		}
		at(c, 64, () -> Setpiece.stage(c, end, 44, D, Pal.ORANGE, After.STONE, 0xFF9A30));
	}

	/** Jeanne: a banner of white flame is planted; a cross of light stands over the field and wings of fire spread. */
	static void banner(Ctx c, Vec3 at, Vec3 f, Vec3 o) {
		ServerLevel l = c.level();
		double dz = Finishers.reach("jeanne", dist(o, at, f));
		Vec3 end = ground(c, o, f, dz, 0);
		int WH = 0xFFFFFF, GLD = 0xFFE8A0, SKY = 0xBFE4FF;
		Script s = new Script(l, o, f);
		s.sword(0, 22, 0.3, 1.2, 0.5, 0.3, -0.3, 1, 2.0, GLD).to(0.2, 1.6, 1.0).dirTo(0, -0.5, 1).grow(2, 4);
		s.tube(16, 110, 0, 90, dz, 0, -1, 0, 1, 1.4, WH, 0.9).at(0, 90, dz).to(0, 0, dz).s0(80, 80).grow(0, 14);   // banner pole drives down
		s.cone(34, 110, 0, 82, dz, 1, 0, 0, 22, 8, GLD, 0.8).s0(1, 22).s1(8, 10).grow(14, 18);                   // banner cloth
		s.tube(40, 110, 0, 0, dz, 0, 1, 0, 6, 3, WH, 0.95).s0(6, 150).s1(3, 6).grow(10, 20);                     // cross: upright
		s.tube(44, 110, -30, 100, dz, 1, 0, 0, 1, 2.4, WH, 0.95).s0(1, 60).grow(10, 20);                          // cross: bar
		for (int k = 0; k < 2; k++) {
			double sg = k == 0 ? 1 : -1;
			s.arc(48, 110, sg * 2, 16, dz, 0, 0, 1, 30, 7, sg > 0 ? -10 : 190, sg > 0 ? 100 : 80, SKY, 0.8).s0(4, 36).s1(1, 10).grow(12, 22);
			s.arc(52, 110, sg * 2, 20, dz, 0, 0, 1, 24, 5, sg > 0 ? -10 : 190, sg > 0 ? 100 : 80, WH, 0.9).s0(4, 30).s1(1, 8).grow(12, 22);
		}
		s.ring(46, 100, 0, 1, dz, 4, 80, 1.3, GLD, 0.85);
		s.ring(52, 104, 0, 1.4, dz, 4, 110, 1.0, WH, 0.75);
		s.scatter(30, 110, 0, 10, dz, 220, 40, 0.18, 0, 1, 0, 30, GLD, 0.95);
		s.play();
		pose(c, 6, 70);
		at(c, 22, () -> Cutscenes.sound(l, end, "impact_gold", 5, 1.0, 130));
		for (int k = 0; k < 4; k++) {
			final int kk = k;
			at(c, 36 + kk * 7, () -> Setpiece.stage(c, ground(c, o, f, dz + Math.cos(kk * 1.6) * 24, Math.sin(kk * 1.6) * 24), 13 + kk * 2, D * 0.4f, Pal.WHITE, After.HOLY, 0xFFE8A0));
		}
		at(c, 46, () -> Setpiece.stage(c, end, 38, D, Pal.WHITE, After.HOLY, 0xFFFFFF));
	}

	/** Jeanne Alter: black flame in a spinning column, ringed by hooks of fire, fed by cracks glowing from below. */
	static void blackFlame(Ctx c, Vec3 at, Vec3 f, Vec3 o) {
		ServerLevel l = c.level();
		double dz = Finishers.reach("jeanne_alter", dist(o, at, f));
		Vec3 end = ground(c, o, f, dz, 0);
		int BLK = 0x180010, RED = 0xFF2810, ORG = 0xFF7A20;
		Script s = new Script(l, o, f);
		s.sword(0, 26, 0.3, 1.2, 0.5, 0.3, -0.3, 1, 2.0, RED).to(0.2, 1.5, 1.0).dirTo(0, -0.2, 1).grow(2, 4);
		s.cracks(8, 110, 0, 0.1, dz, 28, 70, 1.0, ORG, 0.95).grow(30, 14);
		s.funnel(20, 110, 0, 0, dz, 100, 8, 22, 12, BLK, 0.85).s0(10, 100).grow(18, 18);
		s.funnel(22, 110, 0, 0, dz, 90, 6, 18, 12, RED, 0.8).s0(10, 90).grow(18, 18);
		s.funnel(26, 110, 0, 0, dz, 70, 3, 9, 8, ORG, 0.85).s0(10, 70).grow(18, 18);
		for (int i = 0; i < 6; i++) {
			double a = i * Math.PI / 3;
			s.arc(34 + i * 2, 110, Math.cos(a) * 20, 20 + i * 8, dz + Math.sin(a) * 20, -Math.sin(a), 0.4, Math.cos(a), 16, 4, -50, 130, i % 2 == 0 ? RED : ORG, 0.9).s0(4, 20).s1(1, 5).grow(10, 20);
		}
		s.scatter(20, 110, 0, 6, dz, 300, 22, 0.28, 0, 1, 0, 60, ORG, 0.95);
		s.sphere(76, 116, 0, 10, dz, 4, 38, RED, 0.7).grow(4, 22);
		s.ring(76, 116, 0, 1, dz, 4, 90, 1.6, ORG, 0.85);
		s.play();
		pose(c, 7, 70);
		for (int k = 0; k < 4; k++) {
			final int kk = k;
			at(c, 32 + kk * 9, () -> Setpiece.stage(c, ground(c, o, f, dz + Math.cos(kk * 1.6) * 24, Math.sin(kk * 1.6) * 24), 14 + kk * 2, D * 0.4f, Pal.RED, After.FIRE, 0xFF2810));
		}
		at(c, 76, () -> Setpiece.stage(c, end, 40, D, Pal.RED, After.FIRE, 0xFF2810));
	}
}
