package com.starksolution.config;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.ForgeConfigSpec.BooleanValue;
import net.minecraftforge.common.ForgeConfigSpec.Builder;
import net.minecraftforge.common.ForgeConfigSpec.DoubleValue;
import net.minecraftforge.common.ForgeConfigSpec.IntValue;

public final class ClientConfig {
    public static final ForgeConfigSpec SPEC;
    public static final DoubleValue HUD_SCALE;
    public static final IntValue HUD_COLOR;
    public static final BooleanValue HUD_MINIMAL;
    public static final BooleanValue REDUCED_PARTICLES;
    public static final DoubleValue FLIGHT_VOLUME;
    public static final BooleanValue REDUCE_IN_MULTIPLAYER;
    public static final BooleanValue THRUSTER_DETAILS;
    public static final BooleanValue JET_PLUME_ADDED;
    public static final DoubleValue JET_INTENSITY;
    public static final IntValue JET_QUALITY;
    public static final BooleanValue SCORCH_MARKS;
    public static final BooleanValue WATER_DETAILS;
    public static final BooleanValue WEATHER_DETAILS;
    public static final BooleanValue SHOT_DETAILS;
    public static final BooleanValue VISOR_DETAILS;
    public static final BooleanValue SUIT_SHINE;
    public static final BooleanValue CASE_REFLECTION;
    public static final DoubleValue CAMERA_BANK;
    public static final BooleanValue SUIT_LIST_LEFT;
    public static final BooleanValue BLOCK_NOTE;
    public static final BooleanValue RADAR;
    public static final BooleanValue VOICE;
    public static final BooleanValue VOICE_FEMALE;
    public static final DoubleValue VOICE_VOLUME;
    public static final BooleanValue UNIBEAM_MOVED;

    private ClientConfig() {
    }

    static {
        Builder b = new Builder();
        b.push("hud");
        HUD_SCALE = b.comment("Scale of the visor HUD text and widgets").defineInRange("scale", 1.0, 0.5, 2.0);
        HUD_COLOR = b.comment("HUD colour as 0xRRGGBB; -1 uses the colour of each suit")
            .defineInRange("color", -1, -1, 16777215);
        SUIT_LIST_LEFT = b.comment("Suit list of the glasses on the left side instead of the right one").define("suitListLeft", false);
        BLOCK_NOTE = b.comment("What the glasses say of the block you look at; a key turns it on and off in the game").define("blockNote", true);
        RADAR = b.comment("Frames of the visor around the hostile creatures in sight; the same key turns them on and off with a helmet on").define("radar", true);
        HUD_MINIMAL = b.comment("Show only crosshair, energy and messages").define("minimal", false);
        b.pop();
        b.push("effects");
        REDUCED_PARTICLES = b.comment("Spawn fewer thruster and spark particles").define("reducedParticles", false);
        FLIGHT_VOLUME = b.comment("Volume of the engines, on top of the players volume").defineInRange("flightVolume", 1.0, 0.0, 1.0);
        REDUCE_IN_MULTIPLAYER = b.comment("On a server with other players, the same fewer particles as reducedParticles").define("reduceInMultiplayer", false);
        THRUSTER_DETAILS = b.comment("Halo and afterburner rings of the jets (with shaders long plumes with bright cells), flash at take-off, vapour after landing, dust raised from the ground").define("thrusterDetails", true);
        JET_PLUME_ADDED = b.comment("With shaders, the plume of the jets is added to the light behind it instead of being see-through: for the packs where it looks wrong").define("jetPlumeAdded", false);
        JET_INTENSITY = b.comment("With shaders, how bright the jets burn: 0 to 2 (200%)").defineInRange("jetIntensity", 1.0, 0.0, 2.0);
        JET_QUALITY = b.comment("With shaders, how finely the jets are drawn: 0 low, 1 medium, 2 high").defineInRange("jetQuality", 2, 0, 2);
        SCORCH_MARKS = b.comment("Marks the jets leave on the ground for a few seconds; blocks never change").define("scorchMarks", true);
        WATER_DETAILS = b.comment("Longer wake and steam over the water, splash going in and drops from the suit coming out").define("waterDetails", true);
        WEATHER_DETAILS = b.comment("Rain that steams on a flying suit, snow melted by the jets, frost on the plates high up").define("weatherDetails", true);
        SHOT_DETAILS = b.comment("Flash of every shot, smoke of the explosions, trails of the missiles").define("shotDetails", true);
        VISOR_DETAILS = b.comment("Outline of the HUD text, reflection at the edges of the glass").define("visorDetails", true);
        SUIT_SHINE = b.comment("Lights of the suit brighter at night, blinking when the reactor is almost empty, with shaders shiny metal and wet plates").define("suitShine", true);
        CASE_REFLECTION = b.comment("The glass of the suit cases shows a faint reflection of you standing in front of it").define("caseReflection", true);
        b.pop();
        b.push("voice");
        VOICE = b.comment("Whether the assistant speaks aloud, with the voices of Windows; elsewhere with the narrator of the game").define("enabled", true);
        VOICE_FEMALE = b.comment("A female voice instead of a male one").define("female", false);
        VOICE_VOLUME = b.comment("Volume of the assistant, on top of the master volume").defineInRange("volume", 0.8, 0.0, 1.0);
        b.pop();
        b.push("flight");
        CAMERA_BANK = b.comment("How much the camera leans in turns and barrel rolls: 1 = like the body, 0 turns it off").defineInRange("cameraBank", 1.0, 0.0, 1.5);
        b.pop();
        b.push("keys");
        UNIBEAM_MOVED = b.comment("Written by the mod: the unibeam key was moved from G, which belongs to Curios, to C. It happens only once").define("unibeamMoved", false);
        b.pop();
        SPEC = b.build();
    }
}
