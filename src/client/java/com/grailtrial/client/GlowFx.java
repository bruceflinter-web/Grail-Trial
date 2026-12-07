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

	public static void register() {
		LevelRenderEvents.COLLECT_SUBMITS.register(ctx -> draw(ctx.submitNodeCollector(), ctx.poseStack()));
	}

	public static void start(Net.GlowS2C p) {
		Minecraft.getInstance().execute(() -> ACTIVE.add(new Inst(p.kind(),
				new Vec3(p.x8() / 8.0, p.y8() / 8.0, p.z8() / 8.0), (float) Math.toRadians(p.yawDeg()), System.nanoTime(), p.ticks())));
	}

	public static void reset() {
		ACTIVE.clear();
	}

	private static void draw(net.minecraft.client.renderer.SubmitNodeCollector sub, PoseStack ps) {
		if (ACTIVE.isEmpty()) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) return;
		Vec3 cam = camPos;
		if (cam == null) return;
		long now = System.nanoTime();
		ACTIVE.removeIf(i -> (now - i.startNs()) / 50_000_000.0 > i.ticks());
		for (Inst in : ACTIVE) {
			float t = (now - in.startNs()) / 50_000_000f; // ticks since start
			ps.pushPose();
			ps.translate(in.pos().x - cam.x, in.pos().y - cam.y, in.pos().z - cam.z);
			final float tt = t, yaw = in.yaw();
			if (in.kind() == 1) sub.submitCustomGeometry(ps, RenderTypes.lightning(), (pose, vc) -> morgan(pose, vc, tt, yaw));
			else if (in.kind() == 2) sub.submitCustomGeometry(ps, RenderTypes.lightning(), (pose, vc) -> blastDome(pose, vc, tt));
			ps.popPose();
		}
	}

	/* ---------------- Excalibur Morgan ---------------- */

	private static final float HANDS = 2.9f, SWING = 26f;

	/** The blade of energy rising from her hands, then the beam after the cut. */
	private static void morgan(PoseStack.Pose pose, VertexConsumer vc, float t, float yaw) {
		float pulse = 0.92f + 0.08f * (float) Math.sin(t * 1.9f);
		float rise = smooth(t / 14f);
		float cut = smooth((t - SWING) / 5f);
		float blade = rise * (1f - cut);
		if (blade > 0.01f) {
			float H = 80f * blade, w = Math.min(1f, t / 6f);
			tube(pose, vc, 0, HANDS, 0, HANDS + H, 3.8f * w * pulse, 0.35f, 0.0f, 0.55f, 0.40f, 0.5f);
			tube(pose, vc, 0, HANDS, 0, HANDS + H, 2.5f * w * pulse, 1.0f, 0.02f, 0.08f, 0.65f, 0.6f);
			tube(pose, vc, 0, HANDS, 0, HANDS + H, 1.3f * w, 1.0f, 0.4f, 0.3f, 0.65f, 0.7f);
			tube(pose, vc, 0, HANDS, 0, HANDS + H, 0.5f * w, 1f, 0.95f, 0.9f, 0.95f, 0.95f);
			for (int k = 0; k < 5; k++) {
				float u = ((t * 0.04f + k * 0.2f) % 1f);
				ring(pose, vc, HANDS + 4f + u * H * 0.8f, 5f + u * 5f, 0.5f, k % 2 == 0 ? 1f : 0.7f, k % 2 == 0 ? 1f : 0.4f, 1f, 0.7f * (1f - u) * blade);
			}
			disc(pose, vc, 0.12f, 0, 11f * w, 1f, 0.1f, 0.2f, 0.45f);
		}
		if (cut > 0f) {
			float fade = 1f - smooth((t - SWING - 40f) / 18f);
			if (fade <= 0.01f) return;
			float s = (float) Math.sin(yaw), c = (float) Math.cos(yaw);
			float len = 110f * cut;
			float th = 1f + 0.12f * (float) Math.sin(t * 2.3f);
			beam(pose, vc, 1.6f, -s, c, len, 7f * th, 0.35f, 0.0f, 0.5f, 0.45f * fade);
			beam(pose, vc, 1.6f, -s, c, len, 4.6f * th, 1f, 0.03f, 0.1f, 0.65f * fade);
			beam(pose, vc, 1.6f, -s, c, len, 2.3f, 1f, 0.45f, 0.35f, 0.65f * fade);
			beam(pose, vc, 1.6f, -s, c, len, 1.0f, 1f, 1f, 0.95f, 0.95f * fade);
			float u = smooth((t - SWING) / 20f);
			ring(pose, vc, 1.6f, 3f + 18f * u, 0.7f, 1f, 0.9f, 0.9f, 0.7f * (1f - u));
		}
	}

	/** The far blast: a fire dome and expanding rings where the beam lands. */
	private static void blastDome(PoseStack.Pose pose, VertexConsumer vc, float t) {
		float fade = 1f - smooth((t - 40f) / 45f);
		if (fade <= 0.01f) return;
		float d = smooth(t / 16f);
		dome(pose, vc, 45f * d, 1f, 0.45f, 0.1f, 0.5f * fade);
		dome(pose, vc, 30f * d, 1f, 0.85f, 0.4f, 0.55f * fade);
		dome(pose, vc, 16f * d, 1f, 1f, 0.9f, 0.7f * fade);
		disc(pose, vc, 0.3f, 0, 60f * d, 1f, 0.3f, 0.1f, 0.5f * fade);
		for (int k = 0; k < 3; k++) {
			float u = smooth((t - k * 5f) / 24f);
			if (u > 0f && u < 1f) ring(pose, vc, 1.2f + k, 10f + 70f * u, 1.2f, 1f, 0.8f, 0.7f, 0.8f * (1f - u) * fade);
		}
	}

	private static float smooth(float x) {
		x = Math.max(0f, Math.min(1f, x));
		return x * x * (3f - 2f * x);
	}

	private static final int SEG = 20;

	private static void quad(PoseStack.Pose p, VertexConsumer vc, float[] a, float[] b, float[] c, float[] d,
	                         float r, float g, float bl, float a0, float a1) {
		v(p, vc, a, r, g, bl, a0);
		v(p, vc, b, r, g, bl, a0);
		v(p, vc, c, r, g, bl, a1);
		v(p, vc, d, r, g, bl, a1);
	}

	private static void v(PoseStack.Pose p, VertexConsumer vc, float[] q, float r, float g, float b, float a) {
		vc.addVertex(p, q[0], q[1], q[2]).setColor(r, g, b, a);
	}

	/** Open vertical tube, alpha fading from alpha at the bottom to alpha*topFade at the top. */
	private static void tube(PoseStack.Pose p, VertexConsumer vc, float cx, float y0, float cz, float y1, float rad,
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

	private static void disc(PoseStack.Pose p, VertexConsumer vc, float y, float cx, float rad, float r, float g, float b, float alpha) {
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
	private static void ring(PoseStack.Pose p, VertexConsumer vc, float y, float rad, float width, float r, float g, float b, float alpha) {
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
	private static void dome(PoseStack.Pose p, VertexConsumer vc, float rad, float r, float g, float b, float alpha) {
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
