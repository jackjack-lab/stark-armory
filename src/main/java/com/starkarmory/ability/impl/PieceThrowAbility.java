package com.starkarmory.ability.impl;

import com.starkarmory.ability.Ability;
import com.starkarmory.ability.AbilityContext;
import com.starkarmory.ability.AbilitySlot;
import com.starkarmory.ability.ActionPose;
import com.starkarmory.ability.InputType;
import com.starkarmory.recall.BoneSwarmDelivery;

/** One piece after the other leaves the body, hits what it is aimed at and comes back on. */
public final class PieceThrowAbility extends Ability {
    public PieceThrowAbility() {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TAP).energy(800).cooldown(12));
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        if (!BoneSwarmDelivery.throwNext(ctx.player(), ctx.suit(), ctx.damage(this, 8.0F))) {
            return false;
        }

        showPose(ctx.player(), ActionPose.REPULSOR_RIGHT, 6, false);
        return true;
    }
}
