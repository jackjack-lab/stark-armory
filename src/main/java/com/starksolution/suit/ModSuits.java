package com.starksolution.suit;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ModSuits {
    private static final Map<String, SuitDefinition> SUITS = new LinkedHashMap<>();
    /** In the films the Mark 6 is the first suit used underwater: these come before it or from simpler workshops. */
    private static final Set<String> NOT_WATERTIGHT = Set.of(
        "mark_1", "mark_2", "mark_3", "mark_4", "mark_5", "war_machine_mk1", "iron_monger"
    );
    /** Suits that are gone, and the one that took their place in older worlds. */
    private static final Map<String, String> RETIRED = Map.of("ironheart", "mark_2");
    public static final SuitDefinition MARK_3 = register(
        SuitDefinition.builder("mark_3")
            .tier(SuitTier.A)
            .family(ModelFamily.CLASSIC)
            .palette(9377048, 13804872, 2500139, 14284031)
            .deploy(DeployType.GANTRY)
            .palladiumReactor()
            .traits(SuitTrait.FREEZE_IMMUNE)
            .abilities("repulsor", "unibeam", "forearm_rockets", "flares", "precision_strike")
            .signature("precision_strike")
            .requires("mark_2")
            .stats(s -> s.armor(3, 8, 6, 3).toughness(2.0F).flightSpeed(1.3F).acceleration(0.07F).energy(180000))
    );
    public static final SuitDefinition MARK_5 = register(
        SuitDefinition.builder("mark_5")
            .tier(SuitTier.A)
            .family(ModelFamily.LEGION_LIGHT)
            .palette(11736603, 11844031, 2631982, 15005695)
            .deploy(DeployType.SUITCASE)
            .palladiumReactor()
            .abilities("repulsor", "unibeam", "flares", "disarm")
            .signature("disarm")
            .requires("mark_4")
            .stats(s -> s.armor(2, 6, 5, 2).toughness(1.0F).flightSpeed(1.2F).acceleration(0.08F).energy(120000).integrity(450))
    );
    public static final SuitDefinition MARK_7 = register(
        SuitDefinition.builder("mark_7")
            .tier(SuitTier.A)
            .family(ModelFamily.MODERN)
            .palette(10097688, 14462536, 2171431, 15137279)
            .deploy(DeployType.AUTOCATCH)
            .abilities("repulsor", "unibeam", "micro_missiles", "flares", "wrist_laser")
            .signature("micro_missiles")
            .requires("mark_6")
            .stats(s -> s.armor(3, 8, 6, 3).toughness(2.0F).flightSpeed(1.6F).acceleration(0.1F).energy(250000).integrity(900))
    );
    public static final SuitDefinition MARK_42 = register(
        SuitDefinition.builder("mark_42")
            .tier(SuitTier.A)
            .family(ModelFamily.MODERN)
            .palette(13873788, 10691103, 2433055, 16055039)
            .deploy(DeployType.PIECES)
            .modular()
            .remotePilot()
            .abilities("repulsor", "unibeam", "micro_missiles", "flares", "wrist_laser", "rocket_punch", "piece_throw")
            .signature("piece_throw")
            .requires("mark_7")
            .stats(s -> s.armor(3, 7, 6, 3).toughness(1.5F).flightSpeed(1.5F).acceleration(0.09F).energy(220000).integrity(800))
    );
    public static final SuitDefinition MARK_44 = register(
        SuitDefinition.builder("mark_44")
            .tier(SuitTier.A)
            .family(ModelFamily.MECH)
            .palette(9314077, 12686152, 2038814, 15923967)
            .deploy(DeployType.DROP_POD)
            .mech()
            .abilities("mech_punch", "rapid_punches", "mech_grab", "ground_slam", "mech_flight", "flares", "containment_cage", "spare_arm")
            .signature("containment_cage")
            .requires("mark_42")
            .endgame()
            .stats(s -> s.armor(5, 10, 8, 5).toughness(4.0F).knockbackResistance(1.0F).noFlight().flightSpeed(1.0F).energy(600000).damage(1.6F).integrity(2500))
    );
    public static final SuitDefinition MARK_50 = register(
        SuitDefinition.builder("mark_50")
            .tier(SuitTier.A)
            .family(ModelFamily.NANO)
            .palette(10623519, 13475919, 2234910, 15399679)
            .deploy(DeployType.NANO)
            .hud(HudStyle.AMBER)
            .nanotech()
            .abilities("repulsor", "unibeam", "nano_blades", "nano_hammer", "nano_cannon", "nano_shield", "nano_thruster", "nano_panels", "nano_conductor", "nano_rams", "nano_clamp", "nano_drones", "wrist_laser")
            .signature("nano_blades")
            .requires("mark_47")
            .endgame()
            .stats(
                s -> s.armor(4, 9, 7, 4)
                    .toughness(3.0F)
                    .knockbackResistance(0.1F)
                    .flightSpeed(1.8F)
                    .acceleration(0.12F)
                    .energy(400000)
                    .costs(3, 8)
                    .damage(1.2F)
                    .integrity(1400)
            )
    );
    public static final SuitDefinition MARK_1 = register(
        SuitDefinition.builder("mark_1")
            .tier(SuitTier.A)
            .family(ModelFamily.CAVE)
            .palette(8751243, 6119267, 2303014, 15660799)
            .deploy(DeployType.GANTRY)
            .noNightVision()
            .traits(SuitTrait.HEAVY, SuitTrait.FRONT_PLATED)
            .abilities("flamethrower", "cave_rocket", "rocket_jump")
            .signature("flamethrower")
            .stats(s -> s.armor(3, 7, 5, 3).toughness(1.0F).knockbackResistance(0.2F).noFlight().energy(60000).integrity(600))
    );
    public static final SuitDefinition MARK_2 = register(
        SuitDefinition.builder("mark_2")
            .tier(SuitTier.A)
            .family(ModelFamily.PROTOTYPE)
            .palette(11121084, 8358036, 2830135, 12577535)
            .deploy(DeployType.GANTRY)
            .palladiumReactor()
            .traits(SuitTrait.ICES_UP)
            .abilities("repulsor", "unibeam", "flares", "power_dive")
            .signature("power_dive")
            .requires("mark_1")
            .stats(s -> s.armor(2, 6, 5, 2).toughness(1.0F).flightSpeed(1.2F).maxAltitude(180).energy(120000).integrity(500))
    );
    public static final SuitDefinition MARK_4 = register(
        SuitDefinition.builder("mark_4")
            .tier(SuitTier.B)
            .family(ModelFamily.CLASSIC)
            .palette(10230300, 14398042, 2368553, 14677759)
            .deploy(DeployType.GANTRY)
            .palladiumReactor()
            .traits(SuitTrait.TOXIN_FILTER, SuitTrait.FREEZE_IMMUNE)
            .abilities("repulsor", "unibeam", "forearm_rockets", "super_flares")
            .signature("super_flares")
            .requires("mark_3")
            .stats(s -> s.armor(3, 8, 6, 3).toughness(2.0F).flightSpeed(1.4F).acceleration(0.08F).energy(200000).integrity(900))
    );
    public static final SuitDefinition MARK_6 = register(
        SuitDefinition.builder("mark_6")
            .tier(SuitTier.A)
            .family(ModelFamily.CLASSIC)
            .palette(10819355, 14202210, 2434603, 14874879)
            .deploy(DeployType.GANTRY)
            .traits(SuitTrait.AQUATIC_FLIGHT)
            .abilities("repulsor", "unibeam", "micro_missiles", "flares", "wrist_laser")
            .signature("wrist_laser")
            .requires("mark_4")
            .stats(s -> s.armor(3, 8, 6, 3).toughness(2.0F).flightSpeed(1.5F).acceleration(0.09F).energy(240000).integrity(950))
    );
    public static final SuitDefinition MARK_43 = register(
        SuitDefinition.builder("mark_43")
            .tier(SuitTier.B)
            .family(ModelFamily.MODERN)
            .palette(10492960, 13214568, 2104351, 15858175)
            .deploy(DeployType.PIECES)
            .modular()
            .traits(SuitTrait.RAPID_ASSEMBLY)
            .abilities("repulsor", "unibeam", "micro_missiles", "flares", "wrist_laser", "ap_missiles")
            .signature("ap_missiles")
            .requires("mark_42")
            .stats(s -> s.armor(3, 7, 6, 3).toughness(1.5F).flightSpeed(1.6F).acceleration(0.1F).energy(240000).integrity(850))
    );
    public static final SuitDefinition MARK_45 = register(
        SuitDefinition.builder("mark_45")
            .tier(SuitTier.B)
            .family(ModelFamily.MODERN)
            .palette(11081757, 13870162, 2038301, 15661823)
            .deploy(DeployType.PIECES)
            .modular()
            .hud(HudStyle.AMBER)
            .abilities("repulsor", "unibeam", "micro_missiles", "flares", "threat_scan")
            .signature("threat_scan")
            .requires("mark_43")
            .stats(s -> s.armor(3, 8, 6, 3).toughness(2.0F).flightSpeed(1.7F).acceleration(0.11F).energy(280000).integrity(1000))
    );
    public static final SuitDefinition MARK_46 = register(
        SuitDefinition.builder("mark_46")
            .tier(SuitTier.A)
            .family(ModelFamily.MODERN)
            .palette(9967901, 9146004, 2104352, 15793151)
            .deploy(DeployType.PIECES)
            .modular()
            .hud(HudStyle.AMBER)
            .traits(SuitTrait.RETRACTABLE_HELMET)
            .abilities("repulsor", "unibeam", "micro_missiles", "energy_shield", "flares", "combat_analysis")
            .signature("combat_analysis")
            .requires("mark_45")
            .stats(s -> s.armor(4, 8, 7, 3).toughness(2.5F).flightSpeed(1.7F).acceleration(0.11F).energy(300000).integrity(1100))
    );
    public static final SuitDefinition MARK_47 = register(
        SuitDefinition.builder("mark_47")
            .tier(SuitTier.A)
            .family(ModelFamily.MODERN)
            .palette(11215394, 11843773, 2499626, 15530751)
            .deploy(DeployType.PIECES)
            .modular()
            .remotePilot()
            .hud(HudStyle.AMBER)
            .abilities("repulsor", "unibeam", "micro_missiles", "flares", "rocket_punch", "weld_drones", "twin_pulse")
            .signature("twin_pulse")
            .requires("mark_46")
            .stats(s -> s.armor(3, 8, 6, 3).toughness(2.0F).flightSpeed(1.8F).acceleration(0.12F).energy(300000).integrity(1000))
    );
    public static final SuitDefinition MARK_48 = register(
        SuitDefinition.builder("mark_48")
            .tier(SuitTier.B)
            .family(ModelFamily.MECH)
            .palette(10690591, 13081680, 2368554, 15727359)
            .deploy(DeployType.DROP_POD)
            .mech()
            .endgame()
            .hud(HudStyle.AMBER)
            .traits(SuitTrait.REACTOR_ARRAY)
            .abilities("mech_punch", "mech_grab", "micro_missiles", "mech_flight", "arm_rocket", "flares", "repulsor_nova")
            .signature("arm_rocket")
            .requires("mark_44")
            .stats(
                s -> s.armor(5, 10, 8, 5).toughness(3.5F).knockbackResistance(1.0F).noFlight().flightSpeed(1.25F).energy(500000).damage(1.5F).integrity(2200)
            )
    );
    public static final SuitDefinition MARK_49 = register(
        SuitDefinition.builder("mark_49")
            .tier(SuitTier.A)
            .family(ModelFamily.MODERN)
            .palette(2834054, 11121088, 1316650, 15399167)
            .deploy(DeployType.PIECES)
            .modular()
            .hud(HudStyle.AMBER)
            .abilities("repulsor", "unibeam", "rescue_field", "regen_field", "energy_shield", "flares", "drone_cannon")
            .signature("drone_cannon")
            .requires("mark_46")
            .stats(s -> s.armor(3, 8, 6, 3).toughness(2.0F).flightSpeed(1.6F).acceleration(0.1F).energy(320000).integrity(1000))
    );
    public static final SuitDefinition MARK_85 = register(
        SuitDefinition.builder("mark_85")
            .tier(SuitTier.A)
            .family(ModelFamily.NANO)
            .palette(10625053, 13804106, 2235164, 15727615)
            .deploy(DeployType.NANO)
            .hud(HudStyle.AMBER)
            .nanotech()
            .endgame()
            .abilities("repulsor", "unibeam", "nano_blades", "nano_hammer", "nano_cannon", "nano_shield", "nano_thruster", "nano_panels", "nano_conductor", "nano_rams", "nano_clamp", "nano_drones", "nano_gauntlet")
            .signature("nano_gauntlet")
            .requires("mark_50")
            .stats(
                s -> s.armor(5, 10, 8, 5)
                    .toughness(4.0F)
                    .knockbackResistance(0.2F)
                    .flightSpeed(2.0F)
                    .acceleration(0.13F)
                    .energy(600000)
                    .costs(3, 8)
                    .damage(1.4F)
                    .integrity(1800)
            )
    );
    public static final SuitDefinition WAR_MACHINE_MK1 = register(
        SuitDefinition.builder("war_machine_mk1")
            .tier(SuitTier.A)
            .family(ModelFamily.WAR_MACHINE)
            .palette(5264474, 9278104, 1645342, 16767440)
            .deploy(DeployType.DRONE)
            .traits(SuitTrait.HEAVY)
            .abilities("repulsor", "unibeam", "micro_missiles", "minigun", "flares")
            .signature("minigun")
            .requires("mark_4")
            .stats(
                s -> s.armor(4, 9, 7, 4)
                    .toughness(3.0F)
                    .knockbackResistance(0.2F)
                    .flightSpeed(1.1F)
                    .acceleration(0.07F)
                    .energy(260000)
                    .damage(1.15F)
                    .integrity(1300)
            )
    );
    public static final SuitDefinition IRON_PATRIOT = register(
        SuitDefinition.builder("iron_patriot")
            .tier(SuitTier.A)
            .family(ModelFamily.WAR_MACHINE)
            .palette(2572412, 10627628, 1776933, 16055295)
            .deploy(DeployType.DRONE)
            .abilities("repulsor", "unibeam", "micro_missiles", "pulse_rifle", "flares")
            .signature("pulse_rifle")
            .requires("war_machine_mk1")
            .stats(
                s -> s.armor(4, 9, 7, 4)
                    .toughness(3.0F)
                    .knockbackResistance(0.2F)
                    .flightSpeed(1.3F)
                    .acceleration(0.08F)
                    .energy(280000)
                    .damage(1.15F)
                    .integrity(1300)
            )
    );
    public static final SuitDefinition WAR_MACHINE_MK2 = register(
        SuitDefinition.builder("war_machine_mk2")
            .tier(SuitTier.B)
            .family(ModelFamily.WAR_MACHINE)
            .palette(3356220, 7830660, 1316120, 15989247)
            .deploy(DeployType.DRONE)
            .abilities("repulsor", "unibeam", "micro_missiles", "shoulder_cannon", "flares")
            .signature("shoulder_cannon")
            .requires("iron_patriot")
            .stats(
                s -> s.armor(5, 9, 8, 4)
                    .toughness(3.5F)
                    .knockbackResistance(0.3F)
                    .flightSpeed(1.3F)
                    .acceleration(0.08F)
                    .energy(320000)
                    .damage(1.25F)
                    .integrity(1500)
            )
    );
    public static final SuitDefinition IRON_MONGER = register(
        SuitDefinition.builder("iron_monger")
            .tier(SuitTier.A)
            .family(ModelFamily.MECH)
            .palette(6053990, 9409175, 1710878, 15136511)
            .deploy(DeployType.DROP_POD)
            .mech()
            .endgame()
            .abilities("mech_punch", "mech_grab", "ground_slam", "flares")
            .signature("ground_slam")
            .requires("mark_44")
            .stats(s -> s.armor(6, 10, 9, 6).toughness(5.0F).knockbackResistance(1.0F).noFlight().flightSpeed(0.8F).energy(700000).damage(1.9F).integrity(3200))
    );
    public static final SuitDefinition MARK_8 = register(
        SuitDefinition.builder("mark_8")
            .tier(SuitTier.B)
            .family(ModelFamily.LEGION_STANDARD)
            .palette(9314076, 13879206, 2302502, 15924223)
            .deploy(DeployType.DRONE)
            .legion()
            .traits(SuitTrait.BLAST_PROOF)
            .abilities("repulsor", "unibeam", "micro_missiles", "flares", "evasive_roll")
            .signature("evasive_roll")
            .requires("mark_7")
            .stats(
                s -> s.armor(3, 7, 6, 3).toughness(1.5F).flightSpeed(1.4F).acceleration(0.09F).maxAltitude(240).energy(180000).integrity(700).flightSpeed(1.8F)
            )
    );
    public static final SuitDefinition MARK_9 = register(
        SuitDefinition.builder("mark_9")
            .tier(SuitTier.B)
            .family(ModelFamily.LEGION_HEAVY)
            .palette(10492704, 14467710, 2368552, 15530495)
            .deploy(DeployType.DRONE)
            .legion()
            .abilities("repulsor", "unibeam", "forearm_rockets", "flares", "gauntlet_bomb")
            .signature("gauntlet_bomb")
            .requires("mark_8")
            .stats(
                s -> s.armor(3, 7, 6, 3)
                    .toughness(1.5F)
                    .flightSpeed(1.4F)
                    .acceleration(0.09F)
                    .maxAltitude(240)
                    .energy(180000)
                    .integrity(700)
                    .armor(4, 9, 7, 4)
                    .toughness(2.5F)
            )
    );
    public static final SuitDefinition MARK_10 = register(
        SuitDefinition.builder("mark_10")
            .tier(SuitTier.B)
            .family(ModelFamily.LEGION_STANDARD)
            .palette(11017756, 14467185, 1907744, 16055551)
            .deploy(DeployType.DRONE)
            .legion()
            .abilities("repulsor", "unibeam", "flares", "foot_clamps")
            .signature("foot_clamps")
            .requires("mark_8")
            .stats(
                s -> s.armor(3, 7, 6, 3)
                    .toughness(1.5F)
                    .flightSpeed(1.4F)
                    .acceleration(0.09F)
                    .maxAltitude(240)
                    .energy(180000)
                    .integrity(700)
                    .energy(320000)
                    .flightSpeed(1.75F)
            )
    );
    public static final SuitDefinition MARK_11 = register(
        SuitDefinition.builder("mark_11")
            .tier(SuitTier.B)
            .family(ModelFamily.LEGION_LIGHT)
            .palette(9182235, 12163683, 2039071, 15793151)
            .deploy(DeployType.DRONE)
            .legion()
            .traits(SuitTrait.REGENERATION, SuitTrait.LOW_PROFILE)
            .abilities("repulsor", "unibeam", "flares", "pneumatic_leap")
            .signature("pneumatic_leap")
            .requires("mark_8")
            .stats(s -> s.armor(3, 7, 6, 3).toughness(1.5F).flightSpeed(1.4F).acceleration(0.09F).maxAltitude(240).energy(180000).integrity(700))
    );
    public static final SuitDefinition MARK_12 = register(
        SuitDefinition.builder("mark_12")
            .tier(SuitTier.B)
            .family(ModelFamily.LEGION_LIGHT)
            .palette(3879985, 13225169, 1841691, 16055295)
            .deploy(DeployType.DRONE)
            .legion()
            .traits(SuitTrait.SHADOW_PLATING)
            .abilities("repulsor", "unibeam", "flares", "wrist_laser", "laser_sweep")
            .signature("laser_sweep")
            .requires("mark_8")
            .stats(s -> s.armor(3, 7, 6, 3).toughness(1.5F).flightSpeed(1.4F).acceleration(0.09F).maxAltitude(240).energy(180000).integrity(700).costs(2, 6))
    );
    public static final SuitDefinition MARK_13 = register(
        SuitDefinition.builder("mark_13")
            .tier(SuitTier.B)
            .family(ModelFamily.LEGION_STANDARD)
            .palette(2960947, 11844292, 1579036, 13037567)
            .deploy(DeployType.DRONE)
            .legion()
            .traits(SuitTrait.AERODYNAMIC)
            .abilities("repulsor", "unibeam", "forearm_rockets", "flares", "dart_gun")
            .signature("dart_gun")
            .requires("mark_8")
            .stats(s -> s.armor(3, 7, 6, 3).toughness(1.5F).flightSpeed(1.4F).acceleration(0.09F).maxAltitude(240).energy(180000).integrity(700).damage(1.25F))
    );
    public static final SuitDefinition MARK_14 = register(
        SuitDefinition.builder("mark_14")
            .tier(SuitTier.B)
            .family(ModelFamily.LEGION_HEAVY)
            .palette(3816770, 9410463, 1513499, 15792895)
            .deploy(DeployType.DRONE)
            .legion()
            .traits(SuitTrait.LIGHTWEIGHT)
            .abilities("repulsor", "unibeam", "micro_missiles", "flares", "overdrive")
            .signature("overdrive")
            .requires("mark_8")
            .stats(s -> s.armor(3, 7, 6, 3).toughness(1.5F).flightSpeed(1.4F).acceleration(0.09F).maxAltitude(240).energy(180000).integrity(700))
    );
    public static final SuitDefinition MARK_15 = register(
        SuitDefinition.builder("mark_15")
            .tier(SuitTier.B)
            .family(ModelFamily.LEGION_LIGHT)
            .palette(10133672, 4935253, 2040102, 12576511)
            .deploy(DeployType.DRONE)
            .legion()
            .abilities("repulsor", "unibeam", "flares", "camouflage")
            .signature("camouflage")
            .requires("mark_8")
            .stats(s -> s.armor(3, 7, 6, 3).toughness(1.5F).flightSpeed(1.4F).acceleration(0.09F).maxAltitude(240).energy(180000).integrity(700))
    );
    public static final SuitDefinition MARK_16 = register(
        SuitDefinition.builder("mark_16")
            .tier(SuitTier.B)
            .family(ModelFamily.LEGION_LIGHT)
            .palette(2500396, 13346650, 1250070, 9425151)
            .deploy(DeployType.DRONE)
            .legion()
            .traits(SuitTrait.AMBUSH, SuitTrait.SILENT_STEPS)
            .abilities("repulsor", "unibeam", "flares", "night_camo")
            .signature("night_camo")
            .requires("mark_8")
            .stats(s -> s.armor(3, 7, 6, 3).toughness(1.5F).flightSpeed(1.4F).acceleration(0.09F).maxAltitude(240).energy(180000).integrity(700))
    );
    public static final SuitDefinition MARK_17 = register(
        SuitDefinition.builder("mark_17")
            .tier(SuitTier.B)
            .family(ModelFamily.LEGION_HEAVY)
            .palette(11019037, 13214286, 1841951, 15661823)
            .deploy(DeployType.DRONE)
            .legion()
            .abilities("repulsor", "heart_beam", "flares")
            .signature("heart_beam")
            .requires("mark_8")
            .stats(s -> s.armor(3, 7, 6, 3).toughness(1.5F).flightSpeed(1.4F).acceleration(0.09F).maxAltitude(240).energy(180000).integrity(700).energy(320000))
    );
    public static final SuitDefinition MARK_18 = register(
        SuitDefinition.builder("mark_18")
            .tier(SuitTier.B)
            .family(ModelFamily.LEGION_STANDARD)
            .palette(4604223, 12172480, 1644312, 16186367)
            .deploy(DeployType.DRONE)
            .legion()
            .abilities("repulsor", "unibeam", "missile_barrage", "flares", "camouflage")
            .signature("missile_barrage")
            .requires("mark_8")
            .stats(s -> s.armor(3, 7, 6, 3).toughness(1.5F).flightSpeed(1.4F).acceleration(0.09F).maxAltitude(240).energy(180000).integrity(700))
    );
    public static final SuitDefinition MARK_19 = register(
        SuitDefinition.builder("mark_19")
            .tier(SuitTier.B)
            .family(ModelFamily.LEGION_STANDARD)
            .palette(12591135, 8358808, 2237482, 16055551)
            .deploy(DeployType.DRONE)
            .legion()
            .traits(SuitTrait.FREEZE_IMMUNE)
            .abilities("repulsor", "unibeam", "flares", "claw_dash", "sonic_boom")
            .signature("claw_dash")
            .requires("mark_8")
            .stats(s -> s.armor(3, 7, 6, 3).toughness(1.5F).flightSpeed(1.4F).acceleration(0.09F).maxAltitude(240).energy(180000).integrity(700))
    );
    public static final SuitDefinition MARK_20 = register(
        SuitDefinition.builder("mark_20")
            .tier(SuitTier.B)
            .family(ModelFamily.LEGION_LIGHT)
            .palette(2828070, 12819019, 1512724, 16186367)
            .deploy(DeployType.DRONE)
            .legion()
            .abilities("repulsor", "unibeam", "micro_missiles", "flares", "cruise_control")
            .signature("cruise_control")
            .requires("mark_8")
            .stats(
                s -> s.armor(3, 7, 6, 3)
                    .toughness(1.5F)
                    .flightSpeed(1.4F)
                    .acceleration(0.09F)
                    .maxAltitude(240)
                    .energy(180000)
                    .integrity(700)
                    .costs(1, 4)
                    .energy(540000)
            )
    );
    public static final SuitDefinition MARK_21 = register(
        SuitDefinition.builder("mark_21")
            .tier(SuitTier.B)
            .family(ModelFamily.LEGION_STANDARD)
            .palette(13606710, 15520644, 3089172, 16317951)
            .deploy(DeployType.DRONE)
            .legion()
            .traits(SuitTrait.PIGLIN_NEUTRAL, SuitTrait.LUCK, SuitTrait.STRATOSPHERE, SuitTrait.FREEZE_IMMUNE)
            .abilities("repulsor", "unibeam", "flares", "golden_glare")
            .signature("golden_glare")
            .requires("mark_8")
            .stats(s -> s.armor(3, 7, 6, 3).toughness(1.5F).flightSpeed(1.4F).acceleration(0.09F).maxAltitude(240).energy(180000).integrity(700))
    );
    public static final SuitDefinition MARK_22 = register(
        SuitDefinition.builder("mark_22")
            .tier(SuitTier.B)
            .family(ModelFamily.LEGION_LIGHT)
            .palette(2301215, 11739675, 1315091, 16186367)
            .deploy(DeployType.DRONE)
            .legion()
            .abilities("repulsor", "unibeam", "flares", "boost")
            .signature("boost")
            .requires("mark_8")
            .stats(
                s -> s.armor(3, 7, 6, 3)
                    .toughness(1.5F)
                    .flightSpeed(1.4F)
                    .acceleration(0.09F)
                    .maxAltitude(240)
                    .energy(180000)
                    .integrity(700)
                    .acceleration(0.14F)
            )
    );
    public static final SuitDefinition MARK_23 = register(
        SuitDefinition.builder("mark_23")
            .tier(SuitTier.B)
            .family(ModelFamily.LEGION_HEAVY)
            .palette(12035959, 8219459, 2630684, 16316127)
            .deploy(DeployType.DRONE)
            .legion()
            .traits(SuitTrait.FIRE_IMMUNE, SuitTrait.LAVA_SWIM, SuitTrait.HEAT_SINK)
            .abilities("repulsor", "unibeam", "flares", "heat_vent")
            .signature("heat_vent")
            .requires("mark_8")
            .stats(s -> s.armor(3, 7, 6, 3).toughness(1.5F).flightSpeed(1.4F).acceleration(0.09F).maxAltitude(240).energy(180000).integrity(700))
    );
    public static final SuitDefinition MARK_24 = register(
        SuitDefinition.builder("mark_24")
            .tier(SuitTier.B)
            .family(ModelFamily.LEGION_HEAVY)
            .palette(5916214, 12759700, 2169623, 16251903)
            .deploy(DeployType.DRONE)
            .legion()
            .traits(SuitTrait.HEAVY)
            .abilities("repulsor", "unibeam", "ground_slam", "flares", "bull_charge", "reactive_armor")
            .signature("bull_charge")
            .requires("mark_8")
            .stats(
                s -> s.armor(3, 7, 6, 3)
                    .toughness(1.5F)
                    .flightSpeed(1.4F)
                    .acceleration(0.09F)
                    .maxAltitude(240)
                    .energy(180000)
                    .integrity(700)
                    .armor(5, 10, 8, 5)
                    .toughness(4.0F)
                    .knockbackResistance(0.5F)
                    .flightSpeed(0.9F)
            )
    );
    public static final SuitDefinition MARK_25 = register(
        SuitDefinition.builder("mark_25")
            .tier(SuitTier.B)
            .family(ModelFamily.LEGION_HEAVY)
            .palette(7763567, 4934471, 1842203, 13238200)
            .deploy(DeployType.DRONE)
            .legion()
            .traits(SuitTrait.LIGHTNING_PROOF)
            .abilities("repulsor", "unibeam", "ground_slam", "rapid_punches", "wide_dig", "demolition_punch")
            .signature("rapid_punches")
            .requires("mark_8")
            .stats(
                s -> s.armor(3, 7, 6, 3)
                    .toughness(1.5F)
                    .flightSpeed(1.4F)
                    .acceleration(0.09F)
                    .maxAltitude(240)
                    .energy(180000)
                    .integrity(700)
                    .armor(4, 9, 7, 4)
                    .toughness(3.0F)
            )
    );
    public static final SuitDefinition MARK_26 = register(
        SuitDefinition.builder("mark_26")
            .tier(SuitTier.B)
            .family(ModelFamily.LEGION_STANDARD)
            .palette(3963461, 11120300, 1513754, 16056306)
            .deploy(DeployType.DRONE)
            .legion()
            .traits(SuitTrait.EFFECT_IMMUNE)
            .abilities("repulsor", "unibeam", "flares", "pulse_punch")
            .signature("pulse_punch")
            .requires("mark_8")
            .stats(s -> s.armor(3, 7, 6, 3).toughness(1.5F).flightSpeed(1.4F).acceleration(0.09F).maxAltitude(240).energy(180000).integrity(700))
    );
    public static final SuitDefinition MARK_27 = register(
        SuitDefinition.builder("mark_27")
            .tier(SuitTier.B)
            .family(ModelFamily.LEGION_LIGHT)
            .palette(3817372, 14251850, 1907760, 16054527)
            .deploy(DeployType.DRONE)
            .legion()
            .abilities("repulsor", "unibeam", "super_flares", "chameleon")
            .signature("chameleon")
            .requires("mark_8")
            .stats(s -> s.armor(3, 7, 6, 3).toughness(1.5F).flightSpeed(1.4F).acceleration(0.09F).maxAltitude(240).energy(180000).integrity(700))
    );
    public static final SuitDefinition MARK_28 = register(
        SuitDefinition.builder("mark_28")
            .tier(SuitTier.B)
            .family(ModelFamily.LEGION_STANDARD)
            .palette(13594404, 12172477, 1644054, 16317695)
            .deploy(DeployType.DRONE)
            .legion()
            .traits(SuitTrait.EFFECT_IMMUNE, SuitTrait.HAZARD_SENSOR)
            .abilities("repulsor", "unibeam", "flares", "wrist_laser", "decontaminate")
            .signature("decontaminate")
            .requires("mark_8")
            .stats(s -> s.armor(3, 7, 6, 3).toughness(1.5F).flightSpeed(1.4F).acceleration(0.09F).maxAltitude(240).energy(180000).integrity(700))
    );
    public static final SuitDefinition MARK_29 = register(
        SuitDefinition.builder("mark_29")
            .tier(SuitTier.B)
            .family(ModelFamily.LEGION_LIGHT)
            .palette(4866102, 11776426, 1710102, 16317439)
            .deploy(DeployType.DRONE)
            .legion()
            .traits(SuitTrait.FAST_DIGGING, SuitTrait.ITEM_MAGNET)
            .abilities("repulsor", "unibeam", "flares", "jackhammer")
            .signature("jackhammer")
            .requires("mark_8")
            .stats(s -> s.armor(3, 7, 6, 3).toughness(1.5F).flightSpeed(1.4F).acceleration(0.09F).maxAltitude(240).energy(180000).integrity(700))
    );
    public static final SuitDefinition MARK_30 = register(
        SuitDefinition.builder("mark_30")
            .tier(SuitTier.B)
            .family(ModelFamily.LEGION_STANDARD)
            .palette(2903984, 12831446, 1316902, 15661311)
            .deploy(DeployType.DRONE)
            .legion()
            .traits(SuitTrait.EFFICIENT_REACTOR)
            .abilities("repulsor", "unibeam", "flares", "afterburner", "hidden_blades")
            .signature("hidden_blades")
            .requires("mark_8")
            .stats(
                s -> s.armor(3, 7, 6, 3)
                    .toughness(1.5F)
                    .flightSpeed(1.4F)
                    .acceleration(0.09F)
                    .maxAltitude(240)
                    .energy(180000)
                    .integrity(700)
                    .flightSpeed(2.1F)
                    .acceleration(0.12F)
            )
    );
    public static final SuitDefinition MARK_31 = register(
        SuitDefinition.builder("mark_31")
            .tier(SuitTier.B)
            .family(ModelFamily.LEGION_LIGHT)
            .palette(2053464, 11117723, 1711133, 16186879)
            .deploy(DeployType.DRONE)
            .legion()
            .traits(SuitTrait.EFFICIENT_REACTOR)
            .abilities("repulsor", "unibeam", "micro_missiles", "flares", "dash")
            .signature("dash")
            .requires("mark_8")
            .stats(
                s -> s.armor(3, 7, 6, 3).toughness(1.5F).flightSpeed(1.4F).acceleration(0.09F).maxAltitude(240).energy(180000).integrity(700).flightSpeed(1.9F)
            )
    );
    public static final SuitDefinition MARK_32 = register(
        SuitDefinition.builder("mark_32")
            .tier(SuitTier.B)
            .family(ModelFamily.LEGION_STANDARD)
            .palette(3486267, 11053490, 1381401, 16251647)
            .deploy(DeployType.DRONE)
            .legion()
            .traits(SuitTrait.OVERCHARGED_REPULSORS)
            .abilities("repulsor", "unibeam", "flares", "repulse_wave")
            .signature("repulse_wave")
            .requires("mark_8")
            .stats(s -> s.armor(3, 7, 6, 3).toughness(1.5F).flightSpeed(1.4F).acceleration(0.09F).maxAltitude(240).energy(180000).integrity(700))
    );
    public static final SuitDefinition MARK_33 = register(
        SuitDefinition.builder("mark_33")
            .tier(SuitTier.B)
            .family(ModelFamily.LEGION_HEAVY)
            .palette(10823199, 12172480, 2302245, 16055039)
            .deploy(DeployType.DRONE)
            .legion()
            .traits(SuitTrait.EFFICIENT_REACTOR)
            .abilities("repulsor", "unibeam", "energy_blades", "energy_shield", "magnetic_field")
            .signature("energy_blades")
            .requires("mark_8")
            .stats(s -> s.armor(3, 7, 6, 3).toughness(1.5F).flightSpeed(1.4F).acceleration(0.09F).maxAltitude(240).energy(180000).integrity(700))
    );
    public static final SuitDefinition MARK_34 = register(
        SuitDefinition.builder("mark_34")
            .tier(SuitTier.B)
            .family(ModelFamily.LEGION_STANDARD)
            .palette(3748922, 12829117, 1710107, 16186111)
            .deploy(DeployType.DRONE)
            .legion()
            .abilities("repulsor", "unibeam", "flares", "southpaw_punch", "hold_grip")
            .signature("southpaw_punch")
            .requires("mark_8")
            .stats(
                s -> s.armor(3, 7, 6, 3)
                    .toughness(1.5F)
                    .flightSpeed(1.4F)
                    .acceleration(0.09F)
                    .maxAltitude(240)
                    .energy(180000)
                    .integrity(700)
                    .knockbackResistance(0.6F)
            )
    );
    public static final SuitDefinition MARK_35 = register(
        SuitDefinition.builder("mark_35")
            .tier(SuitTier.B)
            .family(ModelFamily.LEGION_STANDARD)
            .palette(11019306, 5724253, 2171173, 15661311)
            .deploy(DeployType.DRONE)
            .legion()
            .abilities("repulsor", "unibeam", "flares", "grapple_claws")
            .signature("grapple_claws")
            .requires("mark_8")
            .stats(s -> s.armor(3, 7, 6, 3).toughness(1.5F).flightSpeed(1.4F).acceleration(0.09F).maxAltitude(240).energy(180000).integrity(700))
    );
    public static final SuitDefinition MARK_36 = register(
        SuitDefinition.builder("mark_36")
            .tier(SuitTier.B)
            .family(ModelFamily.LEGION_HEAVY)
            .palette(13666867, 13619404, 1776159, 15661311)
            .deploy(DeployType.DRONE)
            .legion()
            .abilities("repulsor", "unibeam", "flares", "sonic_cannon")
            .signature("sonic_cannon")
            .requires("mark_8")
            .stats(s -> s.armor(3, 7, 6, 3).toughness(1.5F).flightSpeed(1.4F).acceleration(0.09F).maxAltitude(240).energy(180000).integrity(700))
    );
    public static final SuitDefinition MARK_37 = register(
        SuitDefinition.builder("mark_37")
            .tier(SuitTier.B)
            .family(ModelFamily.LEGION_HEAVY)
            .palette(3896417, 12625268, 1451039, 15794166)
            .deploy(DeployType.DRONE)
            .legion()
            .traits(SuitTrait.SWIM_SPEED, SuitTrait.AQUATIC_FLIGHT, SuitTrait.HYDRO_CONVERTER)
            .abilities("repulsor", "unibeam", "torpedoes", "sonar", "flares", "electric_field")
            .signature("torpedoes")
            .requires("mark_8")
            .stats(s -> s.armor(3, 7, 6, 3).toughness(1.5F).flightSpeed(1.4F).acceleration(0.09F).maxAltitude(240).energy(180000).integrity(700))
    );
    public static final SuitDefinition MARK_38 = register(
        SuitDefinition.builder("mark_38")
            .tier(SuitTier.B)
            .family(ModelFamily.MECH)
            .palette(4021391, 11450047, 1711654, 15661311)
            .deploy(DeployType.DROP_POD)
            .legion()
            .mech()
            .abilities("mech_punch", "mech_grab", "ground_slam", "hydraulic_lock")
            .signature("mech_grab")
            .requires("mark_24")
            .stats(s -> s.armor(5, 9, 8, 5).toughness(4.0F).knockbackResistance(1.0F).noFlight().flightSpeed(0.8F).energy(450000).damage(1.4F).integrity(2200))
    );
    public static final SuitDefinition MARK_39 = register(
        SuitDefinition.builder("mark_39")
            .tier(SuitTier.B)
            .family(ModelFamily.LEGION_STANDARD)
            .palette(15000284, 4868688, 2236967, 15135999)
            .deploy(DeployType.DRONE)
            .legion()
            .traits(SuitTrait.SPACE_FLIGHT, SuitTrait.VOID_RESCUE, SuitTrait.FREEZE_IMMUNE)
            .abilities("repulsor", "unibeam", "flares", "starboost")
            .signature("starboost")
            .requires("mark_8")
            .stats(
                s -> s.armor(3, 7, 6, 3)
                    .toughness(1.5F)
                    .flightSpeed(1.4F)
                    .acceleration(0.09F)
                    .maxAltitude(240)
                    .energy(180000)
                    .integrity(700)
                    .maxAltitude(Integer.MAX_VALUE)
            )
    );
    public static final SuitDefinition MARK_40 = register(
        SuitDefinition.builder("mark_40")
            .tier(SuitTier.B)
            .family(ModelFamily.LEGION_LIGHT)
            .palette(5661559, 10727616, 1645862, 15398655)
            .deploy(DeployType.DRONE)
            .legion()
            .traits(SuitTrait.SONIC_WAKE)
            .abilities("repulsor", "unibeam", "flares", "afterburner")
            .signature("afterburner")
            .requires("mark_8")
            .stats(
                s -> s.armor(3, 7, 6, 3)
                    .toughness(1.5F)
                    .flightSpeed(1.4F)
                    .acceleration(0.09F)
                    .maxAltitude(240)
                    .energy(180000)
                    .integrity(700)
                    .flightSpeed(2.6F)
                    .acceleration(0.15F)
            )
    );
    public static final SuitDefinition MARK_41 = register(
        SuitDefinition.builder("mark_41")
            .tier(SuitTier.B)
            .family(ModelFamily.LEGION_LIGHT)
            .palette(3355183, 12686666, 1315860, 15858431)
            .deploy(DeployType.PIECES)
            .legion()
            .modular()
            .traits(SuitTrait.RAPID_ASSEMBLY)
            .abilities("repulsor", "unibeam", "flares", "evade_split", "bone_swarm")
            .signature("evade_split")
            .requires("mark_8")
            .stats(s -> s.armor(2, 6, 5, 2).flightSpeed(1.6F).maxAltitude(240).energy(160000).integrity(600))
    );
    public static final SuitDefinition EXTREMIS = register(
        SuitDefinition.builder("extremis")
            .tier(SuitTier.C)
            .family(ModelFamily.NANO)
            .palette(10230300, 14394940, 2365976, 16186367)
            .deploy(DeployType.EXTREMIS)
            .traits(SuitTrait.SELF_REPAIR)
            .abilities("repulsor", "unibeam", "micro_missiles", "extremis_repair")
            .signature("extremis_repair")
            .requires("mark_42")
            .stats(s -> s.armor(3, 8, 6, 3).toughness(2.0F).flightSpeed(1.7F).acceleration(0.11F).energy(260000).integrity(1000))
    );
    public static final SuitDefinition BLEEDING_EDGE = register(
        SuitDefinition.builder("bleeding_edge")
            .tier(SuitTier.C)
            .family(ModelFamily.NANO)
            .palette(11541537, 14462540, 1643802, 15531007)
            .deploy(DeployType.NANO)
            .nanotech()
            .hud(HudStyle.AMBER)
            .abilities("repulsor", "unibeam", "nano_blades", "nano_hammer", "nano_cannon", "nano_shield", "nano_thruster", "nano_panels", "nano_conductor", "nano_rams", "nano_clamp", "nano_drones")
            .signature("nano_cannon")
            .requires("extremis")
            .stats(s -> s.armor(4, 9, 7, 4).toughness(3.0F).flightSpeed(1.9F).acceleration(0.12F).energy(420000).costs(3, 8).damage(1.25F).integrity(1400))
    );
    public static final SuitDefinition MODEL_PRIME = register(
        SuitDefinition.builder("model_prime")
            .tier(SuitTier.C)
            .family(ModelFamily.MODERN)
            .palette(11740191, 14725194, 2759192, 15662335)
            .deploy(DeployType.PIECES)
            .modular()
            .abilities("repulsor", "unibeam", "micro_missiles", "flares", "module_switch")
            .signature("module_switch")
            .requires("bleeding_edge")
            .stats(s -> s.armor(3, 8, 6, 3).toughness(2.0F).flightSpeed(1.7F).acceleration(0.11F).energy(320000).integrity(1100))
    );
    public static final SuitDefinition SPACE_ARMOR = register(
        SuitDefinition.builder("space_armor")
            .tier(SuitTier.C)
            .family(ModelFamily.LEGION_HEAVY)
            .palette(11215648, 14065722, 2760220, 16774356)
            .deploy(DeployType.DRONE)
            .traits(SuitTrait.SPACE_FLIGHT, SuitTrait.VOID_RESCUE, SuitTrait.FREEZE_IMMUNE)
            .abilities("repulsor", "unibeam", "flares", "starboost", "zero_g")
            .signature("zero_g")
            .requires("mark_42")
            .stats(s -> s.armor(4, 9, 7, 4).toughness(2.5F).flightSpeed(1.6F).energy(400000).integrity(1200))
    );
    public static final SuitDefinition STEALTH_ARMOR = register(
        SuitDefinition.builder("stealth_armor")
            .tier(SuitTier.C)
            .family(ModelFamily.LEGION_LIGHT)
            .palette(2303791, 3554375, 1053207, 12906751)
            .deploy(DeployType.DRONE)
            .traits(SuitTrait.SILENT_STEPS)
            .abilities("repulsor", "unibeam", "flares", "stealth_field")
            .signature("stealth_field")
            .requires("mark_16")
            .stats(s -> s.armor(2, 7, 5, 2).toughness(1.5F).flightSpeed(1.6F).energy(240000).integrity(800))
    );
    public static final SuitDefinition THORBUSTER = register(
        SuitDefinition.builder("thorbuster")
            .tier(SuitTier.C)
            .family(ModelFamily.LEGION_HEAVY)
            .palette(13869116, 10691359, 2826523, 14874367)
            .deploy(DeployType.DROP_POD)
            .traits(SuitTrait.LIGHTNING_PROOF, SuitTrait.HEAVY)
            .abilities("repulsor", "unibeam", "flares", "lightning_call")
            .signature("lightning_call")
            .requires("mark_44")
            .stats(s -> s.armor(5, 10, 8, 5).toughness(4.0F).knockbackResistance(0.5F).flightSpeed(1.2F).energy(450000).damage(1.3F).integrity(1800))
    );
    public static final SuitDefinition SUPERIOR = register(
        SuitDefinition.builder("superior_iron_man")
            .tier(SuitTier.C)
            .family(ModelFamily.MODERN)
            .palette(14673386, 11122372, 5661038, 14219519)
            .deploy(DeployType.PIECES)
            .modular()
            .traits(SuitTrait.SELF_REPAIR)
            .abilities("repulsor", "unibeam", "micro_missiles", "flares", "regen_field")
            .signature("regen_field")
            .requires("extremis")
            .stats(s -> s.armor(4, 9, 7, 4).toughness(3.0F).flightSpeed(1.8F).acceleration(0.12F).energy(380000).integrity(1300))
    );
    private ModSuits() {
    }

    private static SuitDefinition register(SuitDefinition.Builder builder) {
        if (!NOT_WATERTIGHT.contains(builder.id())) {
            builder.traits(SuitTrait.WATER_BREATHING);
        }

        SuitDefinition def = builder.build();
        if (SUITS.putIfAbsent(def.id(), def) != null) {
            throw new IllegalStateException("Duplicate suit id " + def.id());
        } else {
            return def;
        }
    }

    public static List<SuitDefinition> all() {
        List<SuitDefinition> list = new ArrayList<>(SUITS.values());
        list.sort(Comparator.comparingInt(ModSuits::order));
        return List.copyOf(list);
    }

    private static int order(SuitDefinition suit) {
        String id = suit.id();
        return id.startsWith("mark_") ? Integer.parseInt(id.substring(5)) : 1000 + new ArrayList<>(SUITS.keySet()).indexOf(id);
    }

    public static SuitDefinition byId(String id) {
        return SUITS.get(current(id));
    }

    /** The id of today for one read from an older world. */
    public static String current(String id) {
        return RETIRED.getOrDefault(id, id);
    }

    public static Map<String, SuitDefinition> map() {
        return Collections.unmodifiableMap(SUITS);
    }
}
