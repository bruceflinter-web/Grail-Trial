package com.grailtrial.fx;

import com.grailtrial.net.Net;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds a client-rendered, timed effect out of primitives. Coordinates are in the caster's frame:
 * x = right, y = up, z = forward, origin = where the script is anchored. Everything animates between a start and an
 * end value over the element's life, so moves are real animations rather than spawned-in props.
 */
public final class Script {
	public static final int TUBE = 0, RING = 1, DISC = 2, DOME = 3, SPHERE = 4, HELIX = 5, ARC = 6, CONE = 7, SWORD = 8,
			BURST = 10, SCATTER = 11, BOLT = 12, FUNNEL = 13, CRACKS = 15;
	static final int STRIDE = 28;

	private final ServerLevel level;
	private final Vec3 origin;
	private final float yawDeg;
	private final List<Float> data = new ArrayList<>();
	private int ticks = 20;

	public Script(ServerLevel level, Vec3 origin, Vec3 fwd) {
		this.level = level;
		this.origin = origin;
		this.yawDeg = (float) Math.toDegrees(Math.atan2(-fwd.x, fwd.z));
	}

	/** One primitive; chain the setters, finish with nothing (it registers itself on creation). */
	public final class E {
		final float[] f = new float[STRIDE];

		E(int type, int t0, int t1) {
			f[0] = type;
			f[1] = t0;
			f[2] = t1;
			f[3] = 3;   // grow ticks
			f[4] = 6;   // fade ticks
			f[12] = f[15] = 1f;                       // direction up
			f[17] = f[18] = f[19] = f[20] = 1f;       // sizes
			f[23] = f[24] = f[25] = 1f;               // white
			f[26] = 0.8f;
			ticks = Math.max(ticks, t1 + 2);
			data.addAll(java.util.Collections.nCopies(STRIDE, 0f)); // reserve; filled in done()
			idx = data.size() - STRIDE;
		}

		int idx;

		public E grow(int g, int fade) { f[3] = g; f[4] = fade; return this; }
		public E at(double x, double y, double z) { f[5] = f[8] = (float) x; f[6] = f[9] = (float) y; f[7] = f[10] = (float) z; return this; }
		public E to(double x, double y, double z) { f[8] = (float) x; f[9] = (float) y; f[10] = (float) z; return this; }
		public E dir(double x, double y, double z) { f[11] = f[14] = (float) x; f[12] = f[15] = (float) y; f[13] = f[16] = (float) z; return this; }
		public E dirTo(double x, double y, double z) { f[14] = (float) x; f[15] = (float) y; f[16] = (float) z; return this; }
		/** Primary size (length / radius) start..end. */
		public E s0(double a, double b) { f[17] = (float) a; f[18] = (float) b; return this; }
		/** Secondary size (thickness / width) start..end. */
		public E s1(double a, double b) { f[19] = (float) a; f[20] = (float) b; return this; }
		public E s0(double a) { return s0(a, a); }
		public E s1(double a) { return s1(a, a); }
		public E extra(double a, double b) { f[21] = (float) a; f[22] = (float) b; return this; }
		public E rgb(int c) { f[23] = ((c >> 16) & 255) / 255f; f[24] = ((c >> 8) & 255) / 255f; f[25] = (c & 255) / 255f; return this; }
		public E alpha(double a) { f[26] = (float) a; return this; }
		public E seed(int s) { f[27] = s; return this; }

		void commit() {
			for (int i = 0; i < STRIDE; i++) data.set(idx + i, f[i]);
		}
	}

	private final List<E> pending = new ArrayList<>();

	public E el(int type, int t0, int t1) {
		E e = new E(type, t0, t1);
		pending.add(e);
		return e;
	}

	/* ---- convenience wrappers (all in caster frame) ---- */

	public E tube(int t0, int t1, double x, double y, double z, double dx, double dy, double dz, double len, double rad, int rgb, double a) {
		return el(TUBE, t0, t1).at(x, y, z).dir(dx, dy, dz).s0(len).s1(rad).rgb(rgb).alpha(a);
	}

	public E ring(int t0, int t1, double x, double y, double z, double r0, double r1, double width, int rgb, double a) {
		return el(RING, t0, t1).at(x, y, z).s0(r0, r1).s1(width).rgb(rgb).alpha(a);
	}

	public E dome(int t0, int t1, double x, double y, double z, double r0, double r1, int rgb, double a) {
		return el(DOME, t0, t1).at(x, y, z).s0(r0, r1).rgb(rgb).alpha(a);
	}

