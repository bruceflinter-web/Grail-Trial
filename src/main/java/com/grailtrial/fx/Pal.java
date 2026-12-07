package com.grailtrial.fx;

/** Colour palettes: which vanilla blocks and generated sprites make an effect look "gold", "red", etc. */
public record Pal(String name, int rgb, String solid, String glass, String glow) {

	public static final Pal GOLD = new Pal("gold", 0xFFD84A, "yellow_concrete", "yellow_stained_glass", "glowstone");
	public static final Pal ORANGE = new Pal("orange", 0xFF8A3D, "orange_concrete", "orange_stained_glass", "shroomlight");
	public static final Pal RED = new Pal("red", 0xFF3030, "red_concrete", "red_stained_glass", "redstone_block");
	public static final Pal PINK = new Pal("pink", 0xFF8FC0, "pink_concrete", "pink_stained_glass", "pink_concrete");
	public static final Pal PURPLE = new Pal("purple", 0x9B5BFF, "purple_concrete", "purple_stained_glass", "magenta_concrete");
	public static final Pal BLUE = new Pal("blue", 0x5FA8FF, "light_blue_concrete", "light_blue_stained_glass", "sea_lantern");
	public static final Pal CYAN = new Pal("cyan", 0x4FE0D0, "cyan_concrete", "cyan_stained_glass", "sea_lantern");
	public static final Pal GREEN = new Pal("green", 0x7BE07B, "lime_concrete", "lime_stained_glass", "emerald_block");
	public static final Pal WHITE = new Pal("white", 0xF5F5FF, "white_concrete", "white_stained_glass", "sea_lantern");
	public static final Pal DARK = new Pal("dark", 0x3A1560, "black_concrete", "purple_stained_glass", "obsidian");

	public static final Pal[] ALL = {GOLD, ORANGE, RED, PINK, PURPLE, BLUE, CYAN, GREEN, WHITE, DARK};

	/** Nearest palette to an arbitrary colour. */
	public static Pal of(int rgb) {
		Pal best = WHITE;
		long bd = Long.MAX_VALUE;
		int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
		for (Pal p : ALL) {
			int pr = p.rgb >> 16 & 255, pg = p.rgb >> 8 & 255, pb = p.rgb & 255;
			long d = (long) (r - pr) * (r - pr) + (long) (g - pg) * (g - pg) + (long) (b - pb) * (b - pb);
			if (d < bd) {
				bd = d;
				best = p;
			}
		}
		return best;
	}

	public String item(String kind) {
		return "grailtrial:fx_" + kind + "_" + name;
	}
}
