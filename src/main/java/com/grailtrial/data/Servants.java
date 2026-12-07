package com.grailtrial.data;

import com.grailtrial.logic.Sched;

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
						c -> { dash(c, 1.7, 7f, 0xBFE3FF); slash(c, 4.0, 110, 6f, 0.7, 0xBFE3FF); }),
				a("mana_burst", "Mana Burst", "Prana surges out in a shockwave. Strength and Speed for you.", 16, 0x7FB8FF,
						c -> { nova(c, 6.5, 6f, 1.0, 0x7FB8FF); self(c, STRENGTH, 10, 1); self(c, SPEED, 10, 1); aura(c, 0x7FB8FF, 40); }),
				a("avalon", "Avalon", "Fairy sheath: heal and ward yourself with absorption.", 40, 0xFFF3B0,
						c -> { heal(c, 12f); self(c, ABSORPTION, 15, 2); self(c, REGENERATION, 8, 1); dome(c, 0xFFF3B0); }),
				a("charisma", "Charisma", "Rally allies in range: Strength and Resistance.", 30, 0xFFD966,
						c -> { team(c, 14, STRENGTH, 20, 0); team(c, 14, RESISTANCE, 20, 0); aura(c, 0xFFD966, 40); }),
				a("excalibur", "Excalibur", "Sword of promised victory: a lance of holy light.", 24, 0xFFE27A,
						c -> beam(c, 52, 2.5, 22f, 0xFFE27A, 24)),
				a("excalibur_morgan", "Excalibur Morgan", "Corrupted light: a vast, ruinous beam that scours the field.", 55, 0x7A2BC9,
						c -> beam(c, 70, 4.0, 38f, 0x7A2BC9, 40))
		));

		list.add(s("mordred", "Mordred", "Knight of Treachery", ServantClass.SABER,
				"Crimson lightning and pure ferocity.",
				a("prana_dash", "Prana Dash", "Burst forward on red lightning.", 5, 0xFF6666,
						c -> dash(c, 1.9, 6f, 0xFF6666)),
				a("rebellion_leap", "Rebellion Leap", "Vault high, crash down with a shockwave.", 12, 0xFF4444,
						c -> leapSlam(c, 0.9, 1.1, 5.5, 9f, 0xFF4444)),
				a("red_lightning", "Red Lightning Burst", "A crimson nova that hurls foes away.", 18, 0xFF3030,
						c -> nova(c, 7, 8f, 1.4, 0xFF3030)),
				a("clarent_blood_arthur", "Clarent Blood Arthur", "Red-lightning blast of the stolen sword.", 30, 0xE02020,
						c -> beam(c, 45, 3.0, 26f, 0xE02020, 26)),
				a("pride_of_rebellion", "Pride of Rebellion", "Strength III, Speed II, Resistance.", 28, 0xFF8080,
						c -> { self(c, STRENGTH, 12, 2); self(c, SPEED, 12, 1); self(c, RESISTANCE, 12, 0); aura(c, 0xFF8080, 60); })
		));

		list.add(s("nero", "Nero Claudius", "Emperor of Roses", ServantClass.SABER,
				"Flame, flair and thunderous applause.",
				a("gladiolus", "Gladiolus", "A sweeping flame-wreathed cut.", 7, 0xFF6A8A,
						c -> { slash(c, 4.5, 140, 9f, 0.9, 0xFF6A8A); burn(c, 4.5, 3); }),
				a("aestus_estus", "Aestus Estus", "Send a wave of fire racing ahead of your blade.", 14, 0xFF7A3D,
						c -> bolt(c, 1.6, 30, 12f, 1.4, 2.5, true, 0xFF7A3D)),
				a("laus_saint_claudius", "Laus Saint Claudius", "A blazing nova that sets foes alight.", 22, 0xFF8A3D,
						c -> { nova(c, 6, 7f, 1.0, 0xFF8A3D); burn(c, 6, 4); }),
				a("invictus_spiritus", "Invictus Spiritus", "Heal, resist fire and harm, ringed by roses.", 36, 0xFFB3C6,
						c -> { heal(c, 8f); self(c, RESISTANCE, 10, 1); self(c, FIRE_RESISTANCE, 20, 0); dome(c, 0xFFB3C6); }),
				a("imperial_privilege", "Imperial Privilege", "Seize the stage: Speed III and Haste III.", 26, 0xFFD27A,
						c -> { self(c, SPEED, 15, 2); self(c, HASTE, 15, 2); aura(c, 0xFFD27A, 50); })
		));

		list.add(s("musashi", "Miyamoto Musashi", "Swordmaster of Two Heavens", ServantClass.SABER,
				"Calm eyes, impossible speed.",
				a("niten_ichiryu", "Niten Ichiryu", "Two sword-strokes in quick succession.", 6, 0x69E0D0,
						c -> { slash(c, 4.0, 120, 6f, 0.5, 0x69E0D0); Sched.at(c.server(), 5, () -> slash(c, 4.0, 120, 7f, 0.6, 0x69E0D0)); }),
				a("iai_dash", "Iai Dash", "Draw and cut through the line in front of you.", 7, 0x8FF0E0,
						c -> dash(c, 2.1, 8f, 0x8FF0E0)),
				a("shukuchi", "Shukuchi", "Close the distance instantly.", 9, 0x69E0D0,
						c -> blink(c, 13, 0x69E0D0)),
				a("ichi_no_tachi", "Ichi no Tachi", "A single, piercing cut of pure intent.", 15, 0xAFFFF2,
						c -> bolt(c, 2.6, 28, 17f, 1.0, 0, true, 0xAFFFF2)),
				a("tengan", "Tengan", "Perfect insight: Speed, Strength, night sight, and marks foes.", 30, 0x69E0D0,
						c -> { self(c, SPEED, 12, 1); self(c, STRENGTH, 12, 0); self(c, NIGHT_VISION, 20, 0); foes(c, 24, GLOWING, 8, 0); })
		));

		/* ------------------------------------------------------------ ARCHER ----------------------------------------------------------- */

		list.add(s("gilgamesh", "Gilgamesh", "King of Heroes", ServantClass.ARCHER,
				"The treasury of Babylon opens at his word.",
				a("gate_of_babylon", "Gate of Babylon", "Open the treasury: a barrage rains onto your target.", 20, 0xFFD84A,
						c -> volley(c, 28, 7f, 7.0, 0xFFD84A)),
				a("enkidu", "Enkidu", "Heavenly chains drag foes in and bind them.", 22, 0xB8FFD0,
						c -> { pull(c, 11, 0.9, 0xB8FFD0); stun(c, 9, 5, 0xB8FFD0); }),
				a("vimana_descent", "Vimana Descent", "Soar up, then smash down in gold.", 14, 0xFFC93D,
						c -> leapSlam(c, 1.3, 0.6, 6, 10f, 0xFFC93D)),
				a("golden_rule", "Golden Rule", "Absorption, Regeneration and Resistance.", 34, 0xFFE27A,
						c -> { self(c, ABSORPTION, 20, 3); self(c, REGENERATION, 10, 1); self(c, RESISTANCE, 10, 0); dome(c, 0xFFE27A); }),
				a("enuma_elish", "Enuma Elish", "Sword of Rupture: a roaring beam that tears the sky.", 60, 0xFF4040,
						c -> beam(c, 75, 4.5, 40f, 0xFF4040, 50))
		));

		list.add(s("emiya", "Emiya", "Counter Guardian", ServantClass.ARCHER,
				"Projection, precision and a thousand blades.",
				a("caladbolg", "Caladbolg", "A spiralling sword shot that detonates on impact.", 18, 0xFF6A5A,
						c -> bolt(c, 2.8, 52, 22f, 1.0, 3.2, false, 0xFF6A5A)),
				a("kanshou_bakuya", "Kanshou & Bakuya", "Twin blades carve a wide arc, twice.", 6, 0xE5E5FF,
						c -> { slash(c, 3.6, 150, 7f, 0.5, 0xE5E5FF); Sched.at(c.server(), 4, () -> slash(c, 3.6, 150, 7f, 0.5, 0xE5E5FF)); }),
				a("rho_aias", "Rho Aias", "Seven petals of defence: heavy absorption and resistance.", 38, 0xFFB3E6,
						c -> { self(c, ABSORPTION, 20, 4); self(c, RESISTANCE, 8, 2); dome(c, 0xFFB3E6); }),
				a("hawks_eye", "Hawk's Eye", "Mark every foe in sight and sharpen your senses.", 24, 0xFFD27A,
						c -> { foes(c, 32, GLOWING, 10, 0); self(c, NIGHT_VISION, 20, 0); self(c, SPEED, 8, 0); }),
				a("unlimited_blade_works", "Unlimited Blade Works", "Rain a field of swords upon the battlefield.", 40, 0xC8D8FF,
						c -> volley(c, 22, 8f, 9.0, 0xC8D8FF)),
				a("broken_phantasm", "Broken Phantasm", "Overcharge a shot into a massive blast.", 26, 0xFF9A5A,
						c -> bolt(c, 3.0, 55, 30f, 1.0, 4.2, false, 0xFF9A5A))
		));

		/* ------------------------------------------------------------ LANCER ----------------------------------------------------------- */

		list.add(s("cu_chulainn", "Cú Chulainn", "Hound of Light", ServantClass.LANCER,
				"Swift, relentless and deadly accurate.",
				a("gae_bolg", "Gáe Bolg", "A cursed spear that seeks its mark.", 14, 0xD04A4A,
						c -> bolt(c, 3.2, 60, 24f, 1.3, 0, false, 0xD04A4A)),
				a("rune_ansuz", "Rune of Flame", "A flame rune detonates in a ring.", 16, 0xFF9A3D,
						c -> { nova(c, 6, 8f, 1.1, 0xFF9A3D); burn(c, 6, 4); }),
				a("piercing_thrust", "Piercing Thrust", "Lunge forward and run a foe through.", 6, 0x9EC8FF,
						c -> { dash(c, 1.6, 6f, 0x9EC8FF); beam(c, 7, 1.1, 12f, 0x9EC8FF, 0); }),
				a("agility", "Agility", "Speed IV and soaring jumps.", 24, 0x7FD4FF,
						c -> { self(c, SPEED, 14, 3); self(c, JUMP_BOOST, 14, 2); aura(c, 0x7FD4FF, 40); }),
				a("battle_continuation", "Battle Continuation", "Refuse to fall: heal, regenerate, resist.", 36, 0xFF8F8F,
						c -> { heal(c, 10f); self(c, REGENERATION, 10, 2); self(c, RESISTANCE, 8, 1); dome(c, 0xFF8F8F); })
		));

		list.add(s("scathach", "Scáthach", "Queen of the Land of Shadows", ServantClass.LANCER,
				"Teacher of heroes, mistress of the rune-spear.",
				a("gae_bolg_alt", "Gáe Bolg Alternative", "A crimson spear hurled with terrible force.", 20, 0xFF2D55,
						c -> bolt(c, 3.6, 70, 28f, 1.3, 3.0, false, 0xFF2D55)),
				a("gate_of_skye", "Gate of Skye", "Slip through shadow to a point ahead.", 9, 0xB052E0,
						c -> blink(c, 16, 0xB052E0)),
				a("spear_flurry", "Spear Flurry", "A rapid double sweep that clears the area.", 8, 0xD59BFF,
						c -> { slash(c, 5.0, 200, 8f, 0.9, 0xD59BFF); Sched.at(c.server(), 4, () -> slash(c, 5.0, 200, 8f, 0.9, 0xD59BFF)); }),
				a("land_of_shadows", "Land of Shadows", "Pull foes into the dark, then bind them.", 24, 0x7A3FB0,
						c -> { pull(c, 9, 0.8, 0x7A3FB0); stun(c, 8, 4, 0x7A3FB0); }),
				a("primordial_rune", "Primordial Rune", "Strength, Speed and Resistance.", 28, 0xE0B3FF,
						c -> { self(c, STRENGTH, 14, 1); self(c, SPEED, 14, 1); self(c, RESISTANCE, 14, 0); aura(c, 0xE0B3FF, 50); })
		));

		/* ------------------------------------------------------------ RIDER ------------------------------------------------------------ */

		list.add(s("medusa", "Medusa", "The Gorgon", ServantClass.RIDER,
				"A gaze that turns hearts to stone.",
				a("breaker_gorgon", "Breaker Gorgon", "A petrifying gaze: Slowness and Blindness around you.", 22, 0xC47DFF,
						c -> { foes(c, 14, SLOWNESS, 6, 5); foes(c, 14, BLINDNESS, 4, 0); stun(c, 14, 3, 0xC47DFF); }),
				a("nail_chain", "Chain Dagger", "Hurl a chained dagger and haul foes in.", 12, 0xB8A0FF,
						c -> { bolt(c, 2.6, 28, 9f, 1.0, 0, false, 0xB8A0FF); pull(c, 9, 0.7, 0xB8A0FF); }),
				a("bellerophon", "Bellerophon", "A blazing charge on winged light.", 18, 0xE7C8FF,
						c -> dash(c, 2.8, 14f, 0xE7C8FF)),
				a("pegasus_leap", "Pegasus Leap", "Take flight, then dive onto your prey.", 14, 0xFFFFFF,
						c -> leapSlam(c, 1.4, 1.2, 6, 12f, 0xFFFFFF)),
				a("cybele", "Cybele", "Strength for you, Weakness and Slowness for foes nearby.", 30, 0xA06BFF,
						c -> { self(c, STRENGTH, 12, 1); foes(c, 12, WEAKNESS, 10, 1); foes(c, 12, SLOWNESS, 8, 1); aura(c, 0xA06BFF, 50); })
		));

		/* ------------------------------------------------------------ CASTER ----------------------------------------------------------- */

		list.add(s("medea", "Medea", "Witch of Betrayal", ServantClass.CASTER,
				"Ancient high-speed incantations.",
				a("divine_words", "High-Speed Divine Words", "A burst of five arcane bolts.", 10, 0x8F7BFF,
						c -> { for (int i = 0; i < 5; i++) Sched.at(c.server(), i * 3, () -> bolt(c, 2.4, 40, 6f, 0.9, 1.2, false, 0x8F7BFF)); }),
				a("rule_breaker", "Rule Breaker", "A cursed blade that weakens what it cuts.", 12, 0xFFB3FF,
						c -> { slash(c, 3.2, 90, 10f, 0.4, 0xFFB3FF); foes(c, 4, WEAKNESS, 8, 2); }),
				a("temple", "Territory: Temple", "A sanctuary that heals you and allies.", 34, 0x9BFFC8,
						c -> { team(c, 12, REGENERATION, 15, 1); heal(c, 8f); aura(c, 0x9BFFC8, 80); dome(c, 0x9BFFC8); }),
				a("sky_magic", "Sky Magic", "Call a column of light onto your target.", 18, 0xB89CFF,
						c -> sky(c, 30, 5, 20f, 0xB89CFF, 20)),
				a("hecatic_graea", "Hecatic Graea", "A barrage of magic rains from the heavens.", 40, 0xB28CFF,
						c -> volley(c, 18, 8f, 6.5, 0xB28CFF)),
				a("spatial_shift", "Spatial Shift", "Teleport a long way ahead.", 10, 0x8F7BFF,
						c -> blink(c, 18, 0x8F7BFF))
		));

		list.add(s("merlin", "Merlin", "Mage of Flowers", ServantClass.CASTER,
				"Dream-weaver of Avalon.",
				a("garden_of_avalon", "Garden of Avalon", "Flowers bloom: heal and regenerate allies.", 34, 0x9FE3A5,
						c -> { team(c, 14, REGENERATION, 20, 1); team(c, 14, ABSORPTION, 15, 1); heal(c, 10f); dome(c, 0x9FE3A5); }),
				a("dream_sleep", "Dream of Sleep", "Foes grow drowsy, blind and sluggish.", 24, 0xB6B3FF,
						c -> { foes(c, 12, SLOWNESS, 8, 5); foes(c, 12, BLINDNESS, 5, 0); foes(c, 12, WEAKNESS, 8, 1); }),
				a("flower_barrage", "Flower Barrage", "Petal-bright pillars burst from the ground.", 18, 0xFFB7E0,
						c -> erupt(c, 9, 12, 9f, 0xFFB7E0)),
				a("illusion_step", "Illusion Step", "Vanish and reappear ahead, briefly unseen.", 14, 0xC5FFD6,
						c -> { blink(c, 20, 0xC5FFD6); self(c, INVISIBILITY, 4, 0); }),
				a("starfall", "Starfall", "A star descends on your target.", 36, 0xFFF1A8,
						c -> sky(c, 35, 6, 24f, 0xFFF1A8, 25))
		));

		/* ----------------------------------------------------------- ASSASSIN ---------------------------------------------------------- */

		list.add(s("hassan", "Hassan-i-Sabbah", "Hundred Faces of the Mountain", ServantClass.ASSASSIN,
				"Silent steps. A single, certain heartbeat.",
				a("presence_concealment", "Presence Concealment", "Vanish from sight with a surge of speed.", 24, 0x9AA3B8,
						c -> { self(c, INVISIBILITY, 12, 0); self(c, SPEED, 12, 1); }),
				a("shadow_step", "Shadow Step", "A short, silent jump through the dark.", 8, 0x6B7388,
						c -> blink(c, 14, 0x6B7388)),
				a("venom_daggers", "Venom Daggers", "Fan out five throwing blades.", 9, 0x7BD07B,
						c -> fan(c, 5, 40, 2.4, 22, 5f, 0.8, 0, false, 0x7BD07B)),
				a("delusional_heartbeat", "Delusional Heartbeat", "A close-range strike that stops the heart.", 26, 0xA10F2B,
						c -> beam(c, 10, 1.0, 32f, 0xA10F2B, 12)),
				a("self_modification", "Self-Modification", "Mend wounds and quicken the blood.", 30, 0xC4CCE0,
						c -> { heal(c, 8f); self(c, REGENERATION, 8, 1); self(c, SPEED, 10, 1); })
		));

		/* ---------------------------------------------------------- BERSERKER ---------------------------------------------------------- */

		list.add(s("heracles", "Heracles", "Greatest of Heroes", ServantClass.BERSERKER,
				"Nine lives, endless might.",
				a("axe_sweep", "Axe-Sword Sweep", "A colossal sweep that smashes everything nearby.", 7, 0xE8843A,
						c -> slash(c, 5.5, 220, 14f, 1.4, 0xE8843A)),
				a("mad_enhancement", "Mad Enhancement", "Leap and slam down with titanic force.", 14, 0xD9753A,
						c -> leapSlam(c, 1.2, 0.5, 7.5, 16f, 0xD9753A)),
				a("hundred_heads", "Shooting Hundred Heads", "A fan of nine devastating strikes.", 22, 0xFFB36B,
						c -> fan(c, 9, 70, 2.4, 20, 9f, 1.0, 1.5, false, 0xFFB36B)),
				a("berserk_roar", "Berserk Roar", "A shockwave that staggers foes.", 26, 0xFF6A3D,
						c -> { nova(c, 9, 4f, 1.6, 0xFF6A3D); stun(c, 9, 4, 0xFF6A3D); self(c, STRENGTH, 12, 2); }),
				a("nine_lives", "Nine Lives", "Heavy absorption, Regeneration and Resistance.", 45, 0xFFD27A,
						c -> { self(c, ABSORPTION, 30, 4); self(c, REGENERATION, 10, 1); self(c, RESISTANCE, 15, 1); dome(c, 0xFFD27A); })
		));

		/* ------------------------------------------------------------- RULER ------------------------------------------------------------ */

		list.add(s("jeanne", "Jeanne d'Arc", "The Saint", ServantClass.RULER,
				"Her banner leads the way.",
				a("luminosite_eternelle", "Luminosité Éternelle", "A holy banner shields allies from harm.", 30, 0xF3E9B0,
						c -> { team(c, 14, RESISTANCE, 15, 1); team(c, 14, ABSORPTION, 15, 2); dome(c, 0xF3E9B0); }),
				a("divine_judgement", "Divine Judgement", "Holy light falls upon your target.", 20, 0xFFF6C0,
						c -> sky(c, 32, 6, 22f, 0xFFF6C0, 20)),
				a("saint_charisma", "Charisma", "Inspire allies: Strength and Speed.", 28, 0xFFE27A,
						c -> { team(c, 14, STRENGTH, 20, 0); team(c, 14, SPEED, 20, 1); aura(c, 0xFFE27A, 40); }),
				a("saints_grace", "Saint's Grace", "Heal yourself and regenerate allies.", 32, 0xBFFFD8,
						c -> { heal(c, 14f); team(c, 12, REGENERATION, 12, 2); dome(c, 0xBFFFD8); }),
				a("banner_charge", "Banner Charge", "Charge forward, flag high.", 10, 0xFFFFFF,
						c -> { dash(c, 1.7, 6f, 0xFFFFFF); slash(c, 4.0, 120, 7f, 0.8, 0xFFFFFF); })
		));

		ALL = Collections.unmodifiableList(list);
		for (Servant sv : ALL) BY_ID.put(sv.id(), sv);
	}
}