	public E sphere(int t0, int t1, double x, double y, double z, double r0, double r1, int rgb, double a) {
		return el(SPHERE, t0, t1).at(x, y, z).s0(r0, r1).rgb(rgb).alpha(a);
	}

	public E disc(int t0, int t1, double x, double y, double z, double r0, double r1, int rgb, double a) {
		return el(DISC, t0, t1).at(x, y, z).s0(r0, r1).rgb(rgb).alpha(a);
	}

	/** Crescent slash in the plane with the given normal, sweeping from a0 to a1 degrees. */
	public E arc(int t0, int t1, double x, double y, double z, double nx, double ny, double nz, double radius, double thick, double a0, double a1, int rgb, double a) {
		return el(ARC, t0, t1).at(x, y, z).dir(nx, ny, nz).s0(radius).s1(thick).extra(a0, a1).rgb(rgb).alpha(a);
	}

	public E cone(int t0, int t1, double x, double y, double z, double dx, double dy, double dz, double len, double baseRad, int rgb, double a) {
		return el(CONE, t0, t1).at(x, y, z).dir(dx, dy, dz).s0(len).s1(baseRad).rgb(rgb).alpha(a);
	}

	/** A person-sized-or-larger sword; length is the blade length. */
	public E sword(int t0, int t1, double x, double y, double z, double dx, double dy, double dz, double len, int edgeRgb) {
		return el(SWORD, t0, t1).at(x, y, z).dir(dx, dy, dz).s0(len).rgb(edgeRgb).alpha(1);
	}

	public E helix(int t0, int t1, double x, double y, double z, double dx, double dy, double dz, double len, double rad, int strands, double turns, int rgb, double a) {
		return el(HELIX, t0, t1).at(x, y, z).dir(dx, dy, dz).s0(len).s1(rad).extra(strands, turns).rgb(rgb).alpha(a);
	}

	public E bolt(int t0, int t1, double x, double y, double z, double dx, double dy, double dz, double len, double jag, int rgb, double a) {
		return el(BOLT, t0, t1).at(x, y, z).dir(dx, dy, dz).s0(len).s1(jag).rgb(rgb).alpha(a);
	}

	public E burst(int t0, int t1, double x, double y, double z, int count, double len, double width, int rgb, double a) {
		return el(BURST, t0, t1).at(x, y, z).s0(len * 0.2, len).s1(width).extra(count, 0).rgb(rgb).alpha(a);
	}

	/** Count cubes/petals scattered in a sphere of radius spread, drifting along (dx,dy,dz)*drift. */
	public E scatter(int t0, int t1, double x, double y, double z, int count, double spread, double size, double dx, double dy, double dz, double drift, int rgb, double a) {
		return el(SCATTER, t0, t1).at(x, y, z).dir(dx, dy, dz).s0(spread).s1(size).extra(count, drift).rgb(rgb).alpha(a);
	}

	public E funnel(int t0, int t1, double x, double y, double z, double height, double topRad, double bottomRad, int rings, int rgb, double a) {
		return el(FUNNEL, t0, t1).at(x, y, z).s0(height).s1(topRad).extra(bottomRad, rings).rgb(rgb).alpha(a);
	}

	public E cracks(int t0, int t1, double x, double y, double z, int count, double radius, double width, int rgb, double a) {
		return el(CRACKS, t0, t1).at(x, y, z).s0(radius * 0.1, radius).s1(width).extra(count, 0).rgb(rgb).alpha(a);
	}

	/** A toothed wheel standing in the plane with normal (nx,ny,nz), turning spin radians per tick. */
	public E gear(int t0, int t1, double x, double y, double z, double nx, double ny, double nz, double rad, int teeth, double spin, int rgb, double a) {
		return el(16, t0, t1).at(x, y, z).dir(nx, ny, nz).s0(rad).extra(teeth, spin).rgb(rgb).alpha(a);
	}

	/** Send to every player within 300 blocks of the origin. */
	public void play() {
		for (E e : pending) e.commit();
		if (data.size() > 5900) return;
		var pkt = new Net.ScriptS2C((int) Math.round(origin.x * 8), (int) Math.round(origin.y * 8), (int) Math.round(origin.z * 8),
				Math.round(yawDeg), Net.T(ticks), new ArrayList<>(data));
		for (ServerPlayer pl : level.players()) {
			if (pl.position().distanceTo(origin) < 320 && ServerPlayNetworking.canSend(pl, Net.ScriptS2C.TYPE)) ServerPlayNetworking.send(pl, pkt);
		}
	}
}
