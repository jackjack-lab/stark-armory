package com.starksolution.registry;

import com.starksolution.StarkSolution;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public final class ModTags {
    private ModTags() {
    }

    public static final class Blocks {
        public static final TagKey<Block> ORES_TITANIUM = forge("ores/titanium");
        public static final TagKey<Block> ORES_PALLADIUM = forge("ores/palladium");
        public static final TagKey<Block> STORAGE_TITANIUM = forge("storage_blocks/titanium");
        public static final TagKey<Block> STORAGE_PALLADIUM = forge("storage_blocks/palladium");

        private Blocks() {
        }

        private static TagKey<Block> forge(String path) {
            return BlockTags.create(ResourceLocation.fromNamespaceAndPath("forge", path));
        }
    }

    public static final class Items {
        public static final TagKey<Item> INGOTS_TITANIUM = forge("ingots/titanium");
        public static final TagKey<Item> INGOTS_PALLADIUM = forge("ingots/palladium");
        public static final TagKey<Item> RAW_TITANIUM = forge("raw_materials/titanium");
        public static final TagKey<Item> RAW_PALLADIUM = forge("raw_materials/palladium");
        public static final TagKey<Item> ORES_TITANIUM = forge("ores/titanium");
        public static final TagKey<Item> ORES_PALLADIUM = forge("ores/palladium");
        public static final TagKey<Item> STORAGE_TITANIUM = forge("storage_blocks/titanium");
        public static final TagKey<Item> STORAGE_PALLADIUM = forge("storage_blocks/palladium");
        public static final TagKey<Item> SUIT_PIECES = ItemTags.create(StarkSolution.id("suit_pieces"));
        public static final TagKey<Item> REPAIR_MATERIALS = ItemTags.create(StarkSolution.id("repair_materials"));

        private Items() {
        }

        private static TagKey<Item> forge(String path) {
            return ItemTags.create(ResourceLocation.fromNamespaceAndPath("forge", path));
        }
    }
}
