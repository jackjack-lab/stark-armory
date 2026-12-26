package com.starksolution.network;

import com.starksolution.data.StarkPlayerData;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public record BoostInputPacket(boolean held) {
    public static void encode(BoostInputPacket packet, FriendlyByteBuf buf) {
        buf.writeBoolean(packet.held);
    }

    public static BoostInputPacket decode(FriendlyByteBuf buf) {
        return new BoostInputPacket(buf.readBoolean());
    }

    public static void handle(BoostInputPacket packet, Supplier<Context> context) {
        ServerPlayer player = context.get().getSender();
        if (player != null) {
            StarkPlayerData.get(player).ifPresent(data -> data.flight().holdBoost(packet.held));
        }
    }
}
