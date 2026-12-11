package com.grailtrial.client;

import com.grailtrial.client.ui.Gfx;
import com.grailtrial.net.Net;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.Random;

/** Screen effects driven by the server: camera shake, white-outs, charge tint and cinematic bars. */
public final class ClientFx {
	private ClientFx() {}

	private static final Random RNG = new Random();

	private static long shakeEnd = 0, shakeStart = 0;
	private static double shakeAmp = 0;
	private static float lastYaw = 0, lastPitch = 0;

	private static long flashEnd = 0, flashStart = 0;
	private static int flashRgb = 0xFFFFFF;

	private static long tintEnd = 0, tintStart = 0;
	private static int tintRgb = 0xFFFFFF;

	private static long barsEnd = 0, barsStart = 0;
	private static long impEnd = 0, impStart = 0, strEnd = 0, strStart = 0, ringEnd = 0, ringStart = 0;
	private static int impRgb = 0xFFFFFF, strRgb = 0xFFFFFF, ringRgb = 0xFFFFFF;

	public static void receive(Net.FxS2C p) {
		long now = System.currentTimeMillis();
		long dur = Math.max(1, p.ticks()) * 50L;
		switch (p.kind()) {
			case Net.FX_SHAKE -> {
				double amp = p.arg() / 100.0;
				if (now > shakeEnd || amp >= currentShake(now)) {
					shakeAmp = amp;
					shakeStart = now;
					shakeEnd = now + dur;
				}
			}
			case Net.FX_FLASH -> {
				flashRgb = p.arg();
				flashStart = now;
				flashEnd = now + dur * 2;
			}
			case Net.FX_TINT -> {
				tintRgb = p.arg();
				tintStart = now;
				tintEnd = now + dur;
			}
			case Net.FX_BARS -> {
				barsStart = now;
				barsEnd = now + dur;
			}
			case Net.FX_IMPACT -> {
				impRgb = p.arg();
				impStart = now;
				impEnd = now + 7 * 50L;
			}
			case Net.FX_STREAKS -> {
				strRgb = p.arg();
				strStart = now;
				strEnd = now + dur;
			}
			case Net.FX_RING -> {
				ringRgb = p.arg();
				ringStart = now;
				ringEnd = now + dur;
			}
			default -> {
			}
		}
	}

	private static double currentShake(long now) {
		if (now >= shakeEnd) return 0;
		double t = (now - shakeStart) / (double) Math.max(1, shakeEnd - shakeStart);
		return shakeAmp * (1.0 - t) * (1.0 - t);
	}

	/** Called once per client tick: apply a small random rotation, and undo last tick's so nothing drifts. */
	public static void tick(Minecraft mc) {
		if (mc.player == null) return;
		mc.player.setYRot(mc.player.getYRot() - lastYaw);
		mc.player.setXRot(mc.player.getXRot() - lastPitch);
		lastYaw = 0;
		lastPitch = 0;
		double amp = currentShake(System.currentTimeMillis());
		if (amp > 0.01) {
			lastYaw = (float) ((RNG.nextDouble() - 0.5) * 2 * amp * 2.2);
			lastPitch = (float) ((RNG.nextDouble() - 0.5) * 2 * amp * 1.6);
			mc.player.setYRot(mc.player.getYRot() + lastYaw);
			mc.player.setXRot(mc.player.getXRot() + lastPitch);
		}
	}

	public static void reset() {
		shakeEnd = flashEnd = tintEnd = barsEnd = impEnd = strEnd = ringEnd = 0;
		lastYaw = lastPitch = 0;
	}

	/** HUD overlay: tint edges, cinematic bars, then the full-screen flash on top. */
	public static void extract(GuiGraphicsExtractor g, DeltaTracker tracker) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return;
		int w = mc.getWindow().getGuiScaledWidth();
		int h = mc.getWindow().getGuiScaledHeight();
		long now = System.currentTimeMillis();

