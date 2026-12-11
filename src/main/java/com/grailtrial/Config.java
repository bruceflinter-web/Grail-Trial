package com.grailtrial;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Server-side tuning, stored at config/grailtrial.json. On a dedicated server edit it there;
 * in an Essential/LAN world the host's file is the one that applies.
 */
public final class Config {
	/** Give every joining player a Holy Grail if they do not carry one. */
	public boolean giveGrailOnJoin = true;
	/** Must hold the Holy Grail (or be in creative) to bind/switch Servant. */
	public boolean requireGrailToSwitch = true;
	/** Abilities can damage other players. Turn off for a pure co-op test server. */
	public boolean allowPvP = true;
	/** Global damage scaling for every ability. */
	public double damageMultiplier = 1.0;
	/** Global cooldown scaling (0.5 = half cooldowns). */
	public double cooldownMultiplier = 1.0;
	/** Abilities destroy terrain (craters, trenches). Chests, spawners, bedrock and fluids are never touched. */
	public boolean blockDamage = true;
	/** Hard cap on blocks one cast may remove. */
	public int maxBlocksPerCast = 30000;
	/** Destroyed terrain grows back after this many seconds (0 = permanent; /grail undo always works). */
	public int restoreSeconds = 0;
	/** Blocks are thrown out as flying debris. */
	public boolean debris = true;
	/** Camera shake, flashes and cinematic bars sent to nearby players. */
	public boolean cameraShake = true;
	/** Show every player in their chosen Servant's skin (client-side override). */
	public boolean servantSkins = true;
	/** Draw each Servant form's extra 3D model (hair, capes, armour, gates, wings) on top of the skin (client-side). */
	public boolean servantModels = true;

	/** Cinematic finishers: camera cutscene, title card and chant on every Servant's last ability. */
	public boolean cutscenes = true;
	/** Radius of the crater a finisher tears out at its target. */
	public int finisherCraterRadius = 15;
	/** Flying debris chunks per finisher. */
	public int finisherDebris = 150;

	private static Config instance = new Config();
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	public static Config get() {
		return instance;
	}

	public static void load() {
		Path path = FabricLoader.getInstance().getConfigDir().resolve("grailtrial.json");
		try {
			if (Files.exists(path)) {
				try (Reader r = Files.newBufferedReader(path)) {
					Config loaded = GSON.fromJson(r, Config.class);
					if (loaded != null) instance = loaded;
				}
			}
			try (Writer w = Files.newBufferedWriter(path)) {
				GSON.toJson(instance, w);
			}
		} catch (Exception e) {
			GrailTrial.LOGGER.warn("Could not read/write {}; using defaults", path, e);
		}
	}
}
