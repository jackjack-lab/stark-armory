package com.starkarmory.block;

import com.starkarmory.block.entity.DressingPlatformBlockEntity;
import com.starkarmory.registry.ModBlockEntities;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Nine blocks level with the floor. */
public class DressingPlatformBlock extends SquareBlock {
    public DressingPlatformBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected boolean tall() {
        return false;
    }

    @Override
    protected void emptyOut(Level level, BlockPos middle, Direction facing) {
        if (level.getBlockEntity(middle) instanceof DressingPlatformBlockEntity platform) {
            platform.dropContents(level, middle);
        }
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        return level.getBlockEntity(middle(state, pos)) instanceof DressingPlatformBlockEntity platform ? platform.use(player, hand) : InteractionResult.PASS;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return isMiddle(state) ? new DressingPlatformBlockEntity(pos, state) : null;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, ModBlockEntities.DRESSING_PLATFORM.get(), level.isClientSide ? DressingPlatformBlockEntity::clientTick : DressingPlatformBlockEntity::serverTick);
    }
}
