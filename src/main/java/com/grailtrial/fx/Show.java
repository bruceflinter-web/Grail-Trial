package com.grailtrial.fx;

import com.grailtrial.Config;
import com.grailtrial.net.Net;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Reusable big visuals. Every shape is built from vanilla display entities and animated with interpolation,
 * so it renders for every player with zero client code. Times are server ticks (20 = 1 second).
 */
public final class Show {
	private Show() {}

	private static final Random RNG = new Random();

	private static double clampW(double w) {
		return Math.max(0.2, w);
	}

	/* ================================ beams ================================ */

	/**
	 * A huge layered energy beam: white-hot core, solid colour body, translucent halo and spinning fins,
	 * with three magic circles at the muzzle. It shoots out over {@code grow} ticks, pulses for {@code hold}, then fades.
	 */
	public static void beam(ServerLevel l, Vec3 o, Vec3 dir, double len, double w, Pal p, int grow, int hold, int fade) {
		w = clampW(w);
		Quat look = Quat.look(dir);
		int total = grow + hold + fade + 2;

		layer(l, o, look, "white_concrete", w * 0.42, len, grow, hold, fade, total);
		layer(l, o, look, p.solid(), w * 0.78, len, grow, hold, fade, total);
		layer(l, o, look, p.glass(), w * 1.35, len, grow, hold, fade, total);
		layer(l, o, look, "white_stained_glass", w * 1.9, len, grow, hold, fade, total);

		// spinning fins
		for (int i = 0; i < 3; i++) {
			final double base = i * Math.PI / 3;
			Disp d = Disp.block(l, o, p.glow(), Xf.bar(0.02, 0.02, 0.02).rot(Quat.axis(dir, base).mul(look)));
			d.anim(1, grow, Xf.bar(w * 2.4, w * 0.07, len).rot(Quat.axis(dir, base).mul(look)));
			int t = grow;
			double ang = base;
			while (t < grow + hold) {
				ang += Math.toRadians(70);
				d.anim(t + 1, 3, Xf.bar(w * 2.4, w * 0.07, len).rot(Quat.axis(dir, ang).mul(look)));
				t += 3;
			}
			d.anim(grow + hold + 1, fade, Xf.bar(0.02, 0.02, len).rot(Quat.axis(dir, ang).mul(look)));
			d.kill(total);
		}

		// muzzle circles
		for (int i = 0; i < 3; i++) {
			Vec3 at = o.subtract(dir.scale(0.4 + i * 1.7));
			circleFacing(l, at, dir, p, w * (0.95 - i * 0.2), grow + hold + 2, i % 2 == 0 ? 14 : -18);
		}

		// impact flare
		Vec3 end = o.add(dir.scale(len));
		flare(l, end, p, w * 5, grow + 6);
	}

	private static void layer(ServerLevel l, Vec3 o, Quat look, String block, double w, double len, int grow, int hold, int fade, int total) {
		Disp d = Disp.block(l, o, block, Xf.bar(0.02, 0.02, 0.02).rot(look));
		d.anim(1, grow, Xf.bar(w, w, len).rot(look));
		boolean thin = false;
		for (int t = grow; t < grow + hold; t += 3) {
			double k = thin ? 0.86 : 1.0;
			d.anim(t + 1, 3, Xf.bar(w * k, w * k, len).rot(look));
			thin = !thin;
		}
		d.anim(grow + hold + 1, fade, Xf.bar(0.02, 0.02, len).rot(look));
		d.kill(total);
	}

	/* ================================ circles / rings ================================ */

	/** Spinning magic circle lying on the ground. */
	public static Disp circle(ServerLevel l, Vec3 pos, Pal p, double radius, int ticks, double spinDegPerTick) {
		Quat flat = Quat.axis(1, 0, 0, Math.PI / 2);
		Disp d = Disp.item(l, pos, p.item("circle"), Xf.item(0.1).rot(flat), false);
		d.anim(1, 4, Xf.item(radius * 2).rot(Quat.axis(0, 1, 0, 0.3).mul(flat)));
		double ang = 0.3;
		int t = 5;
		while (t < ticks - 4) {
			ang += Math.toRadians(spinDegPerTick * 4);
			d.anim(t, 4, Xf.item(radius * 2).rot(Quat.axis(0, 1, 0, ang).mul(flat)));
			t += 4;
		}
		d.anim(Math.max(6, ticks - 4), 4, Xf.item(0.1).rot(Quat.axis(0, 1, 0, ang).mul(flat)));
		d.kill(ticks + 1);
		return d;
	}

