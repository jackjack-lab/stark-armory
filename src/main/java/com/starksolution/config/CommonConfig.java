package com.starksolution.config;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.ForgeConfigSpec.BooleanValue;
import net.minecraftforge.common.ForgeConfigSpec.Builder;
import net.minecraftforge.common.ForgeConfigSpec.DoubleValue;
import net.minecraftforge.common.ForgeConfigSpec.IntValue;

public final class CommonConfig {
    public static final ForgeConfigSpec SPEC;
    public static final BooleanValue CHAT_ORDERS;
    public static final BooleanValue PIECES_RETURN;
    public static final IntValue PIECES_RETURN_SECONDS;
    public static final BooleanValue PLATFORM_REQUIRED;
    public static final IntValue PLATFORM_COST;
    public static final BooleanValue PLATFORM_ROW_WALK;
    public static final IntValue PLATFORM_CALL_RANGE;
    public static final DoubleValue PLATFORM_RUN_RATE;
    public static final DoubleValue CAROUSEL_SPEED;
    public static final IntValue FRAME_TURNS;
    public static final DoubleValue ENERGY_MULTIPLIER;
    public static final DoubleValue SUIT_WEAR_MULTIPLIER;
    public static final IntValue[] CHEST_CAPACITY = new IntValue[4];
    public static final IntValue[] CHEST_GENERATION = new IntValue[4];
    public static final DoubleValue CHEST_CAPACITY_UPGRADE;
    public static final DoubleValue CHEST_GENERATION_UPGRADE;
    public static final DoubleValue CHEST_EFFICIENCY_UPGRADE;
    public static final IntValue NANOTECH_LEVEL;
    public static final DoubleValue SUIT_BATTERY_SHARE;
    public static final IntValue BATTERY_TOP_UP;
    public static final DoubleValue SELF_CHARGE_LIMIT;
    public static final DoubleValue SELF_CHARGE_BUSY;
    public static final IntValue SELF_CHARGE_HEAVY;
    public static final DoubleValue SUIT_OFF_AT;
    public static final DoubleValue SUIT_ON_AT;
    public static final DoubleValue SUIT_OFF_PROTECTION;
    public static final DoubleValue SUIT_OFF_FALL;
    public static final DoubleValue SUIT_ABSORPTION;
    public static final DoubleValue LANDING_DAMAGE_MULTIPLIER;
    public static final DoubleValue PVP_MULTIPLIER;
    public static final IntValue PALLADIUM_STAGE1_TICKS;
    public static final IntValue PALLADIUM_STAGE2_TICKS;
    public static final DoubleValue ABILITY_DAMAGE_MULTIPLIER;
    public static final DoubleValue ABILITY_COOLDOWN_MULTIPLIER;
    public static final DoubleValue GROUND_BEAM_WIDTH;
    public static final BooleanValue EXPLOSIONS_BREAK_BLOCKS;
    public static final BooleanValue LIGHTS;
    public static final BooleanValue LIGHTS_FLIGHT;
    public static final BooleanValue LIGHTS_REPULSORS;
    public static final BooleanValue LIGHTS_REACTOR;
    public static final BooleanValue LIGHTS_SHOTS;
    public static final BooleanValue LIGHTS_EXPLOSIONS;
    public static final DoubleValue RESEARCH_TIME_MULTIPLIER;
    /** By level of the block, from palladium to nanites. */
    public static final IntValue[] ARC_REACTOR_OUTPUT = new IntValue[4];
    public static final IntValue[] ARC_REACTOR_CAPACITY = new IntValue[4];
    public static final IntValue ARC_REACTOR_FAST_CHARGE;
    public static final IntValue WIRELESS_MIN_RADIUS;
    public static final IntValue WIRELESS_MAX_RADIUS;
    public static final IntValue WIRELESS_REPEATER_RADIUS;
    public static final IntValue WIRELESS_MACHINE_RATE;
    public static final IntValue WIRELESS_PLAYER_RATE;
    public static final IntValue GADGET_TRIALS;
    public static final DoubleValue GADGET_DEFECT_CHANCE;
    public static final DoubleValue PULSE_GLOVE_DAMAGE;
    public static final DoubleValue PULSE_GRENADE_RADIUS;
    public static final IntValue PULSE_GRENADE_TICKS;
    public static final IntValue NANITE_REPAIR_PER_ITEM;
    public static final DoubleValue NANO_REBUILT_AT;
    public static final IntValue RECALL_FAR_DISTANCE;
    public static final IntValue HOME_OUT_OF_SIGHT;
    public static final IntValue RECALL_SPAWN_DISTANCE;
    public static final IntValue OFFER_SECONDS;
    public static final ForgeConfigSpec.ConfigValue<String> ASSISTANT_NAME;
    public static final BooleanValue ASSISTANT_REMARKS;
    public static final IntValue SELF_DESTRUCT_DAMAGE;
    public static final IntValue SELF_DESTRUCT_RADIUS;
    public static final BooleanValue IMPLANT_KEPT_ON_DEATH;
    public static final BooleanValue SUITS_RETURN_ON_DEATH;
    public static final IntValue AUTOCATCH_FALL_DISTANCE;
    public static final BooleanValue NANO_GAUNTLET_ENABLED;
    public static final IntValue EXTREMIS_FOOD_COST;
    public static final BooleanValue ACHERON_BASES;
    public static final DoubleValue ACHERON_HEALTH;
    public static final DoubleValue ACHERON_DAMAGE;
    public static final DoubleValue ACHERON_BOSS_HEALTH;
    public static final IntValue BOSS_REST_MINUTES;
    public static final IntValue ACHERON_ALERT_SECONDS;
    public static final BooleanValue ACHERON_STEALTH;
    public static final IntValue ACHERON_SIGHT;
    public static final IntValue ACHERON_FLYER_SIGHT;
    public static final BooleanValue ACHERON_REBUILD;
    public static final BooleanValue ACHERON_BOSSES_BREAK;
    public static final DoubleValue ENGINE_JET_DAMAGE;
    public static final DoubleValue ACHERON_WEAK_POINT;
    public static final BooleanValue ACHERON_CHALLENGE;
    public static final DoubleValue ACHERON_JAMMER_DRAIN;
    public static final IntValue COOP_RANGE;
    public static final BooleanValue VOID_RESCUE_ENABLED;
    public static final BooleanValue GIVE_MANUAL;
    public static final IntValue SCAN_RADIUS;
    public static final IntValue SCAN_SECONDS;
    public static final IntValue LEGION_MAX;
    public static final IntValue LEGION_MIN_FOR_HOUSE_PARTY;
    public static final BooleanValue DESTROYED_SUITS_LEAVE_SCRAP;
    public static final IntValue SENTRY_RANGE;
    public static final IntValue REMOTE_PILOT_RANGE;

