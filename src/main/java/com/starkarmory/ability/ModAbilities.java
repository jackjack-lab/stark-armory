package com.starkarmory.ability;

import com.starkarmory.ability.impl.NanoDronesAbility;
import com.starkarmory.ability.impl.NanoRamAbility;
import com.starkarmory.ability.impl.NanoConductorAbility;
import com.starkarmory.ability.impl.NanoPanelsAbility;
import com.starkarmory.ability.impl.NanoHammerAbility;
import com.starkarmory.ability.impl.DroneCannonAbility;
import com.starkarmory.ability.impl.SpareArmAbility;
import com.starkarmory.ability.impl.ArmRocketAbility;
import com.starkarmory.ability.impl.TwinPulseAbility;
import com.starkarmory.ability.impl.PieceThrowAbility;
import com.starkarmory.ability.impl.EvadeSplitAbility;
import com.starkarmory.ability.impl.HoldGripAbility;
import com.starkarmory.ability.impl.SonarAbility;
import com.starkarmory.ability.impl.RapidPunchAbility;
import com.starkarmory.ability.impl.DashStrikeAbility;
import com.starkarmory.ability.impl.BoostRunAbility;
import com.starkarmory.StarkArmory;
import com.starkarmory.ability.impl.AreaPulseAbility;
import com.starkarmory.ability.impl.BoneSwarmAbility;
import com.starkarmory.ability.impl.CamouflageAbility;
import com.starkarmory.ability.impl.CaveRocketAbility;
import com.starkarmory.ability.impl.DartGunAbility;
import com.starkarmory.ability.impl.ExtremisRepairAbility;
import com.starkarmory.ability.impl.FlamethrowerAbility;
import com.starkarmory.ability.impl.FlaresAbility;
import com.starkarmory.ability.impl.ForearmRocketsAbility;
import com.starkarmory.ability.impl.GauntletBombAbility;
import com.starkarmory.ability.impl.GrappleClawsAbility;
import com.starkarmory.ability.impl.GroundSlamAbility;
import com.starkarmory.ability.impl.LaserSweepAbility;
import com.starkarmory.ability.impl.LightningCallAbility;
import com.starkarmory.ability.impl.ManeuverAbility;
import com.starkarmory.ability.impl.MechGrabAbility;
import com.starkarmory.ability.impl.MechPunchAbility;
import com.starkarmory.ability.impl.MicroMissilesAbility;
import com.starkarmory.ability.impl.MobilityAbility;
import com.starkarmory.ability.impl.ModuleSwitchAbility;
import com.starkarmory.ability.impl.NanoBladesAbility;
import com.starkarmory.ability.impl.NanoCannonAbility;
import com.starkarmory.ability.impl.NanoGauntletAbility;
import com.starkarmory.ability.impl.NanoShieldAbility;
import com.starkarmory.ability.impl.PunchAbility;
import com.starkarmory.ability.impl.RepulseWaveAbility;
import com.starkarmory.ability.impl.RepulsorAbility;
import com.starkarmory.ability.impl.RescueFieldAbility;
import com.starkarmory.ability.impl.RocketPunchAbility;
import com.starkarmory.ability.impl.SonicCannonAbility;
import com.starkarmory.ability.impl.SuitToggleAbility;
import com.starkarmory.ability.impl.TargetedStrikeAbility;
import com.starkarmory.ability.impl.UnibeamAbility;
import com.starkarmory.ability.impl.VolleyAbility;
import com.starkarmory.ability.impl.WorkshopAbility;
import com.starkarmory.ability.impl.WristLaserAbility;
import com.starkarmory.suit.SuitDefinition;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.RegistryBuilder;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

