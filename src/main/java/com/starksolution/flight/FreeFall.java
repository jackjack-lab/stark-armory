package com.starksolution.flight;

import com.starksolution.config.CommonConfig;
import com.starksolution.data.MotionTracker;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.item.RecallBraceletsItem;
import com.starksolution.suit.SuitCapabilities;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;

/** Who lets go of the thrusters, or jumps, high above the ground lies on the wind like a skydiver. */
public final class FreeFall {
    /** Ticks before the impact in which the feet go back under the body. */
    private static final double UPRIGHT_TICKS = 6.0;
    private static final double LEAST_HEIGHT = 2.5;

    private FreeFall() {
    }

    public static boolean falling(ServerPlayer player, StarkPlayerData data, MotionTracker motion) {
        if (!loose(player)) {
            return false;
        }

        FlightState last = data.lastFlightState();
        if (last == FlightState.FALL) {
            return clear(player, Math.max(LEAST_HEIGHT, -motion.verticalSpeed() * UPRIGHT_TICKS));
        }

        SuitCapabilities suit = SuitCapabilities.mounted(player);
        if (suit.any()) {
            // Out of a flight at once; stepping off a ledge only after a moment.
            return !suit.unstableHover() && (last.thrusting() || player.fallDistance > 3.0F) && clear(player, CommonConfig.FALL_HEIGHT.get());
        }

        // Without a suit on: only who can have one come in the middle of the fall.
        return player.fallDistance > 6.0F && (data.implant() || RecallBraceletsItem.carries(player)) && clear(player, CommonConfig.FALL_HEIGHT.get());
    }

    private static boolean loose(ServerPlayer player) {
        return !player.onGround()
            && !player.getAbilities().flying
            && !player.isSpectator()
            && !player.isPassenger()
            && !player.isFallFlying()
            && !player.isInWater()
            && !player.isInLava()
            && !player.onClimbable()
            && !player.hasEffect(MobEffects.SLOW_FALLING)
            && !player.hasEffect(MobEffects.LEVITATION);
    }

    /** Nothing solid within so many blocks under the feet. */
    private static boolean clear(ServerPlayer player, double height) {
        Vec3 feet = player.position();
        return player.level().clip(new ClipContext(feet, feet.subtract(0.0, height, 0.0), Block.COLLIDER, Fluid.ANY, player)).getType() == Type.MISS;
    }
}
