package com.starksolution.block;

import com.starksolution.block.entity.HallOfArmorBlockEntity;
import com.starksolution.carousel.CarouselAssembly;
import com.starksolution.registry.ModBlocks;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The room of the suits in a carousel: invisible, but one can click the suits and nobody can build among them. */
public class CarouselSpaceBlock extends CarouselPartBlock implements EntityBlock {
    private final boolean seat;

    public CarouselSpaceBlock(Properties properties, boolean seat) {
        super(properties);
        this.seat = seat;
        this.registerDefaultState(this.stateDefinition.any().setValue(SOLID, true));
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        builder.add(SOLID);
    }

    @Override
    protected boolean formed(BlockState state) {
        return true;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(SOLID) ? Shapes.block() : Shapes.empty();
    }

    /** Without its carousel it has no reason to be there, and nobody could see or break it. */
    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moved) {
        if (!level.isClientSide && !CarouselAssembly.working() && CarouselAssembly.at(level, pos, state) == null) {
            level.removeBlock(pos, false);
        } else {
            super.neighborChanged(state, level, pos, block, from, moved);
        }
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        return new ItemStack(ModBlocks.CAROUSEL_MODULE.get());
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return this.seat ? new HallOfArmorBlockEntity(pos, state) : null;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return caseTicker(level, type);
    }
}
