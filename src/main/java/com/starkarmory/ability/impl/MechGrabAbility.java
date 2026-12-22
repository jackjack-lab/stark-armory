package com.starkarmory.ability.impl;

import com.starkarmory.ability.Ability;
import com.starkarmory.ability.AbilityContext;
import com.starkarmory.ability.AbilitySlot;
import com.starkarmory.ability.InputType;
import com.starkarmory.entity.MechEntity;
import com.starkarmory.suit.SuitAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class MechGrabAbility extends Ability {
    private static final float THROW_DAMAGE = 6.0F;

    public MechGrabAbility() {
        super(Ability.Properties.of(AbilitySlot.UNIBEAM, InputType.TAP).energy(400).cooldown(10));
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        MechEntity mech = SuitAccess.drivenMech(player);
        if (mech == null) {
            hudMessage(player, Component.translatable("hud.starkarmory.mech_only"), true);
            return false;
        } else if (mech.isHolding()) {
            mech.throwHeld(player.getLookAngle(), 6.0F * ctx.damageScale(), player);
            return true;
        } else {
            LivingEntity target = MechAttacks.inFront(player, mech, 3.5);
            if (target != null && !(target instanceof Player) && MechAttacks.liftable(target)) {
                mech.grab(target);
                return true;
            } else {
                hudMessage(player, Component.translatable("hud.starkarmory.nothing_to_grab"), false);
                return false;
            }
        }
    }
}
