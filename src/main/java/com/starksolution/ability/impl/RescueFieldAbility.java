package com.starksolution.ability.impl;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.Allegiance;
import com.starksolution.ability.InputType;
import com.starksolution.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

public final class RescueFieldAbility extends Ability {
    private static final int DURATION = 200;
    private static final double RADIUS = 8.0;

    public RescueFieldAbility() {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TAP).energy(12000).cooldown(600));
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        ctx.state().startChannel(this, 200, 1.0F);
        playSound(ctx.player(), ModSounds.NANO_FORM.get(), 1.2F, 1.4F);
        return true;
    }

    @Override
    public void channelTick(AbilityContext ctx, int tick) {
        ServerPlayer player = ctx.player();
        ServerLevel level = ctx.level();
        Vec3 center = player.position();
        if (tick % 4 == 0) {
            for (int i = 0; i < 24; i++) {
                double a = (Math.PI * 2) * i / 24.0 + tick * 0.05;
                level.sendParticles(ParticleTypes.END_ROD, center.x + Math.cos(a) * 8.0, center.y + 0.3, center.z + Math.sin(a) * 8.0, 1, 0.0, 0.4, 0.0, 0.0);
            }
        }

        for (Projectile projectile : level.getEntitiesOfClass(
            Projectile.class, player.getBoundingBox().inflate(8.0), p -> !Allegiance.allies(player, p.getOwner()) && p.getOwner() != player
        )) {
            level.sendParticles(ParticleTypes.CRIT, projectile.getX(), projectile.getY(), projectile.getZ(), 6, 0.1, 0.1, 0.1, 0.1);
            projectile.discard();
        }

        if (tick % 20 == 0) {
            for (LivingEntity ally : level.getEntitiesOfClass(
                LivingEntity.class, player.getBoundingBox().inflate(8.0), e -> e instanceof Player || Allegiance.allies(player, e)
            )) {
                ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 40, 1, true, true));
                ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 0, true, true));
                level.sendParticles(ParticleTypes.HEART, ally.getX(), ally.getY() + ally.getBbHeight() + 0.3, ally.getZ(), 1, 0.2, 0.1, 0.2, 0.0);
            }
        }
    }
}
