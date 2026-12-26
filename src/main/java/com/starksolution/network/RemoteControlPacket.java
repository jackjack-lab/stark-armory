package com.starksolution.network;

import com.starksolution.protocol.RemotePilot;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public record RemoteControlPacket(float forward, float strafe, boolean up, boolean down, boolean fire, float yaw, float pitch) {
    public static void encode(RemoteControlPacket packet, FriendlyByteBuf buf) {
        buf.writeFloat(packet.forward);
        buf.writeFloat(packet.strafe);
        buf.writeByte((packet.up ? 1 : 0) | (packet.down ? 2 : 0) | (packet.fire ? 4 : 0));
        buf.writeFloat(packet.yaw);
        buf.writeFloat(packet.pitch);
    }

    public static RemoteControlPacket decode(FriendlyByteBuf buf) {
        float forward = buf.readFloat();
        float strafe = buf.readFloat();
        int flags = buf.readByte();
        return new RemoteControlPacket(forward, strafe, (flags & 1) != 0, (flags & 2) != 0, (flags & 4) != 0, buf.readFloat(), buf.readFloat());
    }

    public static void handle(RemoteControlPacket packet, Supplier<Context> context) {
        ServerPlayer player = context.get().getSender();
        if (player != null) {
            RemotePilot.input(player, packet);
        }
    }
}
