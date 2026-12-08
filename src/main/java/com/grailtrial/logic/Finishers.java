package com.grailtrial.logic;

import com.grailtrial.fx.Pal;
import com.grailtrial.fx.Show;
import com.grailtrial.logic.Fx.Ctx;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * One distinct finishing set-piece per Servant form (see {@link Setpiece}). {@code hit} is how many ticks after the
 * cast the main impact lands - the cutscene camera is timed around it.
 */
public final class Finishers {
	private Finishers() {}

	@FunctionalInterface
	interface Run {
		void go(Ctx c, Vec3 at, Vec3 fwd, Vec3 caster);
	}

	record Def(int hit, Run run) {}

	private static final Map<String, Def> DEFS = new HashMap<>();
	private static final float D = 45f;

	private static void d(String id, int hit, Run r) {
		DEFS.put(id, new Def(hit, r));
	}

	/** Forms whose finisher is a full script with the shared long-range camera. */
	private static final java.util.Set<String> SCRIPTED = new java.util.HashSet<>(java.util.List.of(
			"artoria", "artoria_alter", "artoria_lancer", "artoria_lily", "mordred", "nero", "nero_bride", "nero_caster"));

	public static boolean scripted(String id) {
		return SCRIPTED.contains(id);
	}

	/** How far down the line of fire the final impact lands, given the distance to the aimed point. */
	public static double reach(String id, double dist) {
		return switch (id) {
			case "artoria_alter" -> Setpiece.MORGAN_DIST;
			case "artoria", "mordred" -> Math.max(60, dist * 1.6);
			case "artoria_lancer" -> Math.max(50, dist * 1.5);
			case "nero_bride" -> Math.max(50, dist * 1.4);
			case "artoria_lily", "nero_caster" -> Math.max(36, dist);
			default -> Math.max(30, dist);
		};
	}

	public static Def get(String id) {
		return DEFS.get(id);
	}

	private static final String[] GOLD_ARMS = {"minecraft:golden_sword", "minecraft:trident", "minecraft:golden_axe", "minecraft:golden_sword", "minecraft:golden_pickaxe"};
	private static final String[] IRON_ARMS = {"minecraft:iron_sword", "minecraft:iron_sword", "minecraft:bow", "minecraft:iron_axe", "minecraft:iron_sword"};

