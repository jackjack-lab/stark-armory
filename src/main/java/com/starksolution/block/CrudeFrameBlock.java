package com.starksolution.block;

import com.starksolution.block.entity.CrudeFrameBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Scrap iron, a chain and a crank: enough to get in and out of the very first suit, slowly. */
public class CrudeFrameBlock extends MachineBlock {
    private static final VoxelShape BASE = Block.box(1.0, 0.0, 1.0, 15.0, 2.0, 15.0);
    private static final VoxelShape NORTH = Shapes.or(BASE, Block.box(1.0, 2.0, 13.0, 15.0, 30.0, 15.0));
    private static final VoxelShape SOUTH = Shapes.or(BASE, Block.box(1.0, 2.0, 1.0, 15.0, 30.0, 3.0));
    private static final VoxelShape WEST = Shapes.or(BASE, Block.box(13.0, 2.0, 1.0, 15.0, 30.0, 15.0));
    private static final VoxelShape EAST = Shapes.or(BASE, Block.box(1.0, 2.0, 1.0, 3.0, 30.0, 15.0));

    public CrudeFrameBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction front = state.getValue(FACING);
        return switch (front) {
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            case EAST -> EAST;
            default -> NORTH;
        };
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CrudeFrameBlockEntity(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        return level.getBlockEntity(pos) instanceof CrudeFrameBlockEntity frame ? frame.use(player, hand) : InteractionResult.PASS;
    }
}
