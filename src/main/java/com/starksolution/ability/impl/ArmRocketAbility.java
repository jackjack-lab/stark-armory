package com.starksolution.ability.impl;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.InputType;
import com.starksolution.entity.MechEntity;
import com.starksolution.recall.MechArmDelivery;
import com.starksolution.suit.SuitAccess;
import net.minecraft.network.chat.Component;

/** A mech's whole forearm on a rocket: it flies out, hits, and comes back to the shoulder. */
public final class ArmRocketAbility extends Ability {
    public ArmRocketAbility() {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TAP).energy(8000).cooldown(600));
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        MechEntity mech = SuitAccess.drivenMech(ctx.player());
        if (mech == null) {
            hudMessage(ctx.player(), Component.translatable("hud.starkarmory.mech_only"), true);
            return false;
        }

        int arm = mech.freeArm(true);
        if (arm < 0) {
            hudMessage(ctx.player(), Component.translatable("hud.starkarmory.no_arms"), true);
            return false;
        }

        MechArmDelivery.fire(ctx.player(), mech, arm == 0, ctx.damage(this, 25.0F));
        return true;
    }
}
