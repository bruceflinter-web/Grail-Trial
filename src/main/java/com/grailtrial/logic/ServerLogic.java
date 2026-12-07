package com.grailtrial.logic;

import com.grailtrial.Config;
import com.grailtrial.GrailTrial;
import com.grailtrial.ModItems;
import com.grailtrial.data.Ability;
import com.grailtrial.data.Servant;
import com.grailtrial.data.Servants;
import com.grailtrial.fx.Disp;
import com.grailtrial.fx.Terrain;
import com.grailtrial.net.Net;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Authoritative game state. Servant choice and cooldowns live here (server side) so multiplayer,
 * LAN and Essential-hosted worlds all behave identically and clients cannot cheat.
 * State lasts for the server session; bind again after a full restart.
 */
public final class ServerLogic {
	private ServerLogic() {}

	public static final java.util.List<String> FAILS = new java.util.ArrayList<>();
	private static final Map<UUID, String> SERVANT = new HashMap<>();
	private static final Map<UUID, long[]> COOLDOWN_END = new HashMap<>();

	public static String servantOf(ServerPlayer p) {
		return SERVANT.get(p.getUUID());
	}

	static boolean holdsGrail(ServerPlayer p) {
		return p.getMainHandItem().is(ModItems.HOLY_GRAIL) || p.getOffhandItem().is(ModItems.HOLY_GRAIL);
	}

