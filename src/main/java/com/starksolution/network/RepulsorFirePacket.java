package com.starksolution.network;

import com.starksolution.ability.AbilityManager;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

/** A click while aiming. The server knows since when the hand is charging, so nothing else travels. */
public record RepulsorFirePacket() {
    public static void encode(RepulsorFirePacket packet, FriendlyByteBuf buf) {
    }

    public static RepulsorFirePacket decode(FriendlyByteBuf buf) {
        return new RepulsorFirePacket();
    }

    public static void handle(RepulsorFirePacket packet, Supplier<Context> context) {
        ServerPlayer sender = context.get().getSender();
        if (sender != null) {
            AbilityManager.fireAimed(sender);
        }
    }
}
