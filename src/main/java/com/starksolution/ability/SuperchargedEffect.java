package com.starksolution.ability;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/** Lightning in the reactor: every blow does more. */
public final class SuperchargedEffect extends MobEffect {
    public SuperchargedEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x7FD8FF);
    }
}
