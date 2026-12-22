package com.starkarmory.ability.impl;

import com.starkarmory.ability.Ability;
import com.starkarmory.ability.AbilityContext;
import com.starkarmory.ability.AbilitySlot;
import com.starkarmory.ability.InputType;
import com.starkarmory.entity.MechEntity;
import com.starkarmory.recall.MechArmDelivery;
import com.starkarmory.suit.SuitAccess;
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
