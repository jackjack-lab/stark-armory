package com.starksolution.network;

import com.starksolution.StarkSolution;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import org.jetbrains.annotations.Nullable;

public final class ModNetwork {
    private static final String PROTOCOL_VERSION = "28";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(StarkSolution.id("main"), () -> PROTOCOL_VERSION, PROTOCOL_VERSION::equals, PROTOCOL_VERSION::equals);

    /** Whoever is dead or only watching asks for nothing: a suit put on them would be lost with the next breath. */
    static boolean acts(@Nullable ServerPlayer player) {
        return player != null && player.isAlive() && !player.isSpectator();
    }

    private ModNetwork() {
    }

    public static void register() {
        int id = 0;
        CHANNEL.messageBuilder(KeyActionPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(KeyActionPacket::encode)
            .decoder(KeyActionPacket::decode)
            .consumerMainThread(KeyActionPacket::handle)
            .add();
        CHANNEL.messageBuilder(FlightStatePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(FlightStatePacket::encode)
            .decoder(FlightStatePacket::decode)
            .consumerMainThread(FlightStatePacket::handle)
            .add();
        CHANNEL.messageBuilder(HudMessagePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(HudMessagePacket::encode)
            .decoder(HudMessagePacket::decode)
            .consumerMainThread(HudMessagePacket::handle)
            .add();
        CHANNEL.messageBuilder(SyncSuitStatsPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(SyncSuitStatsPacket::encode)
            .decoder(SyncSuitStatsPacket::decode)
            .consumerMainThread(SyncSuitStatsPacket::handle)
            .add();
        CHANNEL.messageBuilder(SyncAbilityTuningPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(SyncAbilityTuningPacket::encode)
            .decoder(SyncAbilityTuningPacket::decode)
            .consumerMainThread(SyncAbilityTuningPacket::handle)
            .add();
        CHANNEL.messageBuilder(AbilityInputPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(AbilityInputPacket::encode)
            .decoder(AbilityInputPacket::decode)
            .consumerMainThread(AbilityInputPacket::handle)
            .add();
        CHANNEL.messageBuilder(AbilityCooldownPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(AbilityCooldownPacket::encode)
            .decoder(AbilityCooldownPacket::decode)
            .consumerMainThread(AbilityCooldownPacket::handle)
            .add();
        CHANNEL.messageBuilder(ActionPosePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(ActionPosePacket::encode)
            .decoder(ActionPosePacket::decode)
            .consumerMainThread(ActionPosePacket::handle)
            .add();
        CHANNEL.messageBuilder(RepulsorShotPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(RepulsorShotPacket::encode)
            .decoder(RepulsorShotPacket::decode)
            .consumerMainThread(RepulsorShotPacket::handle)
            .add();
        CHANNEL.messageBuilder(AbilityFxPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(AbilityFxPacket::encode)
            .decoder(AbilityFxPacket::decode)
            .consumerMainThread(AbilityFxPacket::handle)
            .add();
        CHANNEL.messageBuilder(SyncResearchPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(SyncResearchPacket::encode)
            .decoder(SyncResearchPacket::decode)
            .consumerMainThread(SyncResearchPacket::handle)
            .add();
        CHANNEL.messageBuilder(OpenCorePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(OpenCorePacket::encode)
            .decoder(OpenCorePacket::decode)
            .consumerMainThread(OpenCorePacket::handle)
            .add();
        CHANNEL.messageBuilder(WorkbenchActionPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(WorkbenchActionPacket::encode)
            .decoder(WorkbenchActionPacket::decode)
            .consumerMainThread(WorkbenchActionPacket::handle)
            .add();
        CHANNEL.messageBuilder(RecallActionPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(RecallActionPacket::encode)
            .decoder(RecallActionPacket::decode)
            .consumerMainThread(RecallActionPacket::handle)
            .add();
        CHANNEL.messageBuilder(SyncArmoryPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(SyncArmoryPacket::encode)
            .decoder(SyncArmoryPacket::decode)
            .consumerMainThread(SyncArmoryPacket::handle)
            .add();
        CHANNEL.messageBuilder(ProtocolPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(ProtocolPacket::encode)
            .decoder(ProtocolPacket::decode)
            .consumerMainThread(ProtocolPacket::handle)
            .add();
        CHANNEL.messageBuilder(RemoteControlPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(RemoteControlPacket::encode)
            .decoder(RemoteControlPacket::decode)
            .consumerMainThread(RemoteControlPacket::handle)
            .add();
        CHANNEL.messageBuilder(RemoteViewPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(RemoteViewPacket::encode)
            .decoder(RemoteViewPacket::decode)
            .consumerMainThread(RemoteViewPacket::handle)
            .add();
        CHANNEL.messageBuilder(IncomingPiecesPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(IncomingPiecesPacket::encode)
            .decoder(IncomingPiecesPacket::decode)
            .consumerMainThread(IncomingPiecesPacket::handle)
            .add();
        CHANNEL.messageBuilder(RepulsorFirePacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(RepulsorFirePacket::encode)
            .decoder(RepulsorFirePacket::decode)
            .consumerMainThread(RepulsorFirePacket::handle)
            .add();
        CHANNEL.messageBuilder(OpenDepositPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(OpenDepositPacket::encode)
            .decoder(OpenDepositPacket::decode)
            .consumerMainThread(OpenDepositPacket::handle)
            .add();
        CHANNEL.messageBuilder(DepositActionPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(DepositActionPacket::encode)
            .decoder(DepositActionPacket::decode)
            .consumerMainThread(DepositActionPacket::handle)
            .add();
        CHANNEL.messageBuilder(ChestReactorPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(ChestReactorPacket::encode)
            .decoder(ChestReactorPacket::decode)
            .consumerMainThread(ChestReactorPacket::handle)
            .add();
        CHANNEL.messageBuilder(GadgetSyncPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(GadgetSyncPacket::encode)
            .decoder(GadgetSyncPacket::decode)
            .consumerMainThread(GadgetSyncPacket::handle)
            .add();
        CHANNEL.messageBuilder(BuildGadgetPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(BuildGadgetPacket::encode)
            .decoder(BuildGadgetPacket::decode)
            .consumerMainThread(BuildGadgetPacket::handle)
            .add();
        CHANNEL.messageBuilder(FlightInputPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(FlightInputPacket::encode)
            .decoder(FlightInputPacket::decode)
            .consumerMainThread(FlightInputPacket::handle)
            .add();
        CHANNEL.messageBuilder(RollRequestPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(RollRequestPacket::encode)
            .decoder(RollRequestPacket::decode)
            .consumerMainThread(RollRequestPacket::handle)
            .add();
        CHANNEL.messageBuilder(BarrelRollPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(BarrelRollPacket::encode)
            .decoder(BarrelRollPacket::decode)
            .consumerMainThread(BarrelRollPacket::handle)
            .add();
        CHANNEL.messageBuilder(AttitudePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(AttitudePacket::encode)
            .decoder(AttitudePacket::decode)
            .consumerMainThread(AttitudePacket::handle)
            .add();
        CHANNEL.messageBuilder(BoostPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(BoostPacket::encode)
            .decoder(BoostPacket::decode)
            .consumerMainThread(BoostPacket::handle)
            .add();
        CHANNEL.messageBuilder(PanelBeamsPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(PanelBeamsPacket::encode)
            .decoder(PanelBeamsPacket::decode)
            .consumerMainThread(PanelBeamsPacket::handle)
            .add();
        CHANNEL.messageBuilder(CarouselPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(CarouselPacket::encode)
            .decoder(CarouselPacket::decode)
            .consumerMainThread(CarouselPacket::handle)
            .add();
        CHANNEL.messageBuilder(BoostInputPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(BoostInputPacket::encode)
            .decoder(BoostInputPacket::decode)
            .consumerMainThread(BoostInputPacket::handle)
            .add();
        CHANNEL.messageBuilder(BrakeInputPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(BrakeInputPacket::encode)
            .decoder(BrakeInputPacket::decode)
            .consumerMainThread(BrakeInputPacket::handle)
            .add();
        CHANNEL.messageBuilder(AssistantOrderPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(AssistantOrderPacket::encode)
            .decoder(AssistantOrderPacket::decode)
            .consumerMainThread(AssistantOrderPacket::handle)
            .add();
        CHANNEL.messageBuilder(AssistantNamePacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(AssistantNamePacket::encode)
            .decoder(AssistantNamePacket::decode)
            .consumerMainThread(AssistantNamePacket::handle)
            .add();
        CHANNEL.messageBuilder(TablePagePacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(TablePagePacket::encode)
            .decoder(TablePagePacket::decode)
            .consumerMainThread(TablePagePacket::handle)
            .add();
        CHANNEL.messageBuilder(PlatformInfoPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(PlatformInfoPacket::encode)
            .decoder(PlatformInfoPacket::decode)
            .consumerMainThread(PlatformInfoPacket::handle)
            .add();
        CHANNEL.messageBuilder(HomeChoicePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(HomeChoicePacket::encode)
            .decoder(HomeChoicePacket::decode)
            .consumerMainThread(HomeChoicePacket::handle)
            .add();
        CHANNEL.messageBuilder(PlatformChoicePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(PlatformChoicePacket::encode)
            .decoder(PlatformChoicePacket::decode)
            .consumerMainThread(PlatformChoicePacket::handle)
            .add();
        CHANNEL.messageBuilder(PlatformActionPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(PlatformActionPacket::encode)
            .decoder(PlatformActionPacket::decode)
            .consumerMainThread(PlatformActionPacket::handle)
            .add();
        CHANNEL.messageBuilder(VoicePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(VoicePacket::encode)
            .decoder(VoicePacket::decode)
            .consumerMainThread(VoicePacket::handle)
            .add();
        CHANNEL.messageBuilder(ScanPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(ScanPacket::encode)
            .decoder(ScanPacket::decode)
            .consumerMainThread(ScanPacket::handle)
            .add();
        CHANNEL.messageBuilder(PlumeTunerPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(PlumeTunerPacket::encode)
            .decoder(PlumeTunerPacket::decode)
            .consumerMainThread(PlumeTunerPacket::handle)
            .add();
    }

    public static void sendToServer(Object packet) {
        CHANNEL.sendToServer(packet);
    }

    public static void sendToPlayer(ServerPlayer player, Object packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    public static void sendToTrackingAndSelf(Entity entity, Object packet) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> entity), packet);
    }

    public static void sendToTracking(Entity entity, Object packet) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> entity), packet);
    }

    public static void sendToAll(Object packet) {
        CHANNEL.send(PacketDistributor.ALL.noArg(), packet);
    }
}
