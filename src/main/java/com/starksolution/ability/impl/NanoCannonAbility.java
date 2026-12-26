package com.starksolution.ability.impl;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilityFx;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.AbilityTargets;
import com.starksolution.ability.ActionPose;
import com.starksolution.ability.Hands;
import com.starksolution.ability.InputType;
import com.starksolution.entity.RepulsorBlastEntity;
import com.starksolution.registry.ModSounds;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.chat.Component;

public final class NanoCannonAbility extends Ability {
    private static final int WINDUP = 16;
    private static final int SHOT_COLOR = 16757575;

    public NanoCannonAbility() {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TAP).energy(12000).cooldown(240).pose(ActionPose.CANNON));
    }

    @Override
    @Nullable
    public Component obstacle(Player player) {
        return Hands.busy(player, false);
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ctx.state().startChannel(this, 17, 1.0F);
        showPose(player, ActionPose.CANNON, 16, true);
        playSound(player, ModSounds.NANO_WEAPON.get(), 1.0F, 0.9F);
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
