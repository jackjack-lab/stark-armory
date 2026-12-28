package com.starksolution.client;

import top.theillusivec4.curios.api.client.CuriosRendererRegistry;
import com.starksolution.assistant.Assistant;
import com.starksolution.gadget.Gadget;
import com.starksolution.client.render.GlassesRenderer;
import com.starksolution.client.hud.GlassesHud;
import com.starksolution.client.armory.ClientArmory;
import com.starksolution.client.screen.OptionsScreen;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.ModLoadingContext;
import com.starksolution.client.hud.ReactorLook;
import com.starksolution.client.render.acheron.AcheronRenderer;
import com.starksolution.acheron.AcheronKind;
import com.starksolution.client.render.block.HoloTableRenderer;
import com.starksolution.client.render.NanoShapesLayer;
import com.starksolution.client.render.block.CarouselRenderer;
import com.starksolution.client.render.block.DressingPlatformRenderer;
import com.starksolution.client.render.block.CrudeFrameRenderer;
import com.starksolution.client.render.StabilizerLayer;
import com.starksolution.client.hud.BoostRing;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import com.starksolution.client.render.HelperDroneRenderer;
import com.starksolution.client.hud.ClientGadgets;
import net.minecraft.client.renderer.item.ItemProperties;
import com.starksolution.registry.ModBlocks;
import com.starksolution.block.ArcReactorBlock;
import com.starksolution.StarkSolution;
import com.starksolution.client.render.ChestReactorLayer;
import com.starksolution.client.hud.ReactorOverlay;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import com.starksolution.client.flight.FlightVisuals;
import com.starksolution.client.render.NanoFront;
import com.starksolution.flight.BodyLean;
import com.starksolution.client.hud.PalladiumOverlay;
import com.starksolution.client.hud.SuitHudOverlay;
import com.starksolution.client.hud.VisorOverlay;
import com.starksolution.client.input.SuitKeys;
import com.starksolution.client.particle.FoamRing;
import com.starksolution.client.particle.GlowParticle;
import com.starksolution.client.particle.ThrusterFlame;
import com.starksolution.client.particle.WaterSpray;
import com.starksolution.client.protocol.RemoteView;
import com.starksolution.client.render.MechRenderer;
import com.starksolution.client.render.MicroMissileModel;
import com.starksolution.client.render.MicroMissileRenderer;
import com.starksolution.client.render.NanoWeaponLayer;
import com.starksolution.client.render.PropRenderer;
import com.starksolution.client.render.RepulsorBlastRenderer;
import com.starksolution.client.render.SuitPieceRenderer;
import com.starksolution.client.render.SuitShellRenderer;
import com.starksolution.client.render.block.ArcReactorRenderer;
import com.starksolution.client.render.block.GantryRenderer;
import com.starksolution.client.render.block.HallOfArmorRenderer;
import com.starksolution.client.render.block.StarkWorkbenchRenderer;
import com.starksolution.client.screen.RepairStationScreen;
import com.starksolution.client.screen.StarkWorkbenchScreen;
import com.starksolution.registry.ModBlockEntities;
import com.starksolution.registry.ModEntities;
import com.starksolution.registry.ModMenus;
import com.starksolution.registry.ModParticles;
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
        Assistant.shownAs(ClientArmory::assistant);
        com.starksolution.client.fx.GlowParticle.register(com.starksolution.client.ability.BeamEffects.PAINTER);
        com.starksolution.client.fx.GlowParticle.register(com.starksolution.client.ability.AimEffects.PAINTER);
        com.starksolution.client.fx.GlowParticle.register(com.starksolution.client.render.block.AcheronEngineRenderer.PAINTER);
        event.enqueueWork(() -> {
            CuriosRendererRegistry.register(Gadget.SCAN_GLASSES.item(), GlassesRenderer::new);
            MenuScreens.register(ModMenus.STARK_WORKBENCH.get(), StarkWorkbenchScreen::new);
            MenuScreens.register(ModMenus.REPAIR_STATION.get(), RepairStationScreen::new);
            ItemProperties.register(ModBlocks.ARC_REACTOR.get().asItem(), StarkSolution.id("tier"), (stack, level, holder, seed) -> ArcReactorBlock.tier(stack).ordinal());
        });
    }

    @SubscribeEvent
    public static void addPacks(net.minecraftforge.event.AddPackFindersEvent event) {
        com.starksolution.client.render.WetTextures.addPack(event);
    }

    @SubscribeEvent
    public static void registerParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.THRUSTER_FLAME.get(), sprites -> {
            ThrusterFlame.look(sprites);
            FoamRing.look(sprites);
            // The second picture is the soft halo of the jets: the glow keeps the first one all its life.
            net.minecraft.client.particle.SpriteSet first = new net.minecraft.client.particle.SpriteSet() {
                @Override
                public net.minecraft.client.renderer.texture.TextureAtlasSprite get(int age, int lifetime) {
                    return sprites.get(0, 1);
                }

                @Override
                public net.minecraft.client.renderer.texture.TextureAtlasSprite get(net.minecraft.util.RandomSource random) {
                    return sprites.get(0, 1);
                }
            };
            return new GlowParticle.Provider(first, 4, 0.17F, 0.98F);
        });
        event.registerSpriteSet(ModParticles.REPULSOR_SPARK.get(), sprites -> new GlowParticle.Provider(sprites, 8, 0.06F, 1.0F));
        event.registerSpriteSet(ModParticles.WATER_MIST.get(), sprites -> new WaterSpray.Provider(sprites, true));
        event.registerSpriteSet(ModParticles.WATER_DROP.get(), sprites -> new WaterSpray.Provider(sprites, false));
        event.registerSpriteSet(ModParticles.VAPOR.get(), sprites -> {
            com.starksolution.client.particle.Vapor.look(sprites);
            return new com.starksolution.client.particle.Vapor.Provider(sprites);
        });
        event.registerSpriteSet(ModParticles.FLASH.get(), sprites -> {
            com.starksolution.client.particle.Flash.look(sprites);
            return new com.starksolution.client.particle.Flash.Provider(sprites);
        });
        event.registerSpriteSet(ModParticles.SMOKE.get(), com.starksolution.client.particle.Vapor.SmokeProvider::new);
        event.registerSpecial(ModParticles.BLAST.get(), new com.starksolution.client.particle.Flash.BlastProvider());
        event.registerSpriteSet(ModParticles.SCORCH.get(), sprites -> {
            com.starksolution.client.particle.Scorch.look(sprites);
            return new com.starksolution.client.particle.Scorch.Provider(sprites);
        });
    }

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        SuitKeys.register(event);
    }

    @SubscribeEvent
    public static void registerReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(new com.starksolution.client.plume.PlumeLibrary());
        event.registerReloadListener((ResourceManagerReloadListener)manager -> {
            NanoFront.clear();
            com.starksolution.client.render.block.SuitFit.clear();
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
        event.registerBlockEntityRenderer(ModBlockEntities.ACHERON_ENGINE.get(), com.starksolution.client.render.block.AcheronEngineRenderer::new);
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