	static {
		// ----- Artoria line
		d("artoria", 58, Finale::artoria);
		d("artoria_alter", 64, (c, at, f, o) -> Setpiece.morganAlter(c, o, f, D));
		d("artoria_lancer", 54, Finale::lancer);
		d("artoria_lily", 76, Finale::lily);
		d("mordred", 62, Finale::mordred);
		// ----- Nero line
		d("nero", 48, Finale::nero);
		d("nero_bride", 60, Finale::bride);
		d("nero_caster", 64, Finale::meteor);
		// ----- others
		d("musashi", 26, (c, at, f, o) -> Setpiece.cuts(c, at, f, new double[]{-30, 30, 90, 0}, 6, 48, D, Pal.WHITE, true));
		d("gilgamesh", 46, (c, at, f, o) -> {
			Setpiece.fall(c, at, 22, 70, 42, true, GOLD_ARMS, 6.5, 3.4, 60, D * 0.45f, Pal.GOLD);
			Sched(c, 48, () -> Setpiece.pillar(c, at, 7, 50, "red_concrete", "gold_block", 60, D, Pal.RED));
		});
		d("gilgamesh_caster", 36, (c, at, f, o) -> Setpiece.tornado(c, o.add(f.scale(6)), f, 44, 30, 50, "gold_block", "lapis_block", Pal.GOLD, D));
		d("gilgamesh_child", 24, (c, at, f, o) -> Setpiece.fall(c, at, 13, 44, 20, true, new String[]{"minecraft:golden_sword", "minecraft:iron_sword"}, 4.5, 3.0, 26, D * 0.45f, Pal.GOLD));
		d("emiya", 50, (c, at, f, o) -> {
			Setpiece.fall(c, at, 26, 90, 44, true, IRON_ARMS, 5.5, 2.8, 70, D * 0.4f, Pal.ORANGE);
			Sched(c, 52, () -> Setpiece.blast(c, at, 24, D, Pal.ORANGE, 1.0));
		});
		d("emiya_assassin", 20, (c, at, f, o) -> Setpiece.cuts(c, at, f, new double[]{-20, 20, -60, 60}, 4, 42, D, Pal.DARK, false));
		d("emiya_alter", 60, (c, at, f, o) -> Setpiece.vortex(c, at, 24, 18, 54, "crying_obsidian", Pal.RED, D, 210));
		d("cu_chulainn", 18, (c, at, f, o) -> Setpiece.lance(c, o, at, "minecraft:trident", 15, 16, D, Pal.RED, 22));
		d("cu_chulainn_alter", 18, (c, at, f, o) -> {
			Vec3 side = new Vec3(-f.z, 0, f.x);
			for (int i = -2; i <= 1; i++) {
				final int ii = i;
				Sched(c, 4 + (i + 2) * 3, () -> Setpiece.trench(c, o.add(side.scale(ii * 6 + 3)).add(f.scale(4)), f, 58, 3.2, 12, D * 0.6f));
			}
			Sched(c, 20, () -> Setpiece.rise(c, at, 20, 30, 9, 20, 1.6, 3.2, "netherrack", "magma_block", 40, D * 0.3f, 0.5));
		});
		d("cu_chulainn_caster", 36, (c, at, f, o) -> Setpiece.rise(c, at, 16, 14, 26, 40, 3.2, 4.2, "oak_log", "shroomlight", 70, D * 0.4f, 0.2));
		d("scathach", 24, (c, at, f, o) -> {
			Setpiece.rise(c, at, 24, 46, 12, 28, 1.4, 3.0, "purpur_block", "amethyst_block", 56, D * 0.4f, 0.55);
			Setpiece.lance(c, o, at, "minecraft:trident", 14, 12, D, Pal.PURPLE, 0);
		});
		d("scathach_skadi", 26, (c, at, f, o) -> Setpiece.rise(c, at, 26, 56, 16, 36, 1.6, 3.6, "blue_ice", "packed_ice", 70, D * 0.5f, 0.45));
		d("medusa", 18, (c, at, f, o) -> {
			Setpiece.trench(c, o, f, 64, 4.6, 16, D);
			Show.circle(c.level(), o.add(f.scale(3)).add(0, 3, 0), Pal.WHITE, 6, 20, 30);
			Sched(c, 18, () -> Setpiece.blast(c, at, 16, D, Pal.CYAN, 1.0));
		});
		d("medusa_lancer", 22, (c, at, f, o) -> Setpiece.rise(c, at, 22, 60, 10, 24, 1.6, 3.4, "andesite", "stone", 60, D * 0.4f, 0.4));
		d("medea", 34, (c, at, f, o) -> Setpiece.fall(c, at, 22, 36, 34, false, new String[]{"amethyst_block", "purple_concrete"}, 3.2, 4.2, 40, D * 0.5f, Pal.PURPLE));
		d("merlin", 26, (c, at, f, o) -> Setpiece.tree(c, at, 34, D, Pal.PINK));
		d("hassan", 38, (c, at, f, o) -> Setpiece.vortex(c, at, 13, 9, 32, "black_concrete", Pal.DARK, D, 120));
		d("heracles", 28, (c, at, f, o) -> Setpiece.meteor(c, at, "deepslate", "cobbled_deepslate", 15, 28, 26, D, Pal.ORANGE));
		d("jeanne", 20, (c, at, f, o) -> {
			Setpiece.pillar(c, at, 8, 58, "white_concrete", "quartz_block", 70, D, Pal.WHITE);
			Sched(c, 14, () -> Setpiece.rise(c, at, 18, 16, 14, 26, 0.9, 1.6, "smooth_quartz", "sea_lantern", 50, D * 0.3f, 0.2));
		});
		d("jeanne_alter", 36, (c, at, f, o) -> {
			Setpiece.tornado(c, o.add(f.scale(5)), f, 42, 28, 48, "magma_block", "nether_bricks", Pal.RED, D);
			Sched(c, 26, () -> Setpiece.rise(c, at, 20, 26, 12, 26, 1.0, 1.8, "blackstone", "magma_block", 50, D * 0.3f, 0.4));
		});
	}

	private static void Sched(Ctx c, int delay, Runnable r) {
		com.grailtrial.logic.Sched.at(c.server(), delay, () -> {
			if (!c.p().isRemoved()) r.run();
		});
	}
}
