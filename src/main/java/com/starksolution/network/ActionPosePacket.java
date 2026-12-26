package com.starksolution.network;

import com.starksolution.ability.ActionPose;
import com.starksolution.client.network.ClientPacketHandler;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record ActionPosePacket(int entityId, ActionPose pose, int ticks, boolean charging, float aimYaw, float aimPitch) {
    public ActionPosePacket(int entityId, ActionPose pose, int ticks, boolean charging) {
        this(entityId, pose, ticks, charging, Float.NaN, Float.NaN);
    }

    public static void encode(ActionPosePacket packet, FriendlyByteBuf buf) {
        buf.writeVarInt(packet.entityId);
        buf.writeVarInt(packet.pose.ordinal());
        buf.writeVarInt(packet.ticks);
        buf.writeBoolean(packet.charging);
        buf.writeFloat(packet.aimYaw);
        buf.writeFloat(packet.aimPitch);
    }

    public static ActionPosePacket decode(FriendlyByteBuf buf) {
        return new ActionPosePacket(buf.readVarInt(), ActionPose.byId(buf.readVarInt()), buf.readVarInt(), buf.readBoolean(), buf.readFloat(), buf.readFloat());
    }

    public static void handle(ActionPosePacket packet, Supplier<Context> context) {
        DistExecutor.unsafeRunWhenOn(
            Dist.CLIENT,
            () -> () -> ClientPacketHandler.actionPose(packet.entityId, packet.pose, packet.ticks, packet.charging, packet.aimYaw, packet.aimPitch)
        );
    }
}
