package com.grailtrial.mixin;

import com.grailtrial.client.PoseAnim;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Layers the scripted attack poses over the vanilla player animation (and so over the Servant's 3D kit). */
@Mixin(PlayerModel.class)
public abstract class PlayerModelMixin {
	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
	private void grailtrial$pose(AvatarRenderState state, CallbackInfo ci) {
		try {
			Minecraft mc = Minecraft.getInstance();
			if (mc.level == null) return;
			Entity e = mc.level.getEntity(state.id);
			if (e != null) PoseAnim.apply((PlayerModel) (Object) this, e.getUUID());
		} catch (Throwable ignored) {
			// never let a pose error break rendering
		}
	}
}
