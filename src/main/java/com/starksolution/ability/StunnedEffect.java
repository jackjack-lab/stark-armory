package com.starksolution.ability;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;

/** Nailed to the spot: no walking, no attacking. Creepers stop hissing. */
public final class StunnedEffect extends MobEffect {
    public StunnedEffect() {
        super(MobEffectCategory.HARMFUL, 9416895);
        this.addAttributeModifier(Attributes.MOVEMENT_SPEED, "1f6b2c3d-4e5f-4a6b-8c7d-9e0f1a2b3c52", -1.0, Operation.MULTIPLY_TOTAL);
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity instanceof Mob mob && !mob.level().isClientSide) {
            mob.getNavigation().stop();
            mob.setTarget(null);
            mob.setDeltaMovement(0.0, Math.min(0.0, mob.getDeltaMovement().y), 0.0);
            if (mob instanceof Creeper creeper) {
                creeper.setSwellDir(-1);
            }
        }
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return true;
    }
}
