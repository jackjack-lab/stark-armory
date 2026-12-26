package com.starksolution.network;

import com.starksolution.client.network.ClientPacketHandler;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record BarrelRollPacket(int entityId, int direction, float distance) {
    public static void encode(BarrelRollPacket packet, FriendlyByteBuf buf) {
        buf.writeVarInt(packet.entityId);
        buf.writeByte(packet.direction);
        buf.writeFloat(packet.distance);
    }

    public static BarrelRollPacket decode(FriendlyByteBuf buf) {
        return new BarrelRollPacket(buf.readVarInt(), buf.readByte(), buf.readFloat());
    }

    public static void handle(BarrelRollPacket packet, Supplier<Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.barrelRoll(packet));
    }
}
