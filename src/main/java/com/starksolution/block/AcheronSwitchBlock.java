package com.starksolution.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Switches every laser around off, and on again. */
public class AcheronSwitchBlock extends HorizontalDirectionalBlock {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final int REACH = 16;
    private static final int HEIGHT = 6;

    public AcheronSwitchBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.SOUTH).setValue(LIT, true));
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide) {
            boolean lit = !state.getValue(LIT);
            level.setBlockAndUpdate(pos, state.setValue(LIT, lit));
            for (BlockPos at : BlockPos.betweenClosed(pos.offset(-REACH, -HEIGHT, -REACH), pos.offset(REACH, HEIGHT, REACH))) {
                BlockState laser = level.getBlockState(at);
                if (laser.getBlock() instanceof AcheronLaserBlock && laser.getValue(AcheronLaserBlock.LIT) != lit) {
                    level.setBlock(at.immutable(), laser.setValue(AcheronLaserBlock.LIT, lit), UPDATE_CLIENTS);
                }
            }

            level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 1.0F, lit ? 0.9F : 0.6F);
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
