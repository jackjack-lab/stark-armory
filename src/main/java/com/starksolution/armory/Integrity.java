package com.starksolution.armory;

import com.starksolution.block.entity.SuitRack;
import java.util.function.Function;
import com.starksolution.suit.SuitIntegrity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** How whole the four pieces of a suit are, in one number: a byte each, percent, 255 when a piece is missing. */
public final class Integrity {
    private static final int MISSING = 0xFF;

    private Integrity() {
    }

    public static int of(Function<EquipmentSlot, ItemStack> pieces) {
        int packed = 0;
        for (int i = 0; i < SuitRack.SLOTS.length; i++) {
            ItemStack stack = pieces.apply(SuitRack.SLOTS[i]);
            packed |= (stack.isEmpty() ? MISSING : Math.round(SuitIntegrity.ratio(stack) * 100.0F)) << i * 8;
        }

        return packed;
    }

    /** Percent of one piece, from the head down; -1 when it is missing. */
    public static int piece(int packed, int index) {
        int value = packed >> index * 8 & 0xFF;
        return value == MISSING ? -1 : value;
    }
}
