package com.starkarmory.ability.impl;

import com.starkarmory.ability.Ability;
import com.starkarmory.ability.AbilityContext;
import com.starkarmory.ability.AbilitySlot;
import com.starkarmory.ability.ActionPose;
import com.starkarmory.ability.InputType;
import com.starkarmory.ability.Shockwave;
import com.starkarmory.registry.ModSounds;
import net.minecraft.server.level.ServerPlayer;

public final class RepulseWaveAbility extends Ability {
    private static final double RADIUS = 9.0;

    public RepulseWaveAbility() {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TAP).energy(5000).cooldown(160));
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        Shockwave.blast(ctx.level(), player, player, player.position(), 9.0, 3.0F * ctx.damageScale(), 4.0F);
        Shockwave.effects(ctx.level(), player, player.position().add(0.0, 0.5, 0.0), 9.0, 1.5F, 0.4F);
        showPose(player, ActionPose.UNIBEAM, 10, false);
        playSound(player, ModSounds.REPULSOR_FIRE.get(), 1.5F, 0.5F);
        return true;
    }
}
