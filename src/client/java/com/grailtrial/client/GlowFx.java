package com.grailtrial.client;

import com.grailtrial.net.Net;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Client-rendered glow geometry: our own additive meshes (columns, rings, domes, beams) submitted straight into the
 * level render, so they glow and layer instead of being vanilla display blocks. Currently: Excalibur Morgan.
 */
public final class GlowFx {
	private GlowFx() {}

	private record Inst(int kind, Vec3 pos, float yaw, long startNs, int ticks) {}

	public static Vec3 camPos;

	private static final List<Inst> ACTIVE = new ArrayList<>();

	private static long tickN, lastTickNs = System.nanoTime();

	/** Animation clock driven by game ticks (so pauses and slow frames cannot desync effects from the cutscene), smoothed between ticks. */
	static long clockNs() {
		return tickN * 50_000_000L + Math.min(50_000_000L, System.nanoTime() - lastTickNs);
	}

	public static void register() {
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (mc.level != null && !mc.isPaused()) {
				tickN++;
				lastTickNs = System.nanoTime();
			}
		});
		LevelRenderEvents.COLLECT_SUBMITS.register(ctx -> draw(ctx.submitNodeCollector(), ctx.poseStack()));
	}

	public static void start(Net.GlowS2C p) {
		Minecraft.getInstance().execute(() -> ACTIVE.add(new Inst(p.kind(),
				new Vec3(p.x8() / 8.0, p.y8() / 8.0, p.z8() / 8.0), (float) Math.toRadians(p.yawDeg()), clockNs(), p.ticks())));
	}

	public static void reset() {
		ACTIVE.clear();
		ScriptFx.reset();
	}

	private static void draw(net.minecraft.client.renderer.SubmitNodeCollector sub, PoseStack ps) {
		ScriptFx.draw(sub, ps, camPos);
		if (ACTIVE.isEmpty()) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) return;
		Vec3 cam = camPos;
		if (cam == null) return;
		long now = clockNs();
		ACTIVE.removeIf(i -> (now - i.startNs()) / 50_000_000.0 > i.ticks());
		for (Inst in : ACTIVE) {
			float t = (now - in.startNs()) / 50_000_000f / com.grailtrial.net.Net.TIME; // authored ticks since start
			ps.pushPose();
			ps.translate(in.pos().x - cam.x, in.pos().y - cam.y, in.pos().z - cam.z);
			final float tt = t, yaw = in.yaw();
			if (in.kind() == 1) sub.submitCustomGeometry(ps, RenderTypes.lightning(), (pose, vc) -> morgan(pose, vc, tt, yaw));
			else if (in.kind() == 3) sub.submitCustomGeometry(ps, RenderTypes.lightning(), (pose, vc) -> firePillar(pose, vc, tt, in.yaw() * 57.29578f));
			else if (in.kind() == 2) sub.submitCustomGeometry(ps, RenderTypes.lightning(), (pose, vc) -> blastDome(pose, vc, tt, in.yaw() * 57.29578f));
			ps.popPose();
		}
	}

	/* ---------------- Excalibur Morgan ---------------- */

	private static final float SWING = 26f, SWING_LEN = 9f;

	/** Sword drawn up, energy blade grows and spirals, the cut tips it over into the beam. */
	private static void morgan(PoseStack.Pose pose, VertexConsumer vc, float t, float yaw) {
		float fx = -(float) Math.sin(yaw), fz = (float) Math.cos(yaw);
		float raise = smooth(t / 10f);
		float cut = smooth((t - SWING) / SWING_LEN);
		// angle from vertical: 140deg (hanging forward/down) -> 0 (overhead) -> 92deg (forward, level)
		float theta = (float) Math.toRadians(140f * (1f - raise) + 92f * cut);
		float sx = (float) Math.sin(theta), cy = (float) Math.cos(theta);
		float dx = fx * sx, dy = cy, dz = fz * sx;
		float px = fx * 0.35f, py = 1.35f + 1.2f * raise - 0.45f * cut, pz = fz * 0.35f; // hands
		float pulse = 0.92f + 0.08f * (float) Math.sin(t * 1.9f);
		float fade = 1f - smooth((t - SWING - 52f) / 20f);
		if (fade <= 0.01f) return;

		// ---- the sword: person-sized greatsword, dark steel with a red edge
		float shake = t > 8f && t < SWING ? 0.03f * (float) Math.sin(t * 9f) : 0f;
		bar(pose, vc, px, py, pz, -dx, -dy, -dz, 0.5f, 0.07f, 0.10f, 0.06f, 0.12f, 1f, 1f, 6);       // grip
		bar(pose, vc, px + dx * 0.5f, py + dy * 0.5f, pz + dz * 0.5f, -fz, 0f, fx, 0.55f, 0.07f, 0.25f, 0.05f, 0.3f, 1f, 1f, 6);
		bar(pose, vc, px + dx * 0.5f, py + dy * 0.5f, pz + dz * 0.5f, fz, 0f, -fx, 0.55f, 0.07f, 0.25f, 0.05f, 0.3f, 1f, 1f, 6);   // guard
		bar(pose, vc, px + dx * 0.5f + shake, py + dy * 0.5f, pz + dz * 0.5f, dx, dy, dz, 2.0f, 0.15f, 0.06f, 0.04f, 0.1f, 1f, 1f, 4);       // blade
		bar(pose, vc, px + dx * 0.5f, py + dy * 0.5f, pz + dz * 0.5f, dx, dy, dz, 2.0f, 0.2f, 1f, 0.05f, 0.15f, 0.55f * fade, 0.6f, 4);       // red edge glow

		// ---- energy blade from the sword tip: starts at sword width, flares, then runs as a soft glowing column
		float tipx = px + dx * 2.5f, tipy = py + dy * 2.5f, tipz = pz + dz * 2.5f;
		float grow = smooth((t - 8f) / 16f);
		float len = 70f * grow + 120f * smooth((t - SWING) / 12f);   // ends at the last explosion (180 + margin)
		float w = Math.min(1f, (t - 8f) / 6f);
		if (w > 0f && len > 0.5f) {
			float flare = smooth((t - SWING) / 8f);
			float Rmax = (1.7f + 2.5f * flare) * w * (0.93f + 0.07f * (float) Math.sin(t * 2.3f));
			float flareLen = Math.min(len, 6f + 10f * flare);
			// layered glow: many faint shells from deep purple at the rim to a white-hot core
			final float[] fr = {1.0f, 0.84f, 0.70f, 0.57f, 0.45f, 0.34f, 0.24f, 0.15f, 0.07f};
			for (int i = 0; i < fr.length; i++) {
				float u = i / (float) (fr.length - 1);
				float cr = 0.45f + 0.55f * u, cg = 0.02f + 0.9f * u * u, cb = 0.9f - 0.35f * u + 0.4f * u * u * u;
				float al = (0.10f + 0.20f * u) * fade;
				float rad = Rmax * fr[i] * (1f + 0.04f * (float) Math.sin(t * 3f + i * 1.7f));
				// short flare from sword width, then the full column
				barT(pose, vc, tipx, tipy, tipz, dx, dy, dz, flareLen, Math.min(0.32f, rad), rad, cr, cg, cb, al, 1f, 10);
				barT(pose, vc, tipx + dx * flareLen, tipy + dy * flareLen, tipz + dz * flareLen, dx, dy, dz, len - flareLen, rad, rad * (0.8f + 0.2f * fr[i]), cr, cg, cb, al, 0.55f, 10);
			}
			// crackling strands around the blade, jittered so they read as lightning, not wires
			float ux0 = -dz, uz0 = dx;
			float ul0 = (float) Math.sqrt(ux0 * ux0 + uz0 * uz0);
			if (ul0 < 0.01f) { ux0 = 1; uz0 = 0; ul0 = 1; }
			final float ux = ux0 / ul0, uy = 0, uz = uz0 / ul0;
			final float vx = dy * uz, vy = dz * ux - dx * uz, vz = -dy * ux;
			int strands = 6;
			for (int k = 0; k < strands; k++) {
				float prevx = 0, prevy = 0, prevz = 0;
				int steps = Math.min(48, 8 + (int) (len / 3f));
				for (int i = 0; i <= steps; i++) {
					float along = len * i / steps;
					float ang = along * 0.38f - t * 0.6f + k * (6.2832f / strands);
					float jit = 0.35f * (float) Math.sin(along * 1.7f + t * 7f + k * 3f) + 0.25f * (float) Math.sin(along * 3.9f - t * 11f + k);
					float rad = Rmax * (0.95f + jit * 0.5f) + 0.3f;
					float cx = tipx + dx * along + (ux * (float) Math.cos(ang) + vx * (float) Math.sin(ang)) * rad;
					float cyv = tipy + dy * along + (uy * (float) Math.cos(ang) + vy * (float) Math.sin(ang)) * rad;
					float cz = tipz + dz * along + (uz * (float) Math.cos(ang) + vz * (float) Math.sin(ang)) * rad;
					if (i > 0) {
						float ex = cx - prevx, ey = cyv - prevy, ez = cz - prevz;
						float el = (float) Math.sqrt(ex * ex + ey * ey + ez * ez);
						if (el > 0.01f) bar(pose, vc, prevx, prevy, prevz, ex / el, ey / el, ez / el, el, 0.09f, k % 2 == 0 ? 1f : 0.85f, k % 2 == 0 ? 0.55f : 0.15f, 1f, 0.95f * fade, 0.9f, 4);
					}
					prevx = cx; prevy = cyv; prevz = cz;
				}
			}
			// sparks thrown off the column, new positions every couple of ticks
			int seed = (int) (t * 0.7f);
			for (int i = 0; i < 28; i++) {
				float h1 = hash(seed * 31 + i * 7), h2 = hash(seed * 17 + i * 13 + 5), h3 = hash(seed * 7 + i * 29 + 11);
				float along = h1 * len;
				float a2 = h2 * 6.2832f;
				float r2 = Rmax * (1.0f + 1.4f * h3);
				float spx = tipx + dx * along + (ux * (float) Math.cos(a2) + vx * (float) Math.sin(a2)) * r2;
				float spy = tipy + dy * along + (uy * (float) Math.cos(a2) + vy * (float) Math.sin(a2)) * r2;
				float spz = tipz + dz * along + (uz * (float) Math.cos(a2) + vz * (float) Math.sin(a2)) * r2;
				bar(pose, vc, spx, spy, spz, (ux * (float) Math.cos(a2) + vx * (float) Math.sin(a2)), (vy * (float) Math.sin(a2)), (uz * (float) Math.cos(a2) + vz * (float) Math.sin(a2)), 0.5f + 1.5f * h3, 0.05f, 1f, 0.8f, 0.9f, 0.9f * fade, 0.1f, 4);
			}
		}
		// ground flare under the caster
		disc(pose, vc, 0.12f, 0, 14f * Math.min(1f, t / 8f), 1f, 0.05f, 0.3f, 0.5f * fade);
		// shockwave rings off the swing
		float u = smooth((t - SWING) / 22f);
		if (u > 0f && u < 1f) ring(pose, vc, 1.4f, 3f + 26f * u, 0.9f, 1f, 0.8f, 1f, 0.8f * (1f - u));
	}

	/** Lumpy, boiling sphere of near-opaque plasma: radius wobbles with angle and time, hotter colour on the bulges. */
	static void blob(PoseStack.Pose p, VertexConsumer vc, float cy, float rad, float t, float seed,
	                 float r, float g, float b, float alpha, float lump) {
		if (rad <= 0.2f) return;
		final int LAT = 12, LON = 20;
		float[][] pts = new float[(LAT + 1) * (LON + 1)][4];
		for (int i = 0; i <= LAT; i++) {
			float th = (float) (Math.PI * i / LAT);
			for (int j = 0; j <= LON; j++) {
				float ph = (float) (Math.PI * 2 * j / LON);
				float n = (float) (Math.sin(th * 3 + ph * 2 + t * 0.35f + seed) * 0.5 + Math.sin(ph * 5 - t * 0.5f + seed * 2 + th * 2) * 0.3 + Math.sin(th * 7 + t * 0.7f) * 0.2);
				float rr = rad * (1f + lump * n);
				float[] q = pts[i * (LON + 1) + j];
				q[0] = (float) (Math.sin(th) * Math.cos(ph)) * rr;
				q[1] = cy + (float) Math.cos(th) * rr * 0.92f;
				q[2] = (float) (Math.sin(th) * Math.sin(ph)) * rr;
				q[3] = Math.max(0f, n);
			}
		}
		for (int i = 0; i < LAT; i++) {
			for (int j = 0; j < LON; j++) {
				float[] a = pts[i * (LON + 1) + j], bq = pts[i * (LON + 1) + j + 1], c = pts[(i + 1) * (LON + 1) + j + 1], d = pts[(i + 1) * (LON + 1) + j];
				for (float[] q : new float[][]{a, bq, c, d}) {
					float hot = q[3] * 0.5f;
					vc.addVertex(p, q[0], q[1], q[2]).setColor(Math.min(1f, r + hot * 0.3f), Math.min(1f, g + hot), Math.min(1f, b + hot * 0.4f), alpha);
				}
			}
		}
	}

	/** The far blasts: a solid boiling fireball and shock ring. Layers go inside-out so each shell sits over the last. */
	private static void blastDome(PoseStack.Pose pose, VertexConsumer vc, float t, float size) {
		float fade = 1f - smooth((t - 40f) / 44f);
		if (fade <= 0.01f) return;
		float d = smooth(t / 12f);
		float S = size * d;
		float B = S * 0.36f;                // solid fireball radius (about 0.8x the crater, which is size/2.2)
		float lift = B * 0.55f;
		blob(pose, vc, lift, B * 0.40f, t, 1.0f, 1f, 1f, 0.85f, 0.98f * fade, 0.10f);      // white-hot core
		blob(pose, vc, lift, B * 0.62f, t, 2.3f, 1f, 0.62f, 0.10f, 0.96f * fade, 0.14f);   // yellow-orange mass
		blob(pose, vc, lift, B * 0.84f, t, 3.7f, 1f, 0.28f, 0.04f, 0.94f * fade, 0.18f);   // orange body
		blob(pose, vc, lift * 1.04f, B * 1.0f, t, 5.1f, 0.75f, 0.06f, 0.02f, 0.88f * fade, 0.22f);   // dark red rind
		tube(pose, vc, 0, 0, 0, size * 1.1f * d, B * 0.3f, 1f, 0.2f, 0.05f, 0.92f * fade, 0.5f);
		disc(pose, vc, 0.3f, 0, B * 1.6f, 1f, 0.3f, 0.1f, 0.75f * fade);
		for (int k = 0; k < 3; k++) {
			float u = smooth((t - k * 5f) / 24f);
			if (u > 0f && u < 1f) ring(pose, vc, 1.2f + k, size * 0.4f + size * 2f * u, size * 0.05f + 0.8f, k == 1 ? 0.9f : 1f, 0.4f, k == 1 ? 1f : 0.7f, 0.9f * (1f - u) * fade);
		}
	}

	/** Column of fire rising from the final blast: stacked solid fire masses under a rolling cap. */
	private static void firePillar(PoseStack.Pose pose, VertexConsumer vc, float t, float size) {
		float fade = 1f - smooth((t - 60f) / 50f);
		if (fade <= 0.01f) return;
		float rise = smooth(t / 26f);
		float H = size * 4.5f * rise;
		float sway = 1f + 0.06f * (float) Math.sin(t * 0.7f);
		tube(pose, vc, 0, 0, 0, H, size * 0.22f, 1f, 0.9f, 0.6f, 0.98f * fade, 0.9f);
		tube(pose, vc, 0, 0, 0, H, size * 0.38f * sway, 1f, 0.5f, 0.08f, 0.95f * fade, 0.85f);
		tube(pose, vc, 0, 0, 0, H, size * 0.55f * sway, 0.85f, 0.12f, 0.03f, 0.88f * fade, 0.75f);
		float cap = smooth((t - 12f) / 22f);
		for (int k = 0; k < 4; k++) {
			float y = H * (0.45f + 0.16f * k);
			blob(pose, vc, y, size * (0.5f + 0.2f * k) * (0.4f + 0.6f * cap), t, 7f + k, 1f, 0.35f + 0.1f * k, 0.05f, 0.92f * fade, 0.2f);
		}
		blob(pose, vc, H * 0.95f, size * 1.1f * cap, t, 11f, 0.55f, 0.08f, 0.04f, 0.88f * fade * cap, 0.25f);
	}

	/** Tube along an arbitrary direction (dx,dy,dz unit); alpha fades to alpha*tailFade at the far end. */
	static void bar(PoseStack.Pose p, VertexConsumer vc, float ox, float oy, float oz, float dx, float dy, float dz,
	                        float len, float rad, float r, float g, float b, float alpha, float tailFade, int sides) {
		if (len <= 0.01f || rad <= 0.001f) return;
		float ux, uy, uz;
		if (Math.abs(dy) < 0.95f) { ux = -dz; uy = 0; uz = dx; } else { ux = 1; uy = 0; uz = 0; }
		float ul = (float) Math.sqrt(ux * ux + uy * uy + uz * uz);
		ux /= ul; uy /= ul; uz /= ul;
		float vx = dy * uz - dz * uy, vy = dz * ux - dx * uz, vz = dx * uy - dy * ux;
		for (int i = 0; i < sides; i++) {
			double a = i * Math.PI * 2 / sides, a2 = (i + 1) * Math.PI * 2 / sides;
			float c0 = (float) Math.cos(a), s0 = (float) Math.sin(a), c1 = (float) Math.cos(a2), s1 = (float) Math.sin(a2);
			float[] q0 = {ox + (ux * c0 + vx * s0) * rad, oy + (uy * c0 + vy * s0) * rad, oz + (uz * c0 + vz * s0) * rad};
			float[] q1 = {ox + (ux * c1 + vx * s1) * rad, oy + (uy * c1 + vy * s1) * rad, oz + (uz * c1 + vz * s1) * rad};
			float[] e0 = {q0[0] + dx * len, q0[1] + dy * len, q0[2] + dz * len};
			float[] e1 = {q1[0] + dx * len, q1[1] + dy * len, q1[2] + dz * len};
			quad(p, vc, q0, q1, e1, e0, r, g, b, alpha, alpha * tailFade);
			quad(p, vc, q1, q0, e0, e1, r, g, b, alpha, alpha * tailFade);
		}
	}

	static float hash(int n) {
		n = (n << 13) ^ n;
		return (1f - ((n * (n * n * 15731 + 789221) + 1376312589) & 0x7fffffff) / 1073741824f) * 0.5f + 0.5f;
	}

	/** Tapered tube: radius r0 at the start, r1 at the end. */
	static void barT(PoseStack.Pose p, VertexConsumer vc, float ox, float oy, float oz, float dx, float dy, float dz,
	                 float len, float r0, float r1, float r, float g, float b, float alpha, float tailFade, int sides) {
		if (len <= 0.01f || (r0 <= 0.001f && r1 <= 0.001f)) return;
		float ux, uy, uz;
		if (Math.abs(dy) < 0.95f) { ux = -dz; uy = 0; uz = dx; } else { ux = 1; uy = 0; uz = 0; }
		float ul = (float) Math.sqrt(ux * ux + uy * uy + uz * uz);
		ux /= ul; uy /= ul; uz /= ul;
		float vx = dy * uz - dz * uy, vy = dz * ux - dx * uz, vz = dx * uy - dy * ux;
		float ex = ox + dx * len, ey = oy + dy * len, ez = oz + dz * len;
		for (int i = 0; i < sides; i++) {
			double a = i * Math.PI * 2 / sides, a2 = (i + 1) * Math.PI * 2 / sides;
			float c0 = (float) Math.cos(a), s0 = (float) Math.sin(a), c1 = (float) Math.cos(a2), s1 = (float) Math.sin(a2);
			float[] q0 = {ox + (ux * c0 + vx * s0) * r0, oy + (uy * c0 + vy * s0) * r0, oz + (uz * c0 + vz * s0) * r0};
			float[] q1 = {ox + (ux * c1 + vx * s1) * r0, oy + (uy * c1 + vy * s1) * r0, oz + (uz * c1 + vz * s1) * r0};
			float[] e0 = {ex + (ux * c0 + vx * s0) * r1, ey + (uy * c0 + vy * s0) * r1, ez + (uz * c0 + vz * s0) * r1};
			float[] e1 = {ex + (ux * c1 + vx * s1) * r1, ey + (uy * c1 + vy * s1) * r1, ez + (uz * c1 + vz * s1) * r1};
			quad(p, vc, q0, q1, e1, e0, r, g, b, alpha, alpha * tailFade);
			quad(p, vc, q1, q0, e0, e1, r, g, b, alpha, alpha * tailFade);
		}
	}

	static float smooth(float x) {
		x = Math.max(0f, Math.min(1f, x));
		return x * x * (3f - 2f * x);
	}

	static final int SEG = 20;

	static void quad(PoseStack.Pose p, VertexConsumer vc, float[] a, float[] b, float[] c, float[] d,
	                         float r, float g, float bl, float a0, float a1) {
		v(p, vc, a, r, g, bl, a0);
		v(p, vc, b, r, g, bl, a0);
		v(p, vc, c, r, g, bl, a1);
		v(p, vc, d, r, g, bl, a1);
	}

	static void v(PoseStack.Pose p, VertexConsumer vc, float[] q, float r, float g, float b, float a) {
		vc.addVertex(p, q[0], q[1], q[2]).setColor(r, g, b, a);
	}

	/** Open vertical tube, alpha fading from alpha at the bottom to alpha*topFade at the top. */
	static void tube(PoseStack.Pose p, VertexConsumer vc, float cx, float y0, float cz, float y1, float rad,
	                         float r, float g, float b, float alpha, float topFade) {
		if (rad <= 0.01f || y1 <= y0) return;
		for (int i = 0; i < SEG; i++) {
			double a = i * Math.PI * 2 / SEG, a2 = (i + 1) * Math.PI * 2 / SEG;
			float x0 = cx + (float) Math.cos(a) * rad, z0 = cz + (float) Math.sin(a) * rad;
			float x1 = cx + (float) Math.cos(a2) * rad, z1 = cz + (float) Math.sin(a2) * rad;
			quad(p, vc, new float[]{x0, y0, z0}, new float[]{x1, y0, z1}, new float[]{x1, y1, z1}, new float[]{x0, y1, z0},
					r, g, b, alpha, alpha * topFade);
			// back faces too (no culling guarantee)
			quad(p, vc, new float[]{x1, y0, z1}, new float[]{x0, y0, z0}, new float[]{x0, y1, z0}, new float[]{x1, y1, z1},
					r, g, b, alpha, alpha * topFade);
		}
	}

	static void disc(PoseStack.Pose p, VertexConsumer vc, float y, float cx, float rad, float r, float g, float b, float alpha) {
		if (rad <= 0.1f) return;
		for (int i = 0; i < SEG; i++) {
			double a = i * Math.PI * 2 / SEG, a2 = (i + 1) * Math.PI * 2 / SEG;
			float[] c0 = {0, y, 0}, p1 = {(float) Math.cos(a) * rad, y, (float) Math.sin(a) * rad},
					p2 = {(float) Math.cos(a2) * rad, y, (float) Math.sin(a2) * rad};
			v(p, vc, c0, r, g, b, alpha);
			v(p, vc, c0, r, g, b, alpha);
			v(p, vc, p2, r, g, b, 0f);
			v(p, vc, p1, r, g, b, 0f);
		}
	}

	/** Flat annulus at height y. */
	static void ring(PoseStack.Pose p, VertexConsumer vc, float y, float rad, float width, float r, float g, float b, float alpha) {
		for (int i = 0; i < SEG * 2; i++) {
			double a = i * Math.PI / SEG, a2 = (i + 1) * Math.PI / SEG;
			float ci = (float) Math.cos(a), si = (float) Math.sin(a), cj = (float) Math.cos(a2), sj = (float) Math.sin(a2);
			float ro = rad + width, ri = rad - width;
			quad(p, vc, new float[]{ci * ri, y, si * ri}, new float[]{cj * ri, y, sj * ri},
					new float[]{cj * ro, y, sj * ro}, new float[]{ci * ro, y, si * ro}, r, g, b, alpha, alpha);
		}
	}

	/** Horizontal tube along (dx,dz) from the column outwards, at height y. */
	private static void beam(PoseStack.Pose p, VertexConsumer vc, float y, float dx, float dz, float len, float rad,
	                         float r, float g, float b, float alpha) {
		float px = -dz, pz = dx; // perpendicular
		for (int i = 0; i < 8; i++) {
			double a = i * Math.PI * 2 / 8, a2 = (i + 1) * Math.PI * 2 / 8;
			float o0 = (float) Math.cos(a) * rad, h0 = (float) Math.sin(a) * rad;
			float o1 = (float) Math.cos(a2) * rad, h1 = (float) Math.sin(a2) * rad;
			float[] s0 = {px * o0, y + h0, pz * o0}, s1 = {px * o1, y + h1, pz * o1};
			float[] e0 = {px * o0 + dx * len, y + h0, pz * o0 + dz * len}, e1 = {px * o1 + dx * len, y + h1, pz * o1 + dz * len};
			quad(p, vc, s0, s1, e1, e0, r, g, b, alpha, alpha * 0.4f);
		}
	}

	/** Hemisphere shell. */
	static void dome(PoseStack.Pose p, VertexConsumer vc, float rad, float r, float g, float b, float alpha) {
		int rings = 8;
		for (int j = 0; j < rings; j++) {
			double e0 = j * Math.PI / 2 / rings, e1 = (j + 1) * Math.PI / 2 / rings;
			float y0 = (float) Math.sin(e0) * rad, y1 = (float) Math.sin(e1) * rad;
			float r0 = (float) Math.cos(e0) * rad, r1 = (float) Math.cos(e1) * rad;
			for (int i = 0; i < SEG; i++) {
				double a = i * Math.PI * 2 / SEG, a2 = (i + 1) * Math.PI * 2 / SEG;
				quad(p, vc,
						new float[]{(float) Math.cos(a) * r0, y0, (float) Math.sin(a) * r0},
						new float[]{(float) Math.cos(a2) * r0, y0, (float) Math.sin(a2) * r0},
						new float[]{(float) Math.cos(a2) * r1, y1, (float) Math.sin(a2) * r1},
						new float[]{(float) Math.cos(a) * r1, y1, (float) Math.sin(a) * r1},
						r, g, b, alpha, alpha * 0.5f);
			}
		}
	}
}