public final class ModAbilities {
    public static final DeferredRegister<Ability> ABILITIES = DeferredRegister.create(StarkArmory.id("ability"), "starkarmory");
    public static final Supplier<IForgeRegistry<Ability>> REGISTRY = ABILITIES.makeRegistry(() -> new RegistryBuilder<Ability>().disableSaving().disableSync());
    public static final RegistryObject<Ability> REPULSOR = ABILITIES.register("repulsor", RepulsorAbility::new);
    public static final RegistryObject<Ability> UNIBEAM = ABILITIES.register("unibeam", UnibeamAbility::new);
    public static final RegistryObject<Ability> MICRO_MISSILES = ABILITIES.register("micro_missiles", MicroMissilesAbility::new);
    public static final RegistryObject<Ability> FOREARM_ROCKETS = ABILITIES.register("forearm_rockets", ForearmRocketsAbility::new);
    public static final RegistryObject<Ability> FLARES = ABILITIES.register("flares", FlaresAbility::new);
    public static final RegistryObject<Ability> WRIST_LASER = ABILITIES.register("wrist_laser", WristLaserAbility::new);
    public static final RegistryObject<Ability> NANO_BLADES = ABILITIES.register("nano_blades", NanoBladesAbility::new);
    public static final RegistryObject<Ability> NANO_SHIELD = ABILITIES.register("nano_shield", NanoShieldAbility::new);
    public static final RegistryObject<Ability> NANO_CANNON = ABILITIES.register("nano_cannon", NanoCannonAbility::new);
    public static final RegistryObject<Ability> ROCKET_PUNCH = ABILITIES.register("rocket_punch", RocketPunchAbility::new);
    public static final RegistryObject<Ability> MECH_PUNCH = ABILITIES.register("mech_punch", MechPunchAbility::new);
    public static final RegistryObject<Ability> MECH_GRAB = ABILITIES.register("mech_grab", MechGrabAbility::new);
    public static final RegistryObject<Ability> GROUND_SLAM = ABILITIES.register("ground_slam", GroundSlamAbility::new);
    public static final RegistryObject<Ability> FLAMETHROWER = ABILITIES.register("flamethrower", FlamethrowerAbility::new);
    public static final RegistryObject<Ability> ROCKET_JUMP = ABILITIES.register(
        "rocket_jump", () -> new MobilityAbility(MobilityAbility.Kind.ROCKET_JUMP, 1200, 40)
    );
    public static final RegistryObject<Ability> BOOST = ABILITIES.register("boost", BoostRunAbility::new);
    public static final RegistryObject<Ability> STARBOOST = ABILITIES.register(
        "starboost", () -> new MobilityAbility(MobilityAbility.Kind.STARBOOST, 5000, 100)
    );
    public static final RegistryObject<Ability> DASH = ABILITIES.register("dash", () -> new DashStrikeAbility(DashStrikeAbility.Kind.DASH, 800, 25));
    public static final RegistryObject<Ability> ENERGY_SHIELD = ABILITIES.register("energy_shield", () -> new NanoShieldAbility(false));
    public static final RegistryObject<Ability> ENERGY_BLADES = ABILITIES.register("energy_blades", () -> new NanoBladesAbility(false, 6.0F, true));
    public static final RegistryObject<Ability> PULSE_BEAM = ABILITIES.register(
        "pulse_beam",
        () -> VolleyAbility.builder(AbilitySlot.UNIBEAM, VolleyAbility.Muzzle.CHEST).shots(8, 2).bolt(0.35F, 3.5F, 3.4).spread(0.01).cost(5000, 100).build()
    );
    public static final RegistryObject<Ability> PULSE_RIFLE = ABILITIES.register(
        "pulse_rifle",
        () -> VolleyAbility.builder(AbilitySlot.SECONDARY, VolleyAbility.Muzzle.SHOULDER)
            .shots(3, 3)
            .bolt(0.22F, 7.0F, 3.2)
            .spread(0.015)
            .cost(3000, 50)
            .build()
    );
    public static final RegistryObject<Ability> MINIGUN = ABILITIES.register(
        "minigun",
        () -> VolleyAbility.builder(AbilitySlot.SECONDARY, VolleyAbility.Muzzle.SHOULDER)
            .shots(30, 1)
            .bolt(0.12F, 1.6F, 3.6)
            .spread(0.05)
            .cost(4500, 100)
            .build()
    );
    public static final RegistryObject<Ability> SHOULDER_CANNON = ABILITIES.register(
        "shoulder_cannon",
        () -> VolleyAbility.builder(AbilitySlot.SECONDARY, VolleyAbility.Muzzle.SHOULDER)
            .shots(2, 8)
            .bolt(0.7F, 12.0F, 2.2)
            .blast(2.6F)
            .cost(9000, 160)
            .build()
    );
    public static final RegistryObject<Ability> HEART_BEAM = ABILITIES.register("heart_beam", () -> new UnibeamAbility(1.8F, true));
    public static final RegistryObject<Ability> MISSILE_BARRAGE = ABILITIES.register("missile_barrage", () -> new MicroMissilesAbility(14, true, 12000, 240));
    public static final RegistryObject<Ability> SUPER_FLARES = ABILITIES.register("super_flares", () -> new FlaresAbility(160, 13.0, 4000, 360));
    public static final RegistryObject<Ability> PULSE_PUNCH = ABILITIES.register(
        "pulse_punch", () -> new PunchAbility(InputType.TAP, 1200, 20, 8.0F, 4.5F, 0.0, false)
    );
    public static final RegistryObject<Ability> DEMOLITION_PUNCH = ABILITIES.register(
        "demolition_punch", () -> new PunchAbility(InputType.CHARGE, 3500, 70, 18.0F, 2.5F, 4.0, false)
    );
    public static final RegistryObject<Ability> SOUTHPAW_PUNCH = ABILITIES.register(
        "southpaw_punch", () -> new PunchAbility(InputType.CHARGE, 2500, 50, 22.0F, 3.0F, 0.0, true)
    );
    public static final RegistryObject<Ability> REPULSE_WAVE = ABILITIES.register("repulse_wave", RepulseWaveAbility::new);
    public static final RegistryObject<Ability> SONIC_CANNON = ABILITIES.register("sonic_cannon", SonicCannonAbility::new);
    public static final RegistryObject<Ability> GRAPPLE_CLAWS = ABILITIES.register("grapple_claws", GrappleClawsAbility::new);
    public static final RegistryObject<Ability> RESCUE_FIELD = ABILITIES.register("rescue_field", RescueFieldAbility::new);
    public static final RegistryObject<Ability> NANO_GAUNTLET = ABILITIES.register("nano_gauntlet", NanoGauntletAbility::new);
    public static final RegistryObject<Ability> LIGHTNING_CALL = ABILITIES.register("lightning_call", LightningCallAbility::new);
    public static final RegistryObject<Ability> EXTREMIS_REPAIR = ABILITIES.register("extremis_repair", ExtremisRepairAbility::new);
    public static final RegistryObject<Ability> MODULE_SWITCH = ABILITIES.register("module_switch", ModuleSwitchAbility::new);
    public static final RegistryObject<Ability> CAMOUFLAGE = ABILITIES.register("camouflage", () -> new CamouflageAbility(true, 0.05F, 0.05F, 8));
    public static final RegistryObject<Ability> NIGHT_CAMO = ABILITIES.register("night_camo", () -> new CamouflageAbility(false, 0.1F, 0.0F, 12));
    public static final RegistryObject<Ability> STEALTH_FIELD = ABILITIES.register("stealth_field", () -> new CamouflageAbility(false, 0.1F, 0.05F, 10));
    public static final RegistryObject<Ability> AFTERBURNER = ABILITIES.register("afterburner", () -> new SuitToggleAbility(1000, 30));
    public static final RegistryObject<Ability> THREAT_SCAN = ABILITIES.register("threat_scan", () -> new SuitToggleAbility(500, 4));
    public static final RegistryObject<Ability> REGEN_FIELD = ABILITIES.register("regen_field", () -> new SuitToggleAbility(2000, 12));
    public static final RegistryObject<Ability> CAVE_ROCKET = ABILITIES.register("cave_rocket", CaveRocketAbility::new);
    public static final RegistryObject<Ability> POWER_DIVE = ABILITIES.register(
        "power_dive", () -> new ManeuverAbility(ManeuverAbility.Kind.POWER_DIVE, 1500, 100)
    );
    public static final RegistryObject<Ability> PRECISION_STRIKE = ABILITIES.register(
        "precision_strike", () -> new TargetedStrikeAbility(TargetedStrikeAbility.Kind.PRECISION_STRIKE, 3500, 160)
    );
    public static final RegistryObject<Ability> DISARM = ABILITIES.register(
        "disarm", () -> new TargetedStrikeAbility(TargetedStrikeAbility.Kind.DISARM, 1200, 100)
    );
    public static final RegistryObject<Ability> EVASIVE_ROLL = ABILITIES.register(
        "evasive_roll", () -> new ManeuverAbility(ManeuverAbility.Kind.BARREL_ROLL, 600, 25)
    );
    public static final RegistryObject<Ability> GAUNTLET_BOMB = ABILITIES.register("gauntlet_bomb", GauntletBombAbility::new);
    public static final RegistryObject<Ability> FOOT_CLAMPS = ABILITIES.register("foot_clamps", () -> new SuitToggleAbility(800, 6, true));
    public static final RegistryObject<Ability> PNEUMATIC_LEAP = ABILITIES.register(
        "pneumatic_leap", () -> new ManeuverAbility(ManeuverAbility.Kind.HYDRAULIC_LEAP, 900, 40)
    );
    public static final RegistryObject<Ability> LASER_SWEEP = ABILITIES.register("laser_sweep", LaserSweepAbility::new);
    public static final RegistryObject<Ability> DART_GUN = ABILITIES.register("dart_gun", DartGunAbility::new);
    public static final RegistryObject<Ability> OVERDRIVE = ABILITIES.register(
        "overdrive", () -> new WorkshopAbility(WorkshopAbility.Kind.OVERDRIVE, 4000, 900)
    );
    public static final RegistryObject<Ability> SONIC_BOOM = ABILITIES.register(
        "sonic_boom", () -> new ManeuverAbility(ManeuverAbility.Kind.SONIC_BOOM, 3500, 160)
    );
    public static final RegistryObject<Ability> CRUISE_CONTROL = ABILITIES.register("cruise_control", () -> new SuitToggleAbility(300, 2));
    public static final RegistryObject<Ability> GOLDEN_GLARE = ABILITIES.register(
        "golden_glare", () -> new AreaPulseAbility(AreaPulseAbility.Kind.GOLDEN_GLARE, 3000, 300)
    );
    public static final RegistryObject<Ability> HEAT_VENT = ABILITIES.register(
        "heat_vent", () -> new AreaPulseAbility(AreaPulseAbility.Kind.HEAT_VENT, 2000, 160)
    );
    public static final RegistryObject<Ability> REACTIVE_ARMOR = ABILITIES.register("reactive_armor", () -> new SuitToggleAbility(1500, 10));
    public static final RegistryObject<Ability> CHAMELEON = ABILITIES.register("chameleon", () -> new SuitToggleAbility(1000, 8));
    public static final RegistryObject<Ability> DECONTAMINATE = ABILITIES.register(
        "decontaminate", () -> new AreaPulseAbility(AreaPulseAbility.Kind.DECONTAMINATE, 2500, 400)
    );
    public static final RegistryObject<Ability> JACKHAMMER = ABILITIES.register(
        "jackhammer", () -> new WorkshopAbility(WorkshopAbility.Kind.JACKHAMMER, 1200, 30)
    );
    public static final RegistryObject<Ability> HIDDEN_BLADES = ABILITIES.register("hidden_blades", () -> new NanoBladesAbility(false, 8.0F));
    public static final RegistryObject<Ability> MAGNETIC_FIELD = ABILITIES.register("magnetic_field", () -> new SuitToggleAbility(1500, 12));
    public static final RegistryObject<Ability> ELECTRIC_FIELD = ABILITIES.register(
        "electric_field", () -> new AreaPulseAbility(AreaPulseAbility.Kind.ELECTRIC_FIELD, 3000, 140)
    );
    public static final RegistryObject<Ability> HYDRAULIC_LOCK = ABILITIES.register("hydraulic_lock", () -> new SuitToggleAbility(800, 4));
    public static final RegistryObject<Ability> BONE_SWARM = ABILITIES.register("bone_swarm", BoneSwarmAbility::new);
    public static final RegistryObject<Ability> AP_MISSILES = ABILITIES.register(
        "ap_missiles", () -> new MicroMissilesAbility(AbilitySlot.SECONDARY, 4, true, 8000, 220, true)
    );
    public static final RegistryObject<Ability> CONTAINMENT_CAGE = ABILITIES.register(
        "containment_cage", () -> new TargetedStrikeAbility(TargetedStrikeAbility.Kind.CONTAINMENT_CAGE, 4000, 400)
    );
    public static final RegistryObject<Ability> COMBAT_ANALYSIS = ABILITIES.register("combat_analysis", () -> new SuitToggleAbility(1500, 6));
    public static final RegistryObject<Ability> WELD_DRONES = ABILITIES.register(
        "weld_drones", () -> new WorkshopAbility(WorkshopAbility.Kind.WELD_DRONES, 5000, 600)
    );
    public static final RegistryObject<Ability> REPULSOR_NOVA = ABILITIES.register(
        "repulsor_nova", () -> new AreaPulseAbility(AreaPulseAbility.Kind.REPULSOR_NOVA, 9000, 240)
    );
    public static final RegistryObject<Ability> ZERO_G = ABILITIES.register("zero_g", () -> new AreaPulseAbility(AreaPulseAbility.Kind.ZERO_G, 4000, 400));
    public static final RegistryObject<Ability> FIELD_REPAIR = ABILITIES.register(
        "field_repair", () -> new WorkshopAbility(WorkshopAbility.Kind.FIELD_REPAIR, 1000, 200)
    );

