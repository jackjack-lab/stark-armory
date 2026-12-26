package com.starksolution.ability;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/** While it lasts the wearer's visor outlines every creature around, see SuitSenses. */
public final class SonarEffect extends MobEffect {
    public static final double RANGE = 32.0;

    public SonarEffect() {
        super(MobEffectCategory.BENEFICIAL, 5427455);
    }
}
