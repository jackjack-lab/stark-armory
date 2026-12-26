package com.starksolution.block;

import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.LivingEntity;
import com.starksolution.dressing.Platforms;
import com.starksolution.dressing.PlatformRow;
import com.starksolution.block.entity.DressingPlatformBlockEntity;
import com.starksolution.registry.ModBlockEntities;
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
    public static final EnumProperty<RowPart> ROW = EnumProperty.create("row", RowPart.class);

    public DressingPlatformBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.defaultBlockState().setValue(ROW, RowPart.SINGLE));
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(ROW);
    }

    @Override
    protected boolean lines(Level level, BlockPos middle) {
        return Direction.Plane.HORIZONTAL.stream().anyMatch(way -> level.getBlockEntity(middle.relative(way, 3)) instanceof DressingPlatformBlockEntity);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (placer instanceof Player player && level.getBlockEntity(middle(state, pos)) instanceof DressingPlatformBlockEntity platform && !level.isClientSide) {
            platform.setOwner(player.getUUID());
        }
    }

    @Override
    public void build(Level level, BlockPos middle, Direction facing) {
        super.build(level, middle, facing);
        if (level.getBlockEntity(middle) instanceof DressingPlatformBlockEntity platform) {
            PlatformRow.join(platform);
            Platforms.note(platform);
        }
    }

    /** Turned with a structure, a row would point the wrong way: its platforms find each other again. */
    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return super.rotate(state, rotation).setValue(ROW, RowPart.SINGLE);
    }

    @Override
    protected boolean tall() {
        return false;
    }

    @Override
    protected void emptyOut(Level level, BlockPos middle, Direction facing) {
        if (level.getBlockEntity(middle) instanceof DressingPlatformBlockEntity platform) {
            PlatformRow.leave(platform);
            platform.dropContents(level, middle);
            Platforms.forget(level, middle);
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