    public static final RegistryObject<Ability> CLAW_DASH = ABILITIES.register(
        "claw_dash", () -> new DashStrikeAbility(DashStrikeAbility.Kind.CLAWS, 2500, 160)
    );
    public static final RegistryObject<Ability> BULL_CHARGE = ABILITIES.register(
        "bull_charge", () -> new DashStrikeAbility(DashStrikeAbility.Kind.CHARGE, 3500, 240)
    );
    public static final RegistryObject<Ability> RAPID_PUNCHES = ABILITIES.register("rapid_punches", RapidPunchAbility::new);
    public static final RegistryObject<Ability> WIDE_DIG = ABILITIES.register("wide_dig", () -> new SuitToggleAbility(500, 1));

    public static final RegistryObject<Ability> SONAR = ABILITIES.register("sonar", SonarAbility::new);
    public static final RegistryObject<Ability> TORPEDOES = ABILITIES.register("torpedoes", () -> new MicroMissilesAbility(2, true, 3000, 160));
    public static final RegistryObject<Ability> HOLD_GRIP = ABILITIES.register("hold_grip", HoldGripAbility::new);
    public static final RegistryObject<Ability> EVADE_SPLIT = ABILITIES.register("evade_split", EvadeSplitAbility::new);

    public static final RegistryObject<Ability> PIECE_THROW = ABILITIES.register("piece_throw", PieceThrowAbility::new);
    public static final RegistryObject<Ability> TWIN_PULSE = ABILITIES.register("twin_pulse", TwinPulseAbility::new);
    public static final RegistryObject<Ability> ARM_ROCKET = ABILITIES.register("arm_rocket", ArmRocketAbility::new);
    public static final RegistryObject<Ability> SPARE_ARM = ABILITIES.register("spare_arm", SpareArmAbility::new);
    public static final RegistryObject<Ability> MECH_FLIGHT = ABILITIES.register("mech_flight", () -> new SuitToggleAbility(1000, 20));
    public static final RegistryObject<Ability> DRONE_CANNON = ABILITIES.register("drone_cannon", DroneCannonAbility::new);
    public static final RegistryObject<Ability> NANO_HAMMER = ABILITIES.register("nano_hammer", NanoHammerAbility::new);
    public static final RegistryObject<Ability> NANO_THRUSTER = ABILITIES.register("nano_thruster", () -> new SuitToggleAbility(1000, 10));
    public static final RegistryObject<Ability> NANO_PANELS = ABILITIES.register("nano_panels", NanoPanelsAbility::new);
    public static final RegistryObject<Ability> NANO_CONDUCTOR = ABILITIES.register("nano_conductor", NanoConductorAbility::new);
    public static final RegistryObject<Ability> NANO_RAMS = ABILITIES.register("nano_rams", NanoRamAbility::new);
    public static final RegistryObject<Ability> NANO_CLAMP = ABILITIES.register("nano_clamp", () -> new HoldGripAbility(ActionPose.CLAMP, 80));
    public static final RegistryObject<Ability> NANO_DRONES = ABILITIES.register("nano_drones", NanoDronesAbility::new);

