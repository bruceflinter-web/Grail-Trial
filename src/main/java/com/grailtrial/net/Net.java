package com.grailtrial.net;

import com.grailtrial.GrailTrial;
import com.grailtrial.logic.ServerLogic;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * All packets. Client -> Server packets only carry intent (which servant / which slot); the server
 * validates everything (grail check, cooldown, slot range), so a modified client cannot cheat.
 */
public final class Net {
	/** Scripted finishers play this many times slower than their authored tick values (server timers and client animation both use it). */
	public static final float TIME = 2.6f;
	public static int T(int ticks) { return Math.round(ticks * TIME); }

	private Net() {}

	/* ------------------------------- client -> server ------------------------------- */

	public record SelectServantC2S(String servantId) implements CustomPacketPayload {
		public static final Type<SelectServantC2S> TYPE = new Type<>(GrailTrial.id("select_servant"));
		public static final StreamCodec<RegistryFriendlyByteBuf, SelectServantC2S> CODEC =
				StreamCodec.composite(ByteBufCodecs.STRING_UTF8, SelectServantC2S::servantId, SelectServantC2S::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public record CastAbilityC2S(int slot) implements CustomPacketPayload {
		public static final Type<CastAbilityC2S> TYPE = new Type<>(GrailTrial.id("cast_ability"));
		public static final StreamCodec<RegistryFriendlyByteBuf, CastAbilityC2S> CODEC =
				StreamCodec.composite(ByteBufCodecs.VAR_INT, CastAbilityC2S::slot, CastAbilityC2S::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Variant request: a form id picks that form (variant wheel); an empty id with dir=+1/-1 cycles through the forms. */
	public record VariantC2S(String formId, int dir) implements CustomPacketPayload {
		public static final Type<VariantC2S> TYPE = new Type<>(GrailTrial.id("variant"));
		public static final StreamCodec<RegistryFriendlyByteBuf, VariantC2S> CODEC =
				StreamCodec.composite(ByteBufCodecs.STRING_UTF8, VariantC2S::formId, ByteBufCodecs.VAR_INT, VariantC2S::dir, VariantC2S::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/* ------------------------------- server -> client ------------------------------- */

	/** Tells a client which Servant they are (empty string = none). */
	public record ServantSyncS2C(String servantId) implements CustomPacketPayload {
		public static final Type<ServantSyncS2C> TYPE = new Type<>(GrailTrial.id("servant_sync"));
		public static final StreamCodec<RegistryFriendlyByteBuf, ServantSyncS2C> CODEC =
				StreamCodec.composite(ByteBufCodecs.STRING_UTF8, ServantSyncS2C::servantId, ServantSyncS2C::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** A cutscene: {@code frames} holds 6 floats per tick (camera x,y,z then look-at x,y,z). The client flies the camera along it. */
	public record CutsceneS2C(int ticks, java.util.List<Float> frames) implements CustomPacketPayload {
		public static final Type<CutsceneS2C> TYPE = new Type<>(GrailTrial.id("cutscene"));
		public static final StreamCodec<RegistryFriendlyByteBuf, CutsceneS2C> CODEC =
				StreamCodec.composite(ByteBufCodecs.VAR_INT, CutsceneS2C::ticks,
						ByteBufCodecs.FLOAT.apply(ByteBufCodecs.list(4000)), CutsceneS2C::frames, CutsceneS2C::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Plays an attack animation on a player (pose ids are defined client side in PoseAnim). */
	/** Starts a client-rendered glow effect (own geometry, drawn additively by GlowFx). */
	public record GlowS2C(int kind, int x8, int y8, int z8, int yawDeg, int ticks) implements CustomPacketPayload {
		public static final Type<GlowS2C> TYPE = new Type<>(GrailTrial.id("glow"));
		public static final StreamCodec<RegistryFriendlyByteBuf, GlowS2C> CODEC =
				StreamCodec.composite(ByteBufCodecs.VAR_INT, GlowS2C::kind, ByteBufCodecs.VAR_INT, GlowS2C::x8,
						ByteBufCodecs.VAR_INT, GlowS2C::y8, ByteBufCodecs.VAR_INT, GlowS2C::z8,
						ByteBufCodecs.VAR_INT, GlowS2C::yawDeg, ByteBufCodecs.VAR_INT, GlowS2C::ticks, GlowS2C::new);
		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** A scripted, client-rendered effect: a list of timed primitives (see fx.Script / client GlowFx). */
	public record ScriptS2C(int x8, int y8, int z8, int yawDeg, int ticks, java.util.List<Float> data) implements CustomPacketPayload {
		public static final Type<ScriptS2C> TYPE = new Type<>(GrailTrial.id("script"));
		public static final StreamCodec<RegistryFriendlyByteBuf, ScriptS2C> CODEC =
				StreamCodec.composite(ByteBufCodecs.VAR_INT, ScriptS2C::x8, ByteBufCodecs.VAR_INT, ScriptS2C::y8,
						ByteBufCodecs.VAR_INT, ScriptS2C::z8, ByteBufCodecs.VAR_INT, ScriptS2C::yawDeg,
						ByteBufCodecs.VAR_INT, ScriptS2C::ticks, ByteBufCodecs.FLOAT.apply(ByteBufCodecs.list(6000)), ScriptS2C::data,
						ScriptS2C::new);
		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public record PoseS2C(String playerUuid, int pose, int ticks) implements CustomPacketPayload {
		public static final Type<PoseS2C> TYPE = new Type<>(GrailTrial.id("pose"));
		public static final StreamCodec<RegistryFriendlyByteBuf, PoseS2C> CODEC =
				StreamCodec.composite(ByteBufCodecs.STRING_UTF8, PoseS2C::playerUuid, ByteBufCodecs.VAR_INT, PoseS2C::pose,
						ByteBufCodecs.VAR_INT, PoseS2C::ticks, PoseS2C::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Tells every client which Servant skin a player should wear (empty string = their normal skin). */
	public record SkinSyncS2C(String playerUuid, String servantId) implements CustomPacketPayload {
		public static final Type<SkinSyncS2C> TYPE = new Type<>(GrailTrial.id("skin_sync"));
		public static final StreamCodec<RegistryFriendlyByteBuf, SkinSyncS2C> CODEC =
				StreamCodec.composite(ByteBufCodecs.STRING_UTF8, SkinSyncS2C::playerUuid, ByteBufCodecs.STRING_UTF8, SkinSyncS2C::servantId, SkinSyncS2C::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public record CooldownS2C(int slot, int ticks) implements CustomPacketPayload {
		public static final Type<CooldownS2C> TYPE = new Type<>(GrailTrial.id("cooldown"));
		public static final StreamCodec<RegistryFriendlyByteBuf, CooldownS2C> CODEC =
				StreamCodec.composite(ByteBufCodecs.VAR_INT, CooldownS2C::slot, ByteBufCodecs.VAR_INT, CooldownS2C::ticks, CooldownS2C::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Triggers the cast banner / screen flash on the caster's HUD. */
	public record CastFxS2C(int slot) implements CustomPacketPayload {
		public static final Type<CastFxS2C> TYPE = new Type<>(GrailTrial.id("cast_fx"));
		public static final StreamCodec<RegistryFriendlyByteBuf, CastFxS2C> CODEC =
				StreamCodec.composite(ByteBufCodecs.VAR_INT, CastFxS2C::slot, CastFxS2C::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public static final int FX_SHAKE = 0, FX_FLASH = 1, FX_BARS = 2, FX_TINT = 3, FX_IMPACT = 4, FX_STREAKS = 5, FX_RING = 6;

	/** Screen effects: kind (shake/flash/bars/tint), an argument (intensity*100 or rgb) and a duration in ticks. */
	public record FxS2C(int kind, int arg, int ticks) implements CustomPacketPayload {
		public static final Type<FxS2C> TYPE = new Type<>(GrailTrial.id("fx"));
		public static final StreamCodec<RegistryFriendlyByteBuf, FxS2C> CODEC =
				StreamCodec.composite(ByteBufCodecs.VAR_INT, FxS2C::kind, ByteBufCodecs.VAR_INT, FxS2C::arg,
						ByteBufCodecs.VAR_INT, FxS2C::ticks, FxS2C::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/* ----------------------------------- wiring ----------------------------------- */

	/** Registers payload types (both sides) and server-side receivers. Client receivers live in the client entrypoint. */
	public static void registerCommon() {
		PayloadTypeRegistry.serverboundPlay().register(SelectServantC2S.TYPE, SelectServantC2S.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(CastAbilityC2S.TYPE, CastAbilityC2S.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(VariantC2S.TYPE, VariantC2S.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(ServantSyncS2C.TYPE, ServantSyncS2C.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(SkinSyncS2C.TYPE, SkinSyncS2C.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(CutsceneS2C.TYPE, CutsceneS2C.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(PoseS2C.TYPE, PoseS2C.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(GlowS2C.TYPE, GlowS2C.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(ScriptS2C.TYPE, ScriptS2C.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(CooldownS2C.TYPE, CooldownS2C.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(CastFxS2C.TYPE, CastFxS2C.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(FxS2C.TYPE, FxS2C.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(SelectServantC2S.TYPE,
				(payload, context) -> ServerLogic.select(context.player(), payload.servantId()));
		ServerPlayNetworking.registerGlobalReceiver(VariantC2S.TYPE,
				(payload, context) -> ServerLogic.variant(context.player(), payload.formId(), payload.dir()));
		ServerPlayNetworking.registerGlobalReceiver(CastAbilityC2S.TYPE,
				(payload, context) -> ServerLogic.cast(context.player(), payload.slot()));
	}
}
