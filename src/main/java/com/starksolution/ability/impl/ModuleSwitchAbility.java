package com.starksolution.ability.impl;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.InputType;
import com.starksolution.registry.ModSounds;
import com.starksolution.suit.SuitModule;
import net.minecraft.network.chat.Component;

public final class ModuleSwitchAbility extends Ability {
    public ModuleSwitchAbility() {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TAP).energy(2000).cooldown(60));
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        SuitModule next = SuitModule.of(ctx.chest()).next();
        SuitModule.set(ctx.chest(), next);
        playSound(ctx.player(), ModSounds.METAL_CLANK.get(), 1.0F, 0.8F);
        hudMessage(ctx.player(), Component.translatable("hud.starkarmory.module", next.displayName()), false);
        return true;
    }
}
