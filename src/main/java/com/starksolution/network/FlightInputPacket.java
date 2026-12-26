package com.starksolution.network;

import com.starksolution.data.StarkPlayerData;
import net.minecraft.server.level.ServerPlayer;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

/** Free flight: the bank, which vanilla does not know. */
public record FlightInputPacket(boolean free, float bank) {
    public static void encode(FlightInputPacket packet, FriendlyByteBuf buf) {
        buf.writeBoolean(packet.free);
        buf.writeFloat(packet.bank);
    }

    public static FlightInputPacket decode(FriendlyByteBuf buf) {
        return new FlightInputPacket(buf.readBoolean(), buf.readFloat());
    }

    public static void handle(FlightInputPacket packet, Supplier<Context> context) {
        ServerPlayer player = context.get().getSender();
        if (player != null) {
            StarkPlayerData.get(player).ifPresent(data -> data.flight().steer(packet.free, packet.bank));
        }
    }
}
