package com.grailtrial.logic;

import com.grailtrial.data.Servant;
import com.grailtrial.fx.Pal;
import com.grailtrial.fx.Show;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import static net.minecraft.world.effect.MobEffects.*;

/**
 * The form-change cinematic. About 1.4 seconds: rune circles spin up under the caster, a pillar of light rises,
 * the screen whites out, and at the flash the skin and kit are swapped, followed by a shockwave.
 */
public final class Transform {
	private Transform() {}

	/** Ticks the whole sequence takes; abilities are locked meanwhile. */
	public static final int TOTAL = 28;
	/** Tick at which the swap happens (screen is fully white). */
	public static final int SWAP_AT = 13;

	public static void play(ServerPlayer p, ServerLevel l, Servant from, Servant to, Runnable swap) {
		Fx.Ctx c = new Fx.Ctx(p, l, l.getServer());
		Pal pf = Pal.of(from.abilities().get(from.abilities().size() - 1).color());
		Pal pt = Pal.of(to.abilities().get(to.abilities().size() - 1).color());
		Vec3 base = p.position();
		Vec3 ground = Fx.ground(c, base).add(0, 0.07, 0);

		Fx.self(c, SLOWNESS, 2, 6);
		Fx.self(c, RESISTANCE, 2, 4);
		Compat.sfxCharge(l, base);
		Compat.sfxGate(l, base);
		Show.bars(p, TOTAL + 6);
		Show.tint(p, to.abilities().get(to.abilities().size() - 1).color(), 22);

		// the old form's colours gather, the new form's circles spin up
		Show.circle(l, ground, pf, 3.4, TOTAL, 26);
		Show.circle(l, ground.add(0, 0.02, 0), pt, 2.3, TOTAL, -34);
		Show.wireSphere(l, base.add(0, 1, 0), pf, 1.5, SWAP_AT, 45);
		Sched.at(l.getServer(), 3, () -> Show.ring(l, ground, pf, 0.4, 5.5, 9));
		Sched.at(l.getServer(), 7, () -> {
			Show.ring(l, ground, pt, 0.4, 6.5, 9);
			Show.pillar(l, base, pt, 16, 1.5, 5, 12, 9);
			Compat.sfxHoly(l, base);
		});
		Sched.at(l.getServer(), SWAP_AT - 2, () -> Show.flash(p, 0xFFFFFF, 12));

		Sched.at(l.getServer(), SWAP_AT, () -> {
			swap.run();
			Vec3 now = p.position();
			Show.flare(l, now.add(0, 1, 0), pt, 7, 12);
			Show.shake(l, now, 24, 0.6, 12);
			Compat.sfxSmash(l, now);
			Compat.particle(l, ParticleTypes.END_ROD, now.add(0, 1, 0), 90, 0.7, 0.35);
			Show.expandingSphere(l, now.add(0, 1, 0), pt, 3.6, 3, 2, 6, 30);
		});
		Sched.at(l.getServer(), SWAP_AT + 2, () -> {
			Vec3 now = p.position();
			Show.ring(l, Fx.ground(c, now).add(0, 0.1, 0), pt, 0.5, 9, 8);
			Compat.sfxBuff(l, now);
		});
		Sched.at(l.getServer(), SWAP_AT + 6, () -> Show.ring(l, Fx.ground(c, p.position()).add(0, 0.1, 0), Pal.WHITE, 0.5, 12, 9));
	}
}
