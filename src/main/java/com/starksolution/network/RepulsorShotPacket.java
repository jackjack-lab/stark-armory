package com.starksolution.network;

import com.starksolution.client.network.ClientPacketHandler;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

/** One of the aiming hands has fired: its arm kicks back and its glow starts over. */
public record RepulsorShotPacket(int entityId, boolean left) {
    public static void encode(RepulsorShotPacket packet, FriendlyByteBuf buf) {
        buf.writeVarInt(packet.entityId);
        buf.writeBoolean(packet.left);
    }

    public static RepulsorShotPacket decode(FriendlyByteBuf buf) {
        return new RepulsorShotPacket(buf.readVarInt(), buf.readBoolean());
    }

    public static void handle(RepulsorShotPacket packet, Supplier<Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.repulsorShot(packet.entityId, packet.left));
    }
}
