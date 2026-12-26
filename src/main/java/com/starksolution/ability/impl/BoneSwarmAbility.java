package com.starksolution.ability.impl;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.AbilityTargets;
import com.starksolution.ability.InputType;
import com.starksolution.recall.BoneSwarmDelivery;
import java.util.Comparator;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;

public final class BoneSwarmAbility extends Ability {
    private static final double RANGE = 16.0;
    private static final int MAX_TARGETS = 6;

    public BoneSwarmAbility() {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TAP).energy(6000).cooldown(300));
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        List<LivingEntity> targets = player.serverLevel()
            .getEntitiesOfClass(
                LivingEntity.class,
                player.getBoundingBox().inflate(16.0),
                e -> e instanceof Enemy && AbilityTargets.canHarm(player, e) && e.distanceTo(player) <= 16.0 && player.hasLineOfSight(e)
            )
            .stream()
            .sorted(Comparator.comparingDouble(e -> e.distanceToSqr(player)))
            .limit(6L)
            .toList();
        if (targets.isEmpty()) {
            hudMessage(player, Component.translatable("hud.starkarmory.no_targets"), true);
            return false;
        } else {
            return BoneSwarmDelivery.fire(player, ctx.suit(), targets, 10.0F * ctx.damageScale());
        }
    }
}
