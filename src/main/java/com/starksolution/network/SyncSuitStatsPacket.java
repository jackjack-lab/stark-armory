package com.starksolution.network;

import com.starksolution.suit.SuitStats;
import com.starksolution.suit.SuitStatsManager;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record SyncSuitStatsPacket(Map<String, SuitStats> stats) {
    public static void encode(SyncSuitStatsPacket packet, FriendlyByteBuf buf) {
        buf.writeVarInt(packet.stats.size());
        packet.stats.forEach((id, stats) -> {
            buf.writeUtf(id);
            stats.write(buf);
        });
    }

    public static SyncSuitStatsPacket decode(FriendlyByteBuf buf) {
        int size = buf.readVarInt();
        Map<String, SuitStats> stats = new HashMap<>(size);

        for (int i = 0; i < size; i++) {
            stats.put(buf.readUtf(), SuitStats.read(buf));
        }

        return new SyncSuitStatsPacket(stats);
    }

    public static void handle(SyncSuitStatsPacket packet, Supplier<Context> context) {
        SuitStatsManager.replaceAll(packet.stats);
    }
}
