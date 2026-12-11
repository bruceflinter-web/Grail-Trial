package com.grailtrial.data;

import com.grailtrial.logic.Sched;
import com.grailtrial.logic.Ults;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.grailtrial.logic.Fx.*;
import static net.minecraft.world.effect.MobEffects.*;

/**
 * The whole roster. Variants are intentionally flattened: every form's signature skill is simply one more
 * ability on the same Servant (e.g. Artoria has both Excalibur and Excalibur Morgan).
 *
 * To add a Servant: copy a block below, change the id/name/colours, and compose abilities from the
 * helpers in Fx (beam, nova, dash, bolt, volley, blink, ...). Max 8 abilities per Servant.
 * All mechanics and descriptions here are original; no franchise art, audio or text is used.
 */
public final class Servants {
	private Servants() {}

	public static final List<Servant> ALL;
	private static final Map<String, Servant> BY_ID = new LinkedHashMap<>();

	public static Servant get(String id) {
		return id == null ? null : BY_ID.get(id);
	}

	public static List<String> ids() {
		return new ArrayList<>(BY_ID.keySet());
	}

	private static Ability a(String id, String name, String desc, int cdSeconds, int color, Ability.Cast cast) {
		return new Ability(id, name, desc, cdSeconds * 20, color, cast);
	}

	private static Servant s(String id, String name, String title, ServantClass cls, String flavor, Ability... abilities) {
		if (abilities.length > 8) throw new IllegalArgumentException(id + " has more than 8 abilities");
		return new Servant(id, id, "Base", name, title, cls, cls.color, flavor, List.of(abilities));
	}

	/** A variant form of an existing Servant: same character, own skin, own kit. */
	private static Servant v(String id, String group, String form, String name, String title, ServantClass cls, String flavor, Ability... abilities) {
		if (abilities.length > 8) throw new IllegalArgumentException(id + " has more than 8 abilities");
		return new Servant(id, group, form, name, title, cls, cls.color, flavor, List.of(abilities));
	}

	/** Only base forms: what the Servant picker lists. */
	public static final List<Servant> PICKABLE;

	/** All forms of a character, base first. */
	public static List<Servant> formsOf(String group) {
		List<Servant> out = new ArrayList<>();
		for (Servant sv : ALL) if (sv.group().equals(group)) out.add(sv);
		return out;
	}

