package com.starksolution.datagen;

import com.starksolution.registry.ModBlocks;
import com.starksolution.registry.ModItems;
import com.starksolution.registry.ModTags;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.ItemTagsProvider;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider.IntrinsicTagAppender;
import net.minecraft.data.tags.TagsProvider.TagLookup;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.data.BlockTagsProvider;
import net.minecraftforge.common.data.ExistingFileHelper;

public final class ModTagProviders {
    private ModTagProviders() {
    }

    public static final class Blocks extends BlockTagsProvider {
        public Blocks(PackOutput output, CompletableFuture<Provider> lookup, ExistingFileHelper files) {
            super(output, lookup, "starkarmory", files);
        }

        @Override
        protected void addTags(Provider provider) {
            Block titaniumOre = ModBlocks.TITANIUM_ORE.get();
            Block deepslateTitaniumOre = ModBlocks.DEEPSLATE_TITANIUM_ORE.get();
            Block palladiumOre = ModBlocks.DEEPSLATE_PALLADIUM_ORE.get();
            this.tag(BlockTags.MINEABLE_WITH_PICKAXE)
                .add(
                    titaniumOre,
                    deepslateTitaniumOre,
                    palladiumOre,
                    ModBlocks.TITANIUM_BLOCK.get(),
                    ModBlocks.PALLADIUM_BLOCK.get(),
                    ModBlocks.STARK_WORKBENCH.get(),
                    ModBlocks.ARC_REACTOR.get(),
                    ModBlocks.ENERGY_REPEATER.get(),
                    ModBlocks.PROTOTYPE_BENCH.get(),
                    ModBlocks.HALL_OF_ARMOR.get(),
                    ModBlocks.MECH_CASE.get(),
                    ModBlocks.CAROUSEL.get(),
                    ModBlocks.OLD_CAROUSEL.get(),
                    ModBlocks.CAROUSEL_MODULE.get(),
                    ModBlocks.CAROUSEL_POST.get(),
                    ModBlocks.CAROUSEL_CORE.get(),
                    ModBlocks.CAROUSEL_SEAT.get(),
                    ModBlocks.HOLO_TABLE.get(),
                    ModBlocks.REPAIR_STATION.get(),
                    ModBlocks.GANTRY.get(),
                    ModBlocks.CRUDE_FRAME.get(),
                    ModBlocks.DRESSING_PLATFORM.get(),
                    ModBlocks.ASSISTANT_CORE.get()
                );
            this.tag(BlockTags.MINEABLE_WITH_AXE).add(ModBlocks.CRUDE_WORKBENCH.get());
            this.tag(BlockTags.NEEDS_IRON_TOOL)
                .add(titaniumOre, deepslateTitaniumOre, palladiumOre, ModBlocks.TITANIUM_BLOCK.get(), ModBlocks.PALLADIUM_BLOCK.get());
            this.tag(ModTags.Blocks.ORES_TITANIUM).add(titaniumOre, deepslateTitaniumOre);
            this.tag(ModTags.Blocks.ORES_PALLADIUM).add(palladiumOre);
            this.tag(Tags.Blocks.ORES).addTags(ModTags.Blocks.ORES_TITANIUM, ModTags.Blocks.ORES_PALLADIUM);
            this.tag(Tags.Blocks.ORES_IN_GROUND_STONE).add(titaniumOre);
            this.tag(Tags.Blocks.ORES_IN_GROUND_DEEPSLATE).add(deepslateTitaniumOre, palladiumOre);
            this.tag(ModTags.Blocks.STORAGE_TITANIUM).add(ModBlocks.TITANIUM_BLOCK.get());
            this.tag(ModTags.Blocks.STORAGE_PALLADIUM).add(ModBlocks.PALLADIUM_BLOCK.get());
            this.tag(Tags.Blocks.STORAGE_BLOCKS).addTags(ModTags.Blocks.STORAGE_TITANIUM, ModTags.Blocks.STORAGE_PALLADIUM);
        }
    }

    public static final class Items extends ItemTagsProvider {
        public Items(PackOutput output, CompletableFuture<Provider> lookup, CompletableFuture<TagLookup<Block>> blockTags, ExistingFileHelper files) {
            super(output, lookup, blockTags, "starkarmory", files);
        }

        @Override
        protected void addTags(Provider provider) {
            this.copy(ModTags.Blocks.ORES_TITANIUM, ModTags.Items.ORES_TITANIUM);
            this.copy(ModTags.Blocks.ORES_PALLADIUM, ModTags.Items.ORES_PALLADIUM);
            this.copy(Tags.Blocks.ORES, Tags.Items.ORES);
            this.copy(Tags.Blocks.ORES_IN_GROUND_STONE, Tags.Items.ORES_IN_GROUND_STONE);
            this.copy(Tags.Blocks.ORES_IN_GROUND_DEEPSLATE, Tags.Items.ORES_IN_GROUND_DEEPSLATE);
            this.copy(ModTags.Blocks.STORAGE_TITANIUM, ModTags.Items.STORAGE_TITANIUM);
            this.copy(ModTags.Blocks.STORAGE_PALLADIUM, ModTags.Items.STORAGE_PALLADIUM);
            this.copy(Tags.Blocks.STORAGE_BLOCKS, Tags.Items.STORAGE_BLOCKS);
            this.tag(ModTags.Items.INGOTS_TITANIUM).add(ModItems.TITANIUM_INGOT.get());
            this.tag(ModTags.Items.INGOTS_PALLADIUM).add(ModItems.PALLADIUM_INGOT.get());
            this.tag(Tags.Items.INGOTS).addTags(ModTags.Items.INGOTS_TITANIUM, ModTags.Items.INGOTS_PALLADIUM);
            this.tag(ModTags.Items.RAW_TITANIUM).add(ModItems.RAW_TITANIUM.get());
            this.tag(ModTags.Items.RAW_PALLADIUM).add(ModItems.RAW_PALLADIUM.get());
            this.tag(Tags.Items.RAW_MATERIALS).addTags(ModTags.Items.RAW_TITANIUM, ModTags.Items.RAW_PALLADIUM);
            IntrinsicTagAppender<Item> pieces = this.tag(ModTags.Items.SUIT_PIECES);
            ModItems.suitPieces().values().forEach(map -> map.values().forEach(piece -> pieces.add(piece.get())));
            this.tag(ModTags.Items.REPAIR_MATERIALS)
                .add(ModItems.NANITES.get(), ModItems.ALLOY_PLATE.get())
                .addTags(ModTags.Items.INGOTS_TITANIUM, Tags.Items.INGOTS_IRON);
        }
    }
}
