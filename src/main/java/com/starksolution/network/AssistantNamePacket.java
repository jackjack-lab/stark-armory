package com.starksolution.network;

import com.starksolution.assistant.Assistant;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public record AssistantNamePacket(String name) {
    public static void encode(AssistantNamePacket packet, FriendlyByteBuf buf) {
        buf.writeUtf(packet.name, 64);
    }

    public static AssistantNamePacket decode(FriendlyByteBuf buf) {
        return new AssistantNamePacket(buf.readUtf(64));
    }

    public static void handle(AssistantNamePacket packet, Supplier<Context> context) {
        ServerPlayer player = context.get().getSender();
        if (player != null) {
            Assistant.rename(player, packet.name);
        }
    }
}
