package com.starksolution.suit;

import com.starksolution.item.SuitArmorItem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

public final class SuitIntegrity {
    public static final String TAG = "Integrity";
    public static final String DAMAGED_TAG = "Damaged";

    private SuitIntegrity() {
    }

    public static int max(ItemStack stack) {
        return stack.getItem() instanceof SuitArmorItem item ? item.definition().stats().integrity() : 0;
    }

    public static int get(ItemStack stack) {
        if (isDamaged(stack)) {
            return 0;
        }

        int max = max(stack);
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains("Integrity") ? Math.min(tag.getInt("Integrity"), max) : max;
    }

    public static int stored(ItemStack stack) {
        int max = max(stack);
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains("Integrity") ? Math.min(tag.getInt("Integrity"), max) : max;
    }

    public static void set(ItemStack stack, int value) {
        stack.getOrCreateTag().putInt("Integrity", Math.max(0, Math.min(value, max(stack))));
    }

    public static float ratio(ItemStack stack) {
        int max = max(stack);
        return max == 0 ? 0.0F : (float)get(stack) / max;
    }

    public static boolean isDamaged(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean("Damaged");
    }

    public static void setDamaged(ItemStack stack, boolean damaged) {
        CompoundTag tag = stack.getOrCreateTag();
        if (damaged) {
            tag.putBoolean("Damaged", true);
            tag.putInt("Integrity", 0);
        } else {
            tag.remove("Damaged");
        }
    }
}
