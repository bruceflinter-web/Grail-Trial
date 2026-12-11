package com.grailtrial.client;

import com.grailtrial.net.Net;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Renders server-scripted effects (fx.Script): timed primitives animated between start and end values. */
public final class ScriptFx {
	private ScriptFx() {}

	private static final int STRIDE = 28;

	private record Inst(Vec3 pos, float yaw, long startNs, int ticks, float[] data) {}

	private static final List<Inst> ACTIVE = new ArrayList<>();

	public static void start(Net.ScriptS2C p) {
		float[] d = new float[p.data().size()];
		for (int i = 0; i < d.length; i++) d[i] = p.data().get(i);
		Inst in = new Inst(new Vec3(p.x8() / 8.0, p.y8() / 8.0, p.z8() / 8.0), (float) Math.toRadians(p.yawDeg()), GlowFx.clockNs(), p.ticks(), d);
		Minecraft.getInstance().execute(() -> ACTIVE.add(in));
	}

	public static void reset() {
		ACTIVE.clear();
	}

	static void draw(SubmitNodeCollector sub, PoseStack ps, Vec3 cam) {
		if (ACTIVE.isEmpty() || cam == null) return;
		long now = GlowFx.clockNs();
		ACTIVE.removeIf(i -> (now - i.startNs()) / 50_000_000.0 > i.ticks() + 4);
		for (Inst in : ACTIVE) {
			final float t = (now - in.startNs()) / 50_000_000f / com.grailtrial.net.Net.TIME;
			ps.pushPose();
			ps.translate(in.pos().x - cam.x, in.pos().y - cam.y, in.pos().z - cam.z);
			sub.submitCustomGeometry(ps, RenderTypes.lightning(), (pose, vc) -> render(pose, vc, in, t));
			ps.popPose();
		}
	}

	/* ------------------------------------------------------------------------------------------ */

	private static float lerp(float a, float b, float u) {
		return a + (b - a) * u;
	}

	private static float sm(float x) {
		return GlowFx.smooth(x);
	}

	private static void render(PoseStack.Pose pose, VertexConsumer vc, Inst in, float t) {
		float[] d = in.data();
		float cy = (float) Math.cos(in.yaw()), sy = (float) Math.sin(in.yaw());
		// caster frame: forward = (-sin, 0, cos), right = (-cos, 0, -sin)
		for (int o = 0; o + STRIDE <= d.length; o += STRIDE) {
			int type = (int) d[o];
			float t0 = d[o + 1], t1 = d[o + 2];
			if (t < t0 || t > t1) continue;
			float life = Math.max(1f, t1 - t0);
			float u = sm((t - t0) / life);
			float grow = d[o + 3] <= 0 ? 1f : sm((t - t0) / d[o + 3]);
			float fade = d[o + 4] <= 0 ? 1f : 1f - sm((t - (t1 - d[o + 4])) / d[o + 4]);
			float alpha = d[o + 26] * fade * Math.min(1f, grow * 2f);
			if (alpha <= 0.004f) continue;
			float[] p = loc(lerp(d[o + 5], d[o + 8], u), lerp(d[o + 6], d[o + 9], u), lerp(d[o + 7], d[o + 10], u), cy, sy);
			float[] dr = loc(lerp(d[o + 11], d[o + 14], u), lerp(d[o + 12], d[o + 15], u), lerp(d[o + 13], d[o + 16], u), cy, sy);
			norm(dr);
			float s0 = lerp(d[o + 17], d[o + 18], u) * Math.max(0.001f, grow);
			float s1 = lerp(d[o + 19], d[o + 20], u) * (0.3f + 0.7f * grow);
			float e0 = d[o + 21], e1 = d[o + 22];
			float r = d[o + 23], g = d[o + 24], b = d[o + 25];
			int seed = (int) d[o + 27] + o * 7;
			switch (type) {
				case 0 -> glowBar(pose, vc, p, dr, s0, s1, r, g, b, alpha);
				case 1 -> ringN(pose, vc, p, dr, s0, s1, r, g, b, alpha);
				case 2 -> discN(pose, vc, p, dr, s0, r, g, b, alpha);
				case 3 -> domeN(pose, vc, p, dr, s0, r, g, b, alpha);
				case 4 -> {
					domeN(pose, vc, p, dr, s0, r, g, b, alpha);
					domeN(pose, vc, p, new float[]{-dr[0], -dr[1], -dr[2]}, s0, r, g, b, alpha);
				}
				case 5 -> helix(pose, vc, p, dr, s0, s1, (int) e0, e1, t, r, g, b, alpha);
				case 6 -> arc(pose, vc, p, dr, s0, s1, e0, e1, grow, r, g, b, alpha);
				case 7 -> cone(pose, vc, p, dr, s0, s1, r, g, b, alpha);
				case 8 -> sword(pose, vc, p, dr, s0, r, g, b, alpha);
				case 10 -> burst(pose, vc, p, (int) e0, d[o + 17] * 0 + lerp(d[o + 17], d[o + 18], u), s1, seed, r, g, b, alpha);
				case 11 -> scatter(pose, vc, p, dr, (int) e0, s0, s1, e1 * u, seed, r, g, b, alpha);
				case 12 -> bolt(pose, vc, p, dr, s0, s1, seed + (int) (t * 0.9f), r, g, b, alpha);
				case 13 -> funnel(pose, vc, p, s0, s1, e0, (int) e1, t, r, g, b, alpha);
				case 16 -> gear(pose, vc, p, dr, s0, (int) e0, e1 * t, r, g, b, alpha);
				case 15 -> cracks(pose, vc, p, (int) e0, lerp(d[o + 17], d[o + 18], u), s1, seed, r, g, b, alpha);
				default -> {
				}
			}
		}
	}

