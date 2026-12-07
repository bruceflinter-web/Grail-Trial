package com.grailtrial.client;

import com.grailtrial.client.ui.AbilityWheelScreen;
import com.grailtrial.client.ui.ServantSelectScreen;
import com.grailtrial.data.Servant;
import com.grailtrial.net.Net;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Client-side entry points shared by keybinds, the wheel and the HUD. The server re-validates every request. */
public final class CastHelper {
	private CastHelper() {}

	public static void cast(int slot) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return;
		Servant s = ClientState.servant();
		if (s == null) {
			mc.player.sendSystemMessage(Component.translatable("message.grailtrial.no_servant"));
			return;
		}
		if (slot < 0 || slot >= s.abilities().size()) return;
		if (ClientState.cdFraction(slot) > 0f) return;
		ClientPlayNetworking.send(new Net.CastAbilityC2S(slot));
	}

	public static void bind(String servantId) {
		ClientPlayNetworking.send(new Net.SelectServantC2S(servantId));
	}

	public static void openWheel() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return;
		Servant s = ClientState.servant();
		if (s == null) {
			mc.player.sendSystemMessage(Component.translatable("message.grailtrial.no_servant"));
			openSelect();
			return;
		}
		mc.gui.setScreen(new AbilityWheelScreen(s));
	}

	public static void openSelect() {
		Minecraft.getInstance().gui.setScreen(new ServantSelectScreen());
	}
}
