package com.grailtrial.fx;

import net.minecraft.world.phys.Vec3;

import java.util.Locale;

/**
 * A display-entity transform: scale, orientation, and which point of the unit model sits on the entity origin.
 * Blocks occupy [0,1]^3 so their default anchor is the centre (.5,.5,.5); beams anchor at (.5,.5,0) so they start at the origin.
 * Item models are centred on the origin already, so their anchor is (0,0,0).
 */
public record Xf(Vec3 scale, Quat rot, Vec3 anchor, Vec3 offset) {

	public static Xf cube(double sx, double sy, double sz) {
		return new Xf(new Vec3(sx, sy, sz), Quat.ID, new Vec3(.5, .5, .5), Vec3.ZERO);
	}

	public static Xf cube(double s) {
		return cube(s, s, s);
	}

	/** Beam / bar: width x width x length, starting at the origin and extending along local +Z. */
	public static Xf bar(double w, double h, double len) {
		return new Xf(new Vec3(w, h, len), Quat.ID, new Vec3(.5, .5, 0), Vec3.ZERO);
	}

	public static Xf item(double s) {
		return new Xf(new Vec3(s, s, s), Quat.ID, Vec3.ZERO, Vec3.ZERO);
	}

	public Xf rot(Quat q) {
		return new Xf(scale, q, anchor, offset);
	}

	public Xf off(double x, double y, double z) {
		return new Xf(scale, rot, anchor, new Vec3(x, y, z));
	}

	public Xf scale(double sx, double sy, double sz) {
		return new Xf(new Vec3(sx, sy, sz), rot, anchor, offset);
	}

	public Xf anchor(double ax, double ay, double az) {
		return new Xf(scale, rot, new Vec3(ax, ay, az), offset);
	}

	private static String f(double v) {
		return String.format(Locale.ROOT, "%.4ff", v);
	}

	String snbt() {
		Vec3 a = new Vec3(scale.x * anchor.x, scale.y * anchor.y, scale.z * anchor.z);
		Vec3 t = offset.subtract(rot.rotate(a));
		double sx = Math.max(0.0005, scale.x), sy = Math.max(0.0005, scale.y), sz = Math.max(0.0005, scale.z);
		return "{translation:[" + f(t.x) + "," + f(t.y) + "," + f(t.z) + "],left_rotation:" + rot.snbt()
				+ ",scale:[" + f(sx) + "," + f(sy) + "," + f(sz) + "],right_rotation:[0f,0f,0f,1f]}";
	}
}
