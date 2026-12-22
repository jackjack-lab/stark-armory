package com.starkarmory.registry;

import com.starkarmory.StarkArmory;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, "starkarmory");
    public static final RegistryObject<SoundEvent> THRUSTER_LOOP = register("thruster_loop");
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
    public static final RegistryObject<SoundEvent> NANO_UNDRESS = register("nano_undress");
    public static final RegistryObject<SoundEvent> NANO_WEAPON = register("nano_weapon");
    public static final RegistryObject<SoundEvent> PIECE_WHOOSH = register("piece_whoosh");
    public static final RegistryObject<SoundEvent> FLARE = register("flare");
    public static final RegistryObject<SoundEvent> LASER = register("laser");

    private ModSounds() {
    }

    private static RegistryObject<SoundEvent> register(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(StarkArmory.id(name)));
    }

    public static void register(IEventBus modBus) {
        SOUNDS.register(modBus);
    }
}