	private static float[] loc(float x, float y, float z, float cy, float sy) {
		// right = (-cos, 0, -sin), forward = (-sin, 0, cos)
		return new float[]{-cy * x - sy * z, y, -sy * x + cy * z};
	}

	private static void norm(float[] v) {
		float l = (float) Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
		if (l < 1e-5f) {
			v[0] = 0;
			v[1] = 1;
			v[2] = 0;
			return;
		}
		v[0] /= l;
		v[1] /= l;
		v[2] /= l;
	}

	/** Two perpendicular unit vectors to n. */
	private static float[][] basis(float[] n) {
		float ux, uy, uz;
		if (Math.abs(n[1]) < 0.95f) {
			ux = -n[2];
			uy = 0;
			uz = n[0];
		} else {
			ux = 1;
			uy = 0;
			uz = 0;
		}
		float[] u = {ux, uy, uz};
		norm(u);
		float[] v = {n[1] * u[2] - n[2] * u[1], n[2] * u[0] - n[0] * u[2], n[0] * u[1] - n[1] * u[0]};
		return new float[][]{u, v};
	}

	private static float[] add(float[] a, float[] u, float su, float[] v, float sv) {
		return new float[]{a[0] + u[0] * su + v[0] * sv, a[1] + u[1] * su + v[1] * sv, a[2] + u[2] * su + v[2] * sv};
	}

	private static float hash(int n) {
		n = (n << 13) ^ n;
		return 1f - ((n * (n * n * 15731 + 789221) + 1376312589) & 0x7fffffff) / 1073741824f; // -1..1
	}

	/* ------------------------------ primitives ------------------------------ */

	private static void glowBar(PoseStack.Pose pose, VertexConsumer vc, float[] p, float[] d, float len, float rad, float r, float g, float b, float a) {
		if (len <= 0.01f || rad <= 0.005f) return;
		GlowFx.bar(pose, vc, p[0], p[1], p[2], d[0], d[1], d[2], len, rad, r, g, b, a * 0.5f, 0.6f, 12);
		GlowFx.bar(pose, vc, p[0], p[1], p[2], d[0], d[1], d[2], len, rad * 0.62f, Math.min(1f, r + 0.15f), Math.min(1f, g + 0.15f), Math.min(1f, b + 0.15f), a * 0.8f, 0.75f, 12);
		GlowFx.bar(pose, vc, p[0], p[1], p[2], d[0], d[1], d[2], len, rad * 0.25f, 1f, 1f, 1f, a * 0.95f, 0.9f, 8);
	}

