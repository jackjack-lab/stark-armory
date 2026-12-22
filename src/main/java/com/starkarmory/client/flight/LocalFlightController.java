package com.starkarmory.client.flight;

import com.starkarmory.registry.ModEffects;
import com.starkarmory.suit.SuitCapabilities;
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
        SuitCapabilities caps = SuitCapabilities.of(player);
        SuitDefinition suit = caps.suit();
        if (suitFlightActive(player) && !caps.canFly()) {
            stagger(player);
        } else if (caps.unstableHover() && caps.energy(player) > 0 && !player.onGround() && !player.isPassenger() && !player.isFallFlying()) {
            limp(player);
        }

        if (suit != null && caps.canFly() && suitFlightActive(player)) {
            Vec3 current = lastPosition == null ? player.getDeltaMovement() : player.position().subtract(lastPosition);
            if (current.lengthSqr() > 100.0) {
                current = Vec3.ZERO;
            }

            lastPosition = player.position();
            SuitStats stats = suit.stats();
            Vec3 target = targetVelocity(player, caps);
            boolean braking = target.lengthSqr() < current.lengthSqr();
            double rate = player.hasEffect(ModEffects.BOOST_RUN.get()) ? 1.0 : Math.min(1.0, stats.acceleration() * (braking ? 1.5F : 1.0F));
            player.setDeltaMovement(current.add(target.subtract(current).scale(rate)));
        } else {
            lastPosition = null;
        }
    }

    /** Flying without the pieces to do it: the server is about to cut the thrusters. */
    private static void stagger(LocalPlayer player) {
        double t = player.tickCount * 0.9;
        Vec3 motion = player.getDeltaMovement().scale(0.92);
        player.setDeltaMovement(motion.add(Math.sin(t) * 0.09, -0.05 + Math.cos(t * 1.3) * 0.05, Math.cos(t) * 0.09));
    }

    /** One boot: it brakes the fall and pushes sideways. */
    private static void limp(LocalPlayer player) {
        Vec3 motion = player.getDeltaMovement();
        if (motion.y < -0.22) {
            double t = player.tickCount * 0.35;
            player.setDeltaMovement(motion.x + Math.sin(t) * 0.025, Math.max(motion.y * 0.7, -0.45), motion.z + Math.cos(t * 0.8) * 0.025);
        }
    }

    private static boolean suitFlightActive(LocalPlayer player) {
        Abilities abilities = player.getAbilities();
        return abilities.flying && abilities.getFlyingSpeed() == 0.0F && !player.isSpectator() && !player.isPassenger();
    }

    private static Vec3 targetVelocity(LocalPlayer player, SuitCapabilities caps) {
        SuitStats stats = caps.suit().stats();
        float speed = stats.flightSpeed() * 0.75F * FlightModifiers.speed(player) * caps.flightFactor();
        if (player.isSprinting() && caps.canBoost()) {
            speed *= 1.6F;
        }

        Input input = player.input;
        double yaw = Math.toRadians(player.getYRot());
        Vec3 left = new Vec3(Math.cos(yaw), 0.0, Math.sin(yaw));
        double vertical = (input.jumping ? 1 : 0) - (input.shiftKeyDown ? 1 : 0);
        float forward = (FlightModifiers.cruise(player) || player.hasEffect(ModEffects.BOOST_RUN.get())) && input.forwardImpulse >= 0.0F ? 1.0F : input.forwardImpulse;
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
