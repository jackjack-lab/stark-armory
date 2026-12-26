package com.starksolution.ability.impl;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.InputType;
import com.starksolution.recall.BoneSwarmDelivery;
import com.starksolution.registry.ModSounds;
import com.starksolution.suit.SuitPowers;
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
