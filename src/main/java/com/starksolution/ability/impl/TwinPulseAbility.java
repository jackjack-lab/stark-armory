package com.starksolution.ability.impl;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.ActionPose;
import com.starksolution.ability.Hands;
import com.starksolution.ability.InputType;
import com.starksolution.entity.RepulsorBlastEntity;
import com.starksolution.registry.ModSounds;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Palms together: the light of two repulsors grows into one ball between the hands, then goes and bursts on what it hits. */
public final class TwinPulseAbility extends Ability {
    private static final int WINDUP = 16;
    private static final float SIZE = 0.75F;
    private static final float BLAST = 3.0F;

    public TwinPulseAbility() {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TAP).energy(5000).cooldown(280));
    }

    @Nullable
    @Override
    public Component obstacle(Player player) {
        Component right = Hands.busy(player, false);
        return right != null ? right : Hands.busy(player, true);
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        ctx.state().startChannel(this, WINDUP + 1, 1.0F);
        showPose(ctx.player(), ActionPose.TWIN, WINDUP + 8, false);
        ctx.level().addFreshEntity(RepulsorBlastEntity.hold(ctx.level(), ctx.player(), ctx.suit().palette().glow()));
        playSound(ctx.player(), ModSounds.REPULSOR_CHARGE.get(), 1.2F, 1.3F);
        return true;
    }

    @Override
    public void channelTick(AbilityContext ctx, int tick) {
        ServerPlayer player = ctx.player();
        List<RepulsorBlastEntity> held = ctx.level()
            .getEntitiesOfClass(RepulsorBlastEntity.class, player.getBoundingBox().inflate(6.0), ball -> ball.held() && ball.getOwner() == player);
        if (held.isEmpty()) {
            return;
        }

        RepulsorBlastEntity ball = held.get(0);
        ball.grow(0.1F + (SIZE - 0.1F) * Math.min(1.0F, (tick + 1.0F) / WINDUP));
        if (tick < WINDUP) {
            return;
        }

        Vec3 look = player.getLookAngle();
        ball.setPos(RepulsorBlastEntity.between(player, 1.0F));
        ball.release(look.scale(2.8), ctx.damage(this, 20.0F), BLAST);
        playSound(player, ModSounds.REPULSOR_FIRE.get(), 1.4F, 0.7F);
        playSound(player, ModSounds.SONIC_WAVE.get(), 0.5F, 1.6F);
        player.push(-look.x * 0.35, 0.05, -look.z * 0.35);
        player.hurtMarked = true;
    }
}
