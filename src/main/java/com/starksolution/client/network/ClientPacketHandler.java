package com.starksolution.client.network;

import com.starksolution.network.HomeChoicePacket;
import com.starksolution.network.PlatformInfoPacket;
import com.starksolution.network.PlatformChoicePacket;
import com.starksolution.client.screen.PlatformScreen;
import com.starksolution.client.screen.PickScreen;
import com.starksolution.network.BoostPacket;
import com.starksolution.client.flight.LocalFlightController;
import com.starksolution.network.AttitudePacket;
import com.starksolution.network.BarrelRollPacket;
import com.starksolution.network.GadgetSyncPacket;
import com.starksolution.client.hud.ClientGadgets;
import net.minecraft.world.entity.player.Player;
import com.starksolution.network.ChestReactorPacket;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.client.hud.SuitBlackout;
import com.starksolution.ability.AbilityFx;
import com.starksolution.ability.ActionPose;
import com.starksolution.armory.ArmoryEntry;
import com.starksolution.armory.SuitDeposit;
import com.starksolution.client.screen.DepositScreen;
import com.starksolution.client.ability.AbilityCooldowns;
import com.starksolution.client.ability.AbilityFxClient;
import com.starksolution.client.ability.ActionPoses;
import com.starksolution.client.armory.ClientArmory;
import com.starksolution.client.flight.FlightVisuals;
import com.starksolution.client.hud.HudMessages;
import com.starksolution.client.hud.PieceHud;
import com.starksolution.client.protocol.RemoteView;
import com.starksolution.client.research.ClientResearch;
import com.starksolution.client.screen.CoreScreen;
import com.starksolution.flight.FlightState;
import com.starksolution.network.OpenCorePacket;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public final class ClientPacketHandler {
    private ClientPacketHandler() {
    }

    public static void flightState(int entityId, FlightState state) {
        FlightVisuals.setState(entityId, state);
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.level.getEntity(entityId) instanceof net.minecraft.world.entity.player.Player player) {
            com.starksolution.data.StarkPlayerData.get(player).ifPresent(data -> data.setLastFlightState(state));
        }
    }

    public static void barrelRoll(BarrelRollPacket packet) {
        FlightVisuals.roll(packet.entityId(), packet.direction());
        LocalFlightController.roll(packet);
    }

    public static void boost(BoostPacket packet) {
        FlightVisuals.boost(packet);
    }

    public static void attitude(AttitudePacket packet) {
        FlightVisuals.attitude(packet.entityId(), packet.free(), packet.attitude());
    }

    public static void hudMessage(Component message, boolean alert) {
        HudMessages.add(message, alert);
    }

    public static void abilityCooldown(ResourceLocation ability, int ticks) {
        AbilityCooldowns.set(ability, ticks);
    }

    public static void actionPose(int entityId, ActionPose pose, int ticks, boolean charging, float aimYaw, float aimPitch) {
        ActionPoses.set(entityId, pose, ticks, charging, aimYaw, aimPitch);
    }

    public static void repulsorShot(int entityId, boolean left) {
        ActionPoses.shot(entityId, left);
    }

    public static void armory(boolean implant, @Nullable UUID last, String assistant, List<ArmoryEntry> suits) {
        ClientArmory.set(implant, last, assistant, suits);
    }

    public static void abilityFx(int entityId, AbilityFx fx, int duration, float power) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            AbilityFxClient.play(mc.level, entityId, fx, duration, power);
        }
    }

    public static void research(List<ResourceLocation> unlocked) {
        ClientResearch.set(unlocked);
    }

    public static void tunePlume(String state) {
        com.starksolution.client.plume.PlumeTuner.open(state);
    }

    public static void openCore(OpenCorePacket packet) {
        Minecraft.getInstance().setScreen(new CoreScreen(packet));
    }

    public static void openDeposit(List<SuitDeposit.Line> lines, int minerals, int needed) {
        Minecraft.getInstance().setScreen(new DepositScreen(lines, minerals, needed));
    }

    public static void incomingPieces(int mask) {
        PieceHud.setIncoming(mask);
    }

    public static void chestReactor(ChestReactorPacket packet) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.level.getEntity(packet.entityId()) instanceof Player player) {
            StarkPlayerData.get(player).ifPresent(data -> {
                SuitBlackout.changed(player, data.reactor().power(), packet.power());
                data.reactor().accept(packet.level(), packet.energy(), packet.capacity(), packet.upgrades(), packet.power(), packet.exhausted(), packet.nano(), packet.out());
            });
        }
    }

    public static void gadgets(GadgetSyncPacket packet) {
        ClientGadgets.accept(packet.trials(), packet.scramble());
    }

    public static void remoteView(int shellId) {
        RemoteView.view(shellId);
    }

    public static void showPlatform(PlatformInfoPacket packet) {
        PlatformScreen.show(packet);
    }

    public static void choosePlatform(PlatformChoicePacket packet) {
        Minecraft.getInstance().setScreen(PickScreen.platforms(packet));
    }

    public static void chooseHome(HomeChoicePacket packet) {
        Minecraft.getInstance().setScreen(PickScreen.homes(packet));
    }
}
