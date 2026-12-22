package com.starkarmory.ability.impl;

import com.starkarmory.ability.Ability;
import com.starkarmory.ability.AbilityContext;
import com.starkarmory.ability.AbilitySlot;
import com.starkarmory.ability.ActionPose;
import com.starkarmory.ability.InputType;
import com.starkarmory.recall.RocketPunchDelivery;

public final class RocketPunchAbility extends Ability {
    private static final float DAMAGE = 12.0F;

    public RocketPunchAbility() {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TAP).energy(1500).cooldown(16).pose(ActionPose.REPULSOR_RIGHT));
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        if (!RocketPunchDelivery.fire(ctx.player(), ctx.suit(), 12.0F * ctx.damageScale())) {
            return false;
        }

        showPose(ctx.player(), ActionPose.REPULSOR_RIGHT, 8, false);
        return true;
    }
}
