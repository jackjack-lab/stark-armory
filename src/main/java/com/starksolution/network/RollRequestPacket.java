package com.starksolution.network;

import com.starksolution.data.StarkPlayerData;
import net.minecraft.server.level.ServerPlayer;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record RollRequestPacket(boolean left) {
    public static void encode(RollRequestPacket packet, FriendlyByteBuf buf) {
        buf.writeBoolean(packet.left);
    }

    public static RollRequestPacket decode(FriendlyByteBuf buf) {
        return new RollRequestPacket(buf.readBoolean());
    }

    public static void handle(RollRequestPacket packet, Supplier<Context> context) {
        ServerPlayer player = context.get().getSender();
        if (player != null) {
            StarkPlayerData.get(player).ifPresent(data -> data.flight().roll(player, packet.left ? -1 : 1));
        }
    }
}
