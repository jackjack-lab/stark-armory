package com.starksolution.ability;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;

public final class BoostRunEffect extends MobEffect {
    public BoostRunEffect() {
        super(MobEffectCategory.BENEFICIAL, 16735764);
        this.addAttributeModifier(Attributes.MOVEMENT_SPEED, "1f6b2c3d-4e5f-4a6b-8c7d-9e0f1a2b3c51", 1.2, Operation.MULTIPLY_TOTAL);
    }
}
