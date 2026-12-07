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

	public static final int FX_SHAKE = 0, FX_FLASH = 1, FX_BARS = 2, FX_TINT = 3;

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
