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
			"artoria", "artoria_alter", "artoria_lancer", "artoria_lily", "mordred", "nero", "nero_bride", "nero_caster",
			"musashi", "gilgamesh", "gilgamesh_caster", "gilgamesh_child", "emiya", "emiya_assassin", "emiya_alter", "cu_chulainn",
			"cu_chulainn_alter", "cu_chulainn_caster", "scathach", "scathach_skadi", "medusa", "medusa_lancer", "medea", "merlin",
			"hassan", "heracles", "jeanne", "jeanne_alter"));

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
			case "emiya" -> Math.max(110, dist * 1.4);
			case "gilgamesh_child", "emiya_assassin", "hassan" -> Math.max(34, dist);
			case "merlin", "medea", "gilgamesh_caster", "jeanne", "jeanne_alter", "musashi" -> Math.max(44, dist * 1.2);
			default -> Math.max(60, dist * 1.4);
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
		d("musashi", 50, Finale::musashi);
		d("gilgamesh", 78, Finale::gilgamesh);
		d("gilgamesh_caster", 66, Finale::gilCaster);
		d("gilgamesh_child", 48, Finale::gilChild);
		d("emiya", 76, Finale::ubw);
		d("emiya_assassin", 54, Finale::shadow);
		d("emiya_alter", 80, Finale::ubwAlter);
		d("cu_chulainn", 62, Finale::gaeBolg);
		d("cu_chulainn_alter", 60, Finale::thorns);
		d("cu_chulainn_caster", 76, Finale::wicker);
		d("scathach", 62, Finale::runeSpear);
		d("scathach_skadi", 62, Finale::iceSpires);
		d("medusa", 64, Finale::charge);
		d("medusa_lancer", 62, Finale::gaze);
		d("medea", 62, Finale::sigils);
		d("merlin", 64, Finale::bloomTree);
		d("hassan", 60, Finale::heart);
		d("heracles", 64, Finale::twelve);
		d("jeanne", 46, Finale::banner);
		d("jeanne_alter", 76, Finale::blackFlame);
	}

	private static void Sched(Ctx c, int delay, Runnable r) {
		com.grailtrial.logic.Sched.at(c.server(), delay, () -> {
			if (!c.p().isRemoved()) r.run();
		});
	}
}
