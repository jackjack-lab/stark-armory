package com.starksolution.network;

import com.starksolution.suit.SuitActions;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public record KeyActionPacket(KeyAction action) {
    public static void encode(KeyActionPacket packet, FriendlyByteBuf buf) {
        buf.writeEnum(packet.action);
    }

    public static KeyActionPacket decode(FriendlyByteBuf buf) {
        return new KeyActionPacket(buf.readEnum(KeyAction.class));
    }

    public static void handle(KeyActionPacket packet, Supplier<Context> context) {
        ServerPlayer sender = context.get().getSender();
        if (ModNetwork.acts(sender)) {
            SuitActions.handle(sender, packet.action);
        }
    }
}
