package com.starkarmory.ability.impl;

import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.LivingEntity;
import com.starkarmory.suit.SuitPowers;
import com.starkarmory.ability.AbilityTargets;
import com.starkarmory.ability.Ability;
import com.starkarmory.ability.AbilityContext;
import com.starkarmory.ability.AbilitySlot;
import com.starkarmory.ability.ActionPose;
import com.starkarmory.ability.InputType;
import com.starkarmory.ability.Shockwave;
import com.starkarmory.registry.ModSounds;
import net.minecraft.server.level.ServerPlayer;

public final class RepulseWaveAbility extends Ability {
    private static final double RADIUS = 9.0;

    public RepulseWaveAbility() {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TAP).energy(5000).cooldown(160));
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        double radius = ctx.value(this, "radius", (float)RADIUS);
        Shockwave.blast(ctx.level(), player, player, player.position(), radius, 3.0F * ctx.damageScale(), 0.0F);
        // Everybody ends up outside the ring, whatever their distance was.
        for (LivingEntity target : ctx.level().getEntitiesOfClass(
            LivingEntity.class, player.getBoundingBox().inflate(radius), e -> AbilityTargets.canHarm(player, e) && e.distanceTo(player) <= radius
        )) {
            Vec3 away = target.position().subtract(player.position()).multiply(1.0, 0.0, 1.0);
            Vec3 dir = away.lengthSqr() < 1.0E-4 ? player.getLookAngle().multiply(1.0, 0.0, 1.0).normalize() : away.normalize();
            double push = AbilityTargets.leapSpeed(Math.max(2.0, radius + 1.0 - away.length()), 0.45);
            target.setDeltaMovement(dir.x * push, 0.45, dir.z * push);
            target.hurtMarked = true;
        }

        float cushion = ctx.value(this, "absorb", 0.0F);
        if (cushion > 0.0F) {
            SuitPowers.cushion(player, cushion);
        }

        Shockwave.effects(ctx.level(), player, player.position().add(0.0, 0.5, 0.0), radius, 1.5F, 0.4F);
        showPose(player, ActionPose.UNIBEAM, 10, false);
        playSound(player, ModSounds.SONIC_WAVE.get(), 1.5F, 0.8F);
        return true;
    }
}
