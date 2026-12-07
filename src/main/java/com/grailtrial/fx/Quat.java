package com.grailtrial.fx;

import net.minecraft.world.phys.Vec3;

import java.util.Locale;

/** Tiny quaternion type so we do not depend on JOML/Mojang transform classes. */
public record Quat(double x, double y, double z, double w) {
	public static final Quat ID = new Quat(0, 0, 0, 1);

	public static Quat axis(double ax, double ay, double az, double rad) {
		double len = Math.sqrt(ax * ax + ay * ay + az * az);
		if (len < 1e-9) return ID;
		double s = Math.sin(rad / 2) / len;
		return new Quat(ax * s, ay * s, az * s, Math.cos(rad / 2));
	}

	public static Quat axis(Vec3 a, double rad) {
		return axis(a.x, a.y, a.z, rad);
	}

	/** Shortest rotation taking direction {@code from} onto direction {@code to}. */
	public static Quat fromTo(Vec3 from, Vec3 to) {
		Vec3 a = from.normalize();
		Vec3 b = to.normalize();
		double d = a.dot(b);
		if (d > 0.999999) return ID;
		if (d < -0.999999) {
			Vec3 t = Math.abs(a.x) < 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
			Vec3 ax = a.cross(t).normalize();
			return axis(ax, Math.PI);
		}
		Vec3 c = a.cross(b);
		return new Quat(c.x, c.y, c.z, 1 + d).norm();
	}

	/** Orientation whose local +Z axis points along {@code dir}. */
	public static Quat look(Vec3 dir) {
		return fromTo(new Vec3(0, 0, 1), dir);
	}

	public Quat norm() {
		double l = Math.sqrt(x * x + y * y + z * z + w * w);
		return l < 1e-12 ? ID : new Quat(x / l, y / l, z / l, w / l);
	}

	public Quat conj() {
		return new Quat(-x, -y, -z, w);
	}

	/** this * o : apply {@code o} first, then this. */
	public Quat mul(Quat o) {
		return new Quat(
				w * o.x + x * o.w + y * o.z - z * o.y,
				w * o.y - x * o.z + y * o.w + z * o.x,
				w * o.z + x * o.y - y * o.x + z * o.w,
				w * o.w - x * o.x - y * o.y - z * o.z);
	}

	public Vec3 rotate(Vec3 v) {
		Quat r = this.mul(new Quat(v.x, v.y, v.z, 0)).mul(conj());
		return new Vec3(r.x, r.y, r.z);
	}

	String snbt() {
		return String.format(Locale.ROOT, "[%.5ff,%.5ff,%.5ff,%.5ff]", x, y, z, w);
	}
}
