package com.grailtrial.client.ui;

import com.grailtrial.GrailTrial;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

/** Small drawing toolkit shared by every Grail Trial screen. Only uses fill/outline/text, which are stable. */
public final class Gfx {
	private Gfx() {}

	public static final int GOLD = 0xFFD966;
	public static final int INK = 0x0B0E1A;
	public static final int PANEL = 0x131828;
	public static final int MUTED = 0x9AA3B8;

	public static int argb(int alpha, int rgb) {
		return (Math.max(0, Math.min(255, alpha)) << 24) | (rgb & 0xFFFFFF);
	}

	public static float clamp01(float v) {
		return v < 0 ? 0 : Math.min(v, 1);
	}

	/** Cubic ease-out. */
	public static float ease(float t) {
		float u = 1 - clamp01(t);
		return 1 - u * u * u;
	}

	public static float lerp(float a, float b, float t) {
		return a + (b - a) * t;
	}

	/** Blend two RGB colours (alpha ignored). */
	public static int mix(int c1, int c2, float t) {
		t = clamp01(t);
		int r = (int) lerp((c1 >> 16) & 255, (c2 >> 16) & 255, t);
		int g = (int) lerp((c1 >> 8) & 255, (c2 >> 8) & 255, t);
		int b = (int) lerp(c1 & 255, c2 & 255, t);
		return (r << 16) | (g << 8) | b;
	}

	public static void rect(GuiGraphicsExtractor g, int x, int y, int w, int h, int argb) {
		g.fill(x, y, x + w, y + h, argb);
	}

	public static void frame(GuiGraphicsExtractor g, int x, int y, int w, int h, int argb) {
		g.outline(x, y, w, h, argb);
	}

	/** Dark panel with a coloured 1px border and a faint top highlight. */
	public static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h, int bgArgb, int borderArgb) {
		rect(g, x, y, w, h, bgArgb);
		frame(g, x, y, w, h, borderArgb);
		rect(g, x + 1, y + 1, w - 2, 1, argb(28, 0xFFFFFF));
	}

	public static void text(GuiGraphicsExtractor g, Font f, String s, int x, int y, int argb, boolean shadow) {
		g.text(f, s, x, y, argb, shadow);
	}

	public static void centered(GuiGraphicsExtractor g, Font f, String s, int cx, int y, int argb, boolean shadow) {
		g.text(f, s, cx - f.width(s) / 2, y, argb, shadow);
	}

	public static void right(GuiGraphicsExtractor g, Font f, String s, int rx, int y, int argb, boolean shadow) {
		g.text(f, s, rx - f.width(s), y, argb, shadow);
	}

	/** Truncate with an ellipsis so it fits maxW pixels. */
	public static String fit(Font f, String s, int maxW) {
		if (f.width(s) <= maxW) return s;
		String ell = "...";
		int end = s.length();
		while (end > 0 && f.width(s.substring(0, end) + ell) > maxW) end--;
		return s.substring(0, Math.max(0, end)) + ell;
	}

	public static List<String> wrap(Font f, String s, int maxW) {
		List<String> lines = new ArrayList<>();
		StringBuilder cur = new StringBuilder();
		for (String word : s.split(" ")) {
			String test = cur.length() == 0 ? word : cur + " " + word;
			if (f.width(test) > maxW && cur.length() > 0) {
				lines.add(cur.toString());
				cur = new StringBuilder(word);
			} else {
				cur = new StringBuilder(test);
			}
		}
		if (cur.length() > 0) lines.add(cur.toString());
		return lines;
	}

	/** Letter-spaced text, for banners and headings. Returns the width drawn. */
	public static int spaced(GuiGraphicsExtractor g, Font f, String s, int x, int y, int argb, int gap, boolean shadow) {
		int cx = x;
		for (int i = 0; i < s.length(); i++) {
			String ch = String.valueOf(s.charAt(i));
			g.text(f, ch, cx, y, argb, shadow);
			cx += f.width(ch) + gap;
		}
		return cx - x - gap;
	}

	public static int spacedWidth(Font f, String s, int gap) {
		int w = 0;
		for (int i = 0; i < s.length(); i++) w += f.width(String.valueOf(s.charAt(i))) + gap;
		return Math.max(0, w - gap);
	}

	/* ---------- ring-segment geometry, precomputed once as horizontal pixel runs ---------- */

	/**
	 * Pixel runs {xStart, y, xEnd} (relative to the centre) covering the annulus rIn..rOut, limited to
	 * centerAngle +/- halfWidth radians. Use halfWidth > PI for a full ring or disc.
	 */
	public static int[][] ring(int rIn, int rOut, double centerAngle, double halfWidth) {
		List<int[]> out = new ArrayList<>();
		int in2 = rIn * rIn;
		int out2 = rOut * rOut;
		final int none = Integer.MIN_VALUE;
		for (int y = -rOut; y <= rOut; y++) {
			int start = none;
			for (int x = -rOut; x <= rOut + 1; x++) {
				boolean inside = false;
				if (x <= rOut) {
					int d2 = x * x + y * y;
					if (d2 >= in2 && d2 <= out2) {
						double diff = Math.IEEEremainder(Math.atan2(y, x) - centerAngle, Math.PI * 2);
						inside = Math.abs(diff) <= halfWidth;
					}
				}
				if (inside && start == none) {
					start = x;
				} else if (!inside && start != none) {
					out.add(new int[]{start, y, x});
					start = none;
				}
			}
		}
		return out.toArray(new int[0][]);
	}

	public static void runs(GuiGraphicsExtractor g, int[][] runs, int cx, int cy, int ox, int oy, int argb) {
		for (int[] r : runs) {
			g.fill(cx + r[0] + ox, cy + r[1] + oy, cx + r[2] + ox, cy + r[1] + 1 + oy, argb);
		}
	}

	/* ------------------------------ generated icon textures ------------------------------ */

	/** Draw a square texture 1:1 (textures are generated at exactly the sizes we draw them). */
	public static void tex(GuiGraphicsExtractor g, Identifier id, int x, int y, int size) {
		g.blit(RenderPipelines.GUI_TEXTURED, id, x, y, 0f, 0f, size, size, size, size);
	}

	public static Identifier abilityIcon(String id, boolean big) {
		return GrailTrial.id("textures/gui/ability" + (big ? "" : "32") + "/" + id + ".png");
	}

	public static Identifier servantIcon(String id, boolean big) {
		return GrailTrial.id("textures/gui/servant" + (big ? "" : "32") + "/" + id + ".png");
	}

	public static Identifier classIcon(String cls, boolean big) {
		return GrailTrial.id("textures/gui/class" + (big ? "" : "32") + "/" + cls.toLowerCase() + ".png");
	}

	public static String secs(double s) {
		return s >= 10 ? String.valueOf((int) Math.ceil(s)) : String.format("%.1f", s);
	}
}
