package com.starksolution.recall;

import com.starksolution.armory.ArmorySync;
import com.starksolution.data.StarkPlayerData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public final class RecallImplant {
    private RecallImplant() {
    }

    public static boolean has(Player player) {
        return StarkPlayerData.get(player).map(StarkPlayerData::implant).orElse(false);
    }

    public static boolean set(ServerPlayer player, boolean installed) {
        StarkPlayerData data = StarkPlayerData.get(player).orElse(null);
        if (data != null && data.implant() != installed) {
            data.setImplant(installed);
            ArmorySync.markDirty(player.getUUID());
            return true;
        } else {
            return false;
        }
    }
}
