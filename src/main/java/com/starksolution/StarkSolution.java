package com.starksolution;

import net.minecraft.advancements.CriteriaTriggers;
import com.starksolution.progress.MilestoneTrigger;
import com.starksolution.registry.ModStructures;
import com.starksolution.registry.ModLootModifiers;
import com.mojang.logging.LogUtils;
import com.starksolution.ability.ModAbilities;
import com.starksolution.config.ClientConfig;
import com.starksolution.config.CommonConfig;
import com.starksolution.data.PlayerDataEvents;
import com.starksolution.datagen.DataGenerators;
import com.starksolution.network.ModNetwork;
import com.starksolution.registry.ModBlockEntities;
import com.starksolution.registry.ModBlocks;
import com.starksolution.registry.ModCreativeTabs;
import com.starksolution.registry.ModEffects;
import com.starksolution.registry.ModEntities;
import com.starksolution.registry.ModItems;
import com.starksolution.registry.ModMenus;
import com.starksolution.registry.ModParticles;
import com.starksolution.registry.ModSounds;
import com.starksolution.suit.SuitStatsManager;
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
public final class StarkSolution {
    public static final String MOD_ID = "starkarmory";
    public static final Logger LOGGER = LogUtils.getLogger();

    public StarkSolution() {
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
        modBus.addListener(StarkSolution::commonSetup);
        ModLoadingContext.get().registerConfig(Type.COMMON, CommonConfig.SPEC);
        ModLoadingContext.get().registerConfig(Type.CLIENT, ClientConfig.SPEC);
        IEventBus forgeBus = MinecraftForge.EVENT_BUS;
        forgeBus.addListener(StarkSolution::addReloadListeners);
        forgeBus.addGenericListener(Entity.class, PlayerDataEvents::attach);
        forgeBus.addListener(PlayerDataEvents::clone);
    }

    private static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(ModNetwork::register);
        event.enqueueWork(() -> CriteriaTriggers.register(MilestoneTrigger.INSTANCE));
    }

    private static void addReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new SuitStatsManager());
        event.addListener(new com.starksolution.ability.AbilityTuning());
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("starkarmory", path);
    }
}