	/** Magic circle whose face points along {@code dir} (muzzle circles, shields). */
	public static Disp circleFacing(ServerLevel l, Vec3 pos, Vec3 dir, Pal p, double radius, int ticks, double spinDegPerTick) {
		Quat look = Quat.look(dir);
		Disp d = Disp.item(l, pos, p.item("circle"), Xf.item(0.1).rot(look), false);
		d.anim(1, 3, Xf.item(radius * 2).rot(Quat.axis(dir, 0.3).mul(look)));
		double ang = 0.3;
		int t = 4;
		while (t < ticks - 4) {
			ang += Math.toRadians(spinDegPerTick * 4);
			d.anim(t, 4, Xf.item(radius * 2).rot(Quat.axis(dir, ang).mul(look)));
			t += 4;
		}
		d.anim(Math.max(5, ticks - 4), 4, Xf.item(0.1).rot(Quat.axis(dir, ang).mul(look)));
		d.kill(ticks + 1);
		return d;
	}

	/** Expanding shockwave ring on the ground. */
	public static void ring(ServerLevel l, Vec3 pos, Pal p, double r0, double r1, int ticks) {
		Quat flat = Quat.axis(1, 0, 0, Math.PI / 2);
		Disp d = Disp.item(l, pos, p.item("ring"), Xf.item(Math.max(0.2, r0 * 2)).rot(flat), false);
		d.anim(1, ticks, Xf.item(r1 * 2).rot(flat));
		d.kill(ticks + 2);
	}

	/** Camera-facing starburst (impact flashes, charge glints). */
	public static void flare(ServerLevel l, Vec3 pos, Pal p, double size, int ticks) {
		Disp d = Disp.item(l, pos, p.item("star"), Xf.item(0.2), true);
		d.anim(1, Math.max(2, ticks / 3), Xf.item(size));
		d.anim(Math.max(3, ticks / 3 + 1), Math.max(2, ticks - ticks / 3), Xf.item(0.1));
		d.kill(ticks + 2);
	}

	/** See-through "wireframe" sphere: an equator ring plus two meridians, slowly spinning. Safe to stand inside. */
	public static List<Disp> wireSphere(ServerLevel l, Vec3 c, Pal p, double r, int ticks, double spinDegPerTick) {
		List<Disp> out = new ArrayList<>();
		Quat[] base = {Quat.axis(1, 0, 0, Math.PI / 2), Quat.look(new Vec3(1, 0, 0)), Quat.look(new Vec3(0, 0, 1))};
		for (int i = 0; i < 3; i++) {
			Disp d = Disp.item(l, c, p.item("ring"), Xf.item(0.1).rot(base[i]), false);
			d.anim(1, 5, Xf.item(r * 2).rot(base[i]));
			double ang = 0;
			int t = 6;
			while (t < ticks - 4) {
				ang += Math.toRadians(spinDegPerTick * 4) * (i == 0 ? 1 : (i == 1 ? 1 : -1));
				d.anim(t, 4, Xf.item(r * 2).rot(Quat.axis(0, 1, 0, ang).mul(base[i])));
				t += 4;
			}
			d.anim(Math.max(7, ticks - 4), 4, Xf.item(0.1).rot(Quat.axis(0, 1, 0, ang).mul(base[i])));
			d.kill(ticks + 1);
			out.add(d);
		}
		return out;
	}

	/** Thin bright line between two points (blink trails, chains, lasers). */
	public static void line(ServerLevel l, Vec3 a, Vec3 b, Pal p, double w, int ticks) {
		Vec3 d = b.subtract(a);
		double len = d.length();
		if (len < 0.1) return;
		Quat look = Quat.look(d.scale(1 / len));
		Disp core = Disp.block(l, a, "white_concrete", Xf.bar(w * 0.4, w * 0.4, len).rot(look));
		Disp halo = Disp.block(l, a, p.glass(), Xf.bar(w, w, len).rot(look));
		core.anim(2, ticks, Xf.bar(0.02, 0.02, len).rot(look));
		halo.anim(2, ticks, Xf.bar(0.02, 0.02, len).rot(look));
		core.kill(ticks + 2);
		halo.kill(ticks + 2);
	}

	/* ================================ pillars / spheres / spikes ================================ */

	public static void pillar(ServerLevel l, Vec3 base, Pal p, double height, double w, int grow, int hold, int fade) {
		beam(l, base, new Vec3(0, 1, 0), height, w, p, grow, hold, fade);
	}

