package com.starksolution.network;

import com.starksolution.client.network.ClientPacketHandler;
import com.starksolution.flight.FlightState;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FlightStatePacket(int entityId, FlightState state) {
    public static void encode(FlightStatePacket packet, FriendlyByteBuf buf) {
        buf.writeVarInt(packet.entityId);
        buf.writeEnum(packet.state);
    }

    public static FlightStatePacket decode(FriendlyByteBuf buf) {
        return new FlightStatePacket(buf.readVarInt(), buf.readEnum(FlightState.class));
    }

    public static void handle(FlightStatePacket packet, Supplier<Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.flightState(packet.entityId, packet.state));
    }
}
