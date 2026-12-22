package com.starkarmory.ability.impl;

import com.starkarmory.ability.Ability;
import com.starkarmory.ability.AbilityContext;
import com.starkarmory.ability.AbilitySlot;
import com.starkarmory.ability.InputType;
import com.starkarmory.recall.BoneSwarmDelivery;
import com.starkarmory.registry.ModSounds;
import com.starkarmory.suit.SuitPowers;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;

/** The suit comes apart and lets everything pass through; the pieces circle and close again. */
public final class EvadeSplitAbility extends Ability {
    public EvadeSplitAbility() {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TAP).energy(5000).cooldown(500));
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        int ticks = ctx.ticks(this, "duration", 60);
        if (!BoneSwarmDelivery.scatter(player, ctx.suit(), ticks)) {
            return false;
        }

        player.getPersistentData().putLong(SuitPowers.SPLIT_UNTIL, player.level().getGameTime() + ticks);
        ctx.level().sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY(0.5), player.getZ(), 20, 0.4, 0.6, 0.4, 0.08);
        playSound(player, ModSounds.SPLIT.get(), 1.2F, 1.0F);
        return true;
    }
}
