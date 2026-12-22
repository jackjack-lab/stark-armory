package com.starkarmory.energy;

import com.starkarmory.config.CommonConfig;
import com.starkarmory.item.SuitArmorItem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public final class SuitEnergy {
    public static final String TAG = "Energy";

    private SuitEnergy() {
    }

    public static ItemStack reactor(LivingEntity entity) {
        ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        return chest.getItem() instanceof SuitArmorItem ? chest : ItemStack.EMPTY;
    }

    /** Small battery inside every piece, used only while there is no chest to feed it. */
    public static int reserveCapacity() {
        return CommonConfig.PIECE_RESERVE.get();
    }

    public static int reserve(ItemStack stack) {
        if (!(stack.getItem() instanceof SuitArmorItem)) {
            return 0;
        }

        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains("Reserve") ? Math.min(tag.getInt("Reserve"), reserveCapacity()) : reserveCapacity();
    }

    public static void setReserve(ItemStack stack, int value) {
        if (value >= reserveCapacity()) {
            stack.removeTagKey("Reserve");
        } else {
            stack.getOrCreateTag().putInt("Reserve", Math.max(0, value));
        }
    }

    public static int capacity(ItemStack stack) {
        return stack.getItem() instanceof SuitArmorItem item ? item.definition().stats().energyCapacity() : 0;
    }

    public static int get(ItemStack stack) {
        int capacity = capacity(stack);
        if (capacity == 0) {
            return 0;
        }

        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains("Energy") ? Math.min(tag.getInt("Energy"), capacity) : capacity;
    }

    public static void set(ItemStack stack, int value) {
        if (stack.getItem() instanceof SuitArmorItem) {
            stack.getOrCreateTag().putInt("Energy", Math.max(0, Math.min(value, capacity(stack))));
        }
    }

    public static float ratio(ItemStack stack) {
        int capacity = capacity(stack);
        return capacity == 0 ? 0.0F : (float)get(stack) / capacity;
    }

    public static int extract(ItemStack stack, int amount, boolean simulate) {
        int stored = get(stack);
        int removed = Math.min(stored, Math.max(0, amount));
        if (!simulate && removed > 0) {
            set(stack, stored - removed);
        }

        return removed;
    }

    public static int receive(ItemStack stack, int amount, boolean simulate) {
        int stored = get(stack);
        int added = Math.min(capacity(stack) - stored, Math.max(0, amount));
        if (!simulate && added > 0) {
            set(stack, stored + added);
        }

        return added;
    }
}
