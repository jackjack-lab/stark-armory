package com.starkarmory.client;

import top.theillusivec4.curios.api.client.CuriosRendererRegistry;
import com.starkarmory.vesper.Vesper;
import com.starkarmory.gadget.Gadget;
import com.starkarmory.client.render.GlassesRenderer;
import com.starkarmory.client.hud.GlassesHud;
import com.starkarmory.client.armory.ClientArmory;
import com.starkarmory.client.screen.OptionsScreen;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.ModLoadingContext;
import com.starkarmory.client.hud.ReactorLook;
import com.starkarmory.client.render.acheron.AcheronRenderer;
import com.starkarmory.acheron.AcheronKind;
import com.starkarmory.client.render.block.HoloTableRenderer;
import com.starkarmory.client.render.NanoShapesLayer;
import com.starkarmory.client.render.block.CarouselRenderer;
import com.starkarmory.client.render.block.DressingPlatformRenderer;
import com.starkarmory.client.render.block.CrudeFrameRenderer;
import com.starkarmory.client.render.StabilizerLayer;
import com.starkarmory.client.hud.BoostRing;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import com.starkarmory.client.render.HelperDroneRenderer;
import com.starkarmory.client.hud.ClientGadgets;
import net.minecraft.client.renderer.item.ItemProperties;
import com.starkarmory.registry.ModBlocks;
import com.starkarmory.block.ArcReactorBlock;
import com.starkarmory.StarkArmory;
import com.starkarmory.client.render.ChestReactorLayer;
import com.starkarmory.client.hud.ReactorOverlay;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import com.starkarmory.client.flight.FlightVisuals;
import com.starkarmory.client.render.NanoFront;
import com.starkarmory.flight.BodyLean;
import com.starkarmory.client.hud.PalladiumOverlay;
import com.starkarmory.client.hud.SuitHudOverlay;
import com.starkarmory.client.hud.VisorOverlay;
import com.starkarmory.client.input.SuitKeys;
import com.starkarmory.client.particle.FoamRing;
import com.starkarmory.client.particle.GlowParticle;
import com.starkarmory.client.particle.ThrusterFlame;
import com.starkarmory.client.particle.WaterSpray;
import com.starkarmory.client.protocol.RemoteView;
import com.starkarmory.client.render.MechRenderer;
import com.starkarmory.client.render.MicroMissileModel;
import com.starkarmory.client.render.MicroMissileRenderer;
import com.starkarmory.client.render.NanoWeaponLayer;
import com.starkarmory.client.render.PropRenderer;
import com.starkarmory.client.render.RepulsorBlastRenderer;
import com.starkarmory.client.render.SuitPieceRenderer;
import com.starkarmory.client.render.SuitShellRenderer;
import com.starkarmory.client.render.block.ArcReactorRenderer;
import com.starkarmory.client.render.block.GantryRenderer;
import com.starkarmory.client.render.block.HallOfArmorRenderer;
import com.starkarmory.client.render.block.StarkWorkbenchRenderer;
import com.starkarmory.client.screen.RepairStationScreen;
import com.starkarmory.client.screen.StarkWorkbenchScreen;
import com.starkarmory.registry.ModBlockEntities;
import com.starkarmory.registry.ModEntities;
import com.starkarmory.registry.ModMenus;
import com.starkarmory.registry.ModParticles;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.client.event.EntityRenderersEvent.AddLayers;
import net.minecraftforge.client.event.EntityRenderersEvent.RegisterLayerDefinitions;
import net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(modid = "starkarmory", bus = Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    private ClientSetup() {
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        BodyLean.drawnBy(FlightVisuals::lean);
        ModLoadingContext.get().registerExtensionPoint(
            ConfigScreenHandler.ConfigScreenFactory.class, () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new OptionsScreen(parent))
        );
        Vesper.shownAs(ClientArmory::assistant);
        event.enqueueWork(() -> {
            CuriosRendererRegistry.register(Gadget.SCAN_GLASSES.item(), GlassesRenderer::new);
            MenuScreens.register(ModMenus.STARK_WORKBENCH.get(), StarkWorkbenchScreen::new);
            MenuScreens.register(ModMenus.REPAIR_STATION.get(), RepairStationScreen::new);
            ItemProperties.register(ModBlocks.ARC_REACTOR.get().asItem(), StarkArmory.id("tier"), (stack, level, holder, seed) -> ArcReactorBlock.tier(stack).ordinal());
        });
    }

    @SubscribeEvent
    public static void registerParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.THRUSTER_FLAME.get(), sprites -> {
            ThrusterFlame.look(sprites);
            FoamRing.look(sprites);
            return new GlowParticle.Provider(sprites, 4, 0.17F, 0.98F);
        });
        event.registerSpriteSet(ModParticles.REPULSOR_SPARK.get(), sprites -> new GlowParticle.Provider(sprites, 8, 0.06F, 1.0F));
        event.registerSpriteSet(ModParticles.WATER_MIST.get(), sprites -> new WaterSpray.Provider(sprites, true));
        event.registerSpriteSet(ModParticles.WATER_DROP.get(), sprites -> new WaterSpray.Provider(sprites, false));
    }

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        SuitKeys.register(event);
    }

    @SubscribeEvent
    public static void registerReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener)manager -> {
            NanoFront.clear();
            com.starkarmory.client.render.block.SuitFit.clear();
        });
    }

    @SubscribeEvent
    public static void registerOverlays(RegisterGuiOverlaysEvent event) {
        event.registerBelowAll("palladium_veins", PalladiumOverlay::render);
        event.registerBelowAll("chest_reactor", ReactorOverlay::render);
        event.registerBelowAll("scan_glasses", ClientGadgets::render);
        event.registerBelowAll("visor", VisorOverlay::render);
        event.registerAboveAll("suit_hud", SuitHudOverlay::render);
        event.registerAboveAll("glasses", GlassesHud::render);
        event.registerAboveAll("reactor_look", ReactorLook::render);
        event.registerAboveAll("boost_ring", BoostRing::render);
        event.registerAboveAll("remote_pilot", RemoteView::render);
    }

    @SubscribeEvent
    public static void registerRenderers(RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.REPULSOR_BLAST.get(), RepulsorBlastRenderer::new);
        event.registerEntityRenderer(ModEntities.MICRO_MISSILE.get(), MicroMissileRenderer::new);
        event.registerEntityRenderer(ModEntities.SUIT_PIECE.get(), SuitPieceRenderer::new);
        event.registerEntityRenderer(ModEntities.SUIT_SHELL.get(), SuitShellRenderer::new);
        event.registerEntityRenderer(ModEntities.MECH.get(), MechRenderer::new);
        event.registerEntityRenderer(ModEntities.DROP_POD.get(), context -> new PropRenderer<>(context, "drop_pod", 0.9F));
        event.registerEntityRenderer(ModEntities.SUITCASE.get(), context -> new PropRenderer<>(context, "suitcase", 0.3F));
        event.registerEntityRenderer(ModEntities.HELPER_DRONE.get(), HelperDroneRenderer::new);
        event.registerEntityRenderer(ModEntities.PULSE_GRENADE.get(), ThrownItemRenderer::new);
        for (AcheronKind kind : AcheronKind.values()) {
            event.registerEntityRenderer(ModEntities.acheron(kind), context -> new AcheronRenderer<>(context, kind));
        }

        event.registerBlockEntityRenderer(ModBlockEntities.STARK_WORKBENCH.get(), StarkWorkbenchRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.HALL_OF_ARMOR.get(), HallOfArmorRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.GANTRY.get(), GantryRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.CRUDE_FRAME.get(), CrudeFrameRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.DRESSING_PLATFORM.get(), DressingPlatformRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.HOLO_TABLE.get(), HoloTableRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.CAROUSEL.get(), CarouselRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.ARC_REACTOR.get(), ArcReactorRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.ACHERON_ENGINE.get(), com.starkarmory.client.render.block.AcheronEngineRenderer::new);
    }

    @SubscribeEvent
    public static void registerLayerDefinitions(RegisterLayerDefinitions event) {
        event.registerLayerDefinition(HelperDroneRenderer.LAYER, HelperDroneRenderer::createLayer);
        AcheronRenderer.registerLayers(event);
        event.registerLayerDefinition(MicroMissileModel.LAYER, MicroMissileModel::createLayer);
        event.registerLayerDefinition(NanoWeaponLayer.LAYER, NanoWeaponLayer::createLayer);
        event.registerLayerDefinition(GantryRenderer.ARM_LAYER, GantryRenderer::createArmLayer);
    }

    @SubscribeEvent
    public static void addLayers(AddLayers event) {
        for (String skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new ChestReactorLayer(renderer));
                renderer.addLayer(new StabilizerLayer(renderer));
                renderer.addLayer(new NanoWeaponLayer(renderer, event.getEntityModels()));
                renderer.addLayer(new NanoShapesLayer(renderer));
            }
        }
    }
}
