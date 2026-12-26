package com.starksolution.network;

import com.starksolution.client.network.ClientPacketHandler;
import com.starksolution.flight.BoostPhase;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record BoostPacket(int entityId, BoostPhase phase, boolean stabilized, int chargeTicks) {
    public static void encode(BoostPacket packet, FriendlyByteBuf buf) {
        buf.writeVarInt(packet.entityId);
        buf.writeEnum(packet.phase);
        buf.writeBoolean(packet.stabilized);
        buf.writeVarInt(packet.chargeTicks);
    }

    public static BoostPacket decode(FriendlyByteBuf buf) {
        return new BoostPacket(buf.readVarInt(), buf.readEnum(BoostPhase.class), buf.readBoolean(), buf.readVarInt());
    }

    public static void handle(BoostPacket packet, Supplier<Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.boost(packet));
    }
}