    public static final DoubleValue PARTIAL_FLIGHT_BOOTS;
    public static final DoubleValue PARTIAL_FLIGHT_LEGS;
    public static final DoubleValue PARTIAL_FLIGHT_CHEST;
    public static final DoubleValue PARTIAL_WEAPON_POWER;
    public static final DoubleValue LEGS_SPEED_BONUS;
    public static final DoubleValue LEGS_JUMP_BONUS;
    public static final DoubleValue ARM_PUNCH_BONUS;
    public static final IntValue PIECE_RESERVE;
    public static final IntValue BOOT_LOSS_GRACE;
    public static final IntValue CASE_GLASS_TICKS;
    public static final DoubleValue CASE_LEAVE_SPEED;
    public static final DoubleValue CASE_ENTER_SPEED;
    public static final IntValue PIECE_GAP_MIN;
    public static final IntValue PIECE_GAP_MAX;
    public static final DoubleValue PIECE_CLOSING_SPEED;
    public static final DoubleValue PIECE_CLOSING_GROWTH;
    public static final DoubleValue PIECE_LATCH_RADIUS;
    public static final DoubleValue PIECE_DOCK_RADIUS;
    public static final IntValue PIECE_TIMEOUT;

    public static final IntValue REPULSOR_CHARGE_TICKS;
    public static final DoubleValue REPULSOR_MIN_POWER;
    public static final IntValue REPULSOR_SHOT_DELAY;
    public static final DoubleValue REPULSOR_FLIGHT_SPEED;
    public static final IntValue ROLL_COOLDOWN;
    public static final IntValue ROLL_DEFLECT_TICKS;
    public static final IntValue ROLL_COST;
    public static final DoubleValue ROLL_DISTANCE;
    public static final BooleanValue SPEED_CHECK;
    public static final IntValue BOOST_CHARGE_TICKS;
    public static final DoubleValue BOOST_COST;
    public static final DoubleValue BOOST_MAX_SPEED;
    public static final DoubleValue SONIC_BOOM_SPEED;
    public static final IntValue BOOST_TURN_AGILE;
    public static final IntValue BOOST_TURN_HEAVY;
    public static final DoubleValue BOOST_SLIP_AGILE;
    public static final DoubleValue BOOST_SLIP_HEAVY;
    public static final DoubleValue THRUST_COUNTER;
    public static final DoubleValue HOVER_BELOW;
    public static final DoubleValue FLIGHT_ABOVE;
    public static final IntValue GLIDE_TICKS;
    public static final DoubleValue FALL_HEIGHT;
    public static final DoubleValue FALL_DRAG;
    public static final DoubleValue FALL_STEER;
    public static final DoubleValue AIRBRAKE;
    public static final IntValue BRAKE_TICKS_AGILE;
    public static final IntValue BRAKE_TICKS_HEAVY;
    public static final DoubleValue BRAKE_MISSING;
    public static final IntValue BRAKE_COST;
    public static final DoubleValue FLIGHT_SLIP_AGILE;
    public static final DoubleValue FLIGHT_SLIP_HEAVY;
    public static final DoubleValue DIVE_PULL;
    public static final DoubleValue DIVE_SPEED;
    public static final DoubleValue STABILIZER_GRIP;
    public static final DoubleValue SLAM_PITCH;
    public static final DoubleValue SLAM_MIN_SPEED;
    public static final DoubleValue SLAM_FULL_SPEED;
    public static final IntValue SLAM_POSE_TICKS;
    public static final DoubleValue SLAM_MIN_DAMAGE;
    public static final DoubleValue SLAM_MAX_DAMAGE;
    public static final DoubleValue SLAM_MIN_RADIUS;
    public static final DoubleValue SLAM_MAX_RADIUS;
    public static final DoubleValue SLAM_MAX_KNOCKBACK;
    public static final BooleanValue SLAM_BREAKS_BLOCKS;
    public static final BooleanValue MECHS_BREAK_TERRAIN;
    public static final BooleanValue MECHS_DIG_WIDE;
    public static final DoubleValue MECH_ARM_MENDS;
    public static final IntValue DEPOSIT_MINUTES;
    public static final IntValue DEPOSIT_MINUTES_BROKEN;
    public static final DoubleValue MECH_WALK_SPEED;
    public static final DoubleValue MECH_TERRAIN_SIZE;
    public static final DoubleValue MECH_TERRAIN_HARDNESS;
    public static final DoubleValue SLAM_LEGION_SHARE;
    public static final IntValue NANO_FORM_TICKS;
    public static final IntValue NANO_MELT_TICKS;
    public static final IntValue NANO_HELMET_TICKS;
    public static final IntValue NANO_WEAPON_TICKS;
    public static final DoubleValue MEGA_THRUSTER_SPEED;
    public static final DoubleValue MEGA_THRUSTER_SLIP;
    public static final IntValue MEGA_THRUSTER_TURN;
    public static final IntValue CONDUCTOR_CHARGE;
    public static final IntValue CONDUCTOR_TICKS;
    public static final DoubleValue CONDUCTOR_BONUS;
    public static final DoubleValue CONDUCTOR_ATTRACT;
    public static final DoubleValue LEGION_SPACING;
    public static final IntValue LEGION_DELAY_MIN;
    public static final IntValue LEGION_DELAY_MAX;
    public static final IntValue LEGION_INDEPENDENCE;

