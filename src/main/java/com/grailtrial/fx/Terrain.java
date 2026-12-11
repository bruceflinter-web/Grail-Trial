package com.grailtrial.fx;

import com.grailtrial.Config;
import com.grailtrial.GrailTrial;
import com.grailtrial.logic.Sched;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * Real destruction: carves craters and trenches, throws the removed blocks as tumbling debris, and keeps an
 * undo log per player so a test world is never ruined ({@code /grail undo}). Containers (anything with a block
 * entity), bedrock-hardness blocks and fluids are never touched.
 */
public final class Terrain {
	private Terrain() {}

	private record Entry(BlockPos pos, BlockState old) {}

	private static final class Batch {
		final ResourceKey<Level> dim;
		final List<Entry> entries = new ArrayList<>();

		Batch(ResourceKey<Level> dim) {
			this.dim = dim;
		}
	}

	private static final Map<UUID, Deque<Batch>> UNDO = new HashMap<>();
	private static final int UNDO_BLOCK_CAP = 300_000;
	private static final Random RNG = new Random();

	public static boolean enabled() {
		return Config.get().blockDamage;
	}

	static boolean canBreak(ServerLevel l, BlockPos p, BlockState s) {
		if (s.isAir()) return false;
		if (!s.getFluidState().isEmpty()) return false;
		if (s.getDestroySpeed(l, p) < 0) return false;
		return l.getBlockEntity(p) == null;
	}

	/* ------------------------------- shapes ------------------------------- */

	private static double noise(int x, int y, int z) {
		long h = x * 3129871L ^ z * 116129781L ^ y * 6643838879L;
		h = h * h * 42317861L + h * 11L;
		return ((h >> 16) & 1023) / 1023.0;
	}

	/** Ragged sphere (edges are noisy so craters look natural, not like perfect balls). */
	public static Set<BlockPos> sphere(Vec3 c, double r) {
		Set<BlockPos> out = new HashSet<>();
		int R = (int) Math.ceil(r + 1);
		int cx = (int) Math.floor(c.x), cy = (int) Math.floor(c.y), cz = (int) Math.floor(c.z);
		for (int x = -R; x <= R; x++) {
			for (int y = -R; y <= R; y++) {
				for (int z = -R; z <= R; z++) {
					double dx = cx + x + 0.5 - c.x, dy = cy + y + 0.5 - c.y, dz = cz + z + 0.5 - c.z;
					double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
					double lim = r * (0.82 + 0.28 * noise(cx + x, cy + y, cz + z));
					if (d <= lim) out.add(new BlockPos(cx + x, cy + y, cz + z));
				}
			}
		}
		return out;
	}

	/** Tunnel of the given radius along a line. */
	public static Set<BlockPos> tunnel(Vec3 a, Vec3 b, double r) {
		Set<BlockPos> out = new HashSet<>();
		Vec3 d = b.subtract(a);
		double len = d.length();
		if (len < 1e-6) return sphere(a, r);
		Vec3 step = d.scale(1.0 / len);
		double stride = Math.max(0.6, r * 0.5);
		for (double t = 0; t <= len; t += stride) {
			out.addAll(sphere(a.add(step.scale(t)), r));
		}
		return out;
	}

	/* ------------------------------- carving ------------------------------- */

	/**
	 * Remove blocks over several ticks. {@code flingFrac} is the fraction thrown out as debris (0..1),
	 * {@code power} the outward launch speed. {@code owner} gets the undo entry.
	 */
	public static int carve(ServerLevel level, UUID owner, Set<BlockPos> targets, Vec3 center, double flingFrac, double power) {
		return carve(level, owner, targets, center, flingFrac, power, 70);
	}

