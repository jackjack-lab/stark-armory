package com.starksolution.research;

import org.jetbrains.annotations.Nullable;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;

public final class Materials {
    private Materials() {
    }

    public static boolean has(List<ItemStack> stacks, List<MaterialCost> costs) {
        return allocate(stacks, costs) != null;
    }

    public static int available(List<ItemStack> stacks, MaterialCost cost) {
        int total = 0;

        for (ItemStack stack : stacks) {
            if (cost.ingredient().test(stack)) {
                total += stack.getCount();
            }
        }

        return total;
    }

    public static boolean consume(IItemHandler handler, int from, int to, List<MaterialCost> costs) {
        List<ItemStack> stacks = new ArrayList<>(to - from);

        for (int i = from; i < to; i++) {
            stacks.add(handler.getStackInSlot(i));
        }

        int[] taken = allocate(stacks, costs);
        if (taken == null) {
            return false;
        }

        for (int i = 0; i < taken.length; i++) {
            if (taken[i] > 0) {
                handler.extractItem(from + i, taken[i], false);
            }
        }

        return true;
    }

    /** What there is not enough of, with how many more. */
    public static Component missing(List<ItemStack> stacks, List<MaterialCost> costs) {
        MutableComponent text = Component.empty();
        boolean first = true;
        for (MaterialCost cost : costs) {
            int left = cost.count() - available(stacks, cost);
            if (left > 0) {
                text.append(first ? "" : ", ").append(left + " \u00d7 ").append(cost.display(0L).getHoverName());
                first = false;
            }
        }

        return text;
    }

    /** How many to take from each stack, or null if they are not enough. */
    @Nullable
    public static int[] allocate(List<ItemStack> stacks, List<MaterialCost> costs) {
        int[] taken = new int[stacks.size()];

        for (MaterialCost cost : costs) {
            int needed = cost.count();

            for (int i = 0; i < stacks.size() && needed > 0; i++) {
                ItemStack stack = stacks.get(i);
                int left = stack.getCount() - taken[i];
                if (left > 0 && cost.ingredient().test(stack)) {
                    int used = Math.min(needed, left);
                    taken[i] += used;
                    needed -= used;
                }
            }

            if (needed > 0) {
                return null;
            }
        }

        return taken;
    }
}
