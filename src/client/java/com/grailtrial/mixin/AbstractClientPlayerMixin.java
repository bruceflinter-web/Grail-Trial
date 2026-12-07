package com.grailtrial.mixin;

import com.grailtrial.client.ClientSkins;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerMixin {
	@Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
	private void grailtrial$servantSkin(CallbackInfoReturnable<PlayerSkin> cir) {
		PlayerSkin original = cir.getReturnValue();
		PlayerSkin replaced = ClientSkins.apply(((AbstractClientPlayer) (Object) this).getUUID(), original);
		if (replaced != original) cir.setReturnValue(replaced);
	}
}
