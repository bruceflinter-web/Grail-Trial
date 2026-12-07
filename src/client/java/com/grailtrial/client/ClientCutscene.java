package com.grailtrial.client;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Client side of a finisher cutscene: forces third person, then flies the camera along the frames the server sent
 * (blended in and out of the normal camera so nothing jumps). The player's body is never moved.
 */
public final class ClientCutscene {
	private ClientCutscene() {}

	public record Sample(Vec3 pos, float yaw, float pitch, double alpha) {}

	private static float[] frames;
	private static int total, age;
	private static CameraType saved;

	public static void start(int ticks, List<Float> f) {
		if (f.size() < 6 || ticks <= 1) return;
		float[] a = new float[f.size()];
		for (int i = 0; i < a.length; i++) a[i] = f.get(i);
		Minecraft mc = Minecraft.getInstance();
		if (frames == null) saved = mc.options.getCameraType();
		mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
		frames = a;
		total = Math.min(ticks, a.length / 6);
		age = 0;
	}

	public static boolean active() {
		return frames != null;
	}

	public static void tick(Minecraft mc) {
		if (frames == null) return;
		age++;
		if (age >= total + 2 || mc.player == null) stop(mc);
	}

	public static void stop(Minecraft mc) {
		if (frames == null) return;
		frames = null;
		if (saved != null) mc.options.setCameraType(saved);
		saved = null;
	}

	public static void reset() {
		frames = null;
		saved = null;
	}

	private static double smooth(double u) {
		u = Math.max(0, Math.min(1, u));
		return u * u * (3 - 2 * u);
	}

	/** Camera for the current moment, or null when no cutscene is playing. */
	public static Sample sample(float partial) {
		if (frames == null) return null;
		double t = Math.max(0, Math.min(total - 1, age + partial - 1));
		int i = (int) Math.floor(t);
		int j = Math.min(total - 1, i + 1);
		double u = t - i;
		float[] f = frames;
		double px = f[i * 6] + (f[j * 6] - f[i * 6]) * u, py = f[i * 6 + 1] + (f[j * 6 + 1] - f[i * 6 + 1]) * u, pz = f[i * 6 + 2] + (f[j * 6 + 2] - f[i * 6 + 2]) * u;
		double lx = f[i * 6 + 3] + (f[j * 6 + 3] - f[i * 6 + 3]) * u, ly = f[i * 6 + 4] + (f[j * 6 + 4] - f[i * 6 + 4]) * u, lz = f[i * 6 + 5] + (f[j * 6 + 5] - f[i * 6 + 5]) * u;
		double dx = lx - px, dy = ly - py, dz = lz - pz;
		float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
		float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
		double now = age + partial;
		double a = Math.min(smooth(now / 8.0), smooth((total + 1 - now) / 8.0));
		return new Sample(new Vec3(px, py, pz), yaw, pitch, a);
	}
}
