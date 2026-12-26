package com.starksolution.block;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A corner of the carousel, one block of its height. Stands on a module or on another post. */
public class CarouselPostBlock extends CarouselPartBlock {
    /** On a module, which is lower than a block: the post reaches down to it. */
    public static final BooleanProperty FOOT = BooleanProperty.create("foot");
    private static final VoxelShape POST = Block.box(6.0, 0.0, 6.0, 10.0, 16.0, 10.0);

    public CarouselPostBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FORMED, false).setValue(SOLID, false).setValue(FOOT, false));
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        builder.add(FORMED, SOLID, FOOT);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FORMED) && state.getValue(SOLID) ? Shapes.block() : POST;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Block below = level.getBlockState(pos.below()).getBlock();
        return below instanceof CarouselModuleBlock || below instanceof CarouselPostBlock;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FOOT, context.getLevel().getBlockState(context.getClickedPos().below()).getBlock() instanceof CarouselModuleBlock);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction from, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos other) {
        if (from != Direction.DOWN) {
            return state;
        }

        return this.canSurvive(state, level, pos) ? state.setValue(FOOT, neighbor.getBlock() instanceof CarouselModuleBlock) : Blocks.AIR.defaultBlockState();
    }
}
