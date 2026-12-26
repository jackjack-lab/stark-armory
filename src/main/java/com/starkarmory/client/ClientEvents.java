package com.starkarmory.client;

import com.starkarmory.client.screen.OptionsScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.components.Button;
import net.minecraftforge.client.event.ScreenEvent;
import com.starkarmory.client.ability.NanoFields;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import com.starkarmory.client.flight.FreeFlight;
import com.starkarmory.client.flight.FlightCamera;
import net.minecraftforge.client.event.RenderArmEvent;
import com.starkarmory.client.render.FirstPersonArm;
import com.starkarmory.client.render.NanoFormation;
import com.starkarmory.client.ability.AbilityCooldowns;
import com.starkarmory.client.ability.AbilityFxClient;
import com.starkarmory.client.ability.ActionPoses;
import com.starkarmory.client.ability.AimEffects;
import com.starkarmory.client.ability.BeamEffects;
import com.starkarmory.client.ability.ClientAbilities;
import com.starkarmory.client.ability.SuitSenses;
import com.starkarmory.client.armory.ClientArmory;
import com.starkarmory.client.flight.FlightPoseRenderer;
import com.starkarmory.client.flight.FlightVisuals;
import com.starkarmory.client.flight.LocalFlightController;
import com.starkarmory.client.flight.ThrusterEffects;
import com.starkarmory.client.hud.HudMessages;
import com.starkarmory.client.hud.HudState;
import com.starkarmory.client.hud.TargetTracker;
import com.starkarmory.client.input.SuitKeys;
import com.starkarmory.client.protocol.RemoteView;
import com.starkarmory.client.recall.CameraShake;
import com.starkarmory.client.recall.RecallHand;
import com.starkarmory.client.recall.RecallInput;
import com.starkarmory.client.render.MechPilotView;
import com.starkarmory.client.research.ClientResearch;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.minecraftforge.client.event.RenderPlayerEvent.Post;
import net.minecraftforge.client.event.RenderPlayerEvent.Pre;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.client.event.ViewportEvent.RenderFog;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(modid = "starkarmory", value = Dist.CLIENT)
public final class ClientEvents {
    private ClientEvents() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent event) {
        if (event.phase == Phase.START) {
            ClientAbilities.takeClicks(Minecraft.getInstance());
        } else {
            Minecraft mc = Minecraft.getInstance();
            SuitKeys.leaveCurios(mc);
            if (mc.level != null && mc.player != null) {
                SuitKeys.tick(mc);
                RemoteView.tick(mc);
                RecallInput.tick(mc);
                FlightVisuals.tick(mc.level);
                ThrusterEffects.tick(mc);
                TargetTracker.tick(mc);
                HudMessages.tick();
                com.starkarmory.client.hud.MechHud.tick(mc);
                com.starkarmory.client.ability.ScanWave.tick(mc.level);
                ClientAbilities.tick(mc);
                ActionPoses.tick(mc.level);
                BeamEffects.tick(mc.level);
                AbilityFxClient.tick(mc.level);
                NanoFormation.tick(mc.level);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent event) {
        if (event.phase == Phase.START
            && event.side == LogicalSide.CLIENT
            && event.player instanceof LocalPlayer player
            && player == Minecraft.getInstance().player) {
            LocalFlightController.tick(player);
            SuitSenses.lavaSwim(player);
        }
    }

    /** What the assistant answers in the chat is also heard. */
    @SubscribeEvent
    public static void onSystemMessage(net.minecraftforge.client.event.ClientChatReceivedEvent.System event) {
        com.starkarmory.client.voice.AssistantVoice.hear(event.getMessage(), false);
    }

    @SubscribeEvent
    public static void onRenderTick(RenderTickEvent event) {
        if (event.phase == Phase.START) {
            FreeFlight.frame(Minecraft.getInstance(), Minecraft.getInstance().getDeltaFrameTime());
        }
    }

    @SubscribeEvent
    public static void onOptions(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof net.minecraft.client.gui.screens.OptionsScreen screen) {
            event.addListener(
                Button.builder(Component.translatable("screen.starkarmory.options.open"), button -> Minecraft.getInstance().setScreen(new OptionsScreen(screen)))
                    .bounds(6, screen.height - 26, 90, 20)
                    .build()
            );
        }
    }

    @SubscribeEvent
    public static void onFov(ComputeFovModifierEvent event) {
        LocalFlightController.adjustFov(event);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderPilot(Pre event) {
        MechPilotView.hidePilot(event);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderPlayerPre(Pre event) {
        FlightPoseRenderer.pre(event);
    }

    @SubscribeEvent
    public static void onRenderPlayerPost(Post event) {
        FlightPoseRenderer.post(event);
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        TargetTracker.captureMatrices(event);
        BeamEffects.render(event);
        com.starkarmory.client.ability.ScanWave.render(event);
        NanoFields.render(event);
        AimEffects.render(event);
    }

    @SubscribeEvent
    public static void onRenderOverlay(net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre event) {
        if (event.getOverlay().id().equals(VanillaGuiOverlay.CROSSHAIR.id()) && HudState.visorActive(Minecraft.getInstance())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        if (RemoteView.active()) {
            event.setCanceled(true);
        } else {
            if (!MechPilotView.hideHands(event)) {
                RecallHand.render(event);
            }
        }
    }

    @SubscribeEvent
    public static void onRenderArm(RenderArmEvent event) {
        FirstPersonArm.render(event);
    }

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        RemoteView.steer(event);
    }

    @SubscribeEvent
    public static void onInteractionKey(InteractionKeyMappingTriggered event) {
        RemoteView.blockClicks(event);
        ClientAbilities.blockVanillaClicks(event);
    }

    @SubscribeEvent
    public static void onFog(RenderFog event) {
        SuitSenses.fog(event);
    }

    @SubscribeEvent
    public static void onCameraAngles(ComputeCameraAngles event) {
        RemoteView.angles(event);
        FlightCamera.apply(event);
        CameraShake.apply(event);
    }

    @SubscribeEvent
    public static void onLoggingOut(LoggingOut event) {
        RemoteView.reset();
        FlightVisuals.clear();
        ThrusterEffects.clear();
        TargetTracker.clear();
        HudMessages.clear();
        LocalFlightController.reset();
        ClientAbilities.clear();
        AbilityCooldowns.clear();
        ActionPoses.clear();
        BeamEffects.clear();
        NanoFields.clear();
        NanoFormation.clear();
        AbilityFxClient.clear();
        ClientResearch.clear();
        ClientArmory.clear();
        CameraShake.clear();
        RecallInput.clear();
    }
}
