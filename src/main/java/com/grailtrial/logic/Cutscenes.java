package com.grailtrial.logic;

import com.grailtrial.Config;
import com.grailtrial.data.Ability;
import com.grailtrial.data.Servant;
import com.grailtrial.fx.Disp;
import com.grailtrial.fx.Pal;
import com.grailtrial.fx.Show;
import com.grailtrial.fx.Terrain;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import static net.minecraft.world.effect.MobEffects.RESISTANCE;
import static net.minecraft.world.effect.MobEffects.SLOWNESS;

/**
 * Finisher cutscenes: the last ability of every form plays a scripted sequence (title card, chant, scored sound,
 * camera work) and ends with a huge terrain-destroying hit at the target. The chants are on-screen text, the sounds
 * are synthesised by tools/gen_sounds.py - there are no recorded voices.
 */
public final class Cutscenes {
	private Cutscenes() {}

	enum Rig { HERO, LOW, TOP, CHASE }

	enum Tone {
		HOLY("holy", "choir_holy"), DARK("dark", "choir_dark"), MAGIC("magic", "choir_holy"),
		FIRE("fire", "choir_dark"), ICE("ice", "choir_holy"), STORM("thunder", "choir_dark");
		final String charge, choir;

		Tone(String charge, String choir) {
			this.charge = "charge_" + charge;
			this.choir = choir;
		}
	}

	private record Info(Rig rig, Tone tone, String line1, String line2) {}

	private static final Map<String, Info> INFO = new HashMap<>();

	private static void i(String id, Rig r, Tone t, String l1, String l2) {
		INFO.put(id, new Info(r, t, l1, l2));
	}

	static {
		i("artoria", Rig.HERO, Tone.HOLY, "Light of a thousand dawns, answer the sword.", "Be the star the world forged.");
		i("artoria_alter", Rig.LOW, Tone.DARK, "Let the dark crown fall.", "Devour everything that stands.");
		i("artoria_lancer", Rig.CHASE, Tone.HOLY, "Spear of the white sun,", "pierce the sky and stay.");
		i("artoria_lily", Rig.HERO, Tone.HOLY, "I will not yield, not here,", "not while this blade still shines.");
		i("mordred", Rig.LOW, Tone.STORM, "Crimson lightning, break the throne.", "This is my sword, my right, my name.");
		i("nero", Rig.HERO, Tone.FIRE, "Applaud, for the rose blooms in fire.", "Behold the theatre of the Emperor.");
		i("nero_bride", Rig.HERO, Tone.HOLY, "Petals of the wedding sky, fall,", "and swear the oath in gold.");
		i("nero_caster", Rig.TOP, Tone.FIRE, "Curtain of flame, rise on cue.", "Let the whole stage burn bright.");
		i("musashi", Rig.CHASE, Tone.HOLY, "Five rings, one breath, one cut.", "Heaven itself parts before the blade.");
		i("gilgamesh", Rig.TOP, Tone.HOLY, "Open, treasury of the first king.", "Rain down, and know your place.");
		i("gilgamesh_caster", Rig.TOP, Tone.MAGIC, "Words of the wise king, hear me.", "Tablet and star, bind the world.");
		i("gilgamesh_child", Rig.HERO, Tone.HOLY, "Tremble, I am the king,", "and the gates answer me.");
		i("emiya", Rig.CHASE, Tone.FIRE, "Steel is my body, fire is my blood.", "Unlimited blades, answer my call.");
		i("emiya_assassin", Rig.LOW, Tone.DARK, "Quiet steps, quiet blade,", "the last shadow falls.");
		i("emiya_alter", Rig.LOW, Tone.DARK, "Nothing left but the sword.", "Burn the world to the hilt.");
		i("cu_chulainn", Rig.CHASE, Tone.FIRE, "Thorned spear of the hunt,", "never miss the one you mark.");
		i("cu_chulainn_alter", Rig.LOW, Tone.DARK, "Beast of the howling dark,", "tear them open.");
		i("cu_chulainn_caster", Rig.TOP, Tone.FIRE, "Wicker cage, wake and burn.", "Take what the giant owes.");
		i("scathach", Rig.CHASE, Tone.STORM, "Gate of the shadow land, open.", "Ten thousand thorns, find their mark.");
		i("scathach_skadi", Rig.TOP, Tone.ICE, "Frost of the far north, descend.", "Silence the world in white.");
		i("medusa", Rig.CHASE, Tone.MAGIC, "Wings of the dawn, carry me.", "The ground will not forget it.");
		i("medusa_lancer", Rig.LOW, Tone.DARK, "Behold the gaze beneath the veil.", "Stone remembers everything.");
		i("medea", Rig.TOP, Tone.MAGIC, "Old spell, old betrayal, old fire.", "Break the oath, break the world.");
		i("merlin", Rig.TOP, Tone.MAGIC, "Garden at the end of the world,", "bloom, and let the story close.");
		i("hassan", Rig.LOW, Tone.DARK, "Delusory heartbeat, strike true.", "Every shadow knows your name.");
		i("heracles", Rig.LOW, Tone.STORM, "Nine lives of the labours,", "grind them into dust.");
		i("jeanne", Rig.HERO, Tone.HOLY, "Lord, hear this one prayer.", "Burn away all sorrow, all sin.");
		i("jeanne_alter", Rig.LOW, Tone.DARK, "Flames of grudge and ruin,", "scorch the heavens black.");
	}

