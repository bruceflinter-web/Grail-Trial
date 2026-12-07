package com.grailtrial.logic;

import com.grailtrial.Config;
import com.grailtrial.GrailTrial;
import com.grailtrial.data.Servant;
import com.grailtrial.data.Servants;
import com.grailtrial.fx.Disp;
import com.grailtrial.fx.Terrain;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * CI-only: when the environment variable GRAILTRIAL_SELFTEST is set, a headless server boots, a fake player
 * casts every ability of every Servant, and the result is printed as "SELFTEST ..." lines. It never runs for players.
 */
final class SelfTest {
	private SelfTest() {}

	static void register() {
		ServerLifecycleEvents.SERVER_STARTED.register(SelfTest::start);
	}

	private static void start(MinecraftServer server) {
		GrailTrial.LOGGER.info("SELFTEST starting");
		final Thread serverThread = Thread.currentThread();
		Thread wd = new Thread(() -> {
			StackTraceElement[] last = null;
			while (true) {
				try { Thread.sleep(15000); } catch (InterruptedException e) { return; }
				StackTraceElement[] now = serverThread.getStackTrace();
				if (last != null && java.util.Arrays.equals(last, now) && now.length > 0) {
					StringBuilder sb = new StringBuilder("SELFTEST WATCHDOG server thread stuck at:");
					for (int i = 0; i < Math.min(now.length, 25); i++) sb.append("\n    at ").append(now[i]);
					GrailTrial.LOGGER.info(sb.toString());
				}
				last = now;
			}
		}, "selftest-watchdog");
		wd.setDaemon(true);
		wd.start();
		Config.get().requireGrailToSwitch = false;
		ServerLevel level = server.overworld();
		for (int cx = -5; cx <= 5; cx++) for (int cz = -5; cz <= 5; cz++) level.setChunkForced(cx, cz, true);
		// wait a few ticks so the chunks exist, then begin
		Sched.at(server, 60, () -> begin(server, level));
	}

	private static void reposition(ServerLevel level, ServerPlayer fp) {
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0);
		fp.setPos(0.5, y, 0.5);
		fp.setYRot(0f);
		fp.setXRot(0f);
		fp.setDeltaMovement(Vec3.ZERO);
		fp.setHealth(20f);
	}

	private static void begin(MinecraftServer server, ServerLevel level) {
		ServerPlayer fp = FakePlayer.get(level);
		reposition(level, fp);
		int t = 0;
		int total = 0;
		final int spacing = 55;
		for (Servant sv : Servants.ALL) {
			final int base = t;
			Sched.at(server, base, () -> ServerLogic.select(fp, sv.id()));
			t += 2;
			for (int i = 0; i < sv.abilities().size(); i++) {
				final int slot = i;
				final String label = sv.id() + "/" + sv.abilities().get(i).id();
				Sched.at(server, t, () -> {
					reposition(level, fp);
					Disp.run(level, "kill @e[type=minecraft:zombie]");
					int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0);
					for (int z : new int[]{7, 13, 20}) {
						Disp.run(level, "summon minecraft:zombie 0.5 " + y + " " + (z + 0.5) + " {NoAI:1b,PersistenceRequired:1b}");
					}
					int before = ServerLogic.FAILS.size() + Disp.FAILURES.size();
					ServerLogic.cast(fp, slot);
					GrailTrial.LOGGER.info("SELFTEST cast {} (new failures so far: {})", label, ServerLogic.FAILS.size() + Disp.FAILURES.size() - before);
				});
				t += spacing;
				total++;
			}
		}
		final int totalCasts = total;
		// every finisher set-piece (the real casts above use the plain ability because a fake player has no camera)
		for (Servant sv : Servants.ALL) {
			Finishers.Def def = Finishers.get(sv.id());
			if (def == null) {
				ServerLogic.FAILS.add("no finisher defined for " + sv.id());
				continue;
			}
			Sched.at(server, t, () -> {
				reposition(level, fp);
				int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 22);
				int before = ServerLogic.FAILS.size() + Disp.FAILURES.size();
				try {
					def.run().go(new Fx.Ctx(fp, level, server), new Vec3(0.5, y, 22.5), new Vec3(0, 0, 1), fp.position());
				} catch (Throwable ex) {
					ServerLogic.FAILS.add("finisher " + sv.id() + ": " + ex);
				}
				GrailTrial.LOGGER.info("SELFTEST finisher {} (new failures so far: {})", sv.id(), ServerLogic.FAILS.size() + Disp.FAILURES.size() - before);
			});
			t += 190;
		}
		// form-change test: every character with variants cycles to its next form
		java.util.Set<String> seen = new java.util.HashSet<>();
		for (Servant sv : Servants.ALL) {
			if (!sv.isBase() || !seen.add(sv.group())) continue;
			java.util.List<Servant> forms = Servants.formsOf(sv.group());
			if (forms.size() < 2) continue;
			final Servant base = sv;
			final String expect = forms.get(1).id();
			Sched.at(server, t, () -> {
				reposition(level, fp);
				ServerLogic.select(fp, base.id());
				ServerLogic.variant(fp, "", 1);
			});
			Sched.at(server, t + 40, () -> {
				String now = ServerLogic.servantOf(fp);
				GrailTrial.LOGGER.info("SELFTEST transform {} -> {} (expected {})", base.id(), now, expect);
				if (!expect.equals(now)) ServerLogic.FAILS.add("transform " + base.id() + " ended as " + now + " expected " + expect);
			});
			t += 110;
		}
		Sched.at(server, t + 200, () -> {
			int leftovers = 0;
			for (Entity e : level.getAllEntities()) if (e.entityTags().contains(Disp.TAG)) leftovers++;
			int restored = Terrain.undo(server, fp.getUUID(), 0);
			boolean ok = ServerLogic.FAILS.isEmpty() && Disp.FAILURES.isEmpty();
			GrailTrial.LOGGER.info("SELFTEST SUMMARY casts={} abilityErrors={} commandFailures={} leftoverFx={} undoRestoredBlocks={}",
					totalCasts, ServerLogic.FAILS.size(), Disp.FAILURES.size(), leftovers, restored);
			for (String f : ServerLogic.FAILS) GrailTrial.LOGGER.info("SELFTEST ABILITY-ERROR {}", f);
			for (String f : Disp.FAILURES) GrailTrial.LOGGER.info("SELFTEST COMMAND-FAILURE {}", f);
			GrailTrial.LOGGER.info(ok ? "SELFTEST PASS" : "SELFTEST FAIL");
			server.halt(false);
		});
	}
}
