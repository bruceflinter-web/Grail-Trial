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
		return new Servant(id, name, title, cls, cls.color, flavor, List.of(abilities));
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
						c -> Ults.swordBeam(c, "minecraft:golden_sword", 90, 3.2, 42f, 0xFFE27A, 26)),
				a("excalibur_morgan", "Excalibur Morgan", "Corrupted light: a colossal black-gold beam that annihilates the terrain in its path.", 55, 0x5A2A9A,
						c -> Ults.swordBeam(c, "minecraft:netherite_sword", 115, 4.8, 62f, 0x5A2A9A, 36))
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
				a("unlimited_blade_works", "Unlimited Blade Works", "Rain a field of swords upon the battlefield.", 40, 0xC8D8FF,
						c -> volley(c, 42, 10f, 12.0, 0xC8D8FF)),
				a("broken_phantasm", "Broken Phantasm", "Overcharge a shot into a massive blast.", 26, 0xFF9A5A,
						c -> bolt(c, 3.0, 60, 36f, 1.0, 7.5, false, 0xFF9A5A))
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

		ALL = Collections.unmodifiableList(list);
		for (Servant sv : ALL) BY_ID.put(sv.id(), sv);
	}
}
