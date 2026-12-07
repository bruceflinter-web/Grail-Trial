package com.grailtrial.logic;

import com.grailtrial.GrailTrial;
import net.minecraft.server.MinecraftServer;

import java.util.ArrayList;
import java.util.List;

/** Minimal server-thread tick scheduler used to animate abilities over several ticks. */
public final class Sched {
	private Sched() {}

	private record Task(long due, Runnable run) {}

	private static final List<Task> TASKS = new ArrayList<>();

	/** Run now when delay <= 0, otherwise after {@code delay} server ticks. */
	public static void at(MinecraftServer server, int delay, Runnable run) {
		if (delay <= 0) {
			safe(run);
			return;
		}
		TASKS.add(new Task(server.getTickCount() + delay, run));
	}

	public static void later(MinecraftServer server, int delay, Runnable run) {
		at(server, Math.max(1, delay), run);
	}

	public static void tick(MinecraftServer server) {
		if (TASKS.isEmpty()) return;
		long now = server.getTickCount();
		List<Task> due = new ArrayList<>();
		for (Task t : TASKS) if (t.due <= now) due.add(t);
		if (due.isEmpty()) return;
		TASKS.removeAll(due);
		for (Task t : due) safe(t.run);
	}

	public static void clear() {
		TASKS.clear();
	}

	private static void safe(Runnable r) {
		try {
			r.run();
		} catch (Throwable t) {
			GrailTrial.LOGGER.error("Scheduled ability task failed", t);
		}
	}
}
