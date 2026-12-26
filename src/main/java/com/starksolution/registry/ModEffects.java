package com.starksolution.registry;

import com.starksolution.ability.SuperchargedEffect;
import com.starksolution.ability.SonarEffect;
import com.starksolution.ability.StunnedEffect;
import com.starksolution.ability.BoostRunEffect;
import com.starksolution.ability.OverdriveEffect;
import com.starksolution.energy.PalladiumPoisoningEffect;
import net.minecraft.world.effect.MobEffect;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, "starkarmory");
    public static final RegistryObject<MobEffect> PALLADIUM_POISONING = EFFECTS.register("palladium_poisoning", PalladiumPoisoningEffect::new);
    public static final RegistryObject<MobEffect> OVERDRIVE = EFFECTS.register("overdrive", OverdriveEffect::new);
    public static final RegistryObject<MobEffect> BOOST_RUN = EFFECTS.register("boost_run", BoostRunEffect::new);

    public static final RegistryObject<MobEffect> SUPERCHARGED = EFFECTS.register("supercharged", SuperchargedEffect::new);
    public static final RegistryObject<MobEffect> STUNNED = EFFECTS.register("stunned", StunnedEffect::new);
    public static final RegistryObject<MobEffect> SONAR = EFFECTS.register("sonar", SonarEffect::new);

    private ModEffects() {
    }

    public static void register(IEventBus modBus) {
        EFFECTS.register(modBus);
    }
}
