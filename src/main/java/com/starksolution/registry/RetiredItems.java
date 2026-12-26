package com.starksolution.registry;

import com.starksolution.suit.ModSuits;
import com.starksolution.suit.SuitDefinition;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.MissingMappingsEvent;
import org.jetbrains.annotations.Nullable;

/** Items of suits that are no longer part of the mod: in older worlds they become those of the suit that took their place. */
@EventBusSubscriber(modid = "starkarmory")
public final class RetiredItems {
    private RetiredItems() {
    }

    @SubscribeEvent
    public static void onMissing(MissingMappingsEvent event) {
        for (MissingMappingsEvent.Mapping<Item> mapping : event.getMappings(ForgeRegistries.Keys.ITEMS, "starkarmory")) {
            Item now = now(mapping.getKey().getPath());
            if (now != null) {
                mapping.remap(now);
            }
        }
    }

    /** What the item with this name is today; null if it never was a piece of a suit that is gone. */
    @Nullable
    public static Item now(String path) {
        int end = path.lastIndexOf('_');
        String old = end < 0 ? path : path.substring(0, end);
        SuitDefinition suit = ModSuits.current(old).equals(old) ? null : ModSuits.byId(old);
        if (suit != null) {
            for (ArmorItem.Type type : ArmorItem.Type.values()) {
                if (type.getName().equals(path.substring(end + 1))) {
                    return ModItems.piece(suit, type);
                }
            }
        }

        return null;
    }
}
