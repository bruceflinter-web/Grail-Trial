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

	/** Cycle to the next (dir=+1) or previous (-1) form of the current character. */
	public static void cycleForm(int dir) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return;
		if (ClientState.servant() == null) {
			mc.player.sendSystemMessage(Component.translatable("message.grailtrial.no_servant"));
			return;
		}
		ClientPlayNetworking.send(new Net.VariantC2S("", dir));
	}

	public static void pickForm(String formId) {
		ClientPlayNetworking.send(new Net.VariantC2S(formId, 0));
	}

	public static void openFormWheel() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return;
		Servant s = ClientState.servant();
		if (s == null) {
			mc.player.sendSystemMessage(Component.translatable("message.grailtrial.no_servant"));
			return;
		}
		java.util.List<Servant> forms = com.grailtrial.data.Servants.formsOf(s.group());
		if (forms.size() < 2) {
			mc.player.sendSystemMessage(Component.translatable("message.grailtrial.no_variants", s.name()));
			return;
		}
		mc.gui.setScreen(new com.grailtrial.client.ui.VariantWheelScreen(forms, s));
	}

	public static void openSelect() {
		Minecraft.getInstance().gui.setScreen(new ServantSelectScreen());
	}
}
