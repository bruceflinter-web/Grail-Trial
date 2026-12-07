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
		shakeEnd = flashEnd = tintEnd = barsEnd = 0;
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

		if (now < flashEnd) {
			float t = (now - flashStart) / (float) Math.max(1, flashEnd - flashStart);
			float a = (1f - t);
			a = a * a;
			g.fill(0, 0, w, h, Gfx.argb((int) (230 * a), flashRgb));
		}
	}
}