    private ModAbilities() {
    }

    public static void register(IEventBus modBus) {
        ABILITIES.register(modBus);
    }

    @Nullable
    public static Ability get(ResourceLocation id) {
        return REGISTRY.get().getValue(id);
    }

    public static ResourceLocation key(Ability ability) {
        return REGISTRY.get().getKey(ability);
    }

    public static List<Ability> of(SuitDefinition suit) {
        Set<ResourceLocation> ids = new LinkedHashSet<>(suit.abilities());
        if (suit.signature() != null) {
            ids.add(suit.signature());
        }

        List<Ability> list = new ArrayList<>(ids.size());

        for (ResourceLocation id : ids) {
            Ability ability = get(id);
            if (ability != null) {
                list.add(ability);
            }
        }

        return list;
    }

    public static boolean has(SuitDefinition suit, Ability ability) {
        return of(suit).contains(ability);
    }

    @Nullable
    public static Ability forSlot(SuitDefinition suit, AbilitySlot slot) {
        for (Ability ability : of(suit)) {
            if (ability.slot() == slot) {
                return ability;
            }
        }

        return null;
    }

    /** What the nanites of this suit can turn into. */
    public static List<Ability> nanoForms(SuitDefinition suit) {
        return suit.nanotech() ? secondaries(suit).stream().filter(a -> a.id().getPath().startsWith("nano_")).toList() : List.of();
    }

    public static List<Ability> secondaries(SuitDefinition suit) {
        return of(suit).stream().filter(a -> a.slot() == AbilitySlot.SECONDARY).toList();
    }
}
