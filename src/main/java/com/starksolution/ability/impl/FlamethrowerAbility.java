package com.starksolution.ability.impl;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.AbilityTargets;
import com.starksolution.ability.ActionPose;
import com.starksolution.ability.InputType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class FlamethrowerAbility extends Ability {
    private static final int DURATION = 30;
    private static final double RANGE = 7.0;

    public FlamethrowerAbility() {
        super(Ability.Properties.of(AbilitySlot.REPULSOR, InputType.TAP).energy(1500).cooldown(60).pose(ActionPose.REPULSOR_RIGHT));
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        int length = ctx.ticks(this, "duration", 40);
        ctx.state().startChannel(this, length, 1.0F);
        showPose(ctx.player(), ActionPose.REPULSOR_RIGHT, length, false);
        playSound(ctx.player(), SoundEvents.FIRECHARGE_USE, 1.0F, 0.7F);
        return true;
    }

    @Override
    public void channelTick(AbilityContext ctx, int tick) {
        ServerPlayer player = ctx.player();
        ServerLevel level = ctx.level();
        Vec3 dir = player.getLookAngle();

        for (boolean left : new boolean[]{false, true}) {
            Vec3 from = AbilityTargets.handPos(player, left);

            for (int i = 0; i < 4; i++) {
                Vec3 v = dir.scale(0.5 + level.random.nextDouble() * 0.4)
                    .add(level.random.nextGaussian() * 0.06, level.random.nextGaussian() * 0.06, level.random.nextGaussian() * 0.06);
                level.sendParticles(ParticleTypes.FLAME, from.x, from.y, from.z, 0, v.x, v.y, v.z, 1.0);
            }
        }

        if (tick % 4 == 0) {
            playSound(player, SoundEvents.BLAZE_SHOOT, 0.4F, 1.4F);
        }

        if (tick % 10 == 0) {
            Vec3 eye = player.getEyePosition();
            double range = ctx.value(this, "range", 5.0F);

            for (LivingEntity target : AbilityTargets.inCone(player, eye, dir, range, 0.8)) {
                target.setSecondsOnFire(5);
                AbilityTargets.hurtRapid(target, level.damageSources().inFire(), ctx.damage(this, 3.0F) / 2.0F);
            }
        }
    }
}