		if (now < tintEnd) {
			float t = (now - tintStart) / (float) Math.max(1, tintEnd - tintStart);
			float a = Gfx.clamp01(t < 0.3f ? t / 0.3f : 1f - (t - 0.3f) / 0.7f * 0.4f);
			int edge = Gfx.argb((int) (95 * a), tintRgb);
			g.fillGradient(0, 0, w, h / 3, edge, 0x00000000);
			g.fillGradient(0, h * 2 / 3, w, h, 0x00000000, edge);
			int side = Gfx.argb((int) (60 * a), tintRgb);
			for (int i = 0; i < 6; i++) {
				int sw = (6 - i) * 4;
				g.fill(0, 0, sw, h, Gfx.argb((int) (14 * a), tintRgb));
				g.fill(w - sw, 0, w, h, Gfx.argb((int) (14 * a), tintRgb));
			}
		}

		if (now < barsEnd) {
			float total = Math.max(1, barsEnd - barsStart);
			float t = (now - barsStart) / total;
			float in = Gfx.ease(Math.min(1f, (now - barsStart) / 350f));
			float out = Gfx.clamp01((barsEnd - now) / 450f);
			float k = Math.min(in, out);
			int bar = (int) (h * 0.11f * k);
			g.fill(0, 0, w, bar, 0xFF000000);
			g.fill(0, h - bar, w, h, 0xFF000000);
		}

		if (now < strEnd) {
			float t = (now - strStart) / (float) Math.max(1, strEnd - strStart);
			rays(g, w, h, strRgb, (1f - t) * 0.6f, 0.62f + 0.15f * t, 56, now);
		}

		if (now < ringEnd) {
			float t = (now - ringStart) / (float) Math.max(1, ringEnd - ringStart);
			float rad = (float) Math.hypot(w, h) * 0.6f * Gfx.ease(t);
			for (int k = 0; k < 3; k++) {
				float r = rad - k * h * 0.06f;
				if (r < 4) continue;
				int a = (int) (200 * (1f - t) * (1f - k * 0.3f));
				for (int i = 0; i < 120; i++) {
					double an = i * Math.PI * 2 / 120;
					int x = (int) (w / 2 + Math.cos(an) * r), y = (int) (h / 2 + Math.sin(an) * r * 0.75);
					int sz = 3 - k;
					g.fill(x - sz, y - sz, x + sz, y + sz, Gfx.argb(a, k == 0 ? 0xFFFFFF : ringRgb));
				}
			}
		}

		if (now < impEnd) {
			int frame = (int) ((now - impStart) / 50L);
			boolean dark = frame % 2 == 0;
			// edge-only impact frame: the middle of the screen always stays visible
			int bw = (int) (h * 0.10f), bh = (int) (h * 0.10f);
			int col = dark ? 0xB0000000 : Gfx.argb(170, 0xFFFFFF);
			g.fill(0, 0, w, bh, col);
			g.fill(0, h - bh, w, h, col);
			g.fill(0, bh, bw, h - bh, col);
			g.fill(w - bw, bh, w, h - bh, col);
			rays(g, w, h, dark ? 0xFFFFFF : impRgb, 0.7f, 0.66f, 64, impStart / 50L * 7 + frame);
		}

		if (now < flashEnd) {
			float t = (now - flashStart) / (float) Math.max(1, flashEnd - flashStart);
			float a = (1f - t);
			a = a * a;
			g.fill(0, 0, w, h, Gfx.argb((int) (70 * a), flashRgb));
		}
	}

	/** Radial speed lines, built from small squares along rays so only fill() is needed. */
	private static void rays(GuiGraphicsExtractor g, int w, int h, int rgb, float alpha, float inner, int count, long seed) {
		Random r = new Random(seed);
		int cx = w / 2, cy = h / 2;
		float max = (float) Math.hypot(w, h) * 0.55f;
		for (int i = 0; i < count; i++) {
			double an = (i + r.nextFloat() * 0.8) * Math.PI * 2 / count;
			float from = max * (inner + r.nextFloat() * 0.3f);
			float to = max * (0.75f + r.nextFloat() * 0.4f);
			double cos = Math.cos(an), sin = Math.sin(an);
			for (float d = from; d < to; d += 5) {
				float k = (d - from) / (to - from);
				int sz = 1 + (int) (k * 3);
				int a = (int) (190 * alpha * (0.35f + 0.65f * k));
				int x = (int) (cx + cos * d), y = (int) (cy + sin * d);
				g.fill(x - sz, y - sz, x + sz, y + sz, Gfx.argb(a, rgb));
			}
		}
	}
}
