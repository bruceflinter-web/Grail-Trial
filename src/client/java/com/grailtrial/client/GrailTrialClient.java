package com.grailtrial.client;

import com.grailtrial.ClientHooks;
import com.grailtrial.GrailTrial;
import com.grailtrial.client.ui.AbilityHud;
import com.grailtrial.net.Net;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;

/** Client entrypoint: key bindings, packet receivers, HUD overlay, and the Holy Grail's right-click hook. */
public class GrailTrialClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		Keys.register();

		ClientHooks.openServantSelect = CastHelper::openSelect;

		ClientPlayNetworking.registerGlobalReceiver(Net.ServantSyncS2C.TYPE,
				(payload, context) -> ClientState.setServant(payload.servantId()));
		ClientPlayNetworking.registerGlobalReceiver(Net.SkinSyncS2C.TYPE,
				(payload, context) -> ClientSkins.set(payload.playerUuid(), payload.servantId()));
		ClientPlayNetworking.registerGlobalReceiver(Net.CooldownS2C.TYPE,
				(payload, context) -> ClientState.startCooldown(payload.slot(), payload.ticks()));
		ClientPlayNetworking.registerGlobalReceiver(Net.CastFxS2C.TYPE,
				(payload, context) -> ClientState.banner(payload.slot()));

		ClientPlayNetworking.registerGlobalReceiver(Net.CutsceneS2C.TYPE,
				(payload, context) -> ClientCutscene.start(payload.ticks(), payload.frames()));
		ClientPlayNetworking.registerGlobalReceiver(Net.PoseS2C.TYPE,
				(payload, context) -> PoseAnim.play(payload.playerUuid(), payload.pose(), payload.ticks()));
		ClientPlayNetworking.registerGlobalReceiver(Net.GlowS2C.TYPE,
				(payload, context) -> GlowFx.start(payload));
		ClientPlayNetworking.registerGlobalReceiver(Net.ScriptS2C.TYPE, (payload, context) -> ScriptFx.start(payload));
		GlowFx.register();
		ClientPlayNetworking.registerGlobalReceiver(Net.FxS2C.TYPE,
				(payload, context) -> ClientFx.receive(payload));

		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			ClientState.reset();
			ClientFx.reset();
			ClientSkins.reset();
			ClientCutscene.reset();
			PoseAnim.reset();
			GlowFx.reset();
		});

		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, GrailTrial.id("ability_hud"), AbilityHud::extract);
		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, GrailTrial.id("screen_fx"), ClientFx::extract);

		ClientTickEvents.END_CLIENT_TICK.register(GrailTrialClient::tick);
	}

	private static void tick(Minecraft mc) {
		ClientFx.tick(mc);
		ClientCutscene.tick(mc);
		if (mc.player != null && !mc.isPaused()) ClientState.tickCooldowns();
		if (mc.player == null) return;

		// only react to keys when no screen is open (screens handle their own keys)
		if (mc.gui.screen() == null) {
			while (Keys.SELECT.consumeClick()) CastHelper.openSelect();
			while (Keys.WHEEL.consumeClick()) CastHelper.openWheel();
			while (Keys.VARIANT_CYCLE.consumeClick()) CastHelper.cycleForm(1);
			while (Keys.VARIANT_WHEEL.consumeClick()) CastHelper.openFormWheel();
		}
		for (int i = 0; i < Keys.CAST.length; i++) {
			while (Keys.CAST[i].consumeClick()) {
				if (mc.gui.screen() == null) CastHelper.cast(i);
			}
		}
	}
}
