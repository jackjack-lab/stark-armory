package com.starksolution.block;

import com.starksolution.block.entity.CarouselBlockEntity;
import com.starksolution.block.entity.CasePartBlockEntity;
import com.starksolution.block.entity.HallOfArmorBlockEntity;
import com.starksolution.carousel.CarouselShape;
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
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A block of the base. In a carousel it knows how far it is from the lowest corner, which holds everything else. */
public class CarouselModuleBlock extends CarouselPartBlock implements EntityBlock {
    public static final IntegerProperty EAST = IntegerProperty.create("east", 0, CarouselShape.MOST - 1);
    public static final IntegerProperty SOUTH = IntegerProperty.create("south", 0, CarouselShape.MOST - 1);
    private static final VoxelShape SLAB = Block.box(0.0, 0.0, 0.0, 16.0, 5.0, 16.0);
    /** A block of its own for each part with another block entity: only then the client changes that too. */
    private final CarouselShape.Part part;

    public CarouselModuleBlock(Properties properties, CarouselShape.Part part) {
        super(properties);
        this.part = part;
        this.registerDefaultState(this.stateDefinition.any().setValue(FORMED, false).setValue(SOLID, false).setValue(EAST, 0).setValue(SOUTH, 0));
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        builder.add(FORMED, SOLID, EAST, SOUTH);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FORMED) && state.getValue(SOLID) ? Shapes.block() : SLAB;
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        return new ItemStack(ModBlocks.CAROUSEL_MODULE.get());
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return switch (this.part) {
            case CORE -> new CarouselBlockEntity(pos, state);
            case SEAT -> new HallOfArmorBlockEntity(pos, state);
            default -> state.getValue(FORMED) ? new CasePartBlockEntity(pos, state) : null;
        };
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return caseTicker(level, type);
    }
}
