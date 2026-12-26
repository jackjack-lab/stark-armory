package com.starksolution.registry;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, "starkarmory");
    public static final RegistryObject<SimpleParticleType> THRUSTER_FLAME = PARTICLES.register("thruster_flame", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> REPULSOR_SPARK = PARTICLES.register("repulsor_spark", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> WATER_MIST = PARTICLES.register("water_mist", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> WATER_DROP = PARTICLES.register("water_drop", () -> new SimpleParticleType(false));

    private ModParticles() {
    }

    public static void register(IEventBus modBus) {
        PARTICLES.register(modBus);
    }
}
