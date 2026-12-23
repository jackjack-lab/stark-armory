package com.starkarmory.flight;

import com.starkarmory.suit.Stabilizers;
import com.starkarmory.config.CommonConfig;
import com.starkarmory.suit.SuitCapabilities;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** How a flying suit moves. The client flies with it, the server uses the same speeds to check the client. */
public final class FlightModel {
    private static final double GRIP = 1.35;
    private static final double BRAKING = 1.5;
    /** With no key pressed the suit glides to a stop instead of braking. */
    private static final double COASTING = 0.7;

    private FlightModel() {
    }

    /** Blocks per tick at full thrust. */
    public static float speed(Player player, SuitCapabilities caps) {
        return caps.suit() == null ? 0.0F : caps.suit().stats().flightSpeed() * FlightTuning.CRUISE * FlightModifiers.speed(player) * caps.flightFactor();
    }

    /** The same during a boost, with or without the fins out. */
    public static float boostSpeed(Player player, SuitCapabilities caps, boolean stabilized) {
        float normal = speed(player, caps);
        float boosted = caps.suit() == null ? 0.0F : normal * caps.suit().stats().boostSpeed() * (stabilized ? Stabilizers.SPEED : 1.0F);
        return Math.max(normal, Math.min(boosted, CommonConfig.BOOST_MAX_SPEED.get().floatValue() / 20.0F));
    }

    /**
     * One tick of soft inertia: the speed along the wanted direction and the slip across it change at their own rates,
     * so a turn is an arc and not a corner.
     */
    public static Vec3 step(Vec3 current, Vec3 target, double acceleration, double grip) {
        double wanted = target.length();
        if (wanted < 0.05) {
            return current.add(target.subtract(current).scale(Math.min(1.0, acceleration * COASTING)));
        }

        Vec3 ahead = target.scale(1.0 / wanted);
        double along = current.dot(ahead);
        Vec3 slip = current.subtract(ahead.scale(along));
        along += (wanted - along) * Math.min(1.0, acceleration * (wanted < along ? BRAKING : 1.0));
        return ahead.scale(along).add(slip.scale(1.0 - Math.min(1.0, acceleration * GRIP * grip)));
    }
}
