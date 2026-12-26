package com.starksolution.datagen;

import com.starksolution.block.HallOfArmorBlock;
import com.starksolution.registry.ModBlocks;
import com.starksolution.registry.ModItems;
import java.util.Set;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlockLoot extends BlockLootSubProvider {
    public ModBlockLoot() {
        super(Set.of(), FeatureFlags.REGISTRY.allFlags());
    }

    @Override
    protected void generate() {
        this.add(ModBlocks.TITANIUM_ORE.get(), blockx -> this.createOreDrop(blockx, ModItems.RAW_TITANIUM.get()));
        this.add(ModBlocks.DEEPSLATE_TITANIUM_ORE.get(), blockx -> this.createOreDrop(blockx, ModItems.RAW_TITANIUM.get()));
        this.add(ModBlocks.DEEPSLATE_PALLADIUM_ORE.get(), blockx -> this.createOreDrop(blockx, ModItems.RAW_PALLADIUM.get()));
        this.add(ModBlocks.HALL_OF_ARMOR.get(), blockx -> this.createSinglePropConditionTable(blockx, HallOfArmorBlock.HALF, DoubleBlockHalf.LOWER));

        for (Block block : new Block[]{
            ModBlocks.TITANIUM_BLOCK.get(),
            ModBlocks.PALLADIUM_BLOCK.get(),
            ModBlocks.STARK_WORKBENCH.get(),
            ModBlocks.CRUDE_WORKBENCH.get(),
            ModBlocks.ARC_REACTOR.get(),
            ModBlocks.REPAIR_STATION.get(),
            ModBlocks.ENERGY_REPEATER.get(),
            ModBlocks.PROTOTYPE_BENCH.get(),
            ModBlocks.GANTRY.get(),
            ModBlocks.CRUDE_FRAME.get(),
            ModBlocks.DRESSING_PLATFORM.get(),
            ModBlocks.MECH_CASE.get(),
            ModBlocks.CAROUSEL.get(),
            ModBlocks.CAROUSEL_MODULE.get(),
            ModBlocks.CAROUSEL_POST.get(),
            ModBlocks.HOLO_TABLE.get(),
            ModBlocks.ACHERON_PLATING.get(),
            ModBlocks.ACHERON_LAMP.get(),
            ModBlocks.ACHERON_VALVE.get(),
            ModBlocks.ACHERON_DARK_PLATING.get(),
            ModBlocks.ACHERON_PLATING_STAIRS.get(),
            ModBlocks.ACHERON_DARK_STAIRS.get(),
            ModBlocks.ACHERON_BEAM.get(),
            ModBlocks.ACHERON_PANEL.get(),
            ModBlocks.ACHERON_GRATE.get(),
            ModBlocks.ACHERON_SHUTTER.get(),
            ModBlocks.ACHERON_PIPE.get(),
            ModBlocks.ACHERON_CABLE.get(),
            ModBlocks.ACHERON_GLASS.get(),
            ModBlocks.ACHERON_CRATE.get(),
            ModBlocks.ACHERON_SCREEN.get(),
            ModBlocks.ACHERON_DOOR.get(),
            ModBlocks.ACHERON_LASER.get(),
            ModBlocks.ACHERON_SWITCH.get(),
            ModBlocks.ACHERON_ENGINE.get(),
            ModBlocks.ACHERON_MEMBRANE.get(),
            ModBlocks.ACHERON_VAULT.get(),
            ModBlocks.ACHERON_VAULT_DOOR.get(),
            ModBlocks.trophy(com.starksolution.acheron.AcheronKind.SMELTER),
            ModBlocks.trophy(com.starksolution.acheron.AcheronKind.CASTELLAN),
            ModBlocks.trophy(com.starksolution.acheron.AcheronKind.FLOCK),
            ModBlocks.trophy(com.starksolution.acheron.AcheronKind.AUDITOR),
            ModBlocks.ASSISTANT_CORE.get()
        }) {
            this.dropSelf(block);
        }

        this.add(ModBlocks.ACHERON_PLATING_SLAB.get(), this::createSlabItemTable);
        this.add(ModBlocks.ACHERON_DARK_SLAB.get(), this::createSlabItemTable);
        this.dropOther(ModBlocks.OLD_CAROUSEL.get(), ModBlocks.CAROUSEL.get());
        this.dropOther(ModBlocks.CAROUSEL_CORE.get(), ModBlocks.CAROUSEL_MODULE.get());
        this.dropOther(ModBlocks.CAROUSEL_SEAT.get(), ModBlocks.CAROUSEL_MODULE.get());
    }

    @Override
    protected Iterable<Block> getKnownBlocks() {
        return ModBlocks.BLOCKS.getEntries().stream().map(RegistryObject::get).map(Block.class::cast)::iterator;
    }
}
