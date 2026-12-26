package com.starksolution.armory;

import com.starksolution.block.entity.SuitRack;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.recall.SuitAssembly;
import java.util.List;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class SuitIds {
    public static final String TAG_ID = "SuitId";

    private SuitIds() {
    }

    @Nullable
    public static UUID get(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.hasUUID("SuitId") ? tag.getUUID("SuitId") : null;
    }

    public static void stamp(ItemStack stack, UUID id) {
        stack.getOrCreateTag().putUUID("SuitId", id);
    }

    @Nullable
    public static UUID common(List<ItemStack> pieces) {
        if (pieces.size() < 4) {
            return null;
        }

        UUID id = null;

        for (ItemStack stack : pieces) {
            if (!(stack.getItem() instanceof SuitArmorItem)) {
                return null;
            }

            UUID piece = get(stack);
            if (piece == null || id != null && !id.equals(piece)) {
                return null;
            }

            id = piece;
        }

        return id;
    }

    @Nullable
    public static UUID any(List<ItemStack> pieces) {
        for (ItemStack stack : pieces) {
            UUID id = get(stack);
            if (id != null) {
                return id;
            }
        }

        return null;
    }

    @Nullable
    public static UUID wornWhole(LivingEntity entity) {
        UUID id = null;

        for (EquipmentSlot slot : SuitRack.SLOTS) {
            ItemStack stack = entity.getItemBySlot(slot);
            UUID piece = get(stack);
            if (piece == null || !SuitAssembly.isComplete(stack) || id != null && !id.equals(piece)) {
                return null;
            }

            id = piece;
        }

        return id;
    }

    public static boolean wearsAny(LivingEntity entity, UUID id) {
        for (EquipmentSlot slot : SuitRack.SLOTS) {
            if (id.equals(get(entity.getItemBySlot(slot)))) {
                return true;
            }
        }

        return false;
    }
}
