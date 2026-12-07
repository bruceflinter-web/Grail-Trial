package com.grailtrial.mixin;

import com.grailtrial.client.kit.KitLayer;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin {
	@SuppressWarnings({"unchecked", "rawtypes"})
	@Inject(method = "<init>", at = @At("RETURN"))
	private void grailtrial$addKitLayer(CallbackInfo ci) {
		((LivingEntityRendererAccessor) (Object) this).grailtrial$layers()
				.add(new KitLayer((RenderLayerParent<AvatarRenderState, PlayerModel>) (Object) this));
	}
}