	private static final Map<UUID, Long> BUSY = new HashMap<>();

	/** Cast delay: the intro shots play, then the ability itself fires. */
	private static final int PRE = 34;

	public static boolean busy(ServerPlayer p, long now) {
		return BUSY.getOrDefault(p.getUUID(), 0L) > now;
	}

	public static boolean canPlay(ServerPlayer p) {
		return Config.get().cutscenes && !(p instanceof FakePlayer) && p.connection != null;
	}

	private static Info info(Servant s) {
		Info f = INFO.get(s.id());
		if (f != null) return f;
		return new Info(Rig.HERO, Tone.HOLY, "Noble Phantasm, unseal.", "Show them what I am.");
	}

	static void sound(ServerLevel l, Vec3 at, String name, double vol, double pitch, int range) {
		String id = name.contains(":") ? name : "grailtrial:cine." + name;
		Disp.run(l, String.format(Locale.ROOT, "execute positioned %.2f %.2f %.2f run playsound %s master @a[distance=..%d] %.2f %.2f %.2f %.2f %.2f %.2f",
				at.x, at.y, at.z, id, range, at.x, at.y, at.z, vol, pitch, 0.7));
	}

	private static String hex(int rgb) {
		return String.format(Locale.ROOT, "#%06X", rgb & 0xFFFFFF);
	}

	private static String esc(String s) {
		return s.replace("\\", "\\\\").replace("\"", "\\\"");
	}

	/** The big vanilla title overlapped the cutscene; the move name is shown by the HUD banner instead. */
	private static void title(ServerLevel l, ServerPlayer p, String main, String sub, int color) {
	}

