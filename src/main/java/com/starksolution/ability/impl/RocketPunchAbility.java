package com.starksolution.ability.impl;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.ActionPose;
import com.starksolution.ability.InputType;
import com.starksolution.recall.RocketPunchDelivery;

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
