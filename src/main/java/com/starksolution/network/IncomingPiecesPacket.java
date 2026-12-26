package com.starksolution.network;

import com.starksolution.client.network.ClientPacketHandler;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

/** Tells a wearer which suit pieces are on their way, for the HUD silhouette. */
public record IncomingPiecesPacket(int mask) {
    public static void encode(IncomingPiecesPacket packet, FriendlyByteBuf buf) {
        buf.writeVarInt(packet.mask);
    }

    public static IncomingPiecesPacket decode(FriendlyByteBuf buf) {
        return new IncomingPiecesPacket(buf.readVarInt());
    }

    public static void handle(IncomingPiecesPacket packet, Supplier<Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.incomingPieces(packet.mask));
    }
}
