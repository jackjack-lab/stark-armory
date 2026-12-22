package com.starkarmory.armory;

import com.starkarmory.block.entity.SuitRack;
import com.starkarmory.recall.DeliveryManager;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class ArmoryHalls {
    private ArmoryHalls() {
    }

    public static void rackChanged(ServerLevel level, BlockPos pos, SuitRack rack) {
        ArmorySavedData data = ArmorySavedData.get(level.getServer());
        ResourceKey<Level> dim = level.dimension();
        UUID shown = rack.isComplete() ? SuitIds.common(rack.stacks()) : null;
        ArmoryRecord record = data.get(shown);
        if (record != null && !DeliveryManager.isBusy(record.id())) {
            record.setHall(dim, pos, rack.stacks());
            data.changed(record);
        }

        for (ArmoryRecord other : data.all()) {
            if (other.state() == ArmoryState.HALL && other.at(dim, pos) && !other.id().equals(shown) && !DeliveryManager.isBusy(other.id())) {
                other.setLoose(dim, pos);
                data.changed(other);
            }
        }
    }

    public static void validate(ServerLevel level, BlockPos pos, SuitRack rack) {
        ArmorySavedData data = ArmorySavedData.get(level.getServer());
        ResourceKey<Level> dim = level.dimension();
        ArmoryRecord returned = returnedTo(data, dim, pos);
        ArmoryRecord held = data.get(SuitIds.any(rack.stacks()));
        if (held != null && (held.state() != ArmoryState.HALL || !held.at(dim, pos))) {
            rack.takeAll();
        }

        if (rack.isEmpty() && returned != null) {
            NonNullList<ItemStack> pieces = returned.copySnapshot();

            for (EquipmentSlot slot : SuitRack.SLOTS) {
                rack.set(slot, pieces.get(SuitRack.index(slot)));
            }
        }
    }

    @Nullable
    private static ArmoryRecord returnedTo(ArmorySavedData data, ResourceKey<Level> dim, BlockPos pos) {
        for (ArmoryRecord record : data.all()) {
            if (record.state() == ArmoryState.HALL && record.at(dim, pos) && record.hasSnapshot() && !DeliveryManager.isBusy(record.id())) {
                return record;
            }
        }

        return null;
    }

    public static void refresh(ServerLevel level, BlockPos pos, SuitRack rack) {
        UUID id = rack.isComplete() ? SuitIds.common(rack.stacks()) : null;
        if (id != null) {
            ArmorySavedData data = ArmorySavedData.get(level.getServer());
            ArmoryRecord record = data.get(id);
            if (record != null && record.state() == ArmoryState.HALL && record.at(level.dimension(), pos)) {
                if (record.updateEnergy(rack.get(EquipmentSlot.CHEST))) {
                    record.takeSnapshot(rack.stacks());
                    data.changed(record);
                }
            }
        }
    }
}
