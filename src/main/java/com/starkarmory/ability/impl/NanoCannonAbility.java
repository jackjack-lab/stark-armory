package com.starkarmory.ability.impl;

import com.starkarmory.ability.Ability;
import com.starkarmory.ability.AbilityContext;
import com.starkarmory.ability.AbilityFx;
import com.starkarmory.ability.AbilitySlot;
import com.starkarmory.ability.AbilityTargets;
import com.starkarmory.ability.ActionPose;
import com.starkarmory.ability.InputType;
import com.starkarmory.entity.RepulsorBlastEntity;
import com.starkarmory.registry.ModSounds;
import net.minecraft.server.level.ServerPlayer;

public final class NanoCannonAbility extends Ability {
    private static final int WINDUP = 16;
    private static final int SHOT_COLOR = 16757575;

    public NanoCannonAbility() {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TAP).energy(12000).cooldown(240).pose(ActionPose.CANNON));
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ctx.state().startChannel(this, 17, 1.0F);
        showPose(player, ActionPose.CANNON, 16, true);
        showFx(player, AbilityFx.NANO_FORM, 10, 1.0F);
        playSound(player, ModSounds.NANO_FORM.get(), 1.0F, 1.0F);
        playSound(player, ModSounds.REPULSOR_CHARGE.get(), 1.2F, 0.5F);
        return true;
    }

    @Override
    public void channelTick(AbilityContext ctx, int tick) {
        if (tick == 16) {
            ServerPlayer player = ctx.player();
            ctx.level()
                .addFreshEntity(
                    RepulsorBlastEntity.create(
                        ctx.level(),
                        player,
                        AbilityTargets.handPos(player, false),
                        player.getLookAngle().scale(2.4),
                        0.65F,
                        16.0F * ctx.damageScale(),
                        2.6F,
                        16757575
                    )
                );
            playSound(player, ModSounds.REPULSOR_FIRE.get(), 1.5F, 0.55F);
            showPose(player, ActionPose.CANNON, 8, false);
        }
    }
}
