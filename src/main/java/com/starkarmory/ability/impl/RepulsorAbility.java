package com.starkarmory.ability.impl;

import com.starkarmory.ability.Ability;
import com.starkarmory.ability.AbilityContext;
import com.starkarmory.ability.AbilitySlot;
import com.starkarmory.ability.ArmAim;
import com.starkarmory.ability.ActionPose;
import com.starkarmory.ability.InputType;
import com.starkarmory.config.CommonConfig;
import com.starkarmory.entity.RepulsorBlastEntity;
import com.starkarmory.registry.ModSounds;
import com.starkarmory.suit.SuitCapabilities;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Hold the key to aim and charge, click to fire, let go to call it off. */
public final class RepulsorAbility extends Ability {
    private static final float BURST_CHARGE = 0.6F;
    private static final double AIM_RANGE = 64.0;

    public RepulsorAbility() {
        super(Ability.Properties.of(AbilitySlot.REPULSOR, InputType.CHARGE).charge(24, 0.0F).pose(ActionPose.REPULSOR_RIGHT));
    }

    @Override
    public boolean aimed() {
        return true;
    }

    @Override
    public int maxChargeTicks() {
        return CommonConfig.REPULSOR_CHARGE_TICKS.get();
    }

    public static float power(float charge) {
        float least = CommonConfig.REPULSOR_MIN_POWER.get().floatValue();
        return least + (1.0F - least) * charge;
    }

    @Override
    public int energyCost(float charge) {
        return Math.round(1600.0F * power(charge));
    }

    @Override
    public int cooldown(float charge) {
        return CommonConfig.REPULSOR_SHOT_DELAY.get();
    }

    @Override
    public ActionPose pose(ServerPlayer player) {
        return leftHand(player) ? ActionPose.REPULSOR_LEFT : ActionPose.REPULSOR_RIGHT;
    }

    /** The right hand, unless only the left arm is armored. */
    private static boolean leftHand(ServerPlayer player) {
        SuitCapabilities caps = SuitCapabilities.of(player);
        return !caps.arm(false) && caps.arm(true);
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        float charge = ctx.charge();
        boolean left = leftHand(player);
        float size = 0.18F + 0.32F * charge;
        float damage = 13.0F * power(charge) * ctx.damageScale() * ctx.repulsorPower(left);
        float burst = charge >= BURST_CHARGE ? 1.0F + 1.5F * (charge - BURST_CHARGE) / (1.0F - BURST_CHARGE) : 0.0F;
        ArmAim.Shot shot = ArmAim.shot(player, left, AIM_RANGE);
        Vec3 velocity = shot.direction().scale(2.2 + 0.8 * charge);
        ctx.level()
            .addFreshEntity(
                RepulsorBlastEntity.create(
                    ctx.level(), player, shot.from(), velocity, size, damage, burst, ctx.suit().palette().glow()
                )
            );
        playSound(player, ModSounds.REPULSOR_FIRE.get(), 0.8F + 0.4F * charge, 1.3F - 0.5F * charge);
        // Same pose again: clients read it as a shot, kick the arm back and restart the glow.
        showPose(player, this.pose(player), ActionPose.HELD, true);
        return true;
    }
}
