package com.starksolution.ability.impl;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.ActionPose;
import com.starksolution.ability.InputType;
import com.starksolution.recall.BoneSwarmDelivery;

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