	/**
	 * Plays the finisher for {@code a}; {@code cast} runs the ability itself at the right moment.
	 * Returns true when the cutscene took over (the caller must not cast).
	 */
	public static boolean ult(ServerPlayer p, ServerLevel l, Servant s, Ability a, Runnable cast) {
		if (!canPlay(p)) return false;
		Info in = info(s);
		Finishers.Def def = Finishers.get(s.id());
		final int HIT_AFTER = def != null ? (Finishers.scripted(s.id()) ? com.grailtrial.net.Net.T(def.hit()) : def.hit()) : 30;
		Pal pal = Pal.of(a.color());
		Vec3 o = p.position();
		Vec3 eye = p.getEyePosition();
		Vec3 f = p.getLookAngle();
		Vec3 fl = new Vec3(f.x, 0, f.z);
		fl = fl.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : fl.normalize();
		Vec3 rt = new Vec3(-fl.z, 0, fl.x);
		// where the finisher lands
		Vec3 hitRaw = Compat.rayEnd(l, p, eye, f, 34);
		Vec3 hit = Fx.ground(new Fx.Ctx(p, l, l.getServer()), hitRaw);
		if (hit.distanceTo(o) < 9) hit = Fx.ground(new Fx.Ctx(p, l, l.getServer()), o.add(fl.scale(12)));
		final Vec3 impact = hit;

		Vec3 head = o.add(0, 1.65, 0), chest = o.add(0, 1.2, 0);
		java.util.ArrayList<Cine.Shot> shots = new java.util.ArrayList<>();
		// 1) face close-up, 2) hero orbit - the same for every rig, with a different feel
		shots.add(Cine.line(16, rel(o, fl, rt, -3.4, 0.6, 2.4), rel(o, fl, rt, 2.2, 0.5, 1.8), chest.add(fl.scale(1.5)), head));
		double base = Math.atan2(-fl.z, -fl.x); // angle pointing from the caster back along -forward
		double front = Math.atan2(fl.z, fl.x);
		shots.add(Cine.orbit(PRE - 16, o, 4.2, 6.0, front + 0.3, front + 2.5, 1.3, 3.4, chest, chest.add(0, 0.6, 0)));
		Vec3 mid = o.add(impact.subtract(o).scale(0.5)).add(0, 1.5, 0);
		if (Finishers.scripted(s.id())) {
			// shared long-range sequence after the reference clip: wide front, face, low-behind, over-shoulder, front-low, side view, distant blast
			shots.clear();
			double D = Finishers.reach(s.id(), Math.max(24, impact.subtract(o).dot(fl)));
			double k = Math.max(0.5, Math.min(1.0, D / 180.0));
			Vec3 imp = Fx.ground(new Fx.Ctx(p, l, l.getServer()), o.add(fl.scale(D)));
			shots.add(Cine.line(22, rel(o, fl, rt, 11, 1.5, 2.4), rel(o, fl, rt, 7.5, 0.5, 2.0), chest.add(0, 0.6, 0), chest.add(0, 0.9, 0)));
			shots.add(Cine.line(12, rel(o, fl, rt, 2.6, 0.2, 1.75), rel(o, fl, rt, 2.0, 0, 1.8), head, head.add(0, 0.1, 0)));
			if (s.id().equals("artoria_alter")) {
				// A) full side profile of the cut: caster, sword and the beam leaving it, all in frame
				shots.add(Cine.line(com.grailtrial.net.Net.T(34), rel(o, fl, rt, 9, 30, 5.0), rel(o, fl, rt, 14, 27, 4.5), rel(o, fl, rt, 9, 0, 4.0), rel(o, fl, rt, 14, 0, 4.4)));
				// B) angled shot from behind-right: the player still holding the sword, the beam running off toward the impacts
				shots.add(Cine.line(com.grailtrial.net.Net.T(24), rel(o, fl, rt, -9, 15, 3.5), rel(o, fl, rt, -3, 13, 4.2), rel(o, fl, rt, 20, -2, 5.0), rel(o, fl, rt, 70, 0, 9.0)));
				// C) the bird's-eye over the main explosion
				shots.add(Cine.line(com.grailtrial.net.Net.T(60), imp.add(rt.scale(D * 0.67)).add(fl.scale(-D * 0.39)).add(0, 60 * k, 0), imp.add(rt.scale(D * 0.78)).add(fl.scale(-D * 0.25)).add(0, 75 * k, 0), imp.add(0, 8, 0), imp.add(0, 14, 0)));
			} else {
				shots.add(Cine.line(com.grailtrial.net.Net.T(26), rel(o, fl, rt, -5, 0.8, 0.9), rel(o, fl, rt, -7.5, 0.4, 1.6), o.add(0, 24, 0), o.add(fl.scale(4)).add(0, 30, 0)));
				shots.add(Cine.line(com.grailtrial.net.Net.T(20), rel(o, fl, rt, -4.2, 1.1, 2.5), rel(o, fl, rt, -6.5, 1.6, 3.2), o.add(fl.scale(D * 0.22)).add(0, 6, 0), o.add(fl.scale(D * 0.6)).add(0, 8, 0)));
				shots.add(Cine.line(com.grailtrial.net.Net.T(16), rel(o, fl, rt, 13, -2, 1.1), rel(o, fl, rt, 10, 1.5, 1.4), chest.add(0, 1.5, 0), chest.add(0, 3, 0)));
				shots.add(Cine.line(com.grailtrial.net.Net.T(30), rel(o, fl, rt, D * 0.33, D * 0.39, 14), rel(o, fl, rt, D * 0.6, D * 0.44, 18), o.add(fl.scale(D * 0.5)).add(0, 6, 0), o.add(fl.scale(D * 0.78)).add(0, 6, 0)));
				shots.add(Cine.line(com.grailtrial.net.Net.T(40), imp.add(rt.scale(D * 0.67)).add(fl.scale(-D * 0.39)).add(0, 60 * k, 0), imp.add(rt.scale(D * 0.78)).add(fl.scale(-D * 0.25)).add(0, 75 * k, 0), imp.add(0, 8, 0), imp.add(0, 14, 0)));
			}
		} else switch (in.rig) {
			case HERO -> {
				shots.add(Cine.line(HIT_AFTER + 4, rel(o, fl, rt, -4.5, 2.0, 3.0), rel(o, fl, rt, -9, 1.0, 6.0), chest.add(fl.scale(2)), mid));
				shots.add(Cine.orbit(46, impact, 24, 30, front + Math.PI * 0.6, front + Math.PI * 1.15, 7, 14, impact.add(0, 3, 0), impact.add(0, 5, 0)));
			}
			case LOW -> {
				shots.add(Cine.line(HIT_AFTER + 4, rel(o, fl, rt, 2.0, -1.3, 0.3), rel(o, fl, rt, 1.0, 1.6, 0.4), head.add(0, 0.4, 0), impact.add(0, 4, 0)));
				shots.add(Cine.orbit(46, impact, 17, 23, front + Math.PI * 0.5, front + Math.PI * 0.95, 2.5, 6, impact.add(0, 3, 0), impact.add(0, 6, 0)));
			}
			case TOP -> {
				shots.add(Cine.line(HIT_AFTER + 4, rel(o, fl, rt, 0.1, 0, 9), rel(o, fl, rt, -1, 0, 15), o.add(0, 0.2, 0), o.add(fl.scale(4))));
				shots.add(Cine.line(46, impact.add(fl.scale(-12)).add(0, 22, 0), impact.add(fl.scale(-6)).add(0, 30, 0), impact, impact));
			}
			default -> { // CHASE: ride alongside the line of fire
				shots.add(Cine.line(HIT_AFTER + 4, rel(o, fl, rt, 1, 6.5, 2.2), rel(impact.subtract(o).length() > 1 ? o.add(impact.subtract(o).scale(0.55)) : o, fl, rt, 0, 7.5, 3.0), chest.add(fl.scale(4)), impact.add(0, 2, 0)));
				shots.add(Cine.orbit(46, impact, 22, 17, front - Math.PI * 0.5, front - Math.PI * 0.05, 4, 9, impact.add(0, 3, 0), impact.add(0, 4, 0)));
			}
		}
		int total = Cine.play(p, l, shots);
		if (total <= 0) return false;
		long now = l.getServer().getTickCount();
		BUSY.put(p.getUUID(), now + total + 2);

		// --- score ---
		Vec3 ear = eye;
		sound(l, ear, in.tone.charge, 1.6, 1.0, 40);
		Sched.at(l.getServer(), 4, () -> sound(l, ear, "title", 1.4, 1.0, 40));
		Sched.at(l.getServer(), 8, () -> sound(l, ear, in.tone.choir, 1.2, 1.0, 40));
		Sched.at(l.getServer(), PRE - 6, () -> sound(l, ear, "whoosh", 1.2, 0.9, 40));
		Sched.at(l.getServer(), PRE, () -> { sound(l, o, "whip", 1.3, 1.0, 40); Show.impact(p, 0xFFFFFF); Show.streaks(p, a.color(), 10); });
		Sched.at(l.getServer(), PRE + HIT_AFTER, () -> {
			Show.slam(l, impact, 160, a.color());
			sound(l, impact, "boom_huge", 6.0, 0.9, 110);
			sound(l, impact, "impact_gold", 4.0, 1.0, 110);
			sound(l, impact, "shatter", 3.5, 0.8, 100);
		});
		Sched.at(l.getServer(), PRE + HIT_AFTER + 6, () -> {
			sound(l, impact, "crack", 5.0, 0.8, 100);
			sound(l, impact, "debris", 4.0, 0.9, 100);
		});
		Sched.at(l.getServer(), PRE + HIT_AFTER + 14, () -> sound(l, impact, "thunder", 4.0, 0.8, 120));

		if (Finishers.scripted(s.id())) rumble(l, p, o, impact, PRE, total);

		// --- screen ---
		title(l, p, a.name(), in.line1, a.color());
		Show.bars(p, total + 4);
		Show.tint(p, a.color(), 30);
		Show.flash(p, 0xFFFFFF, 5);
		Compat.effect(p, SLOWNESS, total + 10, 9);
		Compat.effect(p, RESISTANCE, total + 30, 4);

		// --- the caster's own build-up, in the world ---
		Vec3 ground = Fx.ground(new Fx.Ctx(p, l, l.getServer()), o).add(0, 0.07, 0);
		Show.circle(l, ground, pal, 4.6, total, 20);
		Show.circle(l, ground.add(0, 0.03, 0), Pal.WHITE, 2.9, total, -30);
		Show.wireSphere(l, o.add(0, 1, 0), pal, 1.7, PRE + 10, 40);
		for (int t = 4; t < PRE; t += 6) {
			final int tt = t;
			Sched.at(l.getServer(), t, () -> {
				if (p.isRemoved()) return;
				Show.ring(l, ground, pal, 0.5, 5.0 + tt * 0.1, 9);
				Compat.particle(l, ParticleTypes.END_ROD, p.position().add(0, 1, 0), 10, 1.2, 0.25);
			});
		}

		// --- attack animation on the player's body (never moves the player) ---
		int pose = poseFor(s, in);
		sendPose(l, p, pose, PRE + HIT_AFTER + 12);

		// --- the set-piece itself ---
		final Vec3 fwdF = fl;
		final int totalF = total;
		Sched.at(l.getServer(), PRE, () -> {
			if (p.isRemoved() || !p.isAlive()) return;
			try {
				if (def != null) def.run().go(new Fx.Ctx(p, l, l.getServer()), impact, fwdF, o);
				else {
					cast.run();
					Sched.at(l.getServer(), HIT_AFTER, () -> finale(l, p, impact, pal, totalF));
				}
			} catch (Throwable t) {
				com.grailtrial.GrailTrial.LOGGER.error("Finisher {} failed", a.id(), t);
				ServerLogic.FAILS.add(a.id() + ": " + t);
			}
		});
		return true;
	}