	/** Faceted glowing orb / dome shell made of three counter-rotated glass cubes around a bright core. */
	public static List<Disp> sphere(ServerLevel l, Vec3 c, Pal p, double r, int ticks, double spinDegPerTick) {
		List<Disp> out = new ArrayList<>();
		double s = r * 1.155;
		Quat[] start = {
				Quat.axis(1, 1, 0, 0.6), Quat.axis(0, 1, 1, 1.1), Quat.axis(1, 0, 1, 0.3)};
		String[] blocks = {p.glass(), "white_stained_glass", p.glass()};
		for (int i = 0; i < 3; i++) {
			Disp d = Disp.block(l, c, blocks[i], Xf.cube(0.1).rot(start[i]));
			d.anim(1, 4, Xf.cube(s).rot(start[i]));
			double ang = 0;
			int t = 5;
			Vec3 axis = i == 0 ? new Vec3(0, 1, 0) : i == 1 ? new Vec3(1, 0.3, 0) : new Vec3(0, 0.3, 1);
			while (t < ticks - 4) {
				ang += Math.toRadians(spinDegPerTick * 4) * (i == 1 ? -1 : 1);
				d.anim(t, 4, Xf.cube(s).rot(Quat.axis(axis, ang).mul(start[i])));
				t += 4;
			}
			d.anim(Math.max(6, ticks - 3), 3, Xf.cube(0.05).rot(start[i]));
			d.kill(ticks + 1);
			out.add(d);
		}
		Disp core = Disp.block(l, c, "white_concrete", Xf.cube(0.1));
		core.anim(1, 4, Xf.cube(r * 0.55));
		core.anim(Math.max(6, ticks - 3), 3, Xf.cube(0.05));
		core.kill(ticks + 1);
		out.add(core);
		return out;
	}

	/** Sphere of glass that swells to radius r over {@code grow} ticks, spins while held, then collapses. */
	public static List<Disp> expandingSphere(ServerLevel l, Vec3 c, Pal p, double r, int grow, int hold, int fade, double spinDegPerTick) {
		List<Disp> out = new ArrayList<>();
		double s = r * 1.155;
		Quat[] start = {Quat.axis(1, 1, 0, 0.6), Quat.axis(0, 1, 1, 1.1), Quat.axis(1, 0, 1, 0.3)};
		String[] blocks = {p.glass(), "white_stained_glass", p.solid()};
		for (int i = 0; i < 3; i++) {
			Disp d = Disp.block(l, c, blocks[i], Xf.cube(0.1).rot(start[i]));
			double k = i == 2 ? 0.8 : 1.0;
			d.anim(1, grow, Xf.cube(s * k).rot(Quat.axis(0, 1, 0, 1.2).mul(start[i])));
			double ang = 1.2;
			Vec3 axis = i == 1 ? new Vec3(1, 0.3, 0) : new Vec3(0, 1, 0.2);
			for (int t = grow; t < grow + hold; t += 4) {
				ang += Math.toRadians(spinDegPerTick * 4) * (i == 1 ? -1 : 1);
				d.anim(t + 1, 4, Xf.cube(s * k).rot(Quat.axis(axis, ang).mul(start[i])));
			}
			d.anim(grow + hold + 1, fade, Xf.cube(0.05).rot(start[i]));
			d.kill(grow + hold + fade + 2);
			out.add(d);
		}
		Disp core = Disp.block(l, c, "white_concrete", Xf.cube(0.1));
		core.anim(1, grow, Xf.cube(r * 0.7));
		core.anim(grow + hold + 1, fade, Xf.cube(0.05));
		core.kill(grow + hold + fade + 2);
		out.add(core);
		return out;
	}

	/** Ground spikes erupting around a centre (dripstone blocks stretched into fangs). */
	public static void spikes(ServerLevel l, Vec3 center, double radius, int count, double height, String block, int hold) {
		for (int i = 0; i < count; i++) {
			double ang = RNG.nextDouble() * Math.PI * 2;
			double dist = Math.sqrt(RNG.nextDouble()) * radius;
			Vec3 at = center.add(Math.cos(ang) * dist, 0, Math.sin(ang) * dist);
			double h = height * (0.6 + RNG.nextDouble() * 0.7);
			double w = 0.7 + RNG.nextDouble() * 0.7;
			Quat lean = Quat.axis(RNG.nextDouble() - .5, 0, RNG.nextDouble() - .5, (RNG.nextDouble() - .5) * 0.5);
			Xf base = new Xf(new Vec3(w, 0.05, w), lean, new Vec3(.5, 0, .5), Vec3.ZERO);
			int delay = RNG.nextInt(6);
			Disp d = Disp.block(l, at, block, base);
			d.anim(1 + delay, 3, new Xf(new Vec3(w, h, w), lean, new Vec3(.5, 0, .5), Vec3.ZERO));
			d.anim(hold + delay, 6, base);
			d.kill(hold + delay + 8);
		}
	}

	/** Big prop sword (any item) hovering/pointing. */
	public static Disp prop(ServerLevel l, Vec3 pos, String itemId, double scale, Quat rot) {
		return Disp.item(l, pos, itemId, Xf.item(scale).rot(rot), false);
	}

	/* ================================ slashes ================================ */

