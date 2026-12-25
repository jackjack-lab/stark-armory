package com.starkarmory;

import net.minecraft.advancements.CriteriaTriggers;
import com.starkarmory.progress.MilestoneTrigger;
import com.starkarmory.registry.ModStructures;
import com.starkarmory.registry.ModLootModifiers;
import com.mojang.logging.LogUtils;
import com.starkarmory.ability.ModAbilities;
import com.starkarmory.config.ClientConfig;
import com.starkarmory.config.CommonConfig;
import com.starkarmory.data.PlayerDataEvents;
import com.starkarmory.datagen.DataGenerators;
import com.starkarmory.network.ModNetwork;
import com.starkarmory.registry.ModBlockEntities;
import com.starkarmory.registry.ModBlocks;
import com.starkarmory.registry.ModCreativeTabs;
import com.starkarmory.registry.ModEffects;
import com.starkarmory.registry.ModEntities;
import com.starkarmory.registry.ModItems;
import com.starkarmory.registry.ModMenus;
import com.starkarmory.registry.ModParticles;
import com.starkarmory.registry.ModSounds;
import com.starkarmory.suit.SuitStatsManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig.Type;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod("starkarmory")
public final class StarkArmory {
    public static final String MOD_ID = "starkarmory";
    public static final Logger LOGGER = LogUtils.getLogger();

    public StarkArmory() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModBlocks.register(modBus);
        ModItems.register(modBus);
        ModBlockEntities.register(modBus);
        ModMenus.register(modBus);
        ModCreativeTabs.register(modBus);
        ModSounds.register(modBus);
        ModEffects.register(modBus);
        ModParticles.register(modBus);
        ModEntities.register(modBus);
        ModStructures.register(modBus);
        ModAbilities.register(modBus);
        ModLootModifiers.register(modBus);
        modBus.addListener(DataGenerators::gatherData);
        modBus.addListener(PlayerDataEvents::registerCapabilities);
        modBus.addListener(StarkArmory::commonSetup);
        ModLoadingContext.get().registerConfig(Type.COMMON, CommonConfig.SPEC);
        ModLoadingContext.get().registerConfig(Type.CLIENT, ClientConfig.SPEC);
        IEventBus forgeBus = MinecraftForge.EVENT_BUS;
        forgeBus.addListener(StarkArmory::addReloadListeners);
        forgeBus.addGenericListener(Entity.class, PlayerDataEvents::attach);
        forgeBus.addListener(PlayerDataEvents::clone);
    }

    private static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(ModNetwork::register);
        event.enqueueWork(() -> CriteriaTriggers.register(MilestoneTrigger.INSTANCE));
    }

    private static void addReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new SuitStatsManager());
        event.addListener(new com.starkarmory.ability.AbilityTuning());
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("starkarmory", path);
    }
}