	private static void ringN(PoseStack.Pose pose, VertexConsumer vc, float[] c, float[] n, float rad, float w, float r, float g, float b, float a) {
		if (rad <= 0.05f) return;
		float[][] bs = basis(n);
		int seg = Math.max(24, Math.min(72, (int) (rad * 2)));
		for (int i = 0; i < seg; i++) {
			double a0 = i * Math.PI * 2 / seg, a1 = (i + 1) * Math.PI * 2 / seg;
			float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0), c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
			float ri = Math.max(0f, rad - w), ro = rad + w;
			float[] q0 = add(c, bs[0], c0 * ri, bs[1], s0 * ri), q1 = add(c, bs[0], c1 * ri, bs[1], s1 * ri);
			float[] q2 = add(c, bs[0], c1 * ro, bs[1], s1 * ro), q3 = add(c, bs[0], c0 * ro, bs[1], s0 * ro);
			GlowFx.quad(pose, vc, q0, q1, q2, q3, r, g, b, a, a);
			GlowFx.quad(pose, vc, q1, q0, q3, q2, r, g, b, a, a);
		}
	}

	/** Toothed wheel: rim, teeth, spokes and a hub, turning by {@code spin} radians. */
	private static void gear(PoseStack.Pose pose, VertexConsumer vc, float[] c, float[] n, float rad, int teeth, float spin, float r, float g, float b, float a) {
		if (rad <= 0.2f || teeth < 3) return;
		float[][] bs = basis(n);
		ringN(pose, vc, c, n, rad * 0.86f, rad * 0.07f, r, g, b, a);
		ringN(pose, vc, c, n, rad * 0.30f, rad * 0.05f, r, g, b, a * 0.9f);
		for (int i = 0; i < teeth; i++) {
			double a0 = spin + i * Math.PI * 2 / teeth, half = Math.PI / teeth * 0.5;
			float ri = rad * 0.86f, ro = rad * 1.08f;
			float[] q0 = add(c, bs[0], (float) Math.cos(a0 - half) * ri, bs[1], (float) Math.sin(a0 - half) * ri);
			float[] q1 = add(c, bs[0], (float) Math.cos(a0 + half) * ri, bs[1], (float) Math.sin(a0 + half) * ri);
			float[] q2 = add(c, bs[0], (float) Math.cos(a0 + half * 0.7) * ro, bs[1], (float) Math.sin(a0 + half * 0.7) * ro);
			float[] q3 = add(c, bs[0], (float) Math.cos(a0 - half * 0.7) * ro, bs[1], (float) Math.sin(a0 - half * 0.7) * ro);
			GlowFx.quad(pose, vc, q0, q1, q2, q3, r, g, b, a, a);
			GlowFx.quad(pose, vc, q1, q0, q3, q2, r, g, b, a, a);
		}
		for (int i = 0; i < 6; i++) {
			double a0 = spin + i * Math.PI / 3;
			float dx = (float) Math.cos(a0), dy = (float) Math.sin(a0);
			float[] dir = {bs[0][0] * dx + bs[1][0] * dy, bs[0][1] * dx + bs[1][1] * dy, bs[0][2] * dx + bs[1][2] * dy};
			GlowFx.bar(pose, vc, c[0] + dir[0] * rad * 0.3f, c[1] + dir[1] * rad * 0.3f, c[2] + dir[2] * rad * 0.3f, dir[0], dir[1], dir[2], rad * 0.56f, rad * 0.035f, r, g, b, a, 1f, 4);
		}
	}

	private static void discN(PoseStack.Pose pose, VertexConsumer vc, float[] c, float[] n, float rad, float r, float g, float b, float a) {
		if (rad <= 0.05f) return;
		float[][] bs = basis(n);
		int seg = 32;
		for (int i = 0; i < seg; i++) {
			double a0 = i * Math.PI * 2 / seg, a1 = (i + 1) * Math.PI * 2 / seg;
			float[] q1 = add(c, bs[0], (float) Math.cos(a0) * rad, bs[1], (float) Math.sin(a0) * rad);
			float[] q2 = add(c, bs[0], (float) Math.cos(a1) * rad, bs[1], (float) Math.sin(a1) * rad);
			GlowFx.v(pose, vc, c, r, g, b, a);
			GlowFx.v(pose, vc, c, r, g, b, a);
			GlowFx.v(pose, vc, q2, r, g, b, 0f);
			GlowFx.v(pose, vc, q1, r, g, b, 0f);
		}
	}

	private static void domeN(PoseStack.Pose pose, VertexConsumer vc, float[] c, float[] n, float rad, float r, float g, float b, float a) {
		if (rad <= 0.1f) return;
		float[][] bs = basis(n);
		int rings = 8, seg = 22;
		for (int j = 0; j < rings; j++) {
			double e0 = j * Math.PI / 2 / rings, e1 = (j + 1) * Math.PI / 2 / rings;
			float h0 = (float) Math.sin(e0) * rad, h1 = (float) Math.sin(e1) * rad, r0 = (float) Math.cos(e0) * rad, r1 = (float) Math.cos(e1) * rad;
			for (int i = 0; i < seg; i++) {
				double a0 = i * Math.PI * 2 / seg, a1 = (i + 1) * Math.PI * 2 / seg;
				float[] q0 = pt(c, bs, n, a0, r0, h0), q1 = pt(c, bs, n, a1, r0, h0), q2 = pt(c, bs, n, a1, r1, h1), q3 = pt(c, bs, n, a0, r1, h1);
				GlowFx.quad(pose, vc, q0, q1, q2, q3, r, g, b, a, a * 0.55f);
				GlowFx.quad(pose, vc, q1, q0, q3, q2, r, g, b, a, a * 0.55f);
			}
		}
	}

	private static float[] pt(float[] c, float[][] bs, float[] n, double ang, float rr, float h) {
		float[] q = add(c, bs[0], (float) Math.cos(ang) * rr, bs[1], (float) Math.sin(ang) * rr);
		return new float[]{q[0] + n[0] * h, q[1] + n[1] * h, q[2] + n[2] * h};
	}

	private static void helix(PoseStack.Pose pose, VertexConsumer vc, float[] p, float[] d, float len, float rad, int strands, float turns, float t, float r, float g, float b, float a) {
		if (len <= 0.1f) return;
		float[][] bs = basis(d);
		int steps = Math.min(48, 8 + (int) (len / 2));
		for (int k = 0; k < Math.max(1, strands); k++) {
			float[] prev = null;
			for (int i = 0; i <= steps; i++) {
				float along = len * i / steps;
				double ang = along / len * turns * Math.PI * 2 - t * 0.5 + k * Math.PI * 2 / Math.max(1, strands);
				float[] q = add(new float[]{p[0] + d[0] * along, p[1] + d[1] * along, p[2] + d[2] * along}, bs[0], (float) Math.cos(ang) * rad, bs[1], (float) Math.sin(ang) * rad);
				if (prev != null) segment(pose, vc, prev, q, Math.max(0.12f, rad * 0.07f), r, g, b, a);
				prev = q;
			}
		}
	}

	private static void segment(PoseStack.Pose pose, VertexConsumer vc, float[] a0, float[] a1, float w, float r, float g, float b, float al) {
		float[] dd = {a1[0] - a0[0], a1[1] - a0[1], a1[2] - a0[2]};
		float l = (float) Math.sqrt(dd[0] * dd[0] + dd[1] * dd[1] + dd[2] * dd[2]);
		if (l < 1e-3f) return;
		dd[0] /= l;
		dd[1] /= l;
		dd[2] /= l;
		GlowFx.bar(pose, vc, a0[0], a0[1], a0[2], dd[0], dd[1], dd[2], l, w, r, g, b, al * 0.6f, 1f, 5);
		GlowFx.bar(pose, vc, a0[0], a0[1], a0[2], dd[0], dd[1], dd[2], l, w * 0.4f, 1f, 1f, 1f, al, 1f, 4);
	}

	private static void arc(PoseStack.Pose pose, VertexConsumer vc, float[] c, float[] n, float rad, float thick, float a0, float a1, float sweep, float r, float g, float b, float a) {
		if (rad <= 0.1f) return;
		float[][] bs = basis(n);
		int N = 30;
		double start = Math.toRadians(a0), end = Math.toRadians(a0 + (a1 - a0) * sweep);
		for (int layer = 0; layer < 2; layer++) {
			float k = layer == 0 ? 1f : 0.4f;
			float cr = layer == 0 ? r : 1f, cg = layer == 0 ? g : 1f, cb = layer == 0 ? b : 1f, ca = layer == 0 ? a * 0.75f : a;
			for (int i = 0; i < N; i++) {
				float f0 = i / (float) N, f1 = (i + 1) / (float) N;
				double an0 = start + (end - start) * f0, an1 = start + (end - start) * f1;
				float w0 = thick * k * (float) Math.pow(Math.sin(Math.PI * f0), 0.6), w1 = thick * k * (float) Math.pow(Math.sin(Math.PI * f1), 0.6);
				float[] q0 = add(c, bs[0], (float) Math.cos(an0) * (rad - w0), bs[1], (float) Math.sin(an0) * (rad - w0));
				float[] q1 = add(c, bs[0], (float) Math.cos(an1) * (rad - w1), bs[1], (float) Math.sin(an1) * (rad - w1));
				float[] q2 = add(c, bs[0], (float) Math.cos(an1) * rad, bs[1], (float) Math.sin(an1) * rad);
				float[] q3 = add(c, bs[0], (float) Math.cos(an0) * rad, bs[1], (float) Math.sin(an0) * rad);
				GlowFx.quad(pose, vc, q0, q1, q2, q3, cr, cg, cb, ca, ca);
				GlowFx.quad(pose, vc, q1, q0, q3, q2, cr, cg, cb, ca, ca);
			}
		}
	}

	private static void cone(PoseStack.Pose pose, VertexConsumer vc, float[] p, float[] d, float len, float rad, float r, float g, float b, float a) {
		if (len <= 0.05f) return;
		float[][] bs = basis(d);
		float[] tip = {p[0] + d[0] * len, p[1] + d[1] * len, p[2] + d[2] * len};
		int seg = 14;
		for (int i = 0; i < seg; i++) {
			double a0 = i * Math.PI * 2 / seg, a1 = (i + 1) * Math.PI * 2 / seg;
			float[] q0 = add(p, bs[0], (float) Math.cos(a0) * rad, bs[1], (float) Math.sin(a0) * rad);
			float[] q1 = add(p, bs[0], (float) Math.cos(a1) * rad, bs[1], (float) Math.sin(a1) * rad);
			GlowFx.quad(pose, vc, q0, q1, tip, tip, r, g, b, a * 0.45f, a);
			GlowFx.quad(pose, vc, q1, q0, tip, tip, r, g, b, a * 0.45f, a);
		}
	}

	private static void sword(PoseStack.Pose pose, VertexConsumer vc, float[] p, float[] d, float len, float er, float eg, float eb, float a) {
		if (len <= 0.05f) return;
		float[][] bs = basis(d);
		float w = Math.max(0.05f, len * 0.05f);
		GlowFx.bar(pose, vc, p[0], p[1], p[2], d[0], d[1], d[2], len, w, 0.07f, 0.05f, 0.1f, 1f, 1f, 4);
		GlowFx.bar(pose, vc, p[0], p[1], p[2], d[0], d[1], d[2], len, w * 1.5f, er, eg, eb, a * 0.55f, 0.6f, 4);
		float gl = len * 0.28f;
		GlowFx.bar(pose, vc, p[0] - bs[0][0] * gl * 0.5f, p[1] - bs[0][1] * gl * 0.5f, p[2] - bs[0][2] * gl * 0.5f, bs[0][0], bs[0][1], bs[0][2], gl, w * 1.2f, 0.25f, 0.05f, 0.3f, 1f, 1f, 5);
		GlowFx.bar(pose, vc, p[0], p[1], p[2], -d[0], -d[1], -d[2], len * 0.22f, w * 1.1f, 0.1f, 0.06f, 0.12f, 1f, 1f, 5);
	}

	private static void burst(PoseStack.Pose pose, VertexConsumer vc, float[] p, int count, float len, float w, int seed, float r, float g, float b, float a) {
		for (int i = 0; i < count; i++) {
			float[] d = {hash(seed + i * 3), hash(seed + i * 3 + 1), hash(seed + i * 3 + 2)};
			norm(d);
			float l = len * (0.5f + 0.5f * Math.abs(hash(seed + i * 5)));
			GlowFx.bar(pose, vc, p[0] + d[0] * len * 0.15f, p[1] + d[1] * len * 0.15f, p[2] + d[2] * len * 0.15f, d[0], d[1], d[2], l, w, r, g, b, a, 0.1f, 5);
		}
	}

	private static void scatter(PoseStack.Pose pose, VertexConsumer vc, float[] p, float[] d, int count, float spread, float size, float drift, int seed, float r, float g, float b, float a) {
		for (int i = 0; i < count; i++) {
			float[] v = {hash(seed + i * 3), hash(seed + i * 3 + 1), hash(seed + i * 3 + 2)};
			float k = 0.6f + 0.4f * Math.abs(hash(seed + i * 11));
			float cx = p[0] + v[0] * spread + d[0] * drift * (0.5f + k), cy = p[1] + v[1] * spread + d[1] * drift * (0.5f + k), cz = p[2] + v[2] * spread + d[2] * drift * (0.5f + k);
			float s = size * (0.5f + 0.5f * Math.abs(hash(seed + i * 13)));
			cube(pose, vc, cx, cy, cz, s, r * k, g * k, b * k, a);
		}
	}

	private static void cube(PoseStack.Pose pose, VertexConsumer vc, float x, float y, float z, float s, float r, float g, float b, float a) {
		float[][] c = new float[8][];
		for (int i = 0; i < 8; i++) c[i] = new float[]{x + ((i & 1) == 0 ? -s : s), y + ((i & 2) == 0 ? -s : s), z + ((i & 4) == 0 ? -s : s)};
		int[][] f = {{0, 1, 3, 2}, {4, 6, 7, 5}, {0, 4, 5, 1}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 5, 7, 3}};
		for (int[] q : f) GlowFx.quad(pose, vc, c[q[0]], c[q[1]], c[q[2]], c[q[3]], r, g, b, a, a);
	}

	private static void bolt(PoseStack.Pose pose, VertexConsumer vc, float[] p, float[] d, float len, float jag, int seed, float r, float g, float b, float a) {
		if (len <= 0.1f) return;
		float[][] bs = basis(d);
		int segs = 14;
		float[] prev = p;
		float wd = Math.max(0.12f, len * 0.006f);
		for (int i = 1; i <= segs; i++) {
			float along = len * i / segs;
			float ox = hash(seed * 31 + i * 2) * jag, oy = hash(seed * 31 + i * 2 + 1) * jag;
			if (i == segs) {
				ox *= 0.4f;
				oy *= 0.4f;
			}
			float[] q = add(new float[]{p[0] + d[0] * along, p[1] + d[1] * along, p[2] + d[2] * along}, bs[0], ox, bs[1], oy);
			segment(pose, vc, prev, q, wd, r, g, b, a);
			prev = q;
		}
	}

	private static void funnel(PoseStack.Pose pose, VertexConsumer vc, float[] p, float height, float top, float bottom, int rings, float t, float r, float g, float b, float a) {
		if (height <= 0.1f) return;
		int n = Math.max(3, rings);
		for (int k = 0; k < n; k++) {
			float h = (k + 0.5f) / n;
			float rad = bottom + (top - bottom) * (float) Math.pow(h, 1.35);
			ringN(pose, vc, new float[]{p[0], p[1] + height * h, p[2]}, new float[]{0, 1, 0}, rad, Math.max(0.2f, rad * 0.06f), r, g, b, a * (0.5f + 0.5f * h));
		}
		for (int s = 0; s < 3; s++) {
			float[] prev = null;
			for (int i = 0; i <= 28; i++) {
				float h = i / 28f;
				float rad = bottom + (top - bottom) * (float) Math.pow(h, 1.35);
				double ang = h * 7 + t * 0.35 + s * 2.094;
				float[] q = {p[0] + (float) Math.cos(ang) * rad, p[1] + height * h, p[2] + (float) Math.sin(ang) * rad};
				if (prev != null) segment(pose, vc, prev, q, Math.max(0.2f, top * 0.03f), r, g, b, a);
				prev = q;
			}
		}
	}

	private static void cracks(PoseStack.Pose pose, VertexConsumer vc, float[] p, int count, float radius, float w, int seed, float r, float g, float b, float a) {
		for (int i = 0; i < count; i++) {
			double ang = (i + 0.5 * hash(seed + i)) * Math.PI * 2 / count;
			float[] prev = {p[0], p[1] + 0.06f, p[2]};
			float len = radius * (0.5f + 0.5f * Math.abs(hash(seed + i * 7)));
			for (int k = 1; k <= 8; k++) {
				double an = ang + hash(seed + i * 19 + k) * 0.18;
				float dd = len * k / 8f;
				float[] q = {p[0] + (float) Math.cos(an) * dd, p[1] + 0.06f, p[2] + (float) Math.sin(an) * dd};
				segment(pose, vc, prev, q, Math.max(0.08f, w * (1f - k / 10f)), r, g, b, a);
				prev = q;
			}
		}
	}
}
