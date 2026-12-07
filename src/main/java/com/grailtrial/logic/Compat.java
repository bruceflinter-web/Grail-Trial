package com.grailtrial.logic;

import com.grailtrial.Config;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * EVERY call that touches a Minecraft API likely to shift between 26.x versions is isolated here.
 * If a Minecraft/Fabric bump breaks the build, the fix is almost always one line in this file.
 */
public final class Compat {
	private Compat() {}

	/* ------------------------------ combat / movement ------------------------------ */

	public static void hurt(ServerLevel level, ServerPlayer source, LivingEntity target, float amount) {
		float scaled = (float) (amount * Config.get().damageMultiplier);
		target.hurtServer(level, level.damageSources().playerAttack(source), scaled);
	}

	public static void push(Entity e, Vec3 velocity) {
		e.setDeltaMovement(velocity);
		e.hurtMarked = true; // makes the server resend motion (needed for players)
	}

	public static void effect(LivingEntity e, Holder<MobEffect> effect, int ticks, int amplifier) {
		e.addEffect(new MobEffectInstance(effect, ticks, amplifier, false, true));
	}

	public static void ignite(LivingEntity e, int seconds) {
		e.igniteForSeconds(seconds);
	}

	public static void swing(ServerPlayer p) {
		p.swing(InteractionHand.MAIN_HAND, true);
	}

	public static boolean onGround(Entity e) {
		return e.onGround();
	}

	public static void teleport(ServerPlayer p, Vec3 to) {
		p.connection.teleport(to.x, to.y, to.z, p.getYRot(), p.getXRot());
	}

	public static boolean fits(ServerLevel level, Entity e, Vec3 pos) {
		AABB moved = e.getBoundingBox().move(pos.x - e.getX(), pos.y - e.getY(), pos.z - e.getZ());
		return level.noCollision(e, moved);
	}

	/** End of a ray: the first block hit, or the full-range point when nothing is in the way. */
	public static Vec3 rayEnd(ServerLevel level, Entity from, Vec3 start, Vec3 dir, double range) {
		Vec3 end = start.add(dir.scale(range));
		BlockHitResult r = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, from));
		return r.getType() == HitResult.Type.MISS ? end : r.getLocation();
	}

	/* ---------------------------------- particles ---------------------------------- */

	public static void particle(ServerLevel level, ParticleOptions type, Vec3 p, int count, double spread, double speed) {
		level.sendParticles(type, p.x, p.y, p.z, count, spread, spread, spread, speed);
	}

	/* ------------------------------------ sounds ------------------------------------ */

	private static void play(ServerLevel l, Vec3 p, SoundEvent s, float vol, float pitch) {
		l.playSound(null, p.x, p.y, p.z, s, SoundSource.PLAYERS, vol, pitch);
	}

	// SoundEvents constants are SoundEvent in some versions and Holder<SoundEvent> in others; both overloads compile.
	private static void play(ServerLevel l, Vec3 p, Holder<SoundEvent> s, float vol, float pitch) {
		play(l, p, s.value(), vol, pitch);
	}

	public static void sfxCharge(ServerLevel l, Vec3 p) { play(l, p, SoundEvents.BEACON_POWER_SELECT, 1.2f, 1.4f); }
	public static void sfxBeam(ServerLevel l, Vec3 p) { play(l, p, SoundEvents.BEACON_ACTIVATE, 1.6f, 0.7f); }
	public static void sfxBlast(ServerLevel l, Vec3 p) { play(l, p, SoundEvents.GENERIC_EXPLODE, 1.0f, 1.1f); }
	public static void sfxSlash(ServerLevel l, Vec3 p) { play(l, p, SoundEvents.PLAYER_ATTACK_SWEEP, 1.3f, 0.9f); }
	public static void sfxDash(ServerLevel l, Vec3 p) { play(l, p, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0f, 1.6f); }
	public static void sfxShoot(ServerLevel l, Vec3 p) { play(l, p, SoundEvents.TRIDENT_THROW, 1.1f, 1.0f); }
	public static void sfxBlink(ServerLevel l, Vec3 p) { play(l, p, SoundEvents.ENDERMAN_TELEPORT, 1.0f, 1.2f); }
	public static void sfxBuff(ServerLevel l, Vec3 p) { play(l, p, SoundEvents.PLAYER_LEVELUP, 0.9f, 1.3f); }
	public static void sfxHoly(ServerLevel l, Vec3 p) { play(l, p, SoundEvents.AMETHYST_BLOCK_CHIME, 1.5f, 0.8f); }
	public static void sfxThunder(ServerLevel l, Vec3 p) { play(l, p, SoundEvents.LIGHTNING_BOLT_THUNDER, 1.0f, 1.3f); }
	public static void sfxGate(ServerLevel l, Vec3 p) { play(l, p, SoundEvents.ENCHANTMENT_TABLE_USE, 1.4f, 0.6f); }
	public static void sfxSonic(ServerLevel l, Vec3 p) { play(l, p, SoundEvents.WARDEN_SONIC_BOOM, 2.0f, 0.8f); }
	public static void sfxRumble(ServerLevel l, Vec3 p) { play(l, p, SoundEvents.GENERIC_EXPLODE, 2.5f, 0.5f); }
	public static void sfxRoar(ServerLevel l, Vec3 p) { play(l, p, SoundEvents.ENDER_DRAGON_GROWL, 2.0f, 0.9f); }
	public static void sfxSmash(ServerLevel l, Vec3 p) { play(l, p, SoundEvents.GENERIC_EXPLODE, 1.8f, 0.7f); }
	public static void sfxSummon(ServerLevel l, Vec3 p) { play(l, p, SoundEvents.TOTEM_USE, 0.8f, 1.2f); }
}
