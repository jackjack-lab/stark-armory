package com.starkarmory.config;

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
    public static final DoubleValue CAMERA_BANK;
    public static final BooleanValue SUIT_LIST_LEFT;

    private ClientConfig() {
    }

    static {
        Builder b = new Builder();
        b.push("hud");
        HUD_SCALE = b.comment("Scale of the visor HUD text and widgets").defineInRange("scale", 1.0, 0.5, 2.0);
        HUD_COLOR = b.comment("HUD colour as 0xRRGGBB; -1 uses the suit assistant colour (JARVIS blue, FRIDAY orange)")
            .defineInRange("color", -1, -1, 16777215);
        SUIT_LIST_LEFT = b.comment("Suit list of the glasses on the left side instead of the right one").define("suitListLeft", false);
        HUD_MINIMAL = b.comment("Show only crosshair, energy and messages").define("minimal", false);
        b.pop();
        b.push("effects");
        REDUCED_PARTICLES = b.comment("Spawn fewer thruster and spark particles").define("reducedParticles", false);
        FLIGHT_VOLUME = b.comment("Volume of the engines, on top of the players volume").defineInRange("flightVolume", 1.0, 0.0, 1.0);
        b.pop();
        b.push("flight");
        CAMERA_BANK = b.comment("How much the camera leans in turns and barrel rolls: 1 = like the body, 0 turns it off").defineInRange("cameraBank", 1.0, 0.0, 1.5);
        b.pop();
        SPEC = b.build();
    }
}
