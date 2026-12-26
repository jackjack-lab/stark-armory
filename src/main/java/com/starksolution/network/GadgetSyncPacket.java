package com.starksolution.network;

import com.starksolution.client.network.ClientPacketHandler;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

/** How many trials each design has behind it, and for how long the glasses talk nonsense. */
public record GadgetSyncPacket(int[] trials, int scramble) {
    public static void encode(GadgetSyncPacket packet, FriendlyByteBuf buf) {
        buf.writeVarIntArray(packet.trials);
        buf.writeVarInt(packet.scramble);
    }

    public static GadgetSyncPacket decode(FriendlyByteBuf buf) {
        return new GadgetSyncPacket(buf.readVarIntArray(16), buf.readVarInt());
    }

    public static void handle(GadgetSyncPacket packet, Supplier<Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.gadgets(packet));
    }
}
