package com.starkarmory.flight;

import com.starkarmory.config.CommonConfig;
import com.starkarmory.data.MotionTracker;
import com.starkarmory.data.StarkPlayerData;
import com.starkarmory.energy.SuitEnergy;
import com.starkarmory.item.SuitArmorItem;
import com.starkarmory.network.FlightStatePacket;
import com.starkarmory.network.ModNetwork;
import com.starkarmory.suit.SuitDamage;
import com.starkarmory.suit.SuitDefinition;
import com.starkarmory.suit.SuitPowers;
import com.starkarmory.suit.SuitStats;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.item.ItemStack;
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
        SuitDefinition suit = SuitArmorItem.fullSet(player);
        ItemStack reactor = SuitEnergy.reactor(player);
        boolean canFly = suit != null && suit.stats().canFly() && SuitEnergy.get(reactor) > 0 && !player.isSpectator() && !SuitPowers.flightLocked(player);
        updatePermission(player, data, canFly);
        boolean suitFlying = canFly && player.getAbilities().flying;
        MotionTracker motion = data.motion();
        motion.update(player.position());
        if (suitFlying) {
            drainEnergy(player, data, suit.stats(), reactor, motion);
            checkCrash(player, motion);
        }

        if (motion.wasSuitFlying() && !player.getAbilities().flying && player.onGround() && motion.descent() < -0.7) {
            SuperheroLanding.trigger(player, data, -motion.descent());
        }

        motion.setSuitFlying(suitFlying);
        broadcastState(player, data, suit, suitFlying, motion);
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

    private static void drainEnergy(ServerPlayer player, StarkPlayerData data, SuitStats stats, ItemStack reactor, MotionTracker motion) {
        boolean moving = motion.speed() > 0.15 || Math.abs(motion.verticalSpeed()) > 0.15;
        float cost = moving ? stats.flightCost() : stats.hoverCost();
        if (player.isSprinting()) {
            cost *= stats.boostFactor();
        }

        cost *= CommonConfig.ENERGY_MULTIPLIER.get().floatValue() * FlightModifiers.cost(player);
        int due = data.addEnergyDrain(cost, player.tickCount % 10 == 0);
        if (due > 0) {
            SuitEnergy.extract(reactor, due, false);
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

    private static void broadcastState(ServerPlayer player, StarkPlayerData data, SuitDefinition suit, boolean suitFlying, MotionTracker motion) {
        FlightState previous = data.lastFlightState();
        FlightState state;
        if (data.landingTicks() > 0) {
            data.setLandingTicks(data.landingTicks() - 1);
            state = FlightState.LANDING;
        } else if (!suitFlying) {
            state = FlightState.NONE;
        } else if (player.getY() > FlightModifiers.maxAltitude(player, suit.stats())) {
            state = FlightState.ICED;
        } else if (player.isSprinting() && motion.speed() > 0.3) {
            state = FlightState.BOOST;
        } else {
            boolean wasMoving = previous == FlightState.FLY || previous == FlightState.BOOST;
            double threshold = wasMoving ? 0.08 : 0.15;
            boolean moving = motion.speed() > threshold || Math.abs(motion.verticalSpeed()) > threshold;
            state = moving ? FlightState.FLY : FlightState.HOVER;
        }

        if (state != previous || !data.flightStateSent()) {
            data.setLastFlightState(state);
            ModNetwork.sendToTrackingAndSelf(player, new FlightStatePacket(player.getId(), state));
        }
    }
}
