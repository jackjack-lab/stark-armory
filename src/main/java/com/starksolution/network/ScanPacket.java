package com.starksolution.network;

import com.starksolution.client.ability.ScanWave;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

/** @param found whoever to outline, only for the player who asked */
public record ScanPacket(int source, int radius, int ticks, int[] found) {
    public static void encode(ScanPacket packet, FriendlyByteBuf buf) {
        buf.writeVarInt(packet.source);
        buf.writeVarInt(packet.radius);
        buf.writeVarInt(packet.ticks);
        buf.writeVarIntArray(packet.found);
    }

    public static ScanPacket decode(FriendlyByteBuf buf) {
        return new ScanPacket(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarIntArray(512));
    }

    public static void handle(ScanPacket packet, Supplier<Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ScanWave.start(packet.source, packet.radius, packet.ticks, packet.found));
    }
}
