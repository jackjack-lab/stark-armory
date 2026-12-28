package com.starksolution.flight;

import com.starksolution.suit.SuitCapabilities;
import com.starksolution.config.CommonConfig;
import com.starksolution.data.MotionTracker;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.network.FlightStatePacket;
import com.starksolution.network.ModNetwork;
import com.starksolution.suit.SuitDamage;
import com.starksolution.suit.SuitDefinition;
import com.starksolution.suit.SuitPowers;
import com.starksolution.suit.SuitStats;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.phys.AABB;

public final class FlightServer {
    private static final double MOVING_SPEED = 0.15;
    private static final double STOPPED_SPEED = 0.08;
    private static final double BOOST_SPEED = 0.3;
    private static final float VANILLA_FLYING_SPEED = 0.05F;
    private static final int ENERGY_SETTLE_TICKS = 10;

    private FlightServer() {
    }

    public static void tick(ServerPlayer player, StarkPlayerData data) {
        SuitCapabilities caps = SuitCapabilities.of(player);
        SuitDefinition suit = caps.suit();
        boolean canFly = caps.canFly() && caps.energy(player) > 0 && !player.isSpectator() && !SuitPowers.flightLocked(player);
        if (caps.canFly()) {
            data.setFlightGrace(0);
        } else if (data.hadFlightPieces() && player.getAbilities().flying && data.flightGranted()) {
            // The pieces that held the wearer up are gone: a moment of unstable flight, not a dead stop.
            data.setFlightGrace(CommonConfig.BOOT_LOSS_GRACE.get());
        }

        data.setHadFlightPieces(caps.canFly());
        if (data.flightGrace() > 0) {
            data.setFlightGrace(data.flightGrace() - 1);
            canFly = !player.isSpectator();
        }

        updatePermission(player, data, canFly);
        boolean suitFlying = canFly && player.getAbilities().flying;
        MotionTracker motion = data.motion();
        motion.update(player.position(), player.onGround());
        if (caps.unstableHover() && !player.onGround() && motion.verticalSpeed() < -0.1 && caps.energy(player) > 0) {
            player.resetFallDistance();
            int due = data.addEnergyDrain(suit.stats().hoverCost(), player.tickCount % ENERGY_SETTLE_TICKS == 0);
            caps.drain(player, due);
        }

        if (suitFlying && suit != null) {
            drainEnergy(player, data, caps, motion);
            if (data.diveTicks() <= 0) {
                checkCrash(player, motion);
            }
        }

        DiveSlam.tick(player, data, caps, suitFlying);
        suitFlying = suitFlying && player.getAbilities().flying;
        data.flight().tick(player, caps, suitFlying, motion.velocity());
        SonicBoom.tick(player, suitFlying, motion.velocity());

        if (motion.wasSuitFlying() && !suitFlying && player.onGround() && data.landingTicks() <= 0) {
            data.setTouchdownTicks(5);
        } else if (suitFlying) {
            data.setTouchdownTicks(0);
        }

        motion.setSuitFlying(suitFlying);
        broadcastState(player, data, caps, suitFlying && suit != null, motion);
        data.suitMotion().tick(player, data);
    }

    private static void updatePermission(ServerPlayer player, StarkPlayerData data, boolean canFly) {
        Abilities abilities = player.getAbilities();
        boolean changed = false;
        if (canFly) {
            if (!abilities.mayfly) {
                abilities.mayfly = true;
                data.setFlightGranted(true);
                changed = true;
            }

            if (abilities.getFlyingSpeed() != 0.0F) {
                abilities.setFlyingSpeed(0.0F);
                data.setFlightSpeedOverridden(true);
                changed = true;
            }
        } else {
            if (data.flightGranted()) {
                data.setFlightGranted(false);
                if (!player.isCreative() && !player.isSpectator()) {
                    abilities.mayfly = false;
                    abilities.flying = false;
                }

                changed = true;
            }

            if (data.flightSpeedOverridden()) {
                abilities.setFlyingSpeed(0.05F);
                data.setFlightSpeedOverridden(false);
                changed = true;
            }
        }

        if (changed) {
            player.onUpdateAbilities();
        }
    }

    private static void drainEnergy(ServerPlayer player, StarkPlayerData data, SuitCapabilities caps, MotionTracker motion) {
        SuitStats stats = caps.suit().stats();
        boolean moving = motion.speed() > 0.15 || Math.abs(motion.verticalSpeed()) > 0.15;
        float cost = moving ? stats.flightCost() : stats.hoverCost();
        if (data.flight().boosting()) {
            cost *= stats.boostFactor() * CommonConfig.BOOST_COST.get().floatValue();
        }

        cost *= CommonConfig.ENERGY_MULTIPLIER.get().floatValue() * FlightModifiers.cost(player);
        int due = data.addEnergyDrain(cost, player.tickCount % 10 == 0);
        if (due > 0) {
            caps.drain(player, due);
        }
    }

    private static void checkCrash(ServerPlayer player, MotionTracker motion) {
        if (!(motion.previousSpeed() < 0.9) && !(motion.rawHorizontal() > motion.previousSpeed() * 0.3)) {
            AABB ahead = player.getBoundingBox().move(motion.dirX() * 0.3, 0.0, motion.dirZ() * 0.3);
            if (!player.level().noCollision(player, ahead)) {
                SuitDamage.crash(player, motion.previousSpeed());
            }
        }
    }

    private static void broadcastState(ServerPlayer player, StarkPlayerData data, SuitCapabilities caps, boolean suitFlying, MotionTracker motion) {
        FlightState previous = data.lastFlightState();
        FlightState state;
        if (suitFlying && data.landingTicks() > 0 && data.landingTicks() < DiveSlam.POSE_TICKS) {
            // Taking off again right after a landing: the thrusters win over the pose.
            data.setLandingTicks(0);
        }

        if (data.landingTicks() > 0) {
            data.setLandingTicks(data.landingTicks() - 1);
            state = FlightState.LANDING;
        } else if (data.slamPose()) {
            state = FlightState.SLAM;
        } else if (data.touchdownTicks() > 0) {
            data.setTouchdownTicks(data.touchdownTicks() - 1);
            state = FlightState.TOUCHDOWN;
        } else if (!suitFlying) {
            state = FreeFall.falling(player, data, motion) ? FlightState.FALL : FlightState.NONE;
        } else if (player.getY() > FlightModifiers.maxAltitude(player, caps.suit().stats())) {
            state = FlightState.ICED;
        } else if (data.flight().braking()) {
            state = FlightState.BRAKE;
        } else if (data.flight().boosting() && (motion.velocity().length() > BOOST_SPEED || previous == FlightState.BOOST)) {
            state = FlightState.BOOST;
        } else {
            state = data.flight().cruising() ? FlightState.FLY : FlightState.HOVER;
        }

        double forward = motion.velocity().dot(player.getLookAngle());
        boolean free = data.flight().free();
        data.setLean(
            data.lean()
                .towards(
                    state,
                    free ? BodyLean.freeTilt(state, Stance.of(caps), player.getXRot(), forward) : BodyLean.targetTilt(state, Stance.of(caps), player.getXRot(), forward, player.tickCount),
                    free ? 0.0F : BodyLean.targetRoll(state, Stance.of(caps), data.flight().turn(), motion.velocity().length()),
                    data.flight().attitude(player)
                )
        );
        if (state != previous || !data.flightStateSent()) {
            data.setLastFlightState(state);
            ModNetwork.sendToTrackingAndSelf(player, new FlightStatePacket(player.getId(), state));
        }
    }
}
