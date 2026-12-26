package com.starksolution.ability.impl;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.AbilityTargets;
import com.starksolution.ability.ActionPose;
import com.starksolution.ability.InputType;
import com.starksolution.ability.Shockwave;
import com.starksolution.registry.ModSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

/** Nanites flow into a sledgehammer, one blow, and back. */
public final class NanoHammerAbility extends Ability {
    private static final int SWING = 7;
    private static final int IMPACT = 10;

    public NanoHammerAbility() {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TAP).energy(3000).cooldown(100));
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        ctx.state().startChannel(this, IMPACT + 1, 1.0F);
        showPose(ctx.player(), ActionPose.HAMMER, 20, false);
        playSound(ctx.player(), ModSounds.NANO_WEAPON.get(), 1.0F, 0.8F);
        return true;
    }

    @Override
    public void channelTick(AbilityContext ctx, int tick) {
        ServerPlayer player = ctx.player();
        if (tick == SWING) {
            player.swing(InteractionHand.MAIN_HAND, true);
        } else if (tick == IMPACT) {
            double radius = ctx.value(this, "radius", 3.0F);
            Vec3 at = player.position().add(AbilityTargets.forward(player.getYRot()).scale(2.0));
            Shockwave.blast(ctx.level(), player, player, at, radius, ctx.damage(this, 18.0F), 1.4F, true);
            Shockwave.effects(ctx.level(), player, at, radius, 1.2F, 0.6F);
            playSound(player, ModSounds.HEAVY_PUNCH.get(), 1.4F, 0.6F);
        }
    }
}