	/** Sustained world-ending soundscape: low rumble, rolling thunder, distant detonations and dragon-scale roars over the whole finisher. */
	private static void rumble(ServerLevel l, ServerPlayer p, Vec3 o, Vec3 impact, int pre, int total) {
		java.util.Random r = new java.util.Random();
		String[] low = {"minecraft:entity.generic.explode", "minecraft:entity.lightning_bolt.thunder", "minecraft:entity.ender_dragon.growl", "minecraft:entity.warden.sonic_boom", "minecraft:entity.wither.break_block", "minecraft:entity.generic.explode"};
		for (int t = pre + 10; t < total + 20; t += 14) {
			final int tt = t;
			Sched.at(l.getServer(), t, () -> {
				if (p.isRemoved()) return;
				Vec3 at = tt % 3 == 0 ? o : impact.add((r.nextDouble() - 0.5) * 70, 0, (r.nextDouble() - 0.5) * 70);
				sound(l, at, low[r.nextInt(low.length)], 4.0, 0.5 + r.nextDouble() * 0.3, 200);
				if (tt % 28 < 14) sound(l, o, "debris", 2.5, 0.5, 120);
				Show.shake(l, o, 220, 0.5 + 0.9 * Math.min(1.0, (tt - pre) / (double) Math.max(1, total - pre)), 18);
			});
		}
	}

