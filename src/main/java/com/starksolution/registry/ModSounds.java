package com.starksolution.registry;

import com.starksolution.StarkSolution;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, "starkarmory");
    public static final RegistryObject<SoundEvent> THRUSTER_LOOP = register("thruster_loop");
    public static final RegistryObject<SoundEvent> THRUSTER_LOOP_INSIDE = register("thruster_loop_inside");
    public static final RegistryObject<SoundEvent> FLIGHT_TURBINE = register("flight_turbine");
    public static final RegistryObject<SoundEvent> FLIGHT_TURBINE_INSIDE = register("flight_turbine_inside");
    public static final RegistryObject<SoundEvent> FLIGHT_WIND = register("flight_wind");
    public static final RegistryObject<SoundEvent> FLIGHT_WIND_INSIDE = register("flight_wind_inside");
    public static final RegistryObject<SoundEvent> FLIGHT_IGNITE = register("flight_ignite");
    public static final RegistryObject<SoundEvent> FLIGHT_SHUTDOWN = register("flight_shutdown");
    public static final RegistryObject<SoundEvent> BOOST_CHARGE = register("boost_charge");
    public static final RegistryObject<SoundEvent> EMERGENCY_BRAKE = register("emergency_brake");
    public static final RegistryObject<SoundEvent> GLASSES_ON = register("glasses_on");
    public static final RegistryObject<SoundEvent> GLASSES_OFF = register("glasses_off");
    public static final RegistryObject<SoundEvent> BOOST_LAUNCH = register("boost_launch");
    public static final RegistryObject<SoundEvent> SUIT_POWER_DOWN = register("suit_power_down");
    public static final RegistryObject<SoundEvent> SUIT_POWER_UP = register("suit_power_up");
    public static final RegistryObject<SoundEvent> FACEPLATE_OPEN = register("faceplate_open");
    public static final RegistryObject<SoundEvent> FACEPLATE_CLOSE = register("faceplate_close");
    public static final RegistryObject<SoundEvent> HUD_BEEP = register("hud_beep");
    public static final RegistryObject<SoundEvent> HUD_ALERT = register("hud_alert");
    public static final RegistryObject<SoundEvent> LANDING_IMPACT = register("landing_impact");
    public static final RegistryObject<SoundEvent> SUIT_CRASH = register("suit_crash");
    public static final RegistryObject<SoundEvent> METAL_CLANK = register("metal_clank");
    public static final RegistryObject<SoundEvent> REPULSOR_CHARGE = register("repulsor_charge");
    public static final RegistryObject<SoundEvent> REPULSOR_FIRE = register("repulsor_fire");
    public static final RegistryObject<SoundEvent> UNIBEAM = register("unibeam");
    public static final RegistryObject<SoundEvent> MISSILE_LAUNCH = register("missile_launch");
    public static final RegistryObject<SoundEvent> EXPLOSION = register("explosion");
    public static final RegistryObject<SoundEvent> SPARKS = register("sparks");
    public static final RegistryObject<SoundEvent> NANO_FORM = register("nano_form");
    public static final RegistryObject<SoundEvent> NANO_DRESS = register("nano_dress");
    public static final RegistryObject<SoundEvent> PLATFORM_OPEN = register("platform_open");
    public static final RegistryObject<SoundEvent> ACHERON_SHOT = register("acheron_shot");
    public static final RegistryObject<SoundEvent> ACHERON_ALARM = register("acheron_alarm");
    public static final RegistryObject<SoundEvent> BOSS_PHASE = register("boss_phase");
    public static final RegistryObject<SoundEvent> MOLTEN_SPLASH = register("molten_splash");
    public static final RegistryObject<SoundEvent> SHIELD_HIT = register("shield_hit");
    public static final RegistryObject<SoundEvent> SHIELD_BREAK = register("shield_break");
    public static final RegistryObject<SoundEvent> CAROUSEL_TURN = register("carousel_turn");
    public static final RegistryObject<SoundEvent> PLATFORM_SCREW = register("platform_screw");
    public static final RegistryObject<SoundEvent> NANO_HELMET_OPEN = register("nano_helmet_open");
    public static final RegistryObject<SoundEvent> NANO_HELMET_CLOSE = register("nano_helmet_close");
    public static final RegistryObject<SoundEvent> NANO_UNDRESS = register("nano_undress");
    public static final RegistryObject<SoundEvent> NANO_WEAPON = register("nano_weapon");
    public static final RegistryObject<SoundEvent> PIECE_WHOOSH = register("piece_whoosh");
    public static final RegistryObject<SoundEvent> FLARE = register("flare");
    public static final RegistryObject<SoundEvent> LASER = register("laser");
    public static final RegistryObject<SoundEvent> CLOAK = register("cloak");
    public static final RegistryObject<SoundEvent> UNCLOAK = register("uncloak");
    public static final RegistryObject<SoundEvent> DASH_BURST = register("dash_burst");
    public static final RegistryObject<SoundEvent> HEAVY_PUNCH = register("heavy_punch");
    public static final RegistryObject<SoundEvent> CLAW_SLASH = register("claw_slash");
    public static final RegistryObject<SoundEvent> BOOST_RUN = register("boost_run");
    public static final RegistryObject<SoundEvent> SONIC_WAVE = register("sonic_wave");
    public static final RegistryObject<SoundEvent> SONIC_BOOM = register("sonic_boom");
    public static final RegistryObject<SoundEvent> SONAR = register("sonar");
    public static final RegistryObject<SoundEvent> TORPEDO = register("torpedo");
    public static final RegistryObject<SoundEvent> ENERGY_BLADE = register("energy_blade");
    public static final RegistryObject<SoundEvent> GRAPPLE = register("grapple");
    public static final RegistryObject<SoundEvent> CAPTURE = register("capture");
    public static final RegistryObject<SoundEvent> DRONE_LINK = register("drone_link");
    public static final RegistryObject<SoundEvent> SPLIT = register("split");

    private ModSounds() {
    }

    private static RegistryObject<SoundEvent> register(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(StarkSolution.id(name)));
    }

    public static void register(IEventBus modBus) {
        SOUNDS.register(modBus);
    }
}
