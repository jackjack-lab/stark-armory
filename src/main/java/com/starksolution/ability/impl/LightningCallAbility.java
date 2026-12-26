package com.starksolution.ability.impl;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.AbilityTargets;
import com.starksolution.ability.ActionPose;
import com.starksolution.ability.InputType;
import java.util.Comparator;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.phys.Vec3;

public final class LightningCallAbility extends Ability {
    private static final double RANGE = 48.0;

    public LightningCallAbility() {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TAP).energy(8000).cooldown(100).pose(ActionPose.REPULSOR_RIGHT));
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        Vec3 eye = player.getEyePosition();
        Vec3 end = AbilityTargets.beamEnd(ctx.level(), player, eye, player.getLookAngle(), 48.0);
        Vec3 strike = AbilityTargets.alongBeam(ctx.level(), player, eye, end, 0.8)
            .stream()
            .min(Comparator.comparingDouble(e -> e.distanceToSqr(player)))
            .map(Entity::position)
            .orElse(end);
        if (strike.distanceTo(player.position()) < 3.0) {
            return false;
        }

        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(ctx.level());
        if (bolt == null) {
            return false;
        }

        bolt.moveTo(strike.x, strike.y, strike.z);
        bolt.setCause(player);
        ctx.level().addFreshEntity(bolt);
        showPose(player, ActionPose.REPULSOR_RIGHT, 10, false);
        return true;
    }
}