	private static int poseFor(Servant s, Info in) {
		return switch (s.id()) {
			case "emiya" -> 4;
			case "musashi", "mordred", "emiya_assassin" -> 2;
			case "gilgamesh", "gilgamesh_child", "gilgamesh_caster", "merlin", "jeanne" -> 6;
			case "nero_bride", "medusa", "jeanne_alter" -> 7;
			case "heracles", "artoria_lily", "artoria" -> 0;
			default -> switch (in.rig) {
				case HERO -> 0;
				case LOW -> 5;
				case TOP -> 3;
				default -> 1;
			};
		};
	}

	static void sendPose(ServerLevel l, ServerPlayer p, int pose, int ticks) {
		var pkt = new com.grailtrial.net.Net.PoseS2C(p.getStringUUID(), pose, ticks);
		for (ServerPlayer o : l.players()) {
			if (net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.canSend(o, com.grailtrial.net.Net.PoseS2C.TYPE)) {
				net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(o, pkt);
			}
		}
	}

	/** A short attack animation for an ordinary ability cast, chosen from the Servant's class. */
	public static void castPose(ServerLevel l, ServerPlayer p, Servant s, int slot) {
		if (p instanceof FakePlayer) return;
		int base = switch (s.cls()) {
			case SABER, ASSASSIN -> 2;
			case LANCER, RIDER -> 1;
			case ARCHER -> 4;
			case CASTER -> 3;
			case BERSERKER -> 0;
			case RULER -> 6;
			case AVENGER -> 5;
		};
		int pose = slot % 3 == 2 ? (base == 3 ? 6 : 7) : base;
		sendPose(l, p, pose, pose == 7 ? 22 : 16);
	}

