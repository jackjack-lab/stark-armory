package com.starksolution.armory;

import java.util.Map;
import com.starksolution.assistant.Assistant;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.network.ModNetwork;
import com.starksolution.network.SyncArmoryPacket;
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
        List<ArmoryEntry> entries = listed(data, player.getUUID()).stream().map(record -> ArmoryEntry.of(
            player.server, record, places.getOrDefault(record.id(), SuitPlace.NOWHERE), stark != null && stark.hiddenSuits().contains(record.id())
        )).toList();
        boolean implant = stark != null && stark.implant();
        UUID last = stark == null ? null : stark.lastSuit();
        ModNetwork.sendToPlayer(player, new SyncArmoryPacket(implant, last, stark == null ? Assistant.defaultName() : stark.assistant(), entries));
    }

    /** The suits their owner can still do something with. */
    public static List<ArmoryRecord> listed(ArmorySavedData data, UUID owner) {
        return data.owned(owner).stream().filter(record -> record.state() != ArmoryState.DESTROYED).toList();
    }

    public static void clear() {
        DIRTY.clear();
    }
}
