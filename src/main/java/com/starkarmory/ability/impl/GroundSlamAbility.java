package com.starkarmory.ability.impl;

import com.starkarmory.ability.AbilityTuning;
import com.starkarmory.ability.Ability;
import com.starkarmory.ability.AbilityContext;
import com.starkarmory.ability.AbilitySlot;
import com.starkarmory.ability.ActionPose;
import com.starkarmory.ability.InputType;
import com.starkarmory.ability.MechRubble;
import com.starkarmory.ability.Shockwave;
import com.starkarmory.entity.MechEntity;
import com.starkarmory.registry.ModSounds;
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
