package com.grailtrial.mixin;

import com.grailtrial.client.ClientCutscene;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets a finisher cutscene override the camera position and angle (blended with the normal third-person camera). */
@Mixin(Camera.class)
public abstract class CameraMixin {
	@Shadow protected abstract void setPosition(Vec3 pos);

	@Shadow protected abstract void setRotation(float yRot, float xRot);

	@Shadow public abstract Vec3 position();

	@Shadow public abstract float yRot();

	@Shadow public abstract float xRot();

	@Inject(method = "update", at = @At("TAIL"))
	private void grailtrial$cutscene(DeltaTracker delta, CallbackInfo ci) {
		ClientCutscene.Sample s = ClientCutscene.sample(delta.getGameTimeDeltaPartialTick(false));
		if (s == null) {
			com.grailtrial.client.GlowFx.camPos = position();
			return;
		}
		Vec3 v = position();
		double a = s.alpha();
		setPosition(new Vec3(v.x + (s.pos().x - v.x) * a, v.y + (s.pos().y - v.y) * a, v.z + (s.pos().z - v.z) * a));
		float dy = s.yaw() - yRot();
		while (dy > 180) dy -= 360;
		while (dy < -180) dy += 360;
		setRotation((float) (yRot() + dy * a), (float) (xRot() + (s.pitch() - xRot()) * a));
		com.grailtrial.client.GlowFx.camPos = position();
	}
}
