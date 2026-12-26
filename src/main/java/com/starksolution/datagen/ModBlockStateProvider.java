package com.starksolution.datagen;

import net.minecraftforge.client.model.generators.ConfiguredModel;
import com.starksolution.block.ArcReactorBlock;
import com.starksolution.block.HallOfArmorBlock;
import com.starksolution.block.ReactorTier;
import com.starksolution.registry.ModBlocks;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.data.PackOutput;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraftforge.client.model.generators.BlockStateProvider;
import net.minecraftforge.client.model.generators.ModelFile;
import net.minecraftforge.client.model.generators.MultiPartBlockStateBuilder;
import net.minecraftforge.common.data.ExistingFileHelper;

public final class ModBlockStateProvider extends BlockStateProvider {
    public ModBlockStateProvider(PackOutput output, ExistingFileHelper files) {
        super(output, "starkarmory", files);
    }

    @Override
    protected void registerStatesAndModels() {
        this.ore(ModBlocks.TITANIUM_ORE.get(), "titanium_ore", "block/stone", "titanium_ore_overlay");
        this.ore(ModBlocks.DEEPSLATE_TITANIUM_ORE.get(), "deepslate_titanium_ore", "block/deepslate", "titanium_ore_overlay");
        this.ore(ModBlocks.DEEPSLATE_PALLADIUM_ORE.get(), "deepslate_palladium_ore", "block/deepslate", "palladium_ore_overlay");
        this.simpleBlock(ModBlocks.TITANIUM_BLOCK.get());
        this.simpleBlock(ModBlocks.PALLADIUM_BLOCK.get());
        this.horizontalBlock(ModBlocks.STARK_WORKBENCH.get(), this.existing("stark_workbench"));
        this.horizontalBlock(ModBlocks.REPAIR_STATION.get(), this.existing("repair_station"));
        this.horizontalBlock(ModBlocks.GANTRY.get(), this.existing("gantry"));
        this.horizontalBlock(ModBlocks.CRUDE_FRAME.get(), this.existing("crude_frame"));
        this.horizontalBlock(
            ModBlocks.CRUDE_WORKBENCH.get(), this.orientable("crude_workbench", "crude_workbench_top", "crude_workbench_front", "crude_workbench_side")
        );
        this.horizontalBlock(ModBlocks.ASSISTANT_CORE.get(), this.orientable("jarvis_core", "jarvis_core_top", "jarvis_core_front", "jarvis_core_side"));
        ModelFile panel = this.models().cubeAll("arc_reactor_panel", this.modLoc("block/arc_reactor_panel"));
        this.getVariantBuilder(ModBlocks.ARC_REACTOR.get())
            .forAllStatesExcept(
                state -> {
                    ReactorTier tier = state.getValue(ArcReactorBlock.TIER);
                    String name = tier == ReactorTier.PALLADIUM ? "arc_reactor" : "arc_reactor_" + tier.getSerializedName();
                    ModelFile single = this.models().cubeAll(name, this.modLoc("block/arc_reactor_" + tier.getSerializedName()));
                    return ConfiguredModel.builder().modelFile(state.getValue(ArcReactorBlock.FORMED) ? panel : single).build();
                },
                ArcReactorBlock.FACING
            );
        this.hallOfArmor(ModBlocks.HALL_OF_ARMOR.get());
    }

    private ModelFile existing(String name) {
        return this.models().getExistingFile(this.modLoc("block/" + name));
    }

    private ModelFile orientable(String name, String top, String front, String side) {
        return this.models().orientable(name, this.modLoc("block/" + side), this.modLoc("block/" + front), this.modLoc("block/" + top));
    }

    private void ore(Block block, String name, String base, String overlay) {
        ModelFile model = this.models()
            .withExistingParent(name, this.modLoc("block/ore_overlay"))
            .texture("base", this.mcLoc(base))
            .texture("overlay", this.modLoc("block/" + overlay));
        this.simpleBlock(block, model);
    }

    private void hallOfArmor(Block block) {
        MultiPartBlockStateBuilder builder = this.getMultipartBuilder(block);

        for (DoubleBlockHalf half : DoubleBlockHalf.values()) {
            String name = "hall_of_armor_" + half.getSerializedName();

            for (Direction facing : Plane.HORIZONTAL) {
                int rotation = ((int)facing.toYRot() + 180) % 360;
                builder.part()
                    .modelFile(this.existing(name))
                    .rotationY(rotation)
                    .addModel()
                    .condition(HallOfArmorBlock.FACING, facing)
                    .condition(HallOfArmorBlock.HALF, half)
                    .end();
                builder.part()
                    .modelFile(this.existing(name + "_left"))
                    .rotationY(rotation)
                    .addModel()
                    .condition(HallOfArmorBlock.FACING, facing)
                    .condition(HallOfArmorBlock.HALF, half)
                    .condition(HallOfArmorBlock.LEFT, false)
                    .end();
                builder.part()
                    .modelFile(this.existing(name + "_right"))
                    .rotationY(rotation)
                    .addModel()
                    .condition(HallOfArmorBlock.FACING, facing)
                    .condition(HallOfArmorBlock.HALF, half)
                    .condition(HallOfArmorBlock.RIGHT, false)
                    .end();
            }
        }
    }
}
