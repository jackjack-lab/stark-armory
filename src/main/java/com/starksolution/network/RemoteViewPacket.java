package com.starksolution.network;

import com.starksolution.client.network.ClientPacketHandler;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record RemoteViewPacket(int shellId) {
    public static void encode(RemoteViewPacket packet, FriendlyByteBuf buf) {
        buf.writeVarInt(packet.shellId);
    }

    public static RemoteViewPacket decode(FriendlyByteBuf buf) {
        return new RemoteViewPacket(buf.readVarInt());
    }

    public static void handle(RemoteViewPacket packet, Supplier<Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.remoteView(packet.shellId()));
    }
}
