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
		Sched.at(c.server(), delay, () -> {
			if (!c.p().isRemoved() && c.p().isAlive()) r.run();
		});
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
		s.tube(27, 58, 0, 2, 1, 0, 0.02, 1, 40, 2.4, GOLD, 0.9).s0(10, dz + 80).s1(1.2, 5).grow(3, 12);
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
			Setpiece.trench(c, o.add(f.scale(12)), f, dz - 14, 7.0, 36, D);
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
		at(c, 60, () -> Setpiece.trench(c, o.add(f.scale(16)), f, dz - 20, 5.0, 14, D * 0.6f));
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
		for (int i = 0; i < 9; i++) s.bolt(2, 30, 0, 12 + i, 0, 0, -1, 0, 3, 3, 0, 0, 0, 0).s0(14 + i * 2).s1(2).at(R.nextDouble() * 4 - 2, 40, R.nextDouble() * 4 - 2).seed(i * 17).rgb(i % 2 == 0 ? RED : WH).alpha(0.9).grow(1, 4);
		s.helix(0, 34, 0, 0.1, 0, 0, 1, 0, 6, 1.4, 3, 4, RED, 0.9).s0(1, 24);
		// three slashes: vertical, diagonal left, diagonal right, each bigger than the last
		s.arc(30, 52, 0, 3, 3, 1, 0, 0, 8, 3.5, -70, 70, RED, 0.95).s0(8, 60).s1(3, 11).at(0, 3, 3).to(0, 6, dz * 0.5).grow(3, 12);
		s.arc(34, 56, 0, 3, 3, 0.7, 0.7, 0, 8, 3.5, -70, 70, WH, 0.9).s0(8, 66).s1(3, 11).at(0, 3, 3).to(0, 6, dz * 0.55).grow(3, 12);
		s.arc(38, 60, 0, 3, 3, -0.7, 0.7, 0, 8, 3.5, -70, 70, RED, 0.95).s0(8, 72).s1(3, 12).at(0, 3, 3).to(0, 6, dz * 0.6).grow(3, 12);
		s.tube(40, 76, 0, 1.6, 2, 0, 0, 1, 20, 3, BLK, 0.7).s0(20, dz + 60).s1(3, 9).grow(3, 14);
		s.tube(40, 76, 0, 1.6, 2, 0, 0, 1, 20, 1.6, RED, 0.9).s0(20, dz + 60).s1(1.6, 5).grow(3, 14);
		for (int k = 0; k < 8; k++) s.bolt(44 + k * 3, 60 + k * 3, 0, 1.6, 4 + k * dz / 9, 0, 1, 0.1, 22, 4, 0, 0, 0, 0).s0(26).s1(5).seed(k * 7).rgb(WH).alpha(0.9);
		s.sphere(60, 96, 0, 6, dz, 4, 34, RED, 0.7).grow(8, 20);
		s.cracks(58, 100, 0, 0.1, dz, 22, 70, 0.8, RED, 0.9);
		s.ring(60, 96, 0, 1, dz, 5, 80, 1.3, WH, 0.8);
		s.play();
		Cutscenes.sendPose(l, c.p(), 2, 30);
		at(c, 30, () -> {
			Cutscenes.sound(l, o, "boom_huge", 5, 1.0, 120);
			Show.slam(l, o, 200, 0xFF1830);
			Setpiece.trench(c, o.add(f.scale(12)), f, dz - 14, 7.0, 34, D);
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
}
