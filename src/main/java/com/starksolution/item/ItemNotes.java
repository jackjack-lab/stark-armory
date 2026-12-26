package com.starksolution.item;

import com.starksolution.StarkSolution;
import java.util.List;
import java.util.Set;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.ForgeRegistries;

/** One line for every item that says what it is for: under its name and on its page of the manual. */
public final class ItemNotes {
    /** Only older worlds still have them. */
    private static final Set<String> OLD = Set.of("gantry", "mech_case", "nano_housing", "carousel");

    private ItemNotes() {
    }

    /** Everything the manual has a page for; the suits have their own chapter. */
    public static List<Item> things() {
        return ForgeRegistries.ITEMS.getValues().stream().filter(ItemNotes::known).toList();
    }

    public static boolean known(Item item) {
        return ForgeRegistries.ITEMS.getKey(item).getNamespace().equals(StarkSolution.MOD_ID)
            && !(item instanceof SuitArmorItem)
            && !(item instanceof ForgeSpawnEggItem)
            && !OLD.contains(path(item));
    }

    public static String path(Item item) {
        return ForgeRegistries.ITEMS.getKey(item).getPath();
    }

    /** The key of its line; null for the items of others. */
    public static String key(ItemStack stack) {
        return ForgeRegistries.ITEMS.getKey(stack.getItem()).getNamespace().equals(StarkSolution.MOD_ID) ? "explain.starkarmory." + path(stack.getItem()) : null;
    }
}