	private static Vec3 rel(Vec3 o, Vec3 fwd, Vec3 right, double f, double r, double up) {
		return o.add(fwd.scale(f)).add(right.scale(r)).add(0, up, 0);
	}

	private static void finale(ServerLevel l, ServerPlayer p, Vec3 at, Pal pal, int total) {
		int R = Math.max(4, Config.get().finisherCraterRadius);
		Vec3 core = at.add(0, 1, 0);
		Show.flash(p, 0xFFFFFF, 14);
		Show.shake(l, at, 90, 1.4, 60);
		Show.pillar(l, at, pal, 46, R * 0.45, 5, 22, 16);
		Show.pillar(l, at, Pal.WHITE, 46, R * 0.2, 4, 18, 12);
		Show.expandingSphere(l, core, pal, R * 1.1, 6, 3, 14, 18);
		Show.expandingSphere(l, core, Pal.WHITE, R * 0.7, 4, 2, 10, -24);
		Show.flare(l, core, pal, R * 0.9, 16);
		for (int k = 0; k < 4; k++) {
			final int kk = k;
			Sched.at(l.getServer(), 2 + k * 3, () -> Show.ring(l, at.add(0, 0.2, 0), kk % 2 == 0 ? pal : Pal.WHITE, 1, R * (1.6 + kk * 0.7), 12));
		}
		Compat.particle(l, ParticleTypes.EXPLOSION_EMITTER, core, 4, R * 0.4, 0);
		Compat.particle(l, ParticleTypes.END_ROD, core, 220, R * 0.6, 0.9);
		if (!Terrain.enabled()) return;
		// bowl-shaped crater with the centre pushed below the surface, a shock trench ring, and a storm of debris
		Terrain.carve(l, p.getUUID(), Terrain.sphere(at.add(0, -R * 0.25, 0), R), at, 0.22, 1.15, Config.get().finisherDebris);
		Terrain.ringTrench(l, p.getUUID(), at, R + 12, 12);
		Terrain.fling(l, at, R + 10, 140, 1.1);
		Sched.at(l.getServer(), 12, () -> Terrain.fling(l, at, R + 14, 120, 0.9));
	}
}