	/** As {@link #carve} with an explicit cap on how many blocks become flying debris (huge finishers use a few hundred). */
	public static int carve(ServerLevel level, UUID owner, Set<BlockPos> targets, Vec3 center, double flingFrac, double power, int debrisCap) {
		if (!enabled() || targets.isEmpty()) return 0;
		int cap = Math.max(100, Config.get().maxBlocksPerCast);
		if (debrisCap >= 200) cap = Math.max(cap, 120000); // finisher-sized craters
		List<BlockPos> list = new ArrayList<>(targets);
		// closest to the centre first so the hole opens from the middle outwards
		list.sort((p, q) -> Double.compare(dist2(p, center), dist2(q, center)));
		if (list.size() > cap) list = new ArrayList<>(list.subList(0, cap));

		final Batch batch = new Batch(level.dimension());
		final int per = debrisCap >= 200 ? 1600 : 700;
		final List<BlockPos> work = list;
		final int[] debrisBudget = {Config.get().debris ? debrisCap : 0};
		MinecraftServer server = level.getServer();
		int steps = (work.size() + per - 1) / per;
		for (int s = 0; s < steps; s++) {
			final int from = s * per;
			Sched.at(server, s, () -> {
				List<Debris.Spec> specs = new ArrayList<>();
				int to = Math.min(work.size(), from + per);
				for (int i = from; i < to; i++) {
					BlockPos p = work.get(i);
					BlockState st = level.getBlockState(p);
					if (!canBreak(level, p, st)) continue;
					batch.entries.add(new Entry(p.immutable(), st));
					level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16 | 32); // no neighbour cascades: far cheaper for crater-sized holes
					if (debrisBudget[0] > 0 && RNG.nextDouble() < flingFrac) {
						debrisBudget[0]--;
						specs.add(new Debris.Spec(st, Vec3.atCenterOf(p)));
					}
				}
				if (!specs.isEmpty()) Debris.launch(level, center, specs, power);
			});
		}
		Sched.at(server, steps, () -> finish(level, owner, batch));
		return list.size();
	}

	private static double dist2(BlockPos p, Vec3 c) {
		double dx = p.getX() + 0.5 - c.x, dy = p.getY() + 0.5 - c.y, dz = p.getZ() + 0.5 - c.z;
		return dx * dx + dy * dy + dz * dz;
	}

	/** Swap blocks for another state (scorch marks). Logged for undo like carving. */
	public static void paint(ServerLevel level, UUID owner, Set<BlockPos> targets, List<BlockState> palette, double chance) {
		if (!enabled() || targets.isEmpty() || palette.isEmpty()) return;
		Batch batch = new Batch(level.dimension());
		int n = 0;
		for (BlockPos p : targets) {
			if (n > 9000) break;
			if (RNG.nextDouble() > chance) continue;
			BlockState st = level.getBlockState(p);
			if (!canBreak(level, p, st)) continue;
			// only paint exposed surfaces
			if (level.getBlockState(p.above()).isAir() || level.getBlockState(p.below()).isAir()
					|| level.getBlockState(p.north()).isAir() || level.getBlockState(p.east()).isAir()) {
				batch.entries.add(new Entry(p.immutable(), st));
				level.setBlock(p, palette.get(RNG.nextInt(palette.size())), 2);
				n++;
			}
		}
		finish(level, owner, batch);
	}

	/** Exposed surface blocks (top {@code depth} layers) of a disk around {@code c}: a cheap stand-in for a full sphere. */
	public static Set<BlockPos> crust(ServerLevel l, Vec3 c, double radius, int depth) {
		Set<BlockPos> out = new HashSet<>();
		int r = (int) Math.ceil(radius);
		int cx = (int) Math.floor(c.x), cz = (int) Math.floor(c.z);
		for (int dx = -r; dx <= r; dx++) {
			for (int dz = -r; dz <= r; dz++) {
				if (dx * dx + dz * dz > radius * radius) continue;
				int x = cx + dx, z = cz + dz;
				if (!l.hasChunkAt(new BlockPos(x, 64, z))) continue;
				int top = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
				for (int k = 0; k < depth; k++) out.add(new BlockPos(x, top - k, z));
			}
		}
		return out;
	}

	/** Replace blocks through {@code f} (null result = leave alone). Exposed blocks only; logged for undo. */
	public static void transform(ServerLevel level, UUID owner, Set<BlockPos> targets, java.util.function.Function<BlockState, BlockState> f) {
		if (!enabled() || targets.isEmpty()) return;
		Batch batch = new Batch(level.dimension());
		int n = 0;
		for (BlockPos p : targets) {
			if (n > 14000) break;
			BlockState st = level.getBlockState(p);
			if (st.isAir() || !canBreak(level, p, st)) continue;
			BlockState to = f.apply(st);
			if (to == null || to == st) continue;
			batch.entries.add(new Entry(p.immutable(), st));
			level.setBlock(p, to, 2 | 16 | 32);
			n++;
		}
		finish(level, owner, batch);
	}

	private static void finish(ServerLevel level, UUID owner, Batch batch) {
		if (batch.entries.isEmpty()) return;
		Deque<Batch> q = UNDO.computeIfAbsent(owner, k -> new ArrayDeque<>());
		q.addLast(batch);
		int total = 0;
		for (Batch b : q) total += b.entries.size();
		while (total > UNDO_BLOCK_CAP && q.size() > 1) total -= q.removeFirst().entries.size();

		int secs = Config.get().restoreSeconds;
		if (secs > 0) {
			Sched.at(level.getServer(), secs * 20, () -> {
				if (q.remove(batch)) restore(level.getServer(), batch);
			});
		}
	}

	private static int restore(MinecraftServer server, Batch b) {
		ServerLevel l = server.getLevel(b.dim);
		if (l == null) return 0;
		int n = 0;
		for (int i = b.entries.size() - 1; i >= 0; i--) {
			Entry e = b.entries.get(i);
			l.setBlock(e.pos, e.old, 3);
			n++;
		}
		return n;
	}

	/** Undo the player's last {@code batches} destruction events (or everything when {@code batches <= 0}). */
	public static int undo(MinecraftServer server, UUID owner, int batches) {
		Deque<Batch> q = UNDO.get(owner);
		if (q == null) return 0;
		int total = 0;
		int left = batches <= 0 ? Integer.MAX_VALUE : batches;
		while (left-- > 0 && !q.isEmpty()) total += restore(server, q.removeLast());
		return total;
	}

	public static void clearAll() {
		UNDO.clear();
	}

	/* ------------------------------- surface helpers ------------------------------- */

	/** Top solid block surface below/above a point, or null when there is none in range. */
	public static Vec3 surface(ServerLevel l, double x, double y, double z, int up, int down) {
		BlockPos start = BlockPos.containing(x, y + up, z);
		for (int i = 0; i <= up + down; i++) {
			BlockPos p = start.below(i);
			BlockState st = l.getBlockState(p);
			if (!st.isAir() && st.getFluidState().isEmpty()) return new Vec3(x, p.getY() + 1.0, z);
		}
		return null;
	}

	/** Visual-only debris: copies of nearby surface blocks are thrown up and out (nothing is removed). */
	public static void fling(ServerLevel l, Vec3 center, double radius, int count, double power) {
		if (!Config.get().debris) return;
		List<Debris.Spec> specs = new ArrayList<>();
		for (int i = 0; i < count; i++) {
			double a = RNG.nextDouble() * Math.PI * 2;
			double r = Math.sqrt(RNG.nextDouble()) * radius;
			double x = center.x + Math.cos(a) * r, z = center.z + Math.sin(a) * r;
			Vec3 s = surface(l, x, center.y, z, 3, 5);
			if (s == null) continue;
			BlockPos bp = BlockPos.containing(s.x, s.y - 0.5, s.z);
			BlockState st = l.getBlockState(bp);
			if (st.isAir()) continue;
			specs.add(new Debris.Spec(st, new Vec3(s.x, s.y + 0.3, s.z)));
		}
		if (!specs.isEmpty()) Debris.launch(l, center, specs, power);
	}

	/** A shockwave that tears a ring-shaped trench outward from the centre. */
	public static void ringTrench(ServerLevel l, UUID owner, Vec3 center, double radius, int steps) {
		if (!enabled()) return;
		MinecraftServer server = l.getServer();
		for (int k = 1; k <= steps; k++) {
			final double r = radius * k / steps;
			Sched.at(server, k, () -> {
				Set<BlockPos> set = new HashSet<>();
				int pts = (int) Math.max(8, r * Math.PI * 2 / 1.4);
				for (int i = 0; i < pts; i++) {
					double a = i * Math.PI * 2 / pts;
					Vec3 s = surface(l, center.x + Math.cos(a) * r, center.y, center.z + Math.sin(a) * r, 3, 5);
					if (s != null) set.addAll(sphere(new Vec3(s.x, s.y - 0.2, s.z), 1.45));
				}
				carve(l, owner, set, center, 0.08, 0.55);
			});
		}
	}

	/* ------------------------------- debris ------------------------------- */

	/** Blocks thrown by an explosion: simple ballistic motion on block-display entities (no world litter). */
	static final class Debris {
		record Spec(BlockState state, Vec3 pos) {}

		private static final class Chunk {
			Disp d;
			Vec3 p, v;
		}

		static void launch(ServerLevel level, Vec3 center, List<Spec> specs, double power) {
			List<Chunk> chunks = new ArrayList<>();
			for (Spec s : specs) {
				Chunk c = new Chunk();
				String id = BuiltInRegistries.BLOCK.getKey(s.state.getBlock()).toString();
				double sc = 0.55 + RNG.nextDouble() * 0.45;
				Quat start = Quat.axis(RNG.nextDouble() - .5, RNG.nextDouble() - .5, RNG.nextDouble() - .5, RNG.nextDouble() * 3);
				c.d = Disp.block(level, s.pos, id, Xf.cube(sc).rot(start));
				c.d.anim(1, 30, Xf.cube(sc).rot(Quat.axis(RNG.nextDouble() - .5, 1, RNG.nextDouble() - .5, 2.8 + RNG.nextDouble() * 3)));
				Vec3 out = s.pos.subtract(center);
				double l = out.length();
				out = l < 0.01 ? new Vec3(0, 1, 0) : out.scale(1 / l);
				double sp = power * (0.55 + RNG.nextDouble() * 0.9);
				c.v = new Vec3(out.x * sp, 0.25 + Math.abs(out.y) * sp * 0.6 + RNG.nextDouble() * power * 0.7, out.z * sp);
				c.p = s.pos;
				chunks.add(c);
			}
			step(level, chunks, 0);
		}

		private static void step(ServerLevel level, List<Chunk> chunks, int age) {
			Sched.at(level.getServer(), 2, () -> {
				List<Chunk> alive = new ArrayList<>();
				for (Chunk c : chunks) {
					Vec3 np = c.p.add(c.v.scale(2));
					Vec3 nv = new Vec3(c.v.x * 0.97, (c.v.y - 0.16) * 0.98, c.v.z * 0.97);
					BlockPos bp = BlockPos.containing(np);
					boolean land = (!level.getBlockState(bp).isAir() && nv.y < 0) || age > 36;
					if (land) {
						try {
							level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(bp.below()).isAir() ? Blocks.STONE.defaultBlockState() : level.getBlockState(bp)),
									np.x, np.y, np.z, 6, 0.3, 0.2, 0.3, 0.05);
						} catch (Throwable ignored) {
							// particle packaging differs between versions; debris landing without dust is fine
						}
						c.d.killNow();
					} else {
						c.p = np;
						c.v = nv;
						c.d.moveTo(np);
						alive.add(c);
					}
				}
				if (!alive.isEmpty()) step(level, alive, age + 1);
			});
		}
	}
}
