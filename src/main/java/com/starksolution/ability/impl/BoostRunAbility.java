package com.starksolution.ability.impl;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.InputType;
import com.starksolution.registry.ModEffects;
import com.starksolution.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;

/** Top speed at once, without running up to it. The burning trail is laid by {@link com.starksolution.suit.FireTrail}. */
public final class BoostRunAbility extends Ability {
    public BoostRunAbility() {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TAP).energy(4000).cooldown(300));
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        player.addEffect(new MobEffectInstance(ModEffects.BOOST_RUN.get(), ctx.ticks(this, "duration", 80), 0, false, false, true));
        player.getPersistentData().putLong(MobilityAbility.SAFE_LANDING, player.level().getGameTime() + 140L);
        player.serverLevel().sendParticles(ParticleTypes.FLAME, player.getX(), player.getY(0.3), player.getZ(), 40, 0.4, 0.3, 0.4, 0.12);
        playSound(player, ModSounds.BOOST_RUN.get(), 1.3F, 1.0F);
        return true;
    }
}
