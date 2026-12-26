package com.starksolution.ability.impl;

import com.starksolution.ability.AbilityTuning;
import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.ActionPose;
import com.starksolution.ability.InputType;
import com.starksolution.ability.MechRubble;
import com.starksolution.ability.Shockwave;
import com.starksolution.entity.MechEntity;
import com.starksolution.registry.ModSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

public final class GroundSlamAbility extends Ability {
    private static final float DAMAGE = 10.0F;

    public GroundSlamAbility() {
        super(Ability.Properties.of(AbilitySlot.MISSILES, InputType.TAP).energy(2500).cooldown(80));
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        LivingEntity body = MechAttacks.body(player);
        if (!body.onGround()) {
            return false;
        }

        boolean mech = body instanceof MechEntity;
        double radius = ctx.value(this, "radius", mech ? 6.0F : 4.0F);
        if (body instanceof MechEntity heavy) {
            heavy.triggerAnim("arms", "slam");
        } else {
            showPose(player, ActionPose.UNIBEAM, 10, false);
        }

        Shockwave.blast(ctx.level(), body, player, body.position(), radius, ctx.damage(this, DAMAGE), mech ? 2.2F : 1.6F, AbilityTuning.has(ctx.suit(), this, "damage"));
        if (mech) {
            MechRubble.crater(player, body.position(), radius * 0.6);
        }

        Shockwave.effects(ctx.level(), body, body.position(), radius, 2.0F, mech ? 1.2F : 0.8F);
        playSound(player, ModSounds.SUIT_CRASH.get(), 1.0F, 0.7F);
        return true;
    }
}
