package com.starkarmory.config;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.ForgeConfigSpec.BooleanValue;
import net.minecraftforge.common.ForgeConfigSpec.Builder;
import net.minecraftforge.common.ForgeConfigSpec.DoubleValue;
import net.minecraftforge.common.ForgeConfigSpec.IntValue;

public final class CommonConfig {
    public static final ForgeConfigSpec SPEC;
    public static final DoubleValue ENERGY_MULTIPLIER;
    public static final DoubleValue SUIT_WEAR_MULTIPLIER;
    public static final DoubleValue SUIT_ABSORPTION;
    public static final DoubleValue LANDING_DAMAGE_MULTIPLIER;
    public static final DoubleValue PVP_MULTIPLIER;
    public static final IntValue PALLADIUM_STAGE1_TICKS;
    public static final IntValue PALLADIUM_STAGE2_TICKS;
    public static final DoubleValue ABILITY_DAMAGE_MULTIPLIER;
    public static final DoubleValue ABILITY_COOLDOWN_MULTIPLIER;
    public static final BooleanValue EXPLOSIONS_BREAK_BLOCKS;
    public static final DoubleValue RESEARCH_TIME_MULTIPLIER;
    public static final IntValue ARC_REACTOR_PALLADIUM_OUTPUT;
    public static final IntValue ARC_REACTOR_NEW_ELEMENT_OUTPUT;
    public static final IntValue NANITE_REPAIR_PER_ITEM;
    public static final IntValue RECALL_FAR_DISTANCE;
    public static final IntValue RECALL_SPAWN_DISTANCE;
    public static final BooleanValue ALLY_RECALL_CONFIRM;
    public static final BooleanValue IMPLANT_KEPT_ON_DEATH;
    public static final IntValue AUTOCATCH_FALL_DISTANCE;
    public static final BooleanValue NANO_GAUNTLET_ENABLED;
    public static final IntValue EXTREMIS_FOOD_COST;
    public static final BooleanValue VOID_RESCUE_ENABLED;
    public static final BooleanValue GIVE_MANUAL;
    public static final IntValue LEGION_MAX;
    public static final IntValue LEGION_MIN_FOR_HOUSE_PARTY;
    public static final BooleanValue DESTROYED_SUITS_LEAVE_SCRAP;
    public static final IntValue SENTRY_RANGE;
    public static final IntValue REMOTE_PILOT_RANGE;

    private CommonConfig() {
    }

    static {
        Builder b = new Builder();
        b.push("energy");
        ENERGY_MULTIPLIER = b.comment("Multiplier on every suit energy cost (flight, hover, boost, weapons)").defineInRange("costMultiplier", 1.0, 0.0, 10.0);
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
        EXPLOSIONS_BREAK_BLOCKS = b.comment("Whether missile and charged repulsor explosions break blocks").define("explosionsBreakBlocks", false);
        b.pop();
        b.push("workshop");
        RESEARCH_TIME_MULTIPLIER = b.comment("Multiplier on the time every research takes at the Stark Workbench")
            .defineInRange("researchTimeMultiplier", 1.0, 0.0, 100.0);
        ARC_REACTOR_PALLADIUM_OUTPUT = b.comment("FE per tick made by an Arc Reactor with a palladium core")
            .defineInRange("arcReactorPalladiumOutput", 80, 0, 1000000);
        ARC_REACTOR_NEW_ELEMENT_OUTPUT = b.comment("FE per tick made by an Arc Reactor upgraded with the new element")
            .defineInRange("arcReactorNewElementOutput", 320, 0, 1000000);
        NANITE_REPAIR_PER_ITEM = b.comment("Integrity points one nanite gives back to a worn nanotech suit (self-repair)")
            .defineInRange("naniteRepairPerItem", 200, 1, 100000);
        b.pop();
        b.push("recall");
        RECALL_FAR_DISTANCE = b.comment(
                "Beyond this distance (or when the suit's chunk is not loaded) a called suit",
                "does not leave its case visibly: its pieces appear already flying at the edge of view"
            )
            .defineInRange("farDistance", 256, 16, 100000);
        RECALL_SPAWN_DISTANCE = b.comment("How far away pieces of a distant suit appear (capped by the server view distance)")
            .defineInRange("spawnDistance", 64, 16, 256);
        ALLY_RECALL_CONFIRM = b.comment("Sending a suit onto another player (Shift+B) needs them to crouch to accept").define("allyRecallConfirm", false);
        IMPLANT_KEPT_ON_DEATH = b.comment("The recall implant stays installed after death").define("implantKeptOnDeath", true);
        AUTOCATCH_FALL_DISTANCE = b.comment("Blocks of free fall after which recall bracelets call their suit")
            .defineInRange("autocatchFallDistance", 30, 4, 1000);
        b.pop();
        b.push("protocols");
        LEGION_MAX = b.comment("Most Legion suits the House Party protocol deploys at once").defineInRange("legionMax", 16, 1, 64);
        LEGION_MIN_FOR_HOUSE_PARTY = b.comment("Registered Legion suits needed before JARVIS starts the House Party protocol")
            .defineInRange("legionMinimum", 6, 1, 64);
        DESTROYED_SUITS_LEAVE_SCRAP = b.comment(
                "A suit destroyed while fighting on its own drops its pieces as scrap to repair;", "when false the suit is lost"
            )
            .define("destroyedSuitsLeaveScrap", true);
        SENTRY_RANGE = b.comment("Radius in blocks a sentry suit guards").defineInRange("sentryRange", 16, 4, 64);
        REMOTE_PILOT_RANGE = b.comment("Farthest a suit can be piloted from a distance (also capped by the view distance)")
            .defineInRange("remotePilotRange", 96, 16, 256);
        b.pop();
        b.push("suits");
        NANO_GAUNTLET_ENABLED = b.comment("Whether the Mk85 Nano Gauntlet (wipes out hostile mobs in a wide radius) can be used")
            .define("nanoGauntletEnabled", true);
        EXTREMIS_FOOD_COST = b.comment("Food points the Extremis armor takes when it forms on the body").defineInRange("extremisFoodCost", 6, 0, 20);
        VOID_RESCUE_ENABLED = b.comment("Space suits bring a wearer who falls into the void back to solid ground").define("voidRescueEnabled", true);
        b.pop();
        b.push("guide");
        GIVE_MANUAL = b.comment("Players get the Stark Manual (how to play the mod) the first time they join a world").define("giveManualOnFirstJoin", true);
        b.pop();
        SPEC = b.build();
    }
}
