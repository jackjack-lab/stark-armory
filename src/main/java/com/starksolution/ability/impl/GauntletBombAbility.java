package com.starksolution.ability.impl;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilityManager;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.ActionPose;
import com.starksolution.ability.InputType;
import com.starksolution.ability.ModAbilities;
import com.starksolution.recall.GauntletBombDelivery;
import net.minecraft.network.chat.Component;

public final class GauntletBombAbility extends Ability {
    private static final float DAMAGE = 16.0F;
    private static final int REPULSOR_LOCKOUT = 300;
    private static final int ARMED_COOLDOWN = 10;

    public GauntletBombAbility() {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TAP).energy(2500).cooldown(400).pose(ActionPose.REPULSOR_RIGHT));
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        if (GauntletBombDelivery.armed(ctx.player())) {
            GauntletBombDelivery.trigger(ctx.player());
            return true;
        }

        if (!GauntletBombDelivery.fire(ctx.player(), ctx.suit(), 16.0F * ctx.damageScale())) {
            hudMessage(ctx.player(), Component.translatable("hud.starkarmory.glove_away"), true);
            return false;
        }

        Ability repulsor = ModAbilities.forSlot(ctx.suit(), AbilitySlot.REPULSOR);
        if (repulsor != null) {
            AbilityManager.lockout(ctx.player(), repulsor, 300);
        }

        showPose(ctx.player(), ActionPose.REPULSOR_RIGHT, 8, false);
        hudMessage(ctx.player(), Component.translatable("hud.starkarmory.glove_armed"), false);
        return true;
    }

    @Override
    public int cooldownAfter(AbilityContext ctx) {
        return GauntletBombDelivery.armed(ctx.player()) ? 10 : this.cooldown(ctx.charge());
    }
}
