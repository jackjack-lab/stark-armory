package com.starksolution.acheron.base;

import com.starksolution.registry.ModBlocks;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.StairsShape;

/** The blocks of a base: the metal is always the same, the stone and the copper follow the land. */
public record BasePalette(
    BaseLook look, BlockState field, BlockState dark, BlockState plinth, BlockState trim, BlockState floor, BlockState footing, BlockState roof, Block roofStairs, Block roofSlab
) {
    public static BasePalette of(BaseLook look) {
        BlockState field = ModBlocks.ACHERON_PLATING.get().defaultBlockState();
        BlockState dark = ModBlocks.ACHERON_DARK_PLATING.get().defaultBlockState();
        Block stairs = ModBlocks.ACHERON_DARK_STAIRS.get();
        Block slab = ModBlocks.ACHERON_DARK_SLAB.get();
        return switch (look) {
            case PLAIN -> new BasePalette(look, field, dark, state(Blocks.POLISHED_DEEPSLATE), state(Blocks.WAXED_OXIDIZED_CUT_COPPER), state(Blocks.DEEPSLATE_TILES), state(Blocks.DEEPSLATE_BRICKS), dark, stairs, slab);
            case SAND -> new BasePalette(
                look, field, dark, state(Blocks.CUT_SANDSTONE), state(Blocks.WAXED_EXPOSED_CUT_COPPER), state(Blocks.SMOOTH_SANDSTONE), state(Blocks.SANDSTONE),
                state(Blocks.WAXED_EXPOSED_CUT_COPPER), Blocks.WAXED_EXPOSED_CUT_COPPER_STAIRS, Blocks.WAXED_EXPOSED_CUT_COPPER_SLAB
            );
            case SNOW -> new BasePalette(look, field, dark, state(Blocks.POLISHED_DIORITE), state(Blocks.WAXED_OXIDIZED_CUT_COPPER), state(Blocks.POLISHED_DEEPSLATE), state(Blocks.STONE_BRICKS), dark, stairs, slab);
            case SEA -> new BasePalette(look, field, dark, state(Blocks.PRISMARINE_BRICKS), state(Blocks.WAXED_OXIDIZED_CUT_COPPER), state(Blocks.DEEPSLATE_TILES), state(Blocks.DARK_PRISMARINE), dark, stairs, slab);
            case MOSS -> new BasePalette(
                look, field, dark, state(Blocks.MOSSY_STONE_BRICKS), state(Blocks.WAXED_WEATHERED_CUT_COPPER), state(Blocks.DEEPSLATE_BRICKS), state(Blocks.MOSSY_COBBLESTONE),
                state(Blocks.WAXED_WEATHERED_CUT_COPPER), Blocks.WAXED_WEATHERED_CUT_COPPER_STAIRS, Blocks.WAXED_WEATHERED_CUT_COPPER_SLAB
            );
        };
    }

    private static BlockState state(Block block) {
        return block.defaultBlockState();
    }

    /** For each block of this palette those that take its place here and there; the first ones come more than once. Stairs and slabs keep their shape. */
    public Map<Block, Block[]> mixes() {
        Map<Block, Block[]> mixes = new HashMap<>();
        Block plating = ModBlocks.ACHERON_PLATING.get();
        Block dark = ModBlocks.ACHERON_DARK_PLATING.get();
        mixes.put(plating, new Block[]{plating, plating, plating, Blocks.DEEPSLATE_TILES, Blocks.DEEPSLATE_TILES, Blocks.POLISHED_DEEPSLATE, Blocks.POLISHED_DEEPSLATE, Blocks.CRACKED_DEEPSLATE_TILES, dark});
        mixes.put(dark, new Block[]{dark, dark, dark, dark, Blocks.POLISHED_BLACKSTONE, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS});
        mixes.put(ModBlocks.ACHERON_PLATING_STAIRS.get(), new Block[]{ModBlocks.ACHERON_PLATING_STAIRS.get(), ModBlocks.ACHERON_PLATING_STAIRS.get(), Blocks.DEEPSLATE_TILE_STAIRS, Blocks.POLISHED_DEEPSLATE_STAIRS});
        mixes.put(ModBlocks.ACHERON_PLATING_SLAB.get(), new Block[]{ModBlocks.ACHERON_PLATING_SLAB.get(), ModBlocks.ACHERON_PLATING_SLAB.get(), Blocks.DEEPSLATE_TILE_SLAB, Blocks.POLISHED_DEEPSLATE_SLAB});
        mixes.put(ModBlocks.ACHERON_DARK_STAIRS.get(), new Block[]{ModBlocks.ACHERON_DARK_STAIRS.get(), ModBlocks.ACHERON_DARK_STAIRS.get(), Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Blocks.POLISHED_BLACKSTONE_STAIRS});
        mixes.put(ModBlocks.ACHERON_DARK_SLAB.get(), new Block[]{ModBlocks.ACHERON_DARK_SLAB.get(), ModBlocks.ACHERON_DARK_SLAB.get(), Blocks.POLISHED_BLACKSTONE_BRICK_SLAB, Blocks.POLISHED_BLACKSTONE_SLAB});
        Block oxidized = Blocks.WAXED_OXIDIZED_CUT_COPPER;
        Block weathered = Blocks.WAXED_WEATHERED_CUT_COPPER;
        Block exposed = Blocks.WAXED_EXPOSED_CUT_COPPER;
        switch (this.look) {
            case PLAIN -> {
                mixes.put(Blocks.POLISHED_DEEPSLATE, new Block[]{Blocks.POLISHED_DEEPSLATE, Blocks.POLISHED_DEEPSLATE, Blocks.DEEPSLATE_BRICKS, Blocks.DEEPSLATE_BRICKS, Blocks.CRACKED_DEEPSLATE_BRICKS, Blocks.COBBLED_DEEPSLATE});
                mixes.put(Blocks.DEEPSLATE_TILES, new Block[]{Blocks.DEEPSLATE_TILES, Blocks.DEEPSLATE_TILES, Blocks.DEEPSLATE_TILES, Blocks.CRACKED_DEEPSLATE_TILES, Blocks.DEEPSLATE_BRICKS});
                mixes.put(Blocks.DEEPSLATE_BRICKS, new Block[]{Blocks.DEEPSLATE_BRICKS, Blocks.DEEPSLATE_BRICKS, Blocks.CRACKED_DEEPSLATE_BRICKS, Blocks.COBBLED_DEEPSLATE});
                mixes.put(oxidized, new Block[]{oxidized, oxidized, oxidized, weathered});
            }
            case SAND -> {
                mixes.put(Blocks.CUT_SANDSTONE, new Block[]{Blocks.CUT_SANDSTONE, Blocks.CUT_SANDSTONE, Blocks.SMOOTH_SANDSTONE, Blocks.SANDSTONE, Blocks.CHISELED_SANDSTONE});
                mixes.put(Blocks.SMOOTH_SANDSTONE, new Block[]{Blocks.SMOOTH_SANDSTONE, Blocks.SMOOTH_SANDSTONE, Blocks.SMOOTH_SANDSTONE, Blocks.CUT_SANDSTONE});
                mixes.put(Blocks.SANDSTONE, new Block[]{Blocks.SANDSTONE, Blocks.SANDSTONE, Blocks.CUT_SANDSTONE, Blocks.SMOOTH_SANDSTONE});
                mixes.put(exposed, new Block[]{exposed, exposed, exposed, Blocks.WAXED_CUT_COPPER});
                mixes.put(Blocks.WAXED_EXPOSED_CUT_COPPER_STAIRS, new Block[]{Blocks.WAXED_EXPOSED_CUT_COPPER_STAIRS, Blocks.WAXED_EXPOSED_CUT_COPPER_STAIRS, Blocks.WAXED_EXPOSED_CUT_COPPER_STAIRS, Blocks.WAXED_CUT_COPPER_STAIRS});
            }
            case SNOW -> {
                mixes.put(Blocks.POLISHED_DIORITE, new Block[]{Blocks.POLISHED_DIORITE, Blocks.POLISHED_DIORITE, Blocks.DIORITE, Blocks.POLISHED_ANDESITE, Blocks.STONE_BRICKS});
                mixes.put(Blocks.POLISHED_DEEPSLATE, new Block[]{Blocks.POLISHED_DEEPSLATE, Blocks.POLISHED_DEEPSLATE, Blocks.DEEPSLATE_TILES, Blocks.DEEPSLATE_BRICKS});
                mixes.put(Blocks.STONE_BRICKS, new Block[]{Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.ANDESITE});
                mixes.put(oxidized, new Block[]{oxidized, oxidized, oxidized, weathered});
            }
            case SEA -> {
                mixes.put(Blocks.PRISMARINE_BRICKS, new Block[]{Blocks.PRISMARINE_BRICKS, Blocks.PRISMARINE_BRICKS, Blocks.DARK_PRISMARINE, Blocks.PRISMARINE, Blocks.POLISHED_DEEPSLATE});
                mixes.put(Blocks.DARK_PRISMARINE, new Block[]{Blocks.DARK_PRISMARINE, Blocks.DARK_PRISMARINE, Blocks.PRISMARINE_BRICKS, Blocks.DEEPSLATE_BRICKS});
                mixes.put(Blocks.DEEPSLATE_TILES, new Block[]{Blocks.DEEPSLATE_TILES, Blocks.DEEPSLATE_TILES, Blocks.DEEPSLATE_TILES, Blocks.CRACKED_DEEPSLATE_TILES, Blocks.DARK_PRISMARINE});
                mixes.put(oxidized, new Block[]{oxidized, oxidized, oxidized, weathered});
            }
            case MOSS -> {
                mixes.put(Blocks.MOSSY_STONE_BRICKS, new Block[]{Blocks.MOSSY_STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.MOSSY_COBBLESTONE});
                mixes.put(Blocks.DEEPSLATE_BRICKS, new Block[]{Blocks.DEEPSLATE_BRICKS, Blocks.DEEPSLATE_BRICKS, Blocks.CRACKED_DEEPSLATE_BRICKS, Blocks.MOSSY_STONE_BRICKS});
                mixes.put(Blocks.MOSSY_COBBLESTONE, new Block[]{Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.COBBLESTONE, Blocks.MOSSY_STONE_BRICKS});
                mixes.put(weathered, new Block[]{weathered, weathered, weathered, oxidized});
                mixes.put(Blocks.WAXED_WEATHERED_CUT_COPPER_STAIRS, new Block[]{Blocks.WAXED_WEATHERED_CUT_COPPER_STAIRS, Blocks.WAXED_WEATHERED_CUT_COPPER_STAIRS, Blocks.WAXED_WEATHERED_CUT_COPPER_STAIRS, Blocks.WAXED_OXIDIZED_CUT_COPPER_STAIRS});
            }
        }

        return mixes;
    }

    /** Half as thick as a block. */
    public BlockState post() {
        return state(switch (this.look) {
            case PLAIN -> Blocks.POLISHED_DEEPSLATE_WALL;
            case SAND -> Blocks.SANDSTONE_WALL;
            case SEA -> Blocks.PRISMARINE_WALL;
            case SNOW -> Blocks.STONE_BRICK_WALL;
            case MOSS -> Blocks.MOSSY_STONE_BRICK_WALL;
        });
    }

    /** Open against the wall behind it. */
    public BlockState shutter(Direction out) {
        return ModBlocks.ACHERON_SHUTTER.get().defaultBlockState().setValue(TrapDoorBlock.OPEN, true).setValue(TrapDoorBlock.FACING, out);
    }

    public BlockState beam(Direction.Axis axis) {
        return ModBlocks.ACHERON_BEAM.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
    }

    public BlockState pipe(Direction.Axis axis) {
        return ModBlocks.ACHERON_PIPE.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
    }

    public BlockState cable(Direction.Axis axis) {
        return ModBlocks.ACHERON_CABLE.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
    }

    public BlockState glass() {
        return ModBlocks.ACHERON_GLASS.get().defaultBlockState();
    }

    public BlockState panel() {
        return ModBlocks.ACHERON_PANEL.get().defaultBlockState();
    }

    public BlockState lamp() {
        return ModBlocks.ACHERON_LAMP.get().defaultBlockState();
    }

    public BlockState grate() {
        return ModBlocks.ACHERON_GRATE.get().defaultBlockState();
    }

    public BlockState crate() {
        return ModBlocks.ACHERON_CRATE.get().defaultBlockState();
    }

    public BlockState slab(SlabType type) {
        return ModBlocks.ACHERON_PLATING_SLAB.get().defaultBlockState().setValue(SlabBlock.TYPE, type);
    }

    public BlockState roofSlab(SlabType type) {
        return this.roofSlab.defaultBlockState().setValue(SlabBlock.TYPE, type);
    }

    /** high: the side that is a whole block tall. */
    public BlockState stairs(Direction high, Half half) {
        return stairs(ModBlocks.ACHERON_PLATING_STAIRS.get(), high, half);
    }

    public BlockState roofStairs(Direction high) {
        return stairs(this.roofStairs, high, Half.BOTTOM);
    }

    public BlockState roofCorner(Direction high, StairsShape shape) {
        return this.roofStairs(high).setValue(StairBlock.SHAPE, shape);
    }

    private static BlockState stairs(Block block, Direction high, Half half) {
        return block.defaultBlockState().setValue(StairBlock.FACING, high).setValue(StairBlock.HALF, half);
    }
}
