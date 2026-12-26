package com.starksolution.armory;

import com.starksolution.energy.SuitEnergy;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.recall.DeliveryManager;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;

public final class ArmoryTracker {
    private static final int INTERVAL = 10;
    private static final int TRACK_INTERVAL = 40;

    private ArmoryTracker() {
    }

    public static void tick(ServerPlayer player, StarkPlayerData stark) {
        if (player.tickCount % 10 == 0) {
            ArmorySavedData data = ArmorySavedData.get(player.server);
            UUID worn = SuitIds.wornWhole(player);
            ArmoryRecord record = data.get(worn);
            if (record != null && !DeliveryManager.isBusy(record.id())) {
                boolean changed = false;
                if (record.state() != ArmoryState.WORN || !record.heldBy(player.getUUID())) {
                    record.setWorn(player.getUUID(), player.level().dimension(), player.blockPosition());
                    changed = true;
                } else if (player.tickCount % 40 == 0) {
                    changed = record.track(player.level().dimension(), player.blockPosition());
                    changed |= record.updateEnergy(SuitEnergy.ratio(player));
                    changed |= record.updateIntegrity(Integrity.of(player::getItemBySlot));
                }

                if (changed) {
                    data.changed(record);
                }

                if (record.owner().equals(player.getUUID()) && !record.id().equals(stark.lastSuit())) {
                    stark.setLastSuit(record.id());
                    ArmorySync.markDirty(player.getUUID());
                }
            }

            for (ArmoryRecord other : data.all()) {
                if (other.state() == ArmoryState.WORN && other.heldBy(player.getUUID()) && !other.id().equals(worn) && !DeliveryManager.isBusy(other.id())) {
                    other.setLoose(player.level().dimension(), player.blockPosition());
                    data.changed(other);
                }
            }
        }
    }
}
