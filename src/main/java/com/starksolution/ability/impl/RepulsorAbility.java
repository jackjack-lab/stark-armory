package com.starksolution.ability.impl;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.AbilityState;
import com.starksolution.ability.ArmAim;
import com.starksolution.ability.ActionPose;
import com.starksolution.ability.Hands;
import com.starksolution.ability.InputType;
import com.starksolution.config.CommonConfig;
import com.starksolution.entity.RepulsorBlastEntity;
import com.starksolution.network.ModNetwork;
import com.starksolution.network.RepulsorShotPacket;
import com.starksolution.registry.ModSounds;
import com.starksolution.suit.SuitAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Hold the key to aim both palms and charge them, click to fire, let go to call it off. The hands fire in turn and each gathers its
 * own charge; whatever is in a hand is in the way.
 */
public final class RepulsorAbility extends Ability {
    private static final float BURST_CHARGE = 0.6F;
    private static final double AIM_RANGE = 64.0;

    public RepulsorAbility() {
        super(Ability.Properties.of(AbilitySlot.REPULSOR, InputType.CHARGE).charge(16, 0.0F).pose(ActionPose.REPULSORS));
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
        boolean left = armed(player, true);
        return left && armed(player, false) ? ActionPose.REPULSORS : left ? ActionPose.REPULSOR_LEFT : ActionPose.REPULSOR_RIGHT;
    }

    @Override
    @Nullable
    public Component obstacle(Player player) {
        if (!player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty()) {
            return Component.translatable("hud.starkarmory.ability.needs_free_hands");
        }

        return armed(player, true) || armed(player, false) || SuitAccess.drivenMech(player) != null
            ? null
            : Component.translatable("hud.starkarmory.ability.hands_busy");
    }

    /** Whether this palm can fire. */
    public static boolean armed(LivingEntity wearer, boolean left) {
        return Hands.ready(wearer, left);
    }

    /** The hand that has been charging longer fires next, so they alternate; the right one starts. */
    public boolean nextLeft(LivingEntity wearer, AbilityState state) {
        return armed(wearer, true) && (!armed(wearer, false) || state.handStart(true) < state.handStart(false));
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        float charge = ctx.charge();
        boolean left = this.nextLeft(player, ctx.state());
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
        ModNetwork.sendToTrackingAndSelf(player, new RepulsorShotPacket(player.getId(), left));
        return true;
    }
}