	static {
		List<Servant> list = new ArrayList<>();

		/* ------------------------------------------------------------ SABER ------------------------------------------------------------ */

		list.add(s("artoria", "Artoria Pendragon", "King of Knights", ServantClass.SABER,
				"Wielder of the sword of promised victory.",
				a("invisible_air", "Invisible Air", "Wind-wrapped dash that cuts down everything in your path.", 6, 0xBFE3FF,
						c -> { dash(c, 1.7, 8f, 0xBFE3FF); slash(c, 4.5, 120, 7f, 0.8, 0xBFE3FF); }),
				a("strike_air", "Strike Air", "A crescent of compressed wind races across the ground, tearing a trench and launching foes.", 10, 0x9FD0FF,
						c -> Ults.groundWave(c, 0x9FD0FF, 36, 2.2, 16f, 2.4, false)),
				a("mana_burst", "Mana Burst", "Prana detonates in a shockwave that rips the earth. Strength and Speed for you.", 16, 0x7FB8FF,
						c -> { nova(c, 9.5, 11f, 1.7, 0x7FB8FF); self(c, STRENGTH, 10, 1); self(c, SPEED, 10, 1); aura(c, 0x7FB8FF, 40); }),
				a("avalon", "Avalon", "Fairy sheath: a golden barrier blooms, healing you and granting absorption.", 40, 0xFFF3B0,
						c -> { heal(c, 14f); self(c, ABSORPTION, 15, 2); self(c, REGENERATION, 8, 1); dome(c, 0xFFF3B0); }),
				a("charisma", "Charisma", "Rally allies in range: Strength and Resistance.", 30, 0xFFD966,
						c -> { team(c, 14, STRENGTH, 20, 0); team(c, 14, RESISTANCE, 20, 0); aura(c, 0xFFD966, 40); }),
				a("excalibur", "Excalibur", "A giant sword of light descends. The beam that follows scours a trench through the land.", 26, 0xFFE27A,
						c -> Ults.swordBeam(c, "minecraft:golden_sword", 90, 3.2, 42f, 0xFFE27A, 26))
		));

		list.add(s("mordred", "Mordred", "Knight of Treachery", ServantClass.SABER,
				"Crimson lightning and pure ferocity.",
				a("prana_dash", "Prana Dash", "Burst forward on red lightning.", 5, 0xFF6666,
						c -> dash(c, 1.9, 7f, 0xFF6666)),
				a("rebellion_leap", "Rebellion Leap", "Vault high, crash down and crater the ground.", 12, 0xFF4444,
						c -> leapSlam(c, 1.0, 1.2, 7, 12f, 0xFF4444)),
				a("rebel_rampage", "Rebel Rampage", "Charge through everything, ripping a trench, and detonate at the end.", 20, 0xFF5050,
						c -> Ults.rampage(c, 0xFF5050, 2.7, 14f, 7)),
				a("red_lightning", "Red Lightning Storm", "Crimson lightning hammers the ground around you.", 22, 0xFF3030,
						c -> Ults.lightningStorm(c, 0xFF3030, 11, 10, 14f, true)),
				a("clarent_blood_arthur", "Clarent Blood Arthur", "Red-lightning blast of the stolen sword: a huge crimson beam.", 32, 0xE02020,
						c -> Ults.swordBeam(c, "minecraft:diamond_sword", 85, 3.6, 46f, 0xE02020, 22)),
				a("pride_of_rebellion", "Pride of Rebellion", "Strength III, Speed II, Resistance.", 28, 0xFF8080,
						c -> { self(c, STRENGTH, 12, 2); self(c, SPEED, 12, 1); self(c, RESISTANCE, 12, 0); aura(c, 0xFF8080, 60); })
		));

		list.add(s("nero", "Nero Claudius", "Emperor of Roses", ServantClass.SABER,
				"Flame, flair and thunderous applause.",
				a("gladiolus", "Gladiolus", "A sweeping flame-wreathed cut.", 7, 0xFF6A8A,
						c -> { slash(c, 5.0, 150, 10f, 1.0, 0xFF6A8A); burn(c, 5, 3); }),
				a("aestus_estus", "Aestus Estus", "A wall of flame races ahead of your blade, scorching a trench.", 14, 0xFF7A3D,
						c -> Ults.groundWave(c, 0xFF7A3D, 40, 2.6, 20f, 2.2, true)),
				a("laus_saint_claudius", "Laus Saint Claudius", "A blazing theatre erupts: a huge nova that tears up the arena and sets foes alight.", 24, 0xFF8A3D,
						c -> { nova(c, 11, 13f, 1.5, 0xFF8A3D); burn(c, 11, 5); }),
				a("invictus_spiritus", "Invictus Spiritus", "Heal, resist fire and harm, ringed by roses.", 36, 0xFFB3C6,
						c -> { heal(c, 8f); self(c, RESISTANCE, 10, 1); self(c, FIRE_RESISTANCE, 20, 0); dome(c, 0xFFB3C6); }),
				a("imperial_privilege", "Imperial Privilege", "Seize the stage: Speed III and Haste III.", 26, 0xFFD27A,
						c -> { self(c, SPEED, 15, 2); self(c, HASTE, 15, 2); aura(c, 0xFFD27A, 50); })
		));

		list.add(s("musashi", "Miyamoto Musashi", "Swordmaster of Two Heavens", ServantClass.SABER,
				"Calm eyes, impossible speed.",
				a("niten_ichiryu", "Niten Ichiryu", "Two sword-strokes in quick succession.", 6, 0x69E0D0,
						c -> { slash(c, 4.5, 130, 7f, 0.6, 0x69E0D0); Sched.at(c.server(), 5, () -> slash(c, 4.5, 130, 8f, 0.7, 0x69E0D0)); }),
				a("iai_dash", "Iai Dash", "Draw and cut through the line in front of you.", 7, 0x8FF0E0,
						c -> dash(c, 2.1, 9f, 0x8FF0E0)),
				a("shukuchi", "Shukuchi", "Close the distance instantly.", 9, 0x69E0D0,
						c -> blink(c, 14, 0x69E0D0)),
				a("ichi_no_tachi", "Ichi no Tachi", "A single, impossibly wide cut that splits the ground in a line.", 15, 0xAFFFF2,
						c -> Ults.groundWave(c, 0xAFFFF2, 52, 3.8, 34f, 3.6, false)),
				a("tengan", "Tengan", "Perfect insight: Speed, Strength, night sight, and marks foes.", 30, 0x69E0D0,
						c -> { self(c, SPEED, 12, 1); self(c, STRENGTH, 12, 0); self(c, NIGHT_VISION, 20, 0); foes(c, 24, GLOWING, 8, 0); })
		));

		/* ------------------------------------------------------------ ARCHER ----------------------------------------------------------- */

		list.add(s("gilgamesh", "Gilgamesh", "King of Heroes", ServantClass.ARCHER,
				"The treasury of Babylon opens at his word.",
				a("gate_of_babylon", "Gate of Babylon", "Golden gates open in the sky and a barrage of weapons stabs into the ground.", 20, 0xFFD84A,
						c -> volley(c, 46, 9f, 9.5, 0xFFD84A)),
				a("enkidu", "Enkidu", "Heavenly chains drag foes in and bind them.", 22, 0xB8FFD0,
						c -> { pull(c, 12, 1.0, 0xB8FFD0); stun(c, 10, 5, 0xB8FFD0); }),
				a("vimana_descent", "Vimana Descent", "Soar up, then smash down in gold.", 14, 0xFFC93D,
						c -> leapSlam(c, 1.3, 0.6, 7.5, 14f, 0xFFC93D)),
				a("golden_rule", "Golden Rule", "Absorption, Regeneration and Resistance.", 34, 0xFFE27A,
						c -> { self(c, ABSORPTION, 20, 3); self(c, REGENERATION, 10, 1); self(c, RESISTANCE, 10, 0); dome(c, 0xFFE27A); }),
				a("enuma_elish", "Enuma Elish", "Sword of Rupture: a roaring crimson beam that splits the world.", 60, 0xFF4040,
						c -> Ults.swordBeam(c, "minecraft:diamond_sword", 120, 5.0, 70f, 0xFF4040, 44))
		));

		list.add(s("emiya", "Emiya", "Counter Guardian", ServantClass.ARCHER,
				"Projection, precision and a thousand blades.",
				a("caladbolg", "Caladbolg", "A spiralling sword shot that drills through walls and detonates.", 18, 0xFF6A5A,
						c -> Ults.drill(c, 0xFF6A5A, 3.2, 72, 30f, 1.7, 6.5, 8)),
				a("kanshou_bakuya", "Kanshou & Bakuya", "Twin blades carve a wide arc, twice.", 6, 0xE5E5FF,
						c -> { slash(c, 4.0, 160, 8f, 0.6, 0xE5E5FF); Sched.at(c.server(), 4, () -> slash(c, 4.0, 160, 8f, 0.6, 0xE5E5FF)); }),
				a("rho_aias", "Rho Aias", "Seven petals of defence unfold in front of you: heavy absorption and resistance.", 38, 0xFFB3E6,
						c -> { self(c, ABSORPTION, 20, 4); self(c, RESISTANCE, 8, 2); Ults.ward(c, 0xFFB3E6, 7, 8); }),
				a("hawks_eye", "Hawk's Eye", "Mark every foe in sight and sharpen your senses.", 24, 0xFFD27A,
						c -> { foes(c, 32, GLOWING, 10, 0); self(c, NIGHT_VISION, 20, 0); self(c, SPEED, 8, 0); }),
				a("broken_phantasm", "Broken Phantasm", "Overcharge a shot into a massive blast.", 26, 0xFF9A5A,
						c -> bolt(c, 3.0, 60, 36f, 1.0, 7.5, false, 0xFF9A5A)),
				a("unlimited_blade_works", "Unlimited Blade Works", "Reality marble: an amber sky of turning gears, a plain of a thousand swords, a storm of blades and a chain of Broken Phantasms.", 70, 0xFF8A30,
						c -> volley(c, 42, 10f, 12.0, 0xC8D8FF))
		));

		/* ------------------------------------------------------------ LANCER ----------------------------------------------------------- */

		list.add(s("cu_chulainn", "Cú Chulainn", "Hound of Light", ServantClass.LANCER,
				"Swift, relentless and deadly accurate.",
				a("gae_bolg", "Gáe Bolg", "A cursed spear that bores through walls to its mark.", 14, 0xD04A4A,
						c -> Ults.drill(c, 0xD04A4A, 3.6, 70, 26f, 1.2, 4.5, 6)),
				a("rune_ansuz", "Rune of Flame", "A flame rune detonates in a ring.", 16, 0xFF9A3D,
						c -> { nova(c, 8, 9f, 1.2, 0xFF9A3D); burn(c, 8, 4); }),
				a("piercing_thrust", "Piercing Thrust", "Lunge forward and run a foe through.", 6, 0x9EC8FF,
						c -> { dash(c, 1.6, 7f, 0x9EC8FF); beam(c, 8, 1.1, 12f, 0x9EC8FF, 0); }),
				a("agility", "Agility", "Speed IV and soaring jumps.", 24, 0x7FD4FF,
						c -> { self(c, SPEED, 14, 3); self(c, JUMP_BOOST, 14, 2); aura(c, 0x7FD4FF, 40); }),
				a("battle_continuation", "Battle Continuation", "Refuse to fall: heal, regenerate, resist.", 36, 0xFF8F8F,
						c -> { heal(c, 10f); self(c, REGENERATION, 10, 2); self(c, RESISTANCE, 8, 1); dome(c, 0xFF8F8F); })
		));

		list.add(s("scathach", "Scáthach", "Queen of the Land of Shadows", ServantClass.LANCER,
				"Teacher of heroes, mistress of the rune-spear.",
				a("gae_bolg_alt", "Gáe Bolg Alternative", "A colossal crimson spear that tunnels half the field and explodes.", 22, 0xFF2D55,
						c -> Ults.drill(c, 0xFF2D55, 4.0, 90, 42f, 1.9, 9.5, 14)),
				a("gate_of_skye", "Gate of Skye", "Slip through shadow to a point ahead.", 9, 0xB052E0,
						c -> blink(c, 16, 0xB052E0)),
				a("spear_flurry", "Spear Flurry", "A rapid double sweep that clears the area.", 8, 0xD59BFF,
						c -> { slash(c, 5.5, 200, 9f, 1.0, 0xD59BFF); Sched.at(c.server(), 4, () -> slash(c, 5.5, 200, 9f, 1.0, 0xD59BFF)); }),
				a("land_of_shadows", "Land of Shadows", "A black hole of shadow rips the ground into orbit, drags foes in, then collapses.", 32, 0x7A3FB0,
						c -> Ults.blackHole(c, 9, 24, 60, 28f, 0x7A3FB0)),
				a("primordial_rune", "Primordial Rune", "Strength, Speed and Resistance.", 28, 0xE0B3FF,
						c -> { self(c, STRENGTH, 14, 1); self(c, SPEED, 14, 1); self(c, RESISTANCE, 14, 0); aura(c, 0xE0B3FF, 50); })
		));

		/* ------------------------------------------------------------ RIDER ------------------------------------------------------------ */

		list.add(s("medusa", "Medusa", "The Gorgon", ServantClass.RIDER,
				"A gaze that turns hearts to stone.",
				a("breaker_gorgon", "Breaker Gorgon", "A petrifying gaze: Slowness and Blindness around you.", 22, 0xC47DFF,
						c -> { foes(c, 14, SLOWNESS, 6, 5); foes(c, 14, BLINDNESS, 4, 0); stun(c, 14, 3, 0xC47DFF); }),
				a("nail_chain", "Chain Dagger", "Hurl a chained dagger and haul foes in.", 12, 0xB8A0FF,
						c -> { bolt(c, 2.6, 30, 10f, 1.0, 0, false, 0xB8A0FF); pull(c, 10, 0.8, 0xB8A0FF); }),
				a("bellerophon", "Bellerophon", "A blazing charge on winged light that tears a trench and detonates.", 18, 0xE7C8FF,
						c -> Ults.rampage(c, 0xE7C8FF, 3.2, 20f, 8.5)),
				a("pegasus_leap", "Pegasus Leap", "Take flight, then dive onto your prey.", 14, 0xFFFFFF,
						c -> leapSlam(c, 1.4, 1.2, 7, 13f, 0xFFFFFF)),
				a("cybele", "Cybele", "Strength for you, Weakness and Slowness for foes nearby.", 30, 0xA06BFF,
						c -> { self(c, STRENGTH, 12, 1); foes(c, 12, WEAKNESS, 10, 1); foes(c, 12, SLOWNESS, 8, 1); aura(c, 0xA06BFF, 50); })
		));

		/* ------------------------------------------------------------ CASTER ----------------------------------------------------------- */

		list.add(s("medea", "Medea", "Witch of Betrayal", ServantClass.CASTER,
				"Ancient high-speed incantations.",
				a("divine_words", "High-Speed Divine Words", "A burst of five arcane bolts.", 10, 0x8F7BFF,
						c -> { for (int i = 0; i < 5; i++) Sched.at(c.server(), i * 3, () -> bolt(c, 2.4, 40, 7f, 0.9, 1.6, false, 0x8F7BFF)); }),
				a("rule_breaker", "Rule Breaker", "A cursed blade that weakens what it cuts.", 12, 0xFFB3FF,
						c -> { slash(c, 3.6, 100, 10f, 0.4, 0xFFB3FF); foes(c, 4.5, WEAKNESS, 8, 2); }),
				a("temple", "Territory: Temple", "A sanctuary that heals you and allies.", 34, 0x9BFFC8,
						c -> { team(c, 12, REGENERATION, 15, 1); heal(c, 8f); aura(c, 0x9BFFC8, 80); dome(c, 0x9BFFC8); }),
				a("sky_magic", "Sky Magic", "Call a vast column of light onto your target.", 18, 0xB89CFF,
						c -> sky(c, 34, 6.5, 26f, 0xB89CFF, 22)),
				a("hecatic_graea", "Hecatic Graea", "A barrage of magic rains from the heavens.", 40, 0xB28CFF,
						c -> volley(c, 26, 9f, 8.0, 0xB28CFF)),
				a("singularity", "Singularity", "A gravity well rips blocks and foes into orbit before collapsing.", 38, 0x8F7BFF,
						c -> Ults.blackHole(c, 10, 26, 55, 30f, 0x8F7BFF)),
				a("spatial_shift", "Spatial Shift", "Teleport a long way ahead.", 10, 0x8F7BFF,
						c -> blink(c, 20, 0x8F7BFF))
		));

		list.add(s("merlin", "Merlin", "Mage of Flowers", ServantClass.CASTER,
				"Dream-weaver of Avalon.",
				a("garden_of_avalon", "Garden of Avalon", "Flowers bloom: heal and regenerate allies.", 34, 0x9FE3A5,
						c -> { team(c, 14, REGENERATION, 20, 1); team(c, 14, ABSORPTION, 15, 1); heal(c, 10f); dome(c, 0x9FE3A5); }),
				a("dream_sleep", "Dream of Sleep", "Foes grow drowsy, blind and sluggish.", 24, 0xB6B3FF,
						c -> { foes(c, 12, SLOWNESS, 8, 5); foes(c, 12, BLINDNESS, 5, 0); foes(c, 12, WEAKNESS, 8, 1); }),
				a("flower_barrage", "Flower Barrage", "Petal-bright spires burst from the ground and tear it open.", 18, 0xFFB7E0,
						c -> erupt(c, 11, 14, 12f, 0xFFB7E0)),
				a("illusion_step", "Illusion Step", "Vanish and reappear ahead, briefly unseen.", 14, 0xC5FFD6,
						c -> { blink(c, 20, 0xC5FFD6); self(c, INVISIBILITY, 4, 0); }),
				a("starfall", "Starfall", "A star is born over your target: an enormous detonation that craters the land.", 60, 0xFFF1A8,
						c -> Ults.supernova(c, 13, 42, 60f, 0xFFF1A8, 44))
		));

		/* ----------------------------------------------------------- ASSASSIN ---------------------------------------------------------- */

		list.add(s("hassan", "Hassan-i-Sabbah", "Hundred Faces of the Mountain", ServantClass.ASSASSIN,
				"Silent steps. A single, certain heartbeat.",
				a("presence_concealment", "Presence Concealment", "Vanish from sight with a surge of speed.", 24, 0x9AA3B8,
						c -> { self(c, INVISIBILITY, 12, 0); self(c, SPEED, 12, 1); }),
				a("shadow_step", "Shadow Step", "A short, silent jump through the dark.", 8, 0x6B7388,
						c -> blink(c, 14, 0x6B7388)),
				a("venom_daggers", "Venom Daggers", "Fan out five throwing blades.", 9, 0x7BD07B,
						c -> fan(c, 5, 40, 2.4, 24, 6f, 0.8, 0, false, 0x7BD07B)),
				a("zabaniya", "Zabaniya", "A black crescent of shadow sweeps the ground, cutting everything it meets.", 18, 0x8A5FD0,
						c -> Ults.groundWave(c, 0x8A5FD0, 32, 1.8, 24f, 3.0, false)),
				a("delusional_heartbeat", "Delusional Heartbeat", "A close-range strike that stops the heart.", 26, 0xA10F2B,
						c -> beam(c, 10, 1.0, 36f, 0xA10F2B, 12)),
				a("self_modification", "Self-Modification", "Mend wounds and quicken the blood.", 30, 0xC4CCE0,
						c -> { heal(c, 8f); self(c, REGENERATION, 8, 1); self(c, SPEED, 10, 1); })
		));

		/* ---------------------------------------------------------- BERSERKER ---------------------------------------------------------- */

		list.add(s("heracles", "Heracles", "Greatest of Heroes", ServantClass.BERSERKER,
				"Nine lives, endless might.",
				a("axe_sweep", "Axe-Sword Sweep", "A colossal sweep that smashes everything nearby.", 7, 0xE8843A,
						c -> slash(c, 6.5, 240, 16f, 1.6, 0xE8843A)),
				a("mad_enhancement", "Mad Enhancement", "Leap and slam down with titanic force, cratering the ground.", 14, 0xD9753A,
						c -> leapSlam(c, 1.2, 0.5, 9, 18f, 0xD9753A)),
				a("hundred_heads", "Shooting Hundred Heads", "Tear up the earth into a spinning boulder and hurl it through the terrain.", 22, 0xFFB36B,
						c -> Ults.boulder(c, 0xFFB36B, 1.7, 55, 32f, 8, 16)),
				a("berserk_roar", "Berserk Roar", "A shockwave that staggers foes.", 26, 0xFF6A3D,
						c -> { nova(c, 10, 5f, 1.8, 0xFF6A3D); stun(c, 10, 4, 0xFF6A3D); self(c, STRENGTH, 12, 2); }),
				a("nine_lives", "Nine Lives", "Heavy absorption, Regeneration and Resistance.", 45, 0xFFD27A,
						c -> { self(c, ABSORPTION, 30, 4); self(c, REGENERATION, 10, 1); self(c, RESISTANCE, 15, 1); dome(c, 0xFFD27A); })
		));

		/* ------------------------------------------------------------- RULER ------------------------------------------------------------ */

		list.add(s("jeanne", "Jeanne d'Arc", "The Saint", ServantClass.RULER,
				"Her banner leads the way.",
				a("luminosite_eternelle", "Luminosité Éternelle", "A holy banner shields allies from harm.", 30, 0xF3E9B0,
						c -> { team(c, 14, RESISTANCE, 15, 1); team(c, 14, ABSORPTION, 15, 2); dome(c, 0xF3E9B0); }),
				a("divine_judgement", "Divine Judgement", "A vast pillar of holy light falls upon your target.", 20, 0xFFF6C0,
						c -> sky(c, 36, 7.5, 28f, 0xFFF6C0, 22)),
				a("saint_charisma", "Charisma", "Inspire allies: Strength and Speed.", 28, 0xFFE27A,
						c -> { team(c, 14, STRENGTH, 20, 0); team(c, 14, SPEED, 20, 1); aura(c, 0xFFE27A, 40); }),
				a("saints_grace", "Saint's Grace", "Heal yourself and regenerate allies.", 32, 0xBFFFD8,
						c -> { heal(c, 14f); team(c, 12, REGENERATION, 12, 2); dome(c, 0xBFFFD8); }),
				a("banner_charge", "Banner Charge", "Charge forward, flag high.", 10, 0xFFFFFF,
						c -> { dash(c, 1.7, 7f, 0xFFFFFF); slash(c, 4.5, 130, 8f, 0.9, 0xFFFFFF); })
		));

		/* ===================================================================================================================== */
		/*  VARIANT FORMS - same character, own skin and kit. Cycle with the variant key or hold it for the variant wheel.      */
		/* ===================================================================================================================== */

		list.add(v("artoria_alter", "artoria", "Alter", "Artoria Alter", "Dark Pendragon", ServantClass.SABER,
				"Corrupted by black mana, her blade hungers.",
				a("dark_wave", "Dark Wave", "A wide wave of black mana tears the ground apart.", 9, 0x6A2FB0,
						c -> Ults.groundWave(c, 0x6A2FB0, 44, 2.8, 22f, 2.8, false)),
				a("vortigern", "Vortigern", "A savage charge wreathed in dark flame that craters everything ahead.", 18, 0xB0183A,
						c -> Ults.rampage(c, 0xB0183A, 3.0, 22f, 8.0)),
				a("prana_surge", "Prana Surge", "Black prana detonates around you. Strength and Speed.", 16, 0x7A3FD0,
						c -> { nova(c, 10, 12f, 1.8, 0x7A3FD0); self(c, STRENGTH, 12, 2); self(c, SPEED, 12, 1); aura(c, 0x7A3FD0, 40); }),
				a("corrupted_grail", "Corruption", "Rot spreads through nearby foes: Wither and Weakness.", 24, 0x3A1A5A,
						c -> { foes(c, 12, WITHER, 6, 1); foes(c, 12, WEAKNESS, 10, 1); aura(c, 0x3A1A5A, 40); }),
				a("abyss_break", "Abyss Break", "A black hole of cursed mana drags the battlefield into itself.", 45, 0x4A1F80,
						c -> Ults.blackHole(c, 11, 30, 70, 34f, 0x4A1F80)),
				a("excalibur_morgan", "Excalibur Morgan", "Corrupted light: she raises the sword, a pillar of black-red mana rises and the cut sends a beam across the land, exploding in four stages.", 60, 0xD0103A,
						c -> Ults.swordBeam(c, "minecraft:netherite_sword", 115, 4.8, 62f, 0xD0103A, 36))
		));

		list.add(v("artoria_lancer", "artoria", "Lancer", "Artoria Lancer", "Lion King", ServantClass.LANCER,
				"The spear that holds the end of the world together.",
				a("lance_thrust", "Lance Thrust", "Lunge and run a foe through.", 6, 0xFFF0C0,
						c -> { dash(c, 1.8, 9f, 0xFFF0C0); beam(c, 9, 1.2, 14f, 0xFFF0C0, 0); }),
				a("lions_roar", "Lion's Roar", "A radiant roar staggers everything near you.", 18, 0xFFE08A,
						c -> { nova(c, 10, 9f, 2.0, 0xFFE08A); stun(c, 10, 3, 0xFFE08A); }),
				a("mantle_of_light", "Mantle of Light", "Resistance, Strength and Absorption.", 30, 0xFFF6D0,
						c -> { self(c, RESISTANCE, 14, 1); self(c, STRENGTH, 14, 1); self(c, ABSORPTION, 14, 2); dome(c, 0xFFF6D0); }),
				a("rhongomyniad", "Rhongomyniad", "A spear of light bores through the land and detonates in a colossal blast.", 32, 0xFFF3C8,
						c -> Ults.drill(c, 0xFFF3C8, 4.5, 100, 48f, 2.2, 11.0, 16)),
				a("tower_of_the_end", "Tower of the End", "A pillar of the lion's light ends the world beneath your target.", 60, 0xFFF9DC,
						c -> Ults.supernova(c, 15, 50, 70f, 0xFFF9DC, 50))
		));

		list.add(v("artoria_lily", "artoria", "Lily", "Artoria Lily", "Young Swordswoman", ServantClass.SABER,
				"A bright beginning, still learning her sword.",
				a("dandelion_gust", "Dandelion Gust", "Five bright petals fly forward.", 7, 0xFFF2A0,
						c -> fan(c, 5, 36, 2.4, 22, 6f, 0.8, 0, false, 0xFFF2A0)),
				a("spring_step", "Spring Step", "A light leap and a clean slam.", 10, 0xBFF2C0,
						c -> leapSlam(c, 1.2, 0.8, 6.5, 11f, 0xBFF2C0)),
				a("bright_spirit", "Bright Spirit", "Heal and regenerate.", 28, 0xFFFFFF,
						c -> { heal(c, 12f); self(c, REGENERATION, 10, 1); dome(c, 0xFFFFFF); }),
				a("lily_bloom", "Lily Bloom", "Spires of white flowers burst from the ground.", 16, 0xFFD6F0,
						c -> erupt(c, 9, 12, 10f, 0xFFD6F0)),
				a("sword_of_dawn", "Sword of Dawn", "A bright blade of morning light.", 30, 0xBFF0FF,
						c -> Ults.swordBeam(c, "minecraft:iron_sword", 60, 2.0, 30f, 0xBFF0FF, 20))
		));

		list.add(v("nero_bride", "nero", "Bride", "Nero Bride", "Bride of Roses", ServantClass.SABER,
				"A radiant vow, sealed with fire and petals.",
				a("rose_storm", "Rose Storm", "Crimson spires of petals tear up the ground.", 14, 0xFF6FA0,
						c -> erupt(c, 10, 14, 12f, 0xFF6FA0)),
				a("wedding_bell", "Wedding Bell", "A chiming wave heals allies and knocks back foes.", 24, 0xFFE6F0,
						c -> { nova(c, 9, 7f, 1.5, 0xFFE6F0); team(c, 12, REGENERATION, 10, 1); heal(c, 6f); }),
				a("aisle_dash", "Aisle Dash", "Sweep forward in a flurry of petals.", 7, 0xFFC0D8,
						c -> { dash(c, 1.8, 8f, 0xFFC0D8); slash(c, 4.5, 140, 8f, 0.8, 0xFFC0D8); }),
				a("vow_of_flame", "Vow of Flame", "A ring of white fire and a surge of strength.", 28, 0xFFB7A0,
						c -> { nova(c, 9, 10f, 1.4, 0xFFB7A0); burn(c, 9, 4); self(c, STRENGTH, 12, 1); }),
				a("fiat_amor", "Fiat Amor", "A blooming star of rose-white light.", 55, 0xFF8FB8,
						c -> Ults.supernova(c, 12, 38, 58f, 0xFF8FB8, 42))
		));

		list.add(v("nero_caster", "nero", "Caster", "Nero Caster", "Empress of the Stage", ServantClass.CASTER,
				"Every battle is a performance.",
				a("stage_lights", "Stage Lights", "Dazzle foes: Glowing and Blindness.", 20, 0xFFE27A,
						c -> { foes(c, 20, GLOWING, 10, 0); foes(c, 12, BLINDNESS, 4, 0); aura(c, 0xFFE27A, 40); }),
				a("fiery_applause", "Fiery Applause", "Pillars of fire rise across the stage.", 14, 0xFF8A3D,
						c -> { erupt(c, 10, 14, 12f, 0xFF8A3D); burn(c, 10, 4); }),
				a("aurea_concerto", "Aurea Concerto", "A golden rain of notes.", 26, 0xFFD84A,
						c -> volley(c, 36, 8f, 10.0, 0xFFD84A)),
				a("encore", "Encore", "Allies gain Strength and Speed; you heal.", 30, 0xFFC0E0,
						c -> { team(c, 14, STRENGTH, 18, 1); team(c, 14, SPEED, 18, 1); heal(c, 8f); aura(c, 0xFFC0E0, 40); }),
				a("domus_aurea", "Domus Aurea", "The theatre rises: a golden sun that scorches the arena.", 60, 0xFFB347,
						c -> Ults.supernova(c, 14, 40, 62f, 0xFFB347, 46))
		));

		list.add(v("gilgamesh_caster", "gilgamesh", "Caster", "Gilgamesh Caster", "Wise King of Uruk", ServantClass.CASTER,
				"The king who kept his vault shut and his mind open.",
				a("uruk_wall", "Wall of Uruk", "A ring of golden walls: absorption and resistance.", 34, 0xFFD84A,
						c -> { self(c, ABSORPTION, 20, 3); self(c, RESISTANCE, 10, 1); Ults.ward(c, 0xFFD84A, 6, 8); }),
				a("tablet_of_destiny", "Tablet of Destiny", "Chains of fate drag foes together and hold them.", 22, 0xB8FFD0,
						c -> { pull(c, 13, 1.0, 0xB8FFD0); stun(c, 12, 5, 0xB8FFD0); }),
				a("eas_preface", "Ea's Preface", "A fan of golden spears.", 12, 0xFFE27A,
						c -> fan(c, 7, 50, 2.6, 28, 8f, 0.9, 0, false, 0xFFE27A)),
				a("wisdom_of_kings", "Wisdom of Kings", "Allies gain Strength, Speed and Resistance.", 32, 0xFFF1A8,
						c -> { team(c, 14, STRENGTH, 20, 1); team(c, 14, SPEED, 20, 0); team(c, 14, RESISTANCE, 20, 0); dome(c, 0xFFF1A8); }),
				a("uruk_rain", "Rain of Uruk", "The sky itself opens: a vast storm of golden weapons.", 55, 0xFFD84A,
						c -> volley(c, 70, 12f, 14.0, 0xFFD84A))
		));

		list.add(v("gilgamesh_child", "gilgamesh", "Child", "Gilgamesh (Child)", "Boy King", ServantClass.ARCHER,
				"Small, smug and still absurdly well armed.",
				a("little_gate", "Little Gate", "A modest gate and a cheeky volley.", 8, 0xFFD84A,
						c -> volley(c, 18, 6f, 6.0, 0xFFD84A)),
				a("princely_dash", "Princely Dash", "A quick dash and a cut.", 6, 0xFFE9A8,
						c -> { dash(c, 1.6, 6f, 0xFFE9A8); slash(c, 3.5, 100, 6f, 0.6, 0xFFE9A8); }),
				a("royal_tantrum", "Royal Tantrum", "A stomp that rocks the ground.", 16, 0xFFB84A,
						c -> nova(c, 8, 9f, 1.8, 0xFFB84A)),
				a("treasure_chest", "Treasure Chest", "Absorption and Regeneration.", 30, 0xFFF3B0,
						c -> { self(c, ABSORPTION, 15, 2); self(c, REGENERATION, 10, 1); dome(c, 0xFFF3B0); }),
				a("young_ea", "Young Ea", "A small, surprisingly angry rupture.", 36, 0xFF5050,
						c -> Ults.swordBeam(c, "minecraft:iron_sword", 70, 2.4, 34f, 0xFF5050, 26))
		));

		list.add(v("emiya_assassin", "emiya", "Assassin", "Emiya Assassin", "Blade in the Dark", ServantClass.ASSASSIN,
				"A quiet killer with a quiet clock.",
				a("time_alter", "Time Alter", "Haste, Speed and Strength for a short burst.", 22, 0xFF8A8A,
						c -> { self(c, HASTE, 10, 2); self(c, SPEED, 10, 2); self(c, STRENGTH, 10, 1); aura(c, 0xFF8A8A, 40); }),
				a("throwing_knives", "Throwing Knives", "Six knives in a tight fan.", 7, 0xE0E0F0,
						c -> fan(c, 6, 34, 2.6, 26, 7f, 0.8, 0, false, 0xE0E0F0)),
				a("shadow_blink", "Shadow Blink", "Slip forward and vanish briefly.", 9, 0x8A2A2A,
						c -> { blink(c, 16, 0x8A2A2A); self(c, INVISIBILITY, 3, 0); }),
				a("bloodied_edge", "Bloodied Edge", "Two quick crimson arcs.", 8, 0xC02A2A,
						c -> { slash(c, 4.0, 150, 9f, 0.6, 0xC02A2A); Sched.at(c.server(), 4, () -> slash(c, 4.0, 150, 9f, 0.6, 0xC02A2A)); }),
				a("jailing_edge", "Jailing Edge", "A wave of dark steel sweeps the ground.", 28, 0xD04040,
						c -> Ults.groundWave(c, 0xD04040, 40, 3.0, 28f, 3.0, false))
		));

		list.add(v("emiya_alter", "emiya", "Alter", "Emiya Alter", "Black Guardian", ServantClass.ARCHER,
				"What remains when the ideal burns out.",
				a("dark_projection", "Dark Projection", "A field of tainted blades falls from above.", 24, 0xA02030,
						c -> volley(c, 40, 10f, 12.0, 0xA02030)),
				a("marked_blades", "Marked Blades", "Mark foes and fire a seeking fan.", 14, 0xFF6A6A,
						c -> { foes(c, 24, GLOWING, 8, 0); fan(c, 5, 30, 2.6, 30, 8f, 0.8, 0, false, 0xFF6A6A); }),
				a("void_shield", "Void Shield", "A shield of dead light: Absorption and Resistance.", 34, 0xB0B0C0,
						c -> { self(c, ABSORPTION, 18, 3); self(c, RESISTANCE, 10, 1); Ults.ward(c, 0xB0B0C0, 5, 8); }),
				a("dark_caladbolg", "Dark Caladbolg", "A black screw-sword that drills the land and detonates.", 22, 0x701028,
						c -> Ults.drill(c, 0x701028, 3.4, 80, 34f, 1.8, 7.0, 10))
		));

		list.add(v("cu_chulainn_alter", "cu_chulainn", "Alter", "Cú Chulainn Alter", "Beast of the Wild", ServantClass.BERSERKER,
				"A hound with nothing left but the hunt.",
				a("wicked_rush", "Wicked Rush", "A snarling dash.", 6, 0x6A3FD0,
						c -> { dash(c, 2.0, 10f, 0x6A3FD0); slash(c, 4.0, 120, 8f, 1.0, 0x6A3FD0); }),
				a("beast_howl", "Beast Howl", "A howl that shakes the land and staggers foes.", 20, 0x8A5FF0,
						c -> { nova(c, 11, 8f, 2.0, 0x8A5FF0); stun(c, 11, 4, 0x8A5FF0); }),
				a("bloodlust", "Bloodlust", "Strength III, Speed II.", 28, 0xC02A5A,
						c -> { self(c, STRENGTH, 14, 2); self(c, SPEED, 14, 1); aura(c, 0xC02A5A, 50); }),
				a("cursed_thorn", "Cursed Thorn", "A barbed spear drills through anything.", 20, 0x4A1A5A,
						c -> Ults.drill(c, 0x4A1A5A, 3.8, 80, 32f, 1.5, 6.0, 8)),
				a("ruin_charge", "Ruin Charge", "A reckless charge that leaves a crater in its wake.", 36, 0xE02A4A,
						c -> Ults.rampage(c, 0xE02A4A, 3.4, 26f, 9.0))
		));

		list.add(v("cu_chulainn_caster", "cu_chulainn", "Caster", "Cú Chulainn Caster", "Druid of the Wicker", ServantClass.CASTER,
				"Runes in one hand and a staff in the other.",
				a("rune_stones", "Rune Stones", "Three flaming rune bolts.", 8, 0xFF9A3D,
						c -> { for (int i = 0; i < 3; i++) Sched.at(c.server(), i * 3, () -> bolt(c, 2.4, 40, 8f, 0.9, 2.2, false, 0xFF9A3D)); }),
				a("frost_rune", "Frost Rune", "Foes are chilled: heavy Slowness and Weakness.", 18, 0x9FE3FF,
						c -> { foes(c, 12, SLOWNESS, 8, 3); foes(c, 12, WEAKNESS, 8, 1); aura(c, 0x9FE3FF, 40); }),
				a("arrow_ward", "Protection from Arrows", "A rune ward: Absorption and Resistance.", 32, 0x7FD4FF,
						c -> { self(c, ABSORPTION, 18, 3); self(c, RESISTANCE, 10, 1); Ults.ward(c, 0x7FD4FF, 7, 8); }),
				a("wicker_cage", "Wicker Cage", "A towering cage of fire erupts from the earth.", 26, 0xFF8A2A,
						c -> { erupt(c, 11, 16, 14f, 0xFF8A2A); burn(c, 11, 5); }),
				a("wicker_man", "Wicker Man", "A colossal pyre-giant: the arena burns.", 55, 0xFF6A1A,
						c -> Ults.supernova(c, 13, 38, 60f, 0xFF6A1A, 44))
		));

		list.add(v("scathach_skadi", "scathach", "Skadi", "Scáthach-Skadi", "Queen of Winter", ServantClass.CASTER,
				"The Land of Shadows, frozen over.",
				a("frost_spears", "Frost Spears", "A rain of ice spears.", 18, 0x9FE3FF,
						c -> volley(c, 36, 9f, 10.0, 0x9FE3FF)),
				a("blizzard_gate", "Blizzard Gate", "Step through the snow.", 8, 0xCFF5FF,
						c -> { blink(c, 18, 0xCFF5FF); aura(c, 0xCFF5FF, 20); }),
				a("glacial_wall", "Glacial Wall", "Walls of ice: Absorption and Resistance.", 32, 0xBFEFFF,
						c -> { self(c, ABSORPTION, 18, 3); self(c, RESISTANCE, 10, 1); Ults.ward(c, 0xBFEFFF, 8, 8); }),
				a("rune_of_winter", "Rune of Winter", "Foes freeze: Slowness, Weakness and Mining Fatigue.", 20, 0xAEE3FF,
						c -> { foes(c, 14, SLOWNESS, 8, 3); foes(c, 14, WEAKNESS, 8, 1); stun(c, 14, 3, 0xAEE3FF); }),
				a("absolute_zero", "Absolute Zero", "The sky itself freezes: a vast icy detonation.", 55, 0xBFEFFF,
						c -> Ults.supernova(c, 14, 40, 60f, 0xBFEFFF, 44))
		));

		list.add(v("medusa_lancer", "medusa", "Lancer", "Medusa Lancer", "Goddess of the Gorgon", ServantClass.LANCER,
				"A monstrous beauty with a spear for a promise.",
				a("serpent_dash", "Serpent Dash", "Strike like a snake.", 6, 0xB87AFF,
						c -> { dash(c, 1.8, 9f, 0xB87AFF); beam(c, 8, 1.0, 11f, 0xB87AFF, 0); }),
				a("hair_whip", "Hair Whip", "A wide lashing sweep.", 9, 0x9A5FE0,
						c -> slash(c, 6.0, 220, 12f, 1.2, 0x9A5FE0)),
				a("gorgon_stare", "Gorgon Stare", "Petrify nearby foes with Slowness and Blindness.", 22, 0xD2A8FF,
						c -> { foes(c, 14, SLOWNESS, 6, 5); foes(c, 14, BLINDNESS, 4, 0); stun(c, 14, 3, 0xD2A8FF); }),
				a("spear_of_ruin", "Spear of Ruin", "A heavy spear that bores a tunnel and detonates.", 22, 0xC47DFF,
						c -> Ults.drill(c, 0xC47DFF, 4.0, 90, 40f, 1.8, 8.5, 12)),
				a("eurybia_descent", "Eurybia Descent", "A titanic leap from above: a crater the size of a house.", 40, 0xE7C8FF,
						c -> leapSlam(c, 1.6, 1.4, 11, 30f, 0xE7C8FF))
		));

		list.add(v("jeanne_alter", "jeanne", "Alter", "Jeanne d'Arc Alter", "Dragon Witch", ServantClass.AVENGER,
				"Hatred that learned to fly a banner.",
				a("witch_flame", "Dragon Witch's Flame", "A rolling wave of black flame scorches the ground.", 9, 0xFF3B1F,
						c -> Ults.groundWave(c, 0xFF3B1F, 40, 2.6, 22f, 2.8, true)),
				a("black_flag_charge", "Black Flag Charge", "Charge with the cursed banner.", 8, 0xB02020,
						c -> { dash(c, 1.9, 9f, 0xB02020); slash(c, 5.0, 150, 10f, 1.0, 0xB02020); }),
				a("vengeful_pyre", "Vengeful Pyre", "Pillars of black fire stab up from the ground.", 18, 0xFF5A1F,
						c -> { erupt(c, 11, 14, 14f, 0xFF5A1F); burn(c, 11, 5); }),
				a("cursed_banner", "Cursed Banner", "Foes are cursed: Weakness and Wither.", 24, 0x701020,
						c -> { foes(c, 14, WEAKNESS, 10, 1); foes(c, 14, WITHER, 5, 1); aura(c, 0x701020, 40); }),
				a("hate_inferno", "Hate Inferno", "A vast storm of black lightning and fire.", 45, 0xFF2A1A,
						c -> { Ults.lightningStorm(c, 0xFF2A1A, 14, 16, 16f, true); burn(c, 12, 5); }),
				a("grondement", "Le Grondement de la Haine", "A hate-star detonates over your foes.", 60, 0xE0201A,
						c -> Ults.supernova(c, 14, 42, 64f, 0xE0201A, 46))
		));

		ALL = Collections.unmodifiableList(list);
		for (Servant sv : ALL) BY_ID.put(sv.id(), sv);
		List<Servant> pick = new ArrayList<>();
		for (Servant sv : ALL) if (sv.isBase()) pick.add(sv);
		PICKABLE = Collections.unmodifiableList(pick);
	}
}
