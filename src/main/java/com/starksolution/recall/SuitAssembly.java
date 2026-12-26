package com.starksolution.recall;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public final class SuitAssembly {
    public static final String TAG_ASSEMBLY = "Assembly";
    public static final String TAG_LAUNCHED = "Launched";
    public static final String TAG_RETRACTING = "Retracting";

    private SuitAssembly() {
    }

    public static boolean isComplete(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null || !tag.contains("Assembly");
    }

    public static int mask(ItemStack stack, EquipmentSlot slot) {
        CompoundTag tag = stack.getTag();
        int full = SuitPiece.fullMask(slot);
        return tag != null && tag.contains("Assembly") ? tag.getInt("Assembly") & full : full;
    }

    public static int visibleMask(ItemStack stack, EquipmentSlot slot) {
        CompoundTag tag = stack.getTag();
        int launched = tag == null ? 0 : tag.getInt("Launched");
        return SuitPiece.withGloves(mask(stack, slot) & ~launched) & ~launched;
    }

    public static boolean has(ItemStack stack, EquipmentSlot slot, SuitPiece piece) {
        return (mask(stack, slot) & piece.bit()) != 0;
    }

    public static void clear(ItemStack stack) {
        stack.getOrCreateTag().putInt("Assembly", 0);
    }

    public static boolean attach(ItemStack stack, EquipmentSlot slot, SuitPiece piece) {
        int mask = mask(stack, slot) | piece.bit();
        if (mask == SuitPiece.fullMask(slot)) {
            markComplete(stack);
            return true;
        } else {
            stack.getOrCreateTag().putInt("Assembly", mask);
            return false;
        }
    }

    public static boolean detach(ItemStack stack, EquipmentSlot slot, SuitPiece piece) {
        int mask = mask(stack, slot) & ~piece.bit();
        stack.getOrCreateTag().putInt("Assembly", mask);
        return mask == 0;
    }

    public static void markComplete(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag != null) {
            tag.remove("Assembly");
            tag.remove("Launched");
            tag.remove("Retracting");
            if (tag.isEmpty()) {
                stack.setTag(null);
            }
        }
    }

    public static int retracting(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 0 : tag.getInt("Retracting");
    }

    public static void setRetracting(ItemStack stack, SuitPiece piece, boolean retracting) {
        CompoundTag tag = stack.getOrCreateTag();
        int mask = tag.getInt("Retracting");
        mask = retracting ? mask | piece.bit() : mask & ~piece.bit();
        if (mask == 0) {
            tag.remove("Retracting");
            if (tag.isEmpty()) {
                stack.setTag(null);
            }
        } else {
            tag.putInt("Retracting", mask);
        }
    }

    public static boolean isLaunched(ItemStack stack, SuitPiece piece) {
        CompoundTag tag = stack.getTag();
        return tag != null && (tag.getInt("Launched") & piece.bit()) != 0;
    }

    public static void setLaunched(ItemStack stack, SuitPiece piece, boolean launched) {
        CompoundTag tag = stack.getOrCreateTag();
        int mask = tag.getInt("Launched");
        mask = launched ? mask | piece.bit() : mask & ~piece.bit();
        if (mask == 0) {
            tag.remove("Launched");
            if (tag.isEmpty()) {
                stack.setTag(null);
            }
        } else {
            tag.putInt("Launched", mask);
        }
    }

    public static float fraction(ItemStack stack, EquipmentSlot slot) {
        return isComplete(stack) ? 1.0F : (float)Integer.bitCount(mask(stack, slot)) / Integer.bitCount(SuitPiece.fullMask(slot));
    }
}
