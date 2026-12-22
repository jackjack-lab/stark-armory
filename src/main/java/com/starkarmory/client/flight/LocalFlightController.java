package com.starkarmory.client.flight;

import com.starkarmory.flight.FlightModifiers;
import com.starkarmory.flight.FlightState;
import com.starkarmory.item.SuitArmorItem;
import com.starkarmory.suit.SuitDefinition;
import com.starkarmory.suit.SuitStats;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ComputeFovModifierEvent;

public final class LocalFlightController {
    private static final float BOOST_FOV = 1.12F;
    private static final double TELEPORT_DISTANCE_SQR = 100.0;
    private static Vec3 lastPosition;

    private LocalFlightController() {
    }

    public static void tick(LocalPlayer player) {
        SuitDefinition suit = SuitArmorItem.fullSet(player);
        if (suit != null && suitFlightActive(player)) {
            Vec3 current = lastPosition == null ? player.getDeltaMovement() : player.position().subtract(lastPosition);
            if (current.lengthSqr() > 100.0) {
                current = Vec3.ZERO;
            }

            lastPosition = player.position();
            SuitStats stats = suit.stats();
            Vec3 target = targetVelocity(player, stats);
            boolean braking = target.lengthSqr() < current.lengthSqr();
            double rate = Math.min(1.0, stats.acceleration() * (braking ? 1.5F : 1.0F));
            player.setDeltaMovement(current.add(target.subtract(current).scale(rate)));
        } else {
            lastPosition = null;
        }
    }

    private static boolean suitFlightActive(LocalPlayer player) {
        Abilities abilities = player.getAbilities();
        return abilities.flying && abilities.getFlyingSpeed() == 0.0F && !player.isSpectator() && !player.isPassenger();
    }

    private static Vec3 targetVelocity(LocalPlayer player, SuitStats stats) {
        float speed = stats.flightSpeed() * 0.75F * FlightModifiers.speed(player);
        if (player.isSprinting()) {
            speed *= 1.6F;
        }

        Input input = player.input;
        double yaw = Math.toRadians(player.getYRot());
        Vec3 left = new Vec3(Math.cos(yaw), 0.0, Math.sin(yaw));
        double vertical = (input.jumping ? 1 : 0) - (input.shiftKeyDown ? 1 : 0);
        float forward = FlightModifiers.cruise(player) && input.forwardImpulse >= 0.0F ? 1.0F : input.forwardImpulse;
        Vec3 direction = player.getLookAngle().scale(forward).add(left.scale(input.leftImpulse * 0.7F)).add(0.0, vertical * 0.5, 0.0);
        if (direction.lengthSqr() > 1.0) {
            direction = direction.normalize();
        }

        Vec3 target = direction.scale(speed);
        if (direction.lengthSqr() < 1.0E-4) {
            target = new Vec3(0.0, Math.sin(player.tickCount * 0.12) * 0.012, 0.0);
        }

        if (player.getY() > FlightModifiers.maxAltitude(player, stats)) {
            target = new Vec3(target.x * 0.2, -0.25, target.z * 0.2);
        }

        return target;
    }

    public static void adjustFov(ComputeFovModifierEvent event) {
        if (event.getPlayer() instanceof LocalPlayer player && suitFlightActive(player) && FlightVisuals.state(player) == FlightState.BOOST) {
            event.setNewFovModifier(event.getNewFovModifier() * 1.12F);
        }
    }

    public static void reset() {
        lastPosition = null;
    }
}
