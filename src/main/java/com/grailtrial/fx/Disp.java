package com.grailtrial.fx;

import com.grailtrial.GrailTrial;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.grailtrial.logic.Sched;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Vanilla display entities (block_display / item_display) used as a free, fully animatable "model" system.
 * They are created with the vanilla /summon command (very stable syntax) and animated with /data merge
 * using the built-in client-side interpolation, so no custom renderer is needed and every player sees them.
 */
public final class Disp {
	public static final String TAG = "gtfx";

	/** UUIDs we own. Any tagged display that loads without being in here is an orphan from a crash and is removed. */
	private static final Set<UUID> LIVE = new HashSet<>();

	public final ServerLevel level;
	public final UUID id;

	private Disp(ServerLevel level, UUID id) {
		this.level = level;
		this.id = id;
	}

	/* ------------------------------ spawning ------------------------------ */

	public static Disp block(ServerLevel level, Vec3 pos, String blockId, Xf xf) {
		return spawn(level, pos, "block_display", "block_state:{Name:\"" + fullId(blockId) + "\"}", xf, 3);
	}

	private static String fullId(String id) {
		return id.indexOf(':') >= 0 ? id : "minecraft:" + id;
	}

	/** Item display. {@code itemId} must include the namespace (e.g. grailtrial:fx_circle_gold or minecraft:diamond_sword). */
	public static Disp item(ServerLevel level, Vec3 pos, String itemId, Xf xf, boolean billboard) {
		String data = "item:{id:\"" + itemId + "\",count:1},item_display:\"fixed\""
				+ (billboard ? ",billboard:\"center\"" : "");
		return spawn(level, pos, "item_display", data, xf, 3);
	}

	private static Disp spawn(ServerLevel level, Vec3 pos, String type, String data, Xf xf, int teleport) {
		UUID id = UUID.randomUUID();
		LIVE.add(id);
		long m = id.getMostSignificantBits(), l = id.getLeastSignificantBits();
		String cmd = String.format(Locale.ROOT,
				"summon minecraft:%s %.4f %.4f %.4f {%s,UUID:[I;%d,%d,%d,%d],Tags:[\"%s\"],transformation:%s,"
						+ "brightness:{sky:15,block:15},view_range:6.0f,shadow_radius:0.0f,shadow_strength:0.0f,"
						+ "teleport_duration:%d,interpolation_duration:0}",
				type, pos.x, pos.y, pos.z, data, (int) (m >> 32), (int) m, (int) (l >> 32), (int) l, TAG, xf.snbt(), teleport);
		run(level, cmd);
		return new Disp(level, id);
	}

	/* ------------------------------ animation ------------------------------ */

	/** After {@code delay} ticks, interpolate to {@code xf} over {@code dur} ticks. Delay is clamped to >= 1 so the client sees the start pose. */
	public Disp anim(int delay, int dur, Xf xf) {
		MinecraftServer s = level.getServer();
		Sched.at(s, Math.max(1, delay), () -> {
			if (!LIVE.contains(id)) return;
			run(level, String.format(Locale.ROOT,
					"data merge entity %s {transformation:%s,start_interpolation:0,interpolation_duration:%d}",
					id, xf.snbt(), Math.max(1, dur)));
		});
		return this;
	}

	/** Swap the block shown (e.g. to flash white). */
	public Disp setBlock(int delay, String blockId) {
		MinecraftServer s = level.getServer();
		Sched.at(s, Math.max(1, delay), () -> {
			if (!LIVE.contains(id)) return;
			run(level, String.format(Locale.ROOT, "data merge entity %s {block_state:{Name:\"%s\"}}", id, fullId(blockId)));
		});
		return this;
	}

	public Disp moveTo(Vec3 p) {
		Entity e = level.getEntity(id);
		if (e != null) e.setPos(p.x, p.y, p.z);
		return this;
	}

	public Disp kill(int delay) {
		MinecraftServer s = level.getServer();
		Sched.at(s, Math.max(1, delay), this::killNow);
		return this;
	}

	public void killNow() {
		LIVE.remove(id);
		Entity e = level.getEntity(id);
		if (e != null) e.discard();
	}

	/* ------------------------------ groups ------------------------------ */

	public static void killAll(List<Disp> list, int delay) {
		for (Disp d : list) d.kill(delay);
	}

	public static void moveAll(List<Disp> list, Vec3 p) {
		for (Disp d : list) d.moveTo(p);
	}

	/* ------------------------------ plumbing ------------------------------ */

	/** Command failures seen so far (also used by the CI self-test). */
	public static final List<String> FAILURES = new ArrayList<>();

	public static void run(ServerLevel level, String cmd) {
		try {
			MinecraftServer s = level.getServer();
			CommandSourceStack src = s.createCommandSourceStack().withLevel(level).withSuppressedOutput();
			s.getCommands().getDispatcher().execute(cmd, src);
		} catch (CommandSyntaxException e) {
			String m = String.valueOf(e.getMessage());
			if (m.contains("No entity was found") || m.contains("No player was found")) return;
			fail(cmd, e.getMessage());
		} catch (Throwable t) {
			fail(cmd, t.toString());
		}
	}

	private static void fail(String cmd, String why) {
		synchronized (FAILURES) {
			if (FAILURES.size() < 40) {
				FAILURES.add(why + " :: " + (cmd.length() > 260 ? cmd.substring(0, 260) + "..." : cmd));
				GrailTrial.LOGGER.warn("FX command failed: {} :: {}", why, cmd.length() > 260 ? cmd.substring(0, 260) + "..." : cmd);
			}
		}
	}

	public static boolean owns(UUID id) {
		return LIVE.contains(id);
	}

	/** Remove every effect entity (server start/stop, or if something went wrong). */
	public static void purge(MinecraftServer server) {
		LIVE.clear();
		for (ServerLevel level : server.getAllLevels()) {
			run(level, "kill @e[tag=" + TAG + "]");
		}
	}

	public static void forgetAll() {
		LIVE.clear();
	}
}
