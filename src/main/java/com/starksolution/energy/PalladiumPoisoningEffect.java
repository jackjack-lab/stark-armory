package com.starksolution.energy;

import com.starksolution.StarkSolution;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;

public final class PalladiumPoisoningEffect extends MobEffect {
    public static final ResourceKey<DamageType> DAMAGE_TYPE = ResourceKey.create(Registries.DAMAGE_TYPE, StarkSolution.id("palladium"));

    public PalladiumPoisoningEffect() {
        super(MobEffectCategory.HARMFUL, 7043642);
        this.addAttributeModifier(Attributes.MOVEMENT_SPEED, "5d3c1d2e-8f4b-4a6c-9b1e-3c2d4e5f6a7b", -0.15, Operation.MULTIPLY_TOTAL);
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return amplifier >= 1 && duration % 100 == 0;
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (amplifier >= 1 && !entity.level().isClientSide) {
            Holder<DamageType> type = entity.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DAMAGE_TYPE);
            entity.hurt(new DamageSource(type), 1.0F);
        }
    }
}
