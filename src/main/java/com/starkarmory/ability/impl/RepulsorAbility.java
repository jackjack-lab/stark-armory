package com.starkarmory.ability.impl;

import com.starkarmory.ability.Ability;
import com.starkarmory.ability.AbilityContext;
import com.starkarmory.ability.AbilitySlot;
import com.starkarmory.ability.AbilityTargets;
import com.starkarmory.ability.ActionPose;
import com.starkarmory.ability.InputType;
import com.starkarmory.entity.RepulsorBlastEntity;
import com.starkarmory.registry.ModSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public final class RepulsorAbility extends Ability {
    private static final float QUICK_SHOT = 0.15F;
    private static final float BURST_CHARGE = 0.6F;

    public RepulsorAbility() {
        super(Ability.Properties.of(AbilitySlot.REPULSOR, InputType.CHARGE).charge(30, 0.0F).pose(ActionPose.REPULSOR_RIGHT));
    }

    @Override
    public int energyCost(float charge) {
        return Math.round(250.0F + 1350.0F * charge);
    }

    @Override
    public int cooldown(float charge) {
        return Math.round(6.0F + 24.0F * charge);
    }

    @Override
    public void startCharging(ServerPlayer player) {
        playSound(player, ModSounds.REPULSOR_CHARGE.get(), 0.8F, 1.0F);
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        float charge = ctx.charge();
        boolean left = charge < 0.15F && ctx.state().nextHandLeft();
        float size = 0.18F + 0.32F * charge;
        float damage = (4.0F + 9.0F * charge) * ctx.damageScale() * ctx.repulsorPower(left);
        float burst = charge >= 0.6F ? 1.0F + 1.5F * (charge - 0.6F) / 0.39999998F : 0.0F;
        Vec3 velocity = player.getLookAngle().scale(2.2 + 0.8 * charge);
        ctx.level()
            .addFreshEntity(
                RepulsorBlastEntity.create(
                    ctx.level(), player, AbilityTargets.handPos(player, left), velocity, size, damage, burst, ctx.suit().palette().glow()
                )
            );
        playSound(player, ModSounds.REPULSOR_FIRE.get(), 0.8F + 0.4F * charge, 1.3F - 0.5F * charge);
        showPose(player, left ? ActionPose.REPULSOR_LEFT : ActionPose.REPULSOR_RIGHT, 8, false);
        return true;
    }
}
