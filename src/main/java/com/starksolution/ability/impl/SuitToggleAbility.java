package com.starksolution.ability.impl;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.InputType;
import com.starksolution.registry.ModSounds;
import net.minecraft.network.chat.Component;

public final class SuitToggleAbility extends Ability {
    private final int upkeep;
    private final boolean groundOnly;

    public SuitToggleAbility(int energy, int upkeep) {
        this(energy, upkeep, false);
    }

    public SuitToggleAbility(int energy, int upkeep, boolean groundOnly) {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TOGGLE).energy(energy).cooldown(20));
        this.upkeep = upkeep;
        this.groundOnly = groundOnly;
    }

    @Override
    public int upkeep() {
        return this.upkeep;
    }

    @Override
    public boolean canSwitchOn(AbilityContext ctx) {
        if (this.groundOnly && !ctx.player().onGround()) {
            hudMessage(ctx.player(), Component.translatable("hud.starkarmory.need_ground"), true);
            return false;
        } else {
            return true;
        }
    }

    @Override
    public void onToggle(AbilityContext ctx, boolean on) {
        playSound(ctx.player(), on ? ModSounds.HUD_BEEP.get() : ModSounds.HUD_ALERT.get(), 0.8F, on ? 1.3F : 0.9F);
        hudMessage(ctx.player(), Component.translatable(on ? "hud.starkarmory.ability.on" : "hud.starkarmory.ability.off", this.displayName()), false);
    }
}
