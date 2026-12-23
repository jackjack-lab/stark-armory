package com.starkarmory.block;

import com.starkarmory.block.entity.DressingPlatformBlockEntity;
import com.starkarmory.registry.ModBlockEntities;
import java.util.Comparator;
import java.util.stream.IntStream;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Nine blocks level with the floor, put down and broken as one. The middle one does the work. */
public class DressingPlatformBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** To the right of the front, and away from the front. */
    public static final IntegerProperty SIDE = IntegerProperty.create("side", 0, 2);
    public static final IntegerProperty DEPTH = IntegerProperty.create("depth", 0, 2);

    public DressingPlatformBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(SIDE, 1).setValue(DEPTH, 1));
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        builder.add(FACING, SIDE, DEPTH);
    }

    protected static BlockPos part(BlockPos middle, Direction facing, int side, int depth) {
        return middle.relative(facing.getClockWise(), side - 1).relative(facing.getOpposite(), depth - 1);
    }

    public static BlockPos middle(BlockState state, BlockPos pos) {
        return part(pos, state.getValue(FACING), 2 - state.getValue(SIDE), 2 - state.getValue(DEPTH));
    }

    /** Fits itself in the hole around the clicked block, whichever of its nine blocks that is. */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        Level level = context.getLevel();
        return IntStream.range(0, 9)
            .boxed()
            .sorted(Comparator.comparingInt(i -> Math.abs(i % 3 - 1) + Math.abs(i / 3 - 1)))
            .map(i -> this.defaultBlockState().setValue(FACING, facing).setValue(SIDE, i % 3).setValue(DEPTH, i / 3))
            .filter(state -> {
                BlockPos middle = middle(state, context.getClickedPos());
                return IntStream.range(0, 9).mapToObj(i -> part(middle, facing, i % 3, i / 3))
                    .allMatch(pos -> level.isInWorldBounds(pos) && level.getWorldBorder().isWithinBounds(pos) && level.getBlockState(pos).canBeReplaced(context));
            })
            .findFirst()
            .orElseGet(() -> {
                if (level.isClientSide && context.getPlayer() != null) {
                    context.getPlayer().displayClientMessage(Component.translatable("message.starkarmory.needs_3x3"), true);
                }

                return null;
            });
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide) {
            this.build(level, middle(state, pos), state.getValue(FACING));
        }
    }

    public void build(Level level, BlockPos middle, Direction facing) {
        for (int i = 0; i < 9; i++) {
            level.setBlock(part(middle, facing, i % 3, i / 3), this.defaultBlockState().setValue(FACING, facing).setValue(SIDE, i % 3).setValue(DEPTH, i / 3), 3);
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock())) {
            BlockPos middle = middle(state, pos);
            if (level.getBlockEntity(middle) instanceof com.starkarmory.block.entity.DropsContents contents) {
                contents.dropContents(level, middle);
            }

            super.onRemove(state, level, pos, newState, moved);
            for (int i = 0; i < 9; i++) {
                BlockPos other = part(middle, state.getValue(FACING), i % 3, i / 3);
                BlockState there = level.getBlockState(other);
                if (there.is(this) && middle(there, other).equals(middle)) {
                    level.setBlock(other, Blocks.AIR.defaultBlockState(), 35);
                }
            }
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

    protected static boolean isMiddle(BlockState state) {
        return state.getValue(SIDE) == 1 && state.getValue(DEPTH) == 1;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, ModBlockEntities.DRESSING_PLATFORM.get(), level.isClientSide ? DressingPlatformBlockEntity::clientTick : DressingPlatformBlockEntity::serverTick);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state;
    }
}
