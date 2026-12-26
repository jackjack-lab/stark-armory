package com.starksolution.ability.impl;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.InputType;
import com.starksolution.ability.SonarEffect;
import com.starksolution.registry.ModEffects;
import com.starksolution.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

public final class SonarAbility extends Ability {
    public SonarAbility() {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TAP).energy(1500).cooldown(240));
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        player.addEffect(new MobEffectInstance(ModEffects.SONAR.get(), ctx.ticks(this, "duration", 200), 0, false, false, true));
        int found = ctx.level()
            .getEntitiesOfClass(
                LivingEntity.class, player.getBoundingBox().inflate(SonarEffect.RANGE), e -> e != player && e.isAlive() && e.distanceTo(player) <= SonarEffect.RANGE
            )
            .size();
        for (int ring = 1; ring <= 3; ring++) {
            for (int i = 0; i < 24; i++) {
                double angle = Math.PI * i / 12.0;
                ctx.level()
                    .sendParticles(
                        player.isInWater() ? ParticleTypes.BUBBLE : ParticleTypes.GLOW,
                        player.getX() + Math.cos(angle) * ring * 1.6,
                        player.getY(0.6),
                        player.getZ() + Math.sin(angle) * ring * 1.6,
                        1, 0.0, 0.0, 0.0, 0.0
                    );
            }
        }

        playSound(player, ModSounds.SONAR.get(), 1.0F, 1.0F);
        hudMessage(player, Component.translatable("hud.starkarmory.sonar", found), false);
        return true;
    }
}
