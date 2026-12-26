package com.starksolution.flight;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.LivingEntity;
import com.starksolution.config.CommonConfig;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.ability.AbilityToggles;
import com.starksolution.ability.ModAbilities;
import com.starksolution.registry.ModEffects;
import com.starksolution.suit.SuitStats;
import com.starksolution.suit.SuitTrait;
import com.starksolution.suit.SuitTraits;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public final class FlightModifiers {
    private static final float AFTERBURNER_SPEED = 1.5F;
    private static final float AFTERBURNER_COST = 2.5F;
    private static final float END_SPEED = 0.6F;
    private static final float WATER_SPEED = 0.5F;
    private static final float END_COST = 1.5F;
    private static final float AERODYNAMIC_SPEED = 1.1F;
    private static final float AERODYNAMIC_COST = 0.8F;
    private static final double HIGH_ALTITUDE = 150.0;
    private static final float HIGH_ALTITUDE_SPEED = 1.3F;
    private static final float HIGH_ALTITUDE_COST = 0.7F;
    private static final float EFFICIENT_COST = 0.6F;
    private static final float CRUISE_COST = 0.3F;
    private static final float BOOST_RUN_SPEED = 1.8F;
    private static final float OVERDRIVE_SPEED = 1.3F;

    private FlightModifiers() {
    }

    public static float speed(Player player) {
        float factor = 1.0F;
        if (afterburner(player)) {
            factor *= 1.5F;
        }

        if (thinAir(player)) {
            factor *= 0.6F;
        }

        if (SuitTraits.has(player, SuitTrait.AERODYNAMIC)) {
            factor *= 1.1F;
        }

        if (stratosphere(player)) {
            factor *= 1.3F;
        }

        if (player.hasEffect(ModEffects.OVERDRIVE.get())) {
            factor *= 1.3F;
        }

        if (megaThruster(player)) {
            factor *= CommonConfig.MEGA_THRUSTER_SPEED.get().floatValue();
        }

        if (player.hasEffect(ModEffects.BOOST_RUN.get())) {
            factor *= BOOST_RUN_SPEED;
        }

        if (player.isInWater() && !SuitTraits.has(player, SuitTrait.AQUATIC_FLIGHT)) {
            factor *= WATER_SPEED;
        }

        return factor;
    }

    /** What is left of the speed while the hands aim: they are not pushing. */
    public static float aiming(Player player) {
        return StarkPlayerData.get(player).map(data -> data.abilities().aiming()).orElse(false) ? CommonConfig.REPULSOR_FLIGHT_SPEED.get().floatValue() : 1.0F;
    }

    public static float cost(Player player) {
        float factor = 1.0F;
        if (afterburner(player)) {
            factor *= 2.5F;
        }

        if (thinAir(player)) {
            factor *= 1.5F;
        }

        if (SuitTraits.has(player, SuitTrait.AERODYNAMIC)) {
            factor *= 0.8F;
        }

        if (stratosphere(player)) {
            factor *= 0.7F;
        }

        if (SuitTraits.has(player, SuitTrait.EFFICIENT_REACTOR)) {
            factor *= 0.6F;
        }

        if (cruise(player)) {
            factor *= 0.3F;
        }

        return factor;
    }

    public static double maxAltitude(Player player, SuitStats stats) {
        return !SuitTraits.has(player, SuitTrait.STRATOSPHERE) && !SuitTraits.has(player, SuitTrait.FREEZE_IMMUNE) ? stats.maxAltitude() : Double.MAX_VALUE;
    }

    public static boolean cruise(Player player) {
        return AbilityToggles.isOn(player.getItemBySlot(EquipmentSlot.CHEST), ModAbilities.CRUISE_CONTROL.get());
    }

    /** Both feet are one rocket. */
    public static boolean megaThruster(LivingEntity entity) {
        ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        return AbilityToggles.anyOn(chest) && AbilityToggles.isOn(chest, ModAbilities.NANO_THRUSTER.get());
    }

    private static boolean afterburner(Player player) {
        return AbilityToggles.isOn(player.getItemBySlot(EquipmentSlot.CHEST), ModAbilities.AFTERBURNER.get());
    }

    private static boolean thinAir(Player player) {
        return player.level().dimension() == Level.END && !SuitTraits.has(player, SuitTrait.SPACE_FLIGHT);
    }

    private static boolean stratosphere(Player player) {
        return player.getY() > 150.0 && SuitTraits.has(player, SuitTrait.STRATOSPHERE);
    }
}