	static boolean carriesGrail(ServerPlayer p) {
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			if (p.getInventory().getItem(i).is(ModItems.HOLY_GRAIL)) return true;
		}
		return false;
	}

	/* ------------------------------- client requests ------------------------------- */

	public static void select(ServerPlayer p, String servantId) {
		Servant s = Servants.get(servantId);
		if (s == null) return;
		if (Config.get().requireGrailToSwitch && !p.isCreative() && !holdsGrail(p)) {
			p.sendSystemMessage(Component.translatable("message.grailtrial.need_grail"));
			return;
		}
		SERVANT.put(p.getUUID(), s.id());
		COOLDOWN_END.remove(p.getUUID());
		ServerPlayNetworking.send(p, new Net.ServantSyncS2C(s.id()));
		broadcastSkin(p, s.id());
		p.sendSystemMessage(Component.translatable("message.grailtrial.bound", s.name(), s.cls().label));

		if (p.level() instanceof ServerLevel level) {
			summonFx(level, p, s.color());
		}
	}

	private static final Map<UUID, Long> TRANSFORM_END = new HashMap<>();
	private static final Map<UUID, Long> VARIANT_READY = new HashMap<>();
	/** Seconds between form changes, so the cinematic cannot be spammed. */
	private static final int VARIANT_COOLDOWN_TICKS = 100;

	/** Switch form within the character you are bound to. {@code formId} picks one; otherwise {@code dir} cycles. */
	public static void variant(ServerPlayer p, String formId, int dir) {
		String sid = SERVANT.get(p.getUUID());
		if (sid == null || !(p.level() instanceof ServerLevel level) || p.isSpectator() || !p.isAlive()) return;
		Servant cur = Servants.get(sid);
		if (cur == null) return;
		java.util.List<Servant> forms = Servants.formsOf(cur.group());
		if (forms.size() < 2) {
			p.sendSystemMessage(Component.translatable("message.grailtrial.no_variants", cur.name()));
			return;
		}
		Servant target = null;
		if (formId != null && !formId.isEmpty()) {
			target = Servants.get(formId);
			if (target == null || !target.group().equals(cur.group())) return;
		} else {
			int i = forms.indexOf(cur);
			int step = dir < 0 ? -1 : 1;
			target = forms.get(((i + step) % forms.size() + forms.size()) % forms.size());
		}
		if (target.id().equals(cur.id())) return;
		if (Config.get().requireGrailToSwitch && !p.isCreative() && !holdsGrail(p)) {
			p.sendSystemMessage(Component.translatable("message.grailtrial.need_grail"));
			return;
		}
		long now = level.getServer().getTickCount();
		if (TRANSFORM_END.getOrDefault(p.getUUID(), 0L) > now) return;
		if (VARIANT_READY.getOrDefault(p.getUUID(), 0L) > now) {
			p.sendSystemMessage(Component.translatable("message.grailtrial.variant_cooldown"));
			return;
		}
		TRANSFORM_END.put(p.getUUID(), now + Transform.TOTAL);
		VARIANT_READY.put(p.getUUID(), now + VARIANT_COOLDOWN_TICKS);
		final Servant to = target;
		Transform.play(p, level, cur, to, () -> {
			SERVANT.put(p.getUUID(), to.id());
			COOLDOWN_END.remove(p.getUUID());
			ServerPlayNetworking.send(p, new Net.ServantSyncS2C(to.id()));
			broadcastSkin(p, to.id());
			p.sendSystemMessage(Component.translatable("message.grailtrial.transformed", to.name(), to.cls().label));
		});
	}

	/** Everyone on the server sees this player wearing the Servant's skin (client-side override; no real skin data is touched). */
	private static void broadcastSkin(ServerPlayer p, String servantId) {
		if (!Config.get().servantSkins) return;
		Net.SkinSyncS2C pkt = new Net.SkinSyncS2C(p.getUUID().toString(), servantId);
		for (ServerPlayer o : p.level().getServer().getPlayerList().getPlayers()) ServerPlayNetworking.send(o, pkt);
	}

	public static void cast(ServerPlayer p, int slot) {
		String sid = SERVANT.get(p.getUUID());
		if (sid == null) return;
		Servant s = Servants.get(sid);
		if (s == null || slot < 0 || slot >= s.abilities().size()) return;
		if (p.isSpectator() || !p.isAlive()) return;
		if (!(p.level() instanceof ServerLevel level)) return;
		if (TRANSFORM_END.getOrDefault(p.getUUID(), 0L) > level.getServer().getTickCount()) return; // mid-transformation
		if (Cutscenes.busy(p, level.getServer().getTickCount())) return; // mid-cutscene

		Ability a = s.abilities().get(slot);
		long now = level.getServer().getTickCount();
		long[] ends = COOLDOWN_END.computeIfAbsent(p.getUUID(), k -> new long[8]);
		if (ends[slot] > now) { // still cooling down: tell the client the real remaining time so its display can't drift
			ServerPlayNetworking.send(p, new Net.CooldownS2C(slot, (int) (ends[slot] - now)));
			return;
		}

		int cdTicks = (int) Math.max(1, Math.round(a.cooldownTicks() * Config.get().cooldownMultiplier));
		ends[slot] = now + cdTicks;

		Compat.swing(p);
		try {
			final Fx.Ctx ctx = new Fx.Ctx(p, level, level.getServer());
			boolean finisher = slot == s.abilities().size() - 1 && !Cutscenes.busy(p, now);
			if (!(finisher && Cutscenes.ult(p, level, s, a, () -> a.cast().run(ctx)))) {
				a.cast().run(ctx);
				Cutscenes.castPose(level, p, s, slot);
			}
		} catch (Throwable t) {
			GrailTrial.LOGGER.error("Ability {} failed", a.id(), t);
			FAILS.add(a.id() + ": " + t);
		}
		ServerPlayNetworking.send(p, new Net.CooldownS2C(slot, cdTicks));
		ServerPlayNetworking.send(p, new Net.CastFxS2C(slot));
	}

	private static int undo(ServerPlayer p, int batches) {
		int n = Terrain.undo(p.level().getServer(), p.getUUID(), batches);
		p.sendSystemMessage(Component.literal(n > 0 ? "Restored " + n + " blocks." : "Nothing to restore."));
		return n;
	}

	/** Rising spiral of light when a Servant is bound. */
	private static void summonFx(ServerLevel level, ServerPlayer p, int color) {
		Vec3 o = p.position();
		Compat.sfxSummon(level, o);
		for (int k = 0; k < 14; k++) {
			final double y = k * 0.18;
			final double r = 1.6 - k * 0.07;
			final double twist = y * 3.0;
			Sched.at(level.getServer(), k, () -> {
				for (int i = 0; i < 20; i++) {
					double ang = twist + i * Math.PI * 2 / 20;
					Compat.particle(level, Fx.dust(color, 1.5f), o.add(Math.cos(ang) * r, y, Math.sin(ang) * r), 1, 0, 0);
				}
				Compat.particle(level, ParticleTypes.END_ROD, o.add(0, y + 0.2, 0), 2, 0.3, 0.02);
			});
		}
	}

	/* ----------------------------------- events ----------------------------------- */

	public static void registerEvents() {
		if (System.getenv("GRAILTRIAL_SELFTEST") != null) SelfTest.register();
		ServerTickEvents.END_SERVER_TICK.register(Sched::tick);

		ServerLifecycleEvents.SERVER_STARTED.register(Disp::purge);
		ServerLifecycleEvents.SERVER_STOPPING.register(Disp::purge);

		// Any tagged effect entity that loads without an owner is a leftover from a crash: remove it.
		ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
			if (entity.entityTags().contains(Disp.TAG) && !Disp.owns(entity.getUUID())) {
				Sched.at(world.getServer(), 1, entity::discard);
			}
		});

		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			Terrain.clearAll();
			Disp.forgetAll();
			Sched.clear();
			SERVANT.clear();
			COOLDOWN_END.clear();
			TRANSFORM_END.clear();
			VARIANT_READY.clear();
		});

		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			ServerPlayer p = handler.getPlayer();
			String sid = SERVANT.get(p.getUUID());
			if (sid != null) ServerPlayNetworking.send(p, new Net.ServantSyncS2C(sid));
			if (Config.get().servantSkins) {
				// the joiner learns everyone's skin, everyone learns the joiner's
				for (Map.Entry<UUID, String> e : SERVANT.entrySet()) {
					ServerPlayNetworking.send(p, new Net.SkinSyncS2C(e.getKey().toString(), e.getValue()));
				}
				if (sid != null) broadcastSkin(p, sid);
			}
			if (Config.get().giveGrailOnJoin && !carriesGrail(p)) {
				p.getInventory().add(new ItemStack(ModItems.HOLY_GRAIL));
			}
		});

		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			// /grail : get a Holy Grail
			dispatcher.register(Commands.literal("grail").executes(ctx -> {
				ServerPlayer p = ctx.getSource().getPlayerOrException();
				p.getInventory().add(new ItemStack(ModItems.HOLY_GRAIL));
				ctx.getSource().sendSuccess(() -> Component.translatable("message.grailtrial.given"), false);
				return 1;
			}));
			// /grail undo [batches] : put back blocks your abilities destroyed
			dispatcher.register(Commands.literal("grail")
					.then(Commands.literal("undo")
							.executes(ctx -> undo(ctx.getSource().getPlayerOrException(), 0))
							.then(Commands.argument("batches", IntegerArgumentType.integer(1, 1000))
									.executes(ctx -> undo(ctx.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(ctx, "batches")))))
					// same actions as the keybinds (also used by the CI client test)
					.then(Commands.literal("cast")
							.then(Commands.argument("slot", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, 9)).executes(ctx -> {
								cast(ctx.getSource().getPlayerOrException(), com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "slot"));
								return 1;
							})))
					.then(Commands.literal("ult").executes(ctx -> {
						ServerPlayer pl = ctx.getSource().getPlayerOrException();
						Servant sv = Servants.get(SERVANT.get(pl.getUUID()));
						if (sv != null) cast(pl, sv.abilities().size() - 1);
						return 1;
					}))
					.then(Commands.literal("form")
							.executes(ctx -> {
								variant(ctx.getSource().getPlayerOrException(), "", 1);
								return 1;
							}))
					.then(Commands.literal("clear").executes(ctx -> {
						Disp.purge(ctx.getSource().getServer());
						return 1;
					})));
			// /servant <id> : bind without the UI (still obeys the "hold the grail" rule)
			dispatcher.register(Commands.literal("servant")
					.then(Commands.argument("id", StringArgumentType.word())
							.suggests((ctx, builder) -> SharedSuggestionProvider.suggest(Servants.ids(), builder))
							.executes(ctx -> {
								ServerPlayer p = ctx.getSource().getPlayerOrException();
								select(p, StringArgumentType.getString(ctx, "id"));
								return 1;
							})));
		});
	}
}