	/** Sweeping crescent. {@code dir} is flattened to horizontal; {@code tiltDeg} rotates the swing plane (0 flat, 90 vertical chop). */
	public static void slash(ServerLevel l, Vec3 center, Vec3 dir, double radius, double arcDeg, double tiltDeg, Pal p) {
		Vec3 h = new Vec3(dir.x, 0, dir.z);
		if (h.lengthSqr() < 1e-6) h = new Vec3(0, 0, 1);
		h = h.normalize();
		double sc = radius / 0.42;
		Quat flat = Quat.axis(1, 0, 0, Math.PI / 2);
		Quat tilt = Quat.axis(h, Math.toRadians(tiltDeg));
		double yaw = Math.atan2(h.x, h.z);
		double a0 = yaw - Math.toRadians(arcDeg) / 2, a1 = yaw + Math.toRadians(arcDeg) / 2, am = yaw;
		Disp d = Disp.item(l, center, p.item("slash"), Xf.item(sc * 0.4).rot(tilt.mul(Quat.axis(0, 1, 0, a0)).mul(flat)), false);
		d.anim(1, 3, Xf.item(sc).rot(tilt.mul(Quat.axis(0, 1, 0, am)).mul(flat)));
		d.anim(4, 3, Xf.item(sc * 1.08).rot(tilt.mul(Quat.axis(0, 1, 0, a1)).mul(flat)));
		d.anim(7, 3, Xf.item(sc * 0.2).rot(tilt.mul(Quat.axis(0, 1, 0, a1)).mul(flat)));
		d.kill(11);
	}

	/* ================================ screen effects ================================ */

	public static void shake(ServerLevel l, Vec3 pos, double radius, double intensity, int ticks) {
		if (!Config.get().cameraShake) return;
		for (ServerPlayer pl : l.players()) {
			double d = pl.position().distanceTo(pos);
			if (d > radius) continue;
			double k = 1.0 - d / radius;
			ServerPlayNetworking.send(pl, new Net.FxS2C(Net.FX_SHAKE, (int) Math.round(intensity * k * 100), ticks));
		}
	}

	public static void flash(ServerPlayer pl, int rgb, int ticks) {
		ServerPlayNetworking.send(pl, new Net.FxS2C(Net.FX_FLASH, rgb & 0xFFFFFF, ticks));
	}

	/** Cinematic black bars for ultimates. */
	public static void bars(ServerPlayer pl, int ticks) {
		ServerPlayNetworking.send(pl, new Net.FxS2C(Net.FX_BARS, 0, ticks));
	}

	/** Coloured screen tint that fades out (charge-up vignette). */
	public static void tint(ServerPlayer pl, int rgb, int ticks) {
		ServerPlayNetworking.send(pl, new Net.FxS2C(Net.FX_TINT, rgb & 0xFFFFFF, ticks));
	}

	/** Anime impact frame: black/white strobe with a coloured burst of speed lines. */
	public static void impact(ServerPlayer pl, int rgb) {
		ServerPlayNetworking.send(pl, new Net.FxS2C(Net.FX_IMPACT, rgb & 0xFFFFFF, 8));
	}

	/** Radial speed lines in a colour for a while. */
	public static void streaks(ServerPlayer pl, int rgb, int ticks) {
		ServerPlayNetworking.send(pl, new Net.FxS2C(Net.FX_STREAKS, rgb & 0xFFFFFF, ticks));
	}

	/** Expanding shockwave rings on the screen. */
	public static void ring(ServerPlayer pl, int rgb, int ticks) {
		ServerPlayNetworking.send(pl, new Net.FxS2C(Net.FX_RING, rgb & 0xFFFFFF, ticks));
	}

	/** Impact + streaks + ring to every player near a point. */
	public static void slam(ServerLevel l, Vec3 pos, double radius, int rgb) {
		for (ServerPlayer pl : l.players()) {
			if (pl.position().distanceTo(pos) > radius) continue;
			impact(pl, rgb);
			streaks(pl, rgb, 14);
			ring(pl, rgb, 22);
		}
	}

	public static final int GLOW_MORGAN = 1;

	/** Start a client-rendered glow effect for everyone near the point. */
	public static void glow(ServerLevel l, int kind, Vec3 pos, Vec3 dir, int ticks, int size) {
		int yaw = size > 0 ? size : (int) Math.round(Math.toDegrees(Math.atan2(-dir.x, dir.z)));
		var pkt = new Net.GlowS2C(kind, (int) Math.round(pos.x * 8), (int) Math.round(pos.y * 8), (int) Math.round(pos.z * 8), yaw, Net.T(ticks));
		for (ServerPlayer pl : l.players()) {
			if (pl.position().distanceTo(pos) < 300 && ServerPlayNetworking.canSend(pl, Net.GlowS2C.TYPE)) ServerPlayNetworking.send(pl, pkt);
		}
	}
}