    private CommonConfig() {
    }

    static {
        Builder b = new Builder();
        b.push("energy");
        ENERGY_MULTIPLIER = b.comment("Multiplier on every suit energy cost (flight, hover, boost, weapons)").defineInRange("costMultiplier", 1.0, 0.0, 10.0);
        b.pop();
        b.push("wireless");
        WIRELESS_MIN_RADIUS = b.comment("Blocks reached by a single reactor block").defineInRange("minRadius", 8, 1, 128);
        WIRELESS_MAX_RADIUS = b.comment("Blocks reached by a 5x5x5 reactor").defineInRange("maxRadius", 48, 1, 256);
        WIRELESS_REPEATER_RADIUS = b.comment("Blocks reached by a repeater").defineInRange("repeaterRadius", 16, 1, 128);
        WIRELESS_MACHINE_RATE = b.comment("FE per tick each reactor gives to each machine in range").defineInRange("machineRate", 1000, 0, 1000000);
        WIRELESS_PLAYER_RATE = b.comment("FE per tick each reactor gives to each player in range").defineInRange("playerRate", 200, 0, 1000000);
        b.pop();
        b.push("gadgets");
        GADGET_TRIALS = b.comment("Successful trials that make a gadget definitive").defineInRange("trials", 3, 0, 100);
        GADGET_DEFECT_CHANCE = b.comment("Chance that a prototype misbehaves").defineInRange("defectChance", 0.4, 0.0, 0.95);
        PULSE_GLOVE_DAMAGE = b.comment("Damage of the pulse glove").defineInRange("gloveDamage", 5.0, 0.0, 1000.0);
        PULSE_GRENADE_RADIUS = b.comment("Blocks reached by the pulse grenade").defineInRange("grenadeRadius", 7.0, 1.0, 64.0);
        PULSE_GRENADE_TICKS = b.comment("Ticks machines stay off after a pulse").defineInRange("grenadeTicks", 200, 1, 12000);
        b.pop();
        b.push("chestReactor");
        int[] capacity = {100000, 250000, 600000, 1500000};
        int[] generation = {20, 60, 150, 400};
        for (int i = 0; i < 4; i++) {
            CHEST_CAPACITY[i] = b.comment("FE held by the chest reactor of level " + (i + 1)).defineInRange("capacity" + (i + 1), capacity[i], 1000, 100000000);
            CHEST_GENERATION[i] = b.comment("FE per tick made by the chest reactor of level " + (i + 1)).defineInRange("generation" + (i + 1), generation[i], 0, 1000000);
        }

        CHEST_CAPACITY_UPGRADE = b.comment("Capacity added by each capacity upgrade (0.25 = +25%)").defineInRange("capacityUpgrade", 0.25, 0.0, 10.0);
        CHEST_GENERATION_UPGRADE = b.comment("Generation added by each generation upgrade").defineInRange("generationUpgrade", 0.25, 0.0, 10.0);
        CHEST_EFFICIENCY_UPGRADE = b.comment("Energy saved by each efficiency upgrade").defineInRange("efficiencyUpgrade", 0.1, 0.0, 0.3);
        NANOTECH_LEVEL = b.comment("Chest reactor level nanotech suits need (0 = none)").defineInRange("nanotechLevel", 3, 0, 4);
        SUIT_BATTERY_SHARE = b.comment("Share of its rated energy a suit keeps in its own battery, for standing guard and flying home")
            .defineInRange("suitBatteryShare", 0.25, 0.01, 1.0);
        SELF_CHARGE_LIMIT = b.comment("Up to which share of its charge a reactor of level 1 to 3 fills by itself. Level 4 always fills up").defineInRange("selfChargeLimit", 0.25, 0.0, 1.0);
        SELF_CHARGE_BUSY = b.comment("Share of its generation the reactor of level 4 keeps while its energy is being used").defineInRange("selfChargeBusy", 0.35, 0.0, 1.0);
        SELF_CHARGE_HEAVY = b.comment("FE used in a single tick that count as a heavy weapon: for a while the reactor makes less than it spends").defineInRange("selfChargeHeavy", 3000, 1, 100000000);
        BATTERY_TOP_UP = b.comment("FE per second the reactor in the chest puts into the battery of the worn suit").defineInRange("batteryTopUp", 400, 0, 1000000);
        SUIT_OFF_AT = b.comment("Share of energy at which a worn suit switches off").defineInRange("suitOffAt", 0.03, 0.0, 0.5);
        SUIT_ON_AT = b.comment("Share of energy at which it starts again").defineInRange("suitOnAt", 0.1, 0.0, 1.0);
        SUIT_OFF_PROTECTION = b.comment("Share of its damage absorption a switched off suit keeps").defineInRange("offProtection", 0.5, 0.0, 1.0);
        SUIT_OFF_FALL = b.comment("Share of fall damage that goes through a switched off suit").defineInRange("offFallDamage", 0.4, 0.0, 1.0);
        b.pop();
        b.push("damage");
        SUIT_ABSORPTION = b.comment("Share of incoming damage a brand-new full suit absorbs before vanilla armor (0..0.9)")
            .defineInRange("suitAbsorption", 0.45, 0.0, 0.9);
        SUIT_WEAR_MULTIPLIER = b.comment("Multiplier on the integrity a suit piece loses when it absorbs damage")
            .defineInRange("suitWearMultiplier", 1.0, 0.0, 10.0);
        LANDING_DAMAGE_MULTIPLIER = b.comment("Multiplier on the shockwave damage of a superhero landing")
            .defineInRange("landingDamageMultiplier", 1.0, 0.0, 10.0);
        PVP_MULTIPLIER = b.comment("Multiplier on suit damage dealt to other players").defineInRange("pvpMultiplier", 0.5, 0.0, 10.0);
        b.pop();
        b.push("palladium");
        PALLADIUM_STAGE1_TICKS = b.comment("Ticks wearing a palladium reactor before poisoning starts (slowness)")
            .defineInRange("stage1Ticks", 36000, 200, Integer.MAX_VALUE);
        PALLADIUM_STAGE2_TICKS = b.comment("Ticks wearing a palladium reactor before poisoning starts dealing damage")
            .defineInRange("stage2Ticks", 72000, 400, Integer.MAX_VALUE);
        b.pop();
        b.push("abilities");
        ABILITY_DAMAGE_MULTIPLIER = b.comment("Multiplier on the damage of every suit weapon").defineInRange("damageMultiplier", 1.0, 0.0, 10.0);
        ABILITY_COOLDOWN_MULTIPLIER = b.comment("Multiplier on every ability cooldown (0 = no cooldowns)").defineInRange("cooldownMultiplier", 1.0, 0.0, 10.0);
        GROUND_BEAM_WIDTH = b.comment("How many times thicker the unibeam is when fired on foot instead of hovering").defineInRange("groundBeamWidth", 2.0, 1.0, 4.0);
        EXPLOSIONS_BREAK_BLOCKS = b.comment("Whether missile and charged repulsor explosions break blocks").define("explosionsBreakBlocks", false);
        b.pop();
        b.push("lights");
        LIGHTS = b.comment("Light that moves with suits, shots and explosions, seen by everybody with or without shaders. Off, nothing of it is placed").define("enabled", true);
        LIGHTS_FLIGHT = b.comment("The thrusters light the ground below a suit in flight").define("thrusters", true);
        LIGHTS_REPULSORS = b.comment("A charging palm lights what is in front of it").define("repulsors", true);
        LIGHTS_REACTOR = b.comment("In the dark the chest reactor lights what is in front of the suit; almost empty, it blinks").define("reactor", true);
        LIGHTS_SHOTS = b.comment("Repulsor shots, missiles and the unibeam light what they go by").define("shots", true);
        LIGHTS_EXPLOSIONS = b.comment("Explosions of the suits flash").define("explosions", true);
        b.pop();
        b.push("repulsor");
        REPULSOR_CHARGE_TICKS = b.comment("Ticks each hand needs to reach full power, counted from its own last shot").defineInRange("handChargeTicks", 16, 1, 400);
        REPULSOR_MIN_POWER = b.comment("Power of a shot fired without charging").defineInRange("minPower", 0.3, 0.0, 1.0);
        REPULSOR_SHOT_DELAY = b.comment("Shortest pause in ticks between the shot of one hand and that of the other").defineInRange("shotDelay", 5, 0, 200);
        REPULSOR_FLIGHT_SPEED = b.comment("Share of the flight speed left while the hands aim instead of pushing").defineInRange("flightSpeed", 0.7, 0.1, 1.0);
        b.pop();
        b.push("nanotech");
        NANO_FORM_TICKS = b.comment("Ticks a nanotech suit takes to form").defineInRange("formTicks", 32, 8, 200);
        NANO_HELMET_TICKS = b.comment("Ticks a nanotech helmet takes to flow into the collar or back").defineInRange("helmetTicks", 11, 2, 60);
        NANO_MELT_TICKS = b.comment("Ticks a nanotech suit takes to flow back into the reactor").defineInRange("meltTicks", 20, 6, 200);
        NANO_WEAPON_TICKS = b.comment("Ticks a nanotech weapon takes to grow out of the hand").defineInRange("weaponTicks", 7, 2, 40);
        MEGA_THRUSTER_SPEED = b.comment("Flight speed with the mega thruster (1 = as usual)").defineInRange("megaThrusterSpeed", 1.8, 1.0, 5.0);
        MEGA_THRUSTER_TURN = b.comment("Ticks a suit with the mega thruster takes to turn right round, back to nine tenths of the speed").defineInRange("megaThrusterTurn", 60, 4, 400);
        MEGA_THRUSTER_SLIP = b.comment("Share of the sideways speed a suit with the mega thruster loses each tick").defineInRange("megaThrusterSlip", 0.09, 0.01, 1.0);
        CONDUCTOR_CHARGE = b.comment("FE the reactor gets from an absorbed lightning bolt").defineInRange("lightningCharge", 100000, 0, 100000000);
        CONDUCTOR_TICKS = b.comment("Ticks the extra damage after a bolt lasts").defineInRange("lightningBonusTicks", 200, 0, 12000);
        CONDUCTOR_BONUS = b.comment("Extra damage after a bolt (0.5 = +50%)").defineInRange("lightningBonus", 0.5, 0.0, 10.0);
        CONDUCTOR_ATTRACT = b.comment("Chance per second to draw a bolt during a thunderstorm, under the open sky").defineInRange("lightningAttract", 0.03, 0.0, 1.0);
        b.pop();
        b.push("flight");
        ROLL_COOLDOWN = b.comment("Ticks between two barrel rolls").defineInRange("rollCooldown", 40, 12, 1200);
        ROLL_DEFLECT_TICKS = b.comment("Ticks at the start of a barrel roll that throw projectiles aside").defineInRange("rollDeflectTicks", 6, 0, 12);
        ROLL_COST = b.comment("FE used by a barrel roll").defineInRange("rollCost", 300, 0, 1000000);
        ROLL_DISTANCE = b.comment("Blocks a barrel roll moves sideways").defineInRange("rollDistance", 5.0, 0.0, 16.0);
        BOOST_CHARGE_TICKS = b.comment("Ticks the sprint key has to be held in flight before the boost starts").defineInRange("boostChargeTicks", 60, 1, 600);
        BOOST_COST = b.comment("Energy multiplier of the boost, on top of the boost_factor of the suit").defineInRange("boostCost", 2.0, 0.0, 100.0);
        BOOST_MAX_SPEED = b.comment("Blocks per second no boost goes beyond").defineInRange("boostMaxSpeed", 90.0, 5.0, 180.0);
        SONIC_BOOM_SPEED = b.comment("Blocks per second past which a suit breaks the sound barrier with a boom (0 = never)").defineInRange("sonicBoomSpeed", 50.0, 0.0, 400.0);
        BOOST_TURN_AGILE = b.comment("Ticks the quickest suits take to turn right round in a boost, back to nine tenths of the speed").defineInRange("boostTurnAgile", 24, 4, 400);
        BOOST_TURN_HEAVY = b.comment("The same for the heaviest suits").defineInRange("boostTurnHeavy", 50, 4, 400);
        BOOST_SLIP_AGILE = b.comment("Share of the sideways speed the quickest suits lose each tick in a boost").defineInRange("boostSlipAgile", 0.2, 0.01, 1.0);
        BOOST_SLIP_HEAVY = b.comment("The same for the heaviest suits").defineInRange("boostSlipHeavy", 0.12, 0.01, 1.0);
        THRUST_COUNTER = b.comment("How much stronger the thrust is while a suit still moves against it, in any kind of flight").defineInRange("boostCounter", 3.0, 1.0, 20.0);
        HOVER_BELOW = b.comment("Blocks per second under which a flying suit goes back to hovering, upright").defineInRange("hoverBelow", 7.0, 1.0, 60.0);
        FLIGHT_ABOVE = b.comment("Forward speed, in blocks per second, over which a hovering suit starts to fly like a plane").defineInRange("flightAbove", 10.0, 1.0, 60.0);
        GLIDE_TICKS = b.comment("Ticks a suit without thrust glides from full speed to hovering").defineInRange("glideTicks", 60, 5, 1200);
        FALL_HEIGHT = b.comment("Blocks of empty air under the feet for a pilot without thrust to fall belly down").defineInRange("fallHeight", 6.0, 2.0, 256.0);
        FALL_DRAG = b.comment("Share of the horizontal speed lost each tick while falling with the thrusters off").defineInRange("fallDrag", 0.008, 0.0, 0.5);
        FALL_STEER = b.comment("Horizontal speed the arms win each tick while falling, in blocks per tick; they never go beyond half a block per tick").defineInRange("fallSteer", 0.012, 0.0, 0.2);
        AIRBRAKE = b.comment("Share of the speed the airbrake takes away each tick").defineInRange("airbrake", 0.06, 0.0, 0.5);
        BRAKE_TICKS_AGILE = b.comment("Emergency brake: ticks the quickest suits take from full boost to a hover").defineInRange("brakeTicksAgile", 16, 2, 400);
        BRAKE_TICKS_HEAVY = b.comment("The same for the heaviest suits").defineInRange("brakeTicksHeavy", 30, 2, 400);
        BRAKE_MISSING = b.comment("How much longer it takes for each of the four thrusters that is not mounted").defineInRange("brakeMissing", 0.25, 0.0, 5.0);
        BRAKE_COST = b.comment("FE used by an emergency brake").defineInRange("brakeCost", 1500, 0, 1000000);
        FLIGHT_SLIP_AGILE = b.comment("Share of the sideways speed the quickest suits lose each tick in normal flight: higher is tighter turns").defineInRange("flightSlipAgile", 0.12, 0.01, 1.0);
        FLIGHT_SLIP_HEAVY = b.comment("The same for the heaviest suits").defineInRange("flightSlipHeavy", 0.08, 0.01, 1.0);
        DIVE_PULL = b.comment("Speed won each tick in a vertical dive and lost in a vertical climb, in blocks per tick").defineInRange("divePull", 0.015, 0.0, 0.2);
        DIVE_SPEED = b.comment("Most a dive can reach, against the full speed of the suit").defineInRange("diveSpeed", 1.35, 1.0, 3.0);
        STABILIZER_GRIP = b.comment("Grip in turns of the suits with stabilizers, outside a boost").defineInRange("stabilizerGrip", 1.25, 1.0, 5.0);
        SPEED_CHECK = b.comment("Bring back pilots who fly faster than their suit can (never the owner of a single player world)").define("speedCheck", true);
        b.pop();
        b.push("diveSlam");
        SLAM_PITCH = b.comment("How far down, in degrees, the pilot must look for a dive to end in a slam").defineInRange("pitch", 50.0, 0.0, 90.0);
        SLAM_MIN_SPEED = b.comment("Downward speed in blocks per tick from which a dive ends in a slam").defineInRange("minSpeed", 0.45, 0.05, 10.0);
        SLAM_FULL_SPEED = b.comment("Speed in blocks per tick at which the slam reaches its cap").defineInRange("fullSpeed", 2.0, 0.1, 10.0);
        SLAM_POSE_TICKS = b.comment("How many ticks before the impact the landing pose starts").defineInRange("poseTicks", 5, 0, 20);
        SLAM_MIN_DAMAGE = b.comment("Damage at the center of the slowest slam").defineInRange("minDamage", 6.0, 0.0, 1000.0);
        SLAM_MAX_DAMAGE = b.comment("Damage at the center of a slam at full speed").defineInRange("maxDamage", 24.0, 0.0, 1000.0);
        SLAM_MIN_RADIUS = b.comment("Radius of the slowest slam").defineInRange("minRadius", 3.0, 0.5, 32.0);
        SLAM_MAX_RADIUS = b.comment("Radius of a slam at full speed").defineInRange("maxRadius", 7.0, 0.5, 32.0);
        SLAM_MAX_KNOCKBACK = b.comment("Knockback strength of a slam at full speed").defineInRange("maxKnockback", 2.4, 0.0, 10.0);
        SLAM_BREAKS_BLOCKS = b.comment("Whether a slam breaks the soft blocks under the pilot").define("breaksBlocks", false);
        SLAM_LEGION_SHARE = b.comment("Share of the slam damage dealt by each Legion suit imitating it").defineInRange("legionShare", 0.35, 0.0, 1.0);
        b.pop();
        b.push("mechs");
        MECH_WALK_SPEED = b.comment("Blocks per second of a mech on its feet with a player at the controls: somebody on foot makes 4.3").defineInRange("walkSpeed", 3.2, 0.5, 12.0);
        MECHS_BREAK_TERRAIN = b.comment("Whether the special attacks of a mech break the ground and the walls, with a player at the controls").define("breakTerrain", true);
        MECHS_DIG_WIDE = b.comment("Whether a mech digs three blocks by three with every block its pilot breaks").define("digWide", true);
        MECH_ARM_MENDS = b.comment("Share of the whole machine that is mended when a spare arm arrives").defineInRange("spareArmMends", 0.25, 0.0, 1.0);
        MECH_TERRAIN_SIZE = b.comment("Multiplier on the size of the holes").defineInRange("terrainSize", 1.0, 0.1, 4.0);
        MECH_TERRAIN_HARDNESS = b.comment("Hardest block they break: stone is 1.5, deepslate and most ores 3, iron blocks 5, obsidian 50. Chests and machines are always safe")
            .defineInRange("terrainHardness", 3.0, 0.0, 100.0);
        b.pop();
        b.push("workshop");
        RESEARCH_TIME_MULTIPLIER = b.comment("Multiplier on the time every research takes at the Stark Workbench")
            .defineInRange("researchTimeMultiplier", 1.0, 0.0, 100.0);
        String[] cores = {"Palladium", "Alloy", "NewElement", "Nanite"};
        int[] outputs = {80, 160, 320, 1000};
        int[] capacities = {400000, 800000, 1600000, 4000000};
        for (int i = 0; i < cores.length; i++) {
            ARC_REACTOR_OUTPUT[i] = b.comment("FE per tick made by each reactor block of level " + (i + 1))
                .defineInRange("arcReactor" + cores[i] + "Output", outputs[i], 0, 1000000);
            ARC_REACTOR_CAPACITY[i] = b.comment("FE held by each reactor block of level " + (i + 1))
                .defineInRange("arcReactor" + cores[i] + "Capacity", capacities[i], 1000, 16000000);
        }

        ARC_REACTOR_FAST_CHARGE = b.comment("FE per tick given to whoever stands on a reactor block").defineInRange("arcReactorFastCharge", 4000, 0, 1000000);
        NANO_REBUILT_AT = b.comment("Share of its integrity a broken nanotech piece needs before it protects again").defineInRange("nanoRebuiltAt", 0.25, 0.01, 1.0);
        NANITE_REPAIR_PER_ITEM = b.comment("Integrity points one nanite gives back to a worn nanotech suit (self-repair)")
            .defineInRange("naniteRepairPerItem", 200, 1, 100000);
        b.pop();
        b.push("platform");
        PLATFORM_REQUIRED = b.comment(
                "The Mark I, II, III, IV, VI and War Machine Mark I can only be put on and taken off by a dressing platform",
                "(the Mark I by the crude frame too)"
            )
            .define("platformRequired", true);
        PLATFORM_COST = b.comment("FE used each time the arms come out; without it they work at half speed").defineInRange("platformCost", 2000, 0, 40000);
        PLATFORM_ROW_WALK = b.comment("Platforms also start on somebody who keeps moving over them; without it they have to stand still for a moment first").define("platformRowWalk", true);
        PLATFORM_CALL_RANGE = b.comment("How far from the pilot a called suit that needs a platform looks for a free one").defineInRange("platformCallRange", 64, 4, 512);
        PLATFORM_RUN_RATE = b.comment("Speed of the arms on a row of platforms while the pilot runs (1 = as usual)").defineInRange("platformRunRate", 0.4, 0.05, 1.0);
        CAROUSEL_SPEED = b.comment("Speed of the armor carousels (1 = as usual)").defineInRange("carouselSpeed", 1.0, 0.25, 4.0);
        FRAME_TURNS = b.comment("Turns of the crank for each piece at the crude frame").defineInRange("frameTurns", 4, 1, 40);
        b.pop();
        b.push("recall");
        RECALL_FAR_DISTANCE = b.comment(
                "Beyond this distance (or when the suit's chunk is not loaded) a called suit",
                "does not leave its case visibly: its pieces appear already flying at the edge of view"
            )
            .defineInRange("farDistance", 256, 16, 100000);
        HOME_OUT_OF_SIGHT = b.comment(
                "Beyond this distance from its case (or when the case's chunk is not loaded) a suit sent home",
                "does not fly all the way: it climbs out of sight and then stands in its case"
            )
            .defineInRange("homeOutOfSight", 128, 16, 100000);
        RECALL_SPAWN_DISTANCE = b.comment("How far away pieces of a distant suit appear (capped by the server view distance)")
            .defineInRange("spawnDistance", 64, 16, 256);
        DEPOSIT_MINUTES = b.comment("Minutes a whole suit has to stay in the deposit before it can be called again").defineInRange("depositMinutes", 5, 0, 240);
        DEPOSIT_MINUTES_BROKEN = b.comment("The same for a suit in pieces: anything in between takes a time in between").defineInRange("depositMinutesBroken", 10, 0, 240);
        PIECES_RETURN = b.comment("Whether pieces of armor left on the ground go back to their owner by themselves").define("lostPiecesReturn", true);
        PIECES_RETURN_SECONDS = b.comment("Seconds a piece has to lie on the ground before it leaves").defineInRange("lostPiecesSeconds", 5, 1, 3600);
        SUITS_RETURN_ON_DEATH = b.comment(
                "When a player dies the worn suit and all deployed ones go back to the Hall of Armor, or to the deposit if no case is free;",
                "this also happens with keepInventory"
            )
            .define("suitsReturnOnDeath", true);
        IMPLANT_KEPT_ON_DEATH = b.comment("The recall implant stays installed after death").define("implantKeptOnDeath", true);
        AUTOCATCH_FALL_DISTANCE = b.comment("Blocks of free fall after which recall bracelets call their suit")
            .defineInRange("autocatchFallDistance", 30, 4, 1000);
        b.pop();
        b.push("partialSuit");
        PARTIAL_FLIGHT_BOOTS = b.comment("Share of the flight speed given by both boots alone").defineInRange("flightBoots", 0.35, 0.05, 1.0);
        PARTIAL_FLIGHT_LEGS = b.comment("Flight speed share added by both legs").defineInRange("flightLegs", 0.25, 0.0, 1.0);
        PARTIAL_FLIGHT_CHEST = b.comment("Flight speed share added by the chest").defineInRange("flightChest", 0.25, 0.0, 1.0);
        PARTIAL_WEAPON_POWER = b.comment("Power of repulsors and unibeam when only the chest feeds them").defineInRange("weaponPower", 0.6, 0.0, 1.0);
        LEGS_SPEED_BONUS = b.comment("Walking speed bonus of both powered legs").defineInRange("legsSpeedBonus", 0.2, 0.0, 2.0);
        LEGS_JUMP_BONUS = b.comment("Upward speed both powered legs add to a jump").defineInRange("legsJumpBonus", 0.12, 0.0, 1.0);
        ARM_PUNCH_BONUS = b.comment("Extra damage of a bare-handed punch with an armored arm").defineInRange("armPunchBonus", 4.0, 0.0, 100.0);
        PIECE_RESERVE = b.comment("FE stored inside every piece, used while the chest is missing").defineInRange("pieceReserve", 3000, 0, 1000000);
        BOOT_LOSS_GRACE = b.comment("Ticks of unstable flight after losing the pieces that kept you in the air").defineInRange("bootLossTicks", 20, 0, 200);
        b.pop();
        b.push("cases");
        CASE_GLASS_TICKS = b.comment("Ticks the glass of a case takes to go up or down").defineInRange("glassTicks", 12, 0, 100);
        CASE_LEAVE_SPEED = b.comment("Blocks per tick a suit moves at while it leaves its case").defineInRange("leaveSpeed", 0.12, 0.02, 1.0);
        CASE_ENTER_SPEED = b.comment("Blocks per tick a suit moves at while it goes into its case").defineInRange("enterSpeed", 0.08, 0.02, 1.0);
        b.pop();
        b.push("pieces");
        PIECE_GAP_MIN = b.comment("Shortest pause in ticks between two pieces of a called suit").defineInRange("gapMin", 5, 0, 200);
        PIECE_GAP_MAX = b.comment("Longest pause in ticks between two pieces of a called suit").defineInRange("gapMax", 25, 0, 200);
        PIECE_CLOSING_SPEED = b.comment("How much faster than its wearer a piece flies at first (blocks per tick)").defineInRange("closingSpeed", 1.1, 0.1, 10.0);
        PIECE_CLOSING_GROWTH = b.comment("How much that margin grows every tick").defineInRange("closingGrowth", 0.02, 0.0, 1.0);
        PIECE_LATCH_RADIUS = b.comment("Radius around the body point where a passing piece latches on at once").defineInRange("latchRadius", 1.2, 0.2, 8.0);
        PIECE_DOCK_RADIUS = b.comment("Distance at which a piece starts following the body and closing on it").defineInRange("dockRadius", 3.0, 0.5, 16.0);
        PIECE_TIMEOUT = b.comment("Ticks after which a piece still in flight attaches anyway").defineInRange("timeout", 160, 20, 1200);
        b.pop();
        b.push("protocols");
        LEGION_MAX = b.comment("Most Legion suits the House Party protocol deploys at once").defineInRange("legionMax", 16, 1, 64);
        LEGION_MIN_FOR_HOUSE_PARTY = b.comment("Registered Legion suits needed before the assistant starts the House Party protocol")
            .defineInRange("legionMinimum", 6, 1, 64);
        DESTROYED_SUITS_LEAVE_SCRAP = b.comment(
                "A suit destroyed while fighting on its own drops its pieces as scrap to repair;", "when false the suit is lost"
            )
            .define("destroyedSuitsLeaveScrap", true);
        LEGION_SPACING = b.comment("Blocks between two suits in formation").defineInRange("legionSpacing", 2.4, 1.6, 10.0);
        LEGION_DELAY_MIN = b.comment("Shortest delay in ticks before a Legion suit copies its owner").defineInRange("legionDelayMin", 2, 1, 100);
        LEGION_DELAY_MAX = b.comment("Longest delay in ticks before a Legion suit copies its owner").defineInRange("legionDelayMax", 8, 1, 100);
        LEGION_INDEPENDENCE = b.comment("Ticks without an attack from the owner after which the Legion picks its own fights")
            .defineInRange("legionIndependenceTicks", 40, 0, 1200);
        SENTRY_RANGE = b.comment("Radius in blocks a sentry suit guards").defineInRange("sentryRange", 16, 4, 64);
        REMOTE_PILOT_RANGE = b.comment("Farthest a suit can be piloted from a distance (also capped by the view distance)")
            .defineInRange("remotePilotRange", 96, 16, 256);
        b.pop();
        b.push("assistant");
        ASSISTANT_NAME = b.comment("Name of the assistant for whoever has not chosen one; empty takes the one of the language file").define("defaultName", "");
        ASSISTANT_REMARKS = b.comment("Whether the assistant comments on what happens to the suits").define("remarks", true);
        CHAT_ORDERS = b.comment("Whether chat messages that start with the name of the assistant are orders, seen by nobody else").define("chatOrders", true);
        OFFER_SECONDS = b.comment("Seconds a player has to accept a suit sent by a friend").defineInRange("offerSeconds", 45, 5, 600);
        SELF_DESTRUCT_DAMAGE = b.comment("Damage a suit that blows itself up does to hostile mobs at its center; it never touches blocks, players or pets")
            .defineInRange("selfDestructDamage", 24, 0, 1000);
        SELF_DESTRUCT_RADIUS = b.comment("Blocks its blast reaches").defineInRange("selfDestructRadius", 5, 1, 16);
        b.pop();
        b.push("acheron");
        ACHERON_BASES = b.comment("Whether bases of the Acheron Consortium appear in new chunks").define("bases", true);
        ACHERON_HEALTH = b.comment("Multiplier on the health of its troops and machines").defineInRange("healthMultiplier", 1.0, 0.1, 20.0);
        ACHERON_DAMAGE = b.comment("Multiplier on the damage they do, bosses included").defineInRange("damageMultiplier", 1.0, 0.0, 20.0);
        ACHERON_BOSS_HEALTH = b.comment("Multiplier on the health of its bosses; every further player in the arena adds 60%")
            .defineInRange("bossHealthMultiplier", 1.0, 0.1, 20.0);
        BOSS_REST_MINUTES = b.comment("Minutes before a console can wake a beaten boss again").defineInRange("bossRestMinutes", 20, 0, 10000);
        ACHERON_ALERT_SECONDS = b.comment("Seconds a base stays on the alert after its guards lose sight of everybody").defineInRange("alertSeconds", 30, 1, 600);
        ACHERON_STEALTH = b.comment("Whether guards who suspect nothing only see what is in front of them, and drones what they light").define("stealth", true);
        ACHERON_SIGHT = b.comment("Blocks at which a quiet guard sees somebody on the ground").defineInRange("sight", 24, 4, 48);
        ACHERON_FLYER_SIGHT = b.comment("Blocks at which guards see somebody who flies").defineInRange("flyerSight", 48, 4, 48);
        ACHERON_BOSSES_BREAK = b.comment("Whether the heavy attacks of the bosses break weak blocks around them; also needs the game rule mobGriefing. Chests, machines and the last layer of a floor are always safe").define("bossesBreakBlocks", true);
        ENGINE_JET_DAMAGE = b.comment("Damage every half second to whoever is under a lit Acheron engine, 0 for none").defineInRange("engineJetDamage", 4.0, 0.0, 100.0);
        ACHERON_WEAK_POINT = b.comment("How many times stronger a blow on the back is against the troops that have their weak point there").defineInRange("weakPoint", 1.5, 1.0, 10.0);
        ACHERON_REBUILD = b.comment("Whether technicians put up again the turrets that were destroyed").define("rebuildTurrets", true);
        ACHERON_CHALLENGE = b.comment("Whether troops have more health against players who have beaten bosses (15% each) or come together (25% each)").define("challenge", true);
        ACHERON_JAMMER_DRAIN = b.comment("Percent of its full charge a suit loses every second near a jammer").defineInRange("jammerDrain", 0.8, 0.0, 100.0);
        COOP_RANGE = b.comment("Blocks within which a success counts for every player").defineInRange("coopRange", 64, 8, 256);
        b.pop();
        b.push("suits");
        NANO_GAUNTLET_ENABLED = b.comment("Whether the Mk85 Nano Gauntlet (wipes out hostile mobs in a wide radius) can be used")
            .define("nanoGauntletEnabled", true);
        EXTREMIS_FOOD_COST = b.comment("Food points the Extremis armor takes when it forms on the body").defineInRange("extremisFoodCost", 6, 0, 20);
        VOID_RESCUE_ENABLED = b.comment("Space suits bring a wearer who falls into the void back to solid ground").define("voidRescueEnabled", true);
        b.pop();
        b.push("scan");
        SCAN_RADIUS = b.comment("Blocks around the player that the assistant scans when asked in the chat").defineInRange("radius", 48, 8, 128);
        SCAN_SECONDS = b.comment("Seconds whoever it finds stays outlined").defineInRange("seconds", 12, 1, 120);
        b.pop();
        b.push("guide");
        GIVE_MANUAL = b.comment("Players get the Stark Manual (how to play the mod) the first time they join a world").define("giveManualOnFirstJoin", true);
        b.pop();
        SPEC = b.build();
    }
}
