package com.starkarmory.ability.impl;

import com.starkarmory.ability.Ability;
import com.starkarmory.ability.AbilityContext;
import com.starkarmory.ability.AbilitySlot;
import com.starkarmory.ability.ActionPose;
import com.starkarmory.ability.InputType;
import com.starkarmory.entity.RepulsorBlastEntity;
import com.starkarmory.registry.ModParticles;
import com.starkarmory.registry.ModSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Both hands together: two repulsors feed one single heavy shot. */
public final class TwinPulseAbility extends Ability {
    private static final int WINDUP = 10;

    public TwinPulseAbility() {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TAP).energy(5000).cooldown(280));
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        ctx.state().startChannel(this, WINDUP + 1, 1.0F);
        showPose(ctx.player(), ActionPose.TWIN, WINDUP + 8, false);
        playSound(ctx.player(), ModSounds.REPULSOR_CHARGE.get(), 1.2F, 1.3F);
        return true;
    }

    @Override
    public void channelTick(AbilityContext ctx, int tick) {
        ServerPlayer player = ctx.player();
        Vec3 look = player.getLookAngle();
        Vec3 hands = player.getEyePosition().add(look.scale(0.9)).subtract(0.0, 0.3, 0.0);
        if (tick < WINDUP) {
            ctx.level().sendParticles(ModParticles.REPULSOR_SPARK.get(), hands.x, hands.y, hands.z, 5, 0.25, 0.25, 0.25, 0.02);
            return;
        }

        ctx.level().addFreshEntity(
            RepulsorBlastEntity.create(ctx.level(), player, hands, look.scale(2.8), 0.6F, ctx.damage(this, 20.0F), 0.0F, ctx.suit().palette().glow())
        );
        playSound(player, ModSounds.REPULSOR_FIRE.get(), 1.4F, 0.7F);
        playSound(player, ModSounds.SONIC_WAVE.get(), 0.5F, 1.6F);
        player.push(-look.x * 0.35, 0.05, -look.z * 0.35);
        player.hurtMarked = true;
    }
}
