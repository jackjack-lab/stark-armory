package com.starksolution.registry;

import com.mojang.serialization.Codec;
import com.starksolution.loot.SuitFortuneModifier;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public final class ModLootModifiers {
    private static final DeferredRegister<Codec<? extends IGlobalLootModifier>> MODIFIERS = DeferredRegister.create(
        ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, "starkarmory"
    );

    static {
        MODIFIERS.register("suit_fortune", () -> SuitFortuneModifier.CODEC);
    }

    private ModLootModifiers() {
    }

    public static void register(IEventBus modBus) {
        MODIFIERS.register(modBus);
    }
}
