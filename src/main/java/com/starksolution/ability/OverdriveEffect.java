package com.starksolution.ability;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;

public final class OverdriveEffect extends MobEffect {
    public OverdriveEffect() {
        super(MobEffectCategory.BENEFICIAL, 16747038);
        this.addAttributeModifier(Attributes.MOVEMENT_SPEED, "1f6b2c3d-4e5f-4a6b-8c7d-9e0f1a2b3c4d", 0.3, Operation.MULTIPLY_TOTAL);
    }
}
