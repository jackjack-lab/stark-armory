package com.starksolution.ability.impl;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilityFx;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.InputType;
import com.starksolution.registry.ModSounds;
import net.minecraft.network.chat.Component;

public final class NanoBladesAbility extends Ability {
    public static final float BONUS_DAMAGE = 7.0F;
    public static final int HIT_COST = 40;
    private final boolean nanites;
    private final float bonus;
    private final boolean heated;

    public NanoBladesAbility() {
        this(true, 7.0F);
    }

    public NanoBladesAbility(boolean nanites, float bonus) {
        this(nanites, bonus, false);
    }

    public NanoBladesAbility(boolean nanites, float bonus, boolean heated) {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TOGGLE).energy(500).cooldown(10));
        this.nanites = nanites;
        this.bonus = bonus;
        this.heated = heated;
    }

    public float bonus() {
        return this.bonus;
    }

    public boolean heated() {
        return this.heated;
    }

    public boolean nanites() {
        return this.nanites;
    }

    @Override
    public int upkeep() {
        return 4;
    }

    @Override
    public void onToggle(AbilityContext ctx, boolean on) {
        NanoBladesAbility.NanoToggleEffects.play(ctx, this, on, this.nanites);
    }

    static final class NanoToggleEffects {
        private NanoToggleEffects() {
        }

        static void play(AbilityContext ctx, Ability ability, boolean on, boolean nanites) {
            if (nanites) {
                NanoBladesAbility.playSound(ctx.player(), ModSounds.NANO_WEAPON.get(), 1.0F, on ? 1.0F : 0.75F);
            } else {
                NanoBladesAbility.playSound(ctx.player(), ModSounds.ENERGY_BLADE.get(), 0.9F, on ? 1.0F : 0.7F);
            }

            NanoBladesAbility.hudMessage(
                ctx.player(), Component.translatable(on ? "hud.starkarmory.ability.on" : "hud.starkarmory.ability.off", ability.displayName()), false
            );
        }
    }
}
