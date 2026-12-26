package com.starksolution.ability.impl;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.AbilityTargets;
import com.starksolution.ability.InputType;
import com.starksolution.ability.Shockwave;
import com.starksolution.config.CommonConfig;
import com.starksolution.registry.ModDamageTypes;
import com.starksolution.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraftforge.common.Tags.EntityTypes;

public final class NanoGauntletAbility extends Ability {
    private static final double RADIUS = 24.0;
    private static final float BOSS_DAMAGE = 60.0F;
    private static final int AFTERMATH = 3600;

    public NanoGauntletAbility() {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TAP).energy(150000).cooldown(24000));
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        if (!CommonConfig.NANO_GAUNTLET_ENABLED.get()) {
            hudMessage(player, Component.translatable("hud.starkarmory.disabled_by_server", this.displayName()), true);
            return false;
        }

        DamageSource source = ModDamageTypes.source(ctx.level(), ModDamageTypes.UNIBEAM, player, player);
        int wiped = 0;

        for (LivingEntity target : ctx.level()
            .getEntitiesOfClass(
                LivingEntity.class,
                player.getBoundingBox().inflate(24.0),
                e -> e instanceof Enemy && AbilityTargets.canHarm(player, e) && e.distanceTo(player) <= 24.0
            )) {
            boolean boss = target.getType().is(EntityTypes.BOSSES);
            target.invulnerableTime = 0;
            target.hurt(source, boss ? 60.0F : Math.max(1000.0F, target.getMaxHealth() * 4.0F));
            ctx.level().sendParticles(ParticleTypes.END_ROD, target.getX(), target.getY() + 1.0, target.getZ(), 20, 0.3, 0.6, 0.3, 0.05);
            wiped++;
        }

        Shockwave.effects(ctx.level(), player, player.position(), 24.0, 2.5F, 1.5F);
        ctx.level().sendParticles(ParticleTypes.FLASH, player.getX(), player.getY() + 1.0, player.getZ(), 3, 0.0, 0.0, 0.0, 0.0);
        playSound(player, ModSounds.UNIBEAM.get(), 2.0F, 0.5F);
        player.setHealth(Math.min(player.getHealth(), 2.0F));
        player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 3600, 1));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 3600, 1));
        player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 3600, 1));
        player.addEffect(new MobEffectInstance(MobEffects.HUNGER, 1200, 0));
        hudMessage(player, Component.translatable("hud.starkarmory.nano_gauntlet", wiped), true);
        return true;
    }
}
