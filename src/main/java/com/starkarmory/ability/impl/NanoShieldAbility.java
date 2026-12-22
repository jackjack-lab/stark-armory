package com.starkarmory.ability.impl;

import com.starkarmory.ability.Ability;
import com.starkarmory.ability.AbilityContext;
import com.starkarmory.ability.AbilitySlot;
import com.starkarmory.ability.InputType;

public final class NanoShieldAbility extends Ability {
    public static final int COST_PER_DAMAGE = 120;
    private final boolean nanites;

    public NanoShieldAbility() {
        this(true);
    }

    public NanoShieldAbility(boolean nanites) {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TOGGLE).energy(500).cooldown(10));
        this.nanites = nanites;
    }

    @Override
    public int upkeep() {
        return 6;
    }

    @Override
    public void onToggle(AbilityContext ctx, boolean on) {
        NanoBladesAbility.NanoToggleEffects.play(ctx, this, on, this.nanites);
    }
}
