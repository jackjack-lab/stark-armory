package com.starkarmory.armory;

import java.util.Map;
import com.starkarmory.vesper.Vesper;
import com.starkarmory.data.StarkPlayerData;
import com.starkarmory.network.ModNetwork;
import com.starkarmory.network.SyncArmoryPacket;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class ArmorySync {
    private static final Set<UUID> DIRTY = new HashSet<>();

    private ArmorySync() {
    }

    public static void markDirty(UUID owner) {
        DIRTY.add(owner);
    }

    public static void flush(MinecraftServer server) {
        if (!DIRTY.isEmpty()) {
            for (UUID owner : DIRTY) {
                ServerPlayer player = server.getPlayerList().getPlayer(owner);
                if (player != null) {
                    send(player);
                }
            }

            DIRTY.clear();
        }
    }

    public static void send(ServerPlayer player) {
        ArmorySavedData data = ArmorySavedData.get(player.server);
        StarkPlayerData stark = StarkPlayerData.get(player).orElse(null);
        Map<UUID, SuitPlace> places = SuitPlace.of(data, player.getUUID());
        List<ArmoryEntry> entries = data.owned(player.getUUID()).stream().map(record -> ArmoryEntry.of(
            player.server, record, places.getOrDefault(record.id(), SuitPlace.NOWHERE), stark != null && stark.hiddenSuits().contains(record.id())
        )).toList();
        boolean implant = stark != null && stark.implant();
        UUID last = stark == null ? null : stark.lastSuit();
        ModNetwork.sendToPlayer(player, new SyncArmoryPacket(implant, last, stark == null ? Vesper.defaultName() : stark.assistant(), entries));
    }

    public static void clear() {
        DIRTY.clear();
    }
}
