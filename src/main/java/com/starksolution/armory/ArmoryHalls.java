package com.starksolution.armory;

import com.starksolution.carousel.CarouselAssembly;
import com.starksolution.block.entity.CarouselBlockEntity;
import com.starksolution.block.SuitCase;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.recall.DeliveryManager;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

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

        data.hallChanged(GlobalPos.of(dim, pos.immutable()), rack, big(level, pos));
        machine(data, level, pos);
        LostPieces.inCase(level, pos, rack);
    }

    private static void machine(ArmorySavedData data, ServerLevel level, BlockPos pos) {
        CarouselBlockEntity carousel = CarouselAssembly.at(level, pos);
        data.hallMachine(GlobalPos.of(level.dimension(), pos.immutable()), carousel == null ? null : carousel.shape().origin(), carousel == null ? "" : carousel.name());
    }

    private static boolean big(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).getBlock() instanceof SuitCase suitCase && suitCase.big();
    }

    /** First tick of a case after its chunk loaded: the record decides, because the suit may have come or gone in the meantime. */
    public static void validate(ServerLevel level, BlockPos pos, SuitRack rack) {
        ArmorySavedData data = ArmorySavedData.get(level.getServer());
        ResourceKey<Level> dim = level.dimension();
        List<ArmoryRecord> here = new ArrayList<>();
        for (ArmoryRecord record : data.all()) {
            if (record.state() == ArmoryState.HALL && record.at(dim, pos) && record.hasSnapshot() && !DeliveryManager.isBusy(record.id())) {
                here.add(record);
            }
        }

        LostPieces.removeStale(level, rack);
        ArmoryRecord held = data.get(SuitIds.any(rack.stacks()));
        // Only a whole suit can be a leftover. Single pieces of a suit whose others are elsewhere really are here.
        if (held != null && rack.isComplete() != here.contains(held)) {
            rack.takeAll();
        }

        if (!rack.isEmpty()) {
            here.remove(held);
        } else if (!here.isEmpty()) {
            ArmoryRecord back = here.remove(0);
            NonNullList<ItemStack> pieces = back.copySnapshot();

            for (EquipmentSlot slot : SuitRack.SLOTS) {
                rack.set(slot, pieces.get(SuitRack.index(slot)));
            }

            back.setHall(dim, pos, pieces);
            data.changed(back);
        }

        data.hallChanged(GlobalPos.of(dim, pos), rack, big(level, pos));
        machine(data, level, pos);
        LostPieces.inCase(level, pos, rack);

        for (ArmoryRecord homeless : here) {
            homeless.setLoose(dim, pos);
            Homecoming.suit(level.getServer(), homeless, homeless.copySnapshot());
        }
    }

    /** The case disappeared without being broken (another mod, a deleted chunk): suits booked in it go elsewhere. */
    public static void checkMissing(ServerLevel level, GlobalPos at) {
        if (level.isLoaded(at.pos()) && !(level.getBlockState(at.pos()).getBlock() instanceof SuitCase)) {
            ArmorySavedData data = ArmorySavedData.get(level.getServer());
            data.hallGone(at);

            for (ArmoryRecord record : List.copyOf(data.all())) {
                if (record.state() == ArmoryState.HALL && record.at(at.dimension(), at.pos()) && record.hasSnapshot() && !DeliveryManager.isBusy(record.id())) {
                    record.setLoose(at.dimension(), at.pos());
                    record.forgetHome();
                    Homecoming.suit(level.getServer(), record, record.copySnapshot());
                }
            }
        }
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
