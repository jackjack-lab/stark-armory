package com.starksolution.network;

import com.starksolution.data.StarkPlayerData;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

/** The key for backwards went down or up during a flight. */
public record BrakeInputPacket(boolean held) {
    public static void encode(BrakeInputPacket packet, FriendlyByteBuf buf) {
        buf.writeBoolean(packet.held);
    }

    public static BrakeInputPacket decode(FriendlyByteBuf buf) {
        return new BrakeInputPacket(buf.readBoolean());
    }

    public static void handle(BrakeInputPacket packet, Supplier<Context> context) {
        ServerPlayer player = context.get().getSender();
        if (player != null) {
            StarkPlayerData.get(player).ifPresent(data -> data.flight().holdBrake(packet.held));
        }
    }
}
