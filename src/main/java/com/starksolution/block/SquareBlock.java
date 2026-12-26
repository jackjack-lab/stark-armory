package com.starksolution.block;

import java.util.Comparator;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** A machine three blocks wide and three deep, one or two high, put down and broken as one. The middle of its floor does the work. */
public abstract class SquareBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** To the right of the front, up, and away from the front. */
    public static final IntegerProperty SIDE = IntegerProperty.create("side", 0, 2);
    public static final IntegerProperty LAYER = IntegerProperty.create("layer", 0, 1);
    public static final IntegerProperty DEPTH = IntegerProperty.create("depth", 0, 2);

    protected SquareBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(SIDE, 1).setValue(DEPTH, 1));
    }

    /** Whether it takes a second layer; the same for every block of the kind. */
    protected abstract boolean tall();

    /** Whether this is the place where it goes on with others of its kind; tried before the rest. */
    protected boolean lines(Level level, BlockPos middle) {
        return false;
    }

    /** Gives back what is inside, while all of it still stands. */
    protected abstract void emptyOut(Level level, BlockPos middle, Direction facing);

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        builder.add(FACING, SIDE, DEPTH);
        if (this.tall()) {
            builder.add(LAYER);
        }
    }

    protected static int layer(BlockState state) {
        return state.hasProperty(LAYER) ? state.getValue(LAYER) : 0;
    }

    public static BlockPos part(BlockPos middle, Direction facing, int side, int layer, int depth) {
        return middle.relative(facing.getClockWise(), side - 1).above(layer).relative(facing.getOpposite(), depth - 1);
    }

    public static BlockPos middle(BlockState state, BlockPos pos) {
        return part(pos.below(layer(state)), state.getValue(FACING), 2 - state.getValue(SIDE), 0, 2 - state.getValue(DEPTH));
    }

    public static boolean isMiddle(BlockState state) {
        return state.getValue(SIDE) == 1 && state.getValue(DEPTH) == 1 && layer(state) == 0;
    }

    public Stream<BlockPos> parts(BlockPos middle, Direction facing) {
        return IntStream.range(0, this.tall() ? 18 : 9).mapToObj(i -> part(middle, facing, i % 3, i / 9, i / 3 % 3));
    }

    /** Fits itself in the free space around the clicked block, whichever block of its floor that is. */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        Level level = context.getLevel();
        return IntStream.range(0, 9)
            .boxed()
            .map(i -> this.defaultBlockState().setValue(FACING, facing).setValue(SIDE, i % 3).setValue(DEPTH, i / 3))
            .sorted(
                Comparator.<BlockState>comparingInt(state -> this.lines(level, middle(state, context.getClickedPos())) ? 0 : 1)
                    .thenComparingInt(state -> Math.abs(state.getValue(SIDE) - 1) + Math.abs(state.getValue(DEPTH) - 1))
            )
            .filter(state -> this.parts(middle(state, context.getClickedPos()), facing)
                .allMatch(pos -> level.isInWorldBounds(pos) && level.getWorldBorder().isWithinBounds(pos) && level.getBlockState(pos).canBeReplaced(context)))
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
        for (int i = 0; i < (this.tall() ? 18 : 9); i++) {
            BlockState state = this.defaultBlockState().setValue(FACING, facing).setValue(SIDE, i % 3).setValue(DEPTH, i / 3 % 3);
            level.setBlock(part(middle, facing, i % 3, i / 9, i / 3 % 3), this.tall() ? state.setValue(LAYER, i / 9) : state, 3);
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock())) {
            BlockPos middle = middle(state, pos);
            this.emptyOut(level, middle, state.getValue(FACING));
            super.onRemove(state, level, pos, newState, moved);
            this.parts(middle, state.getValue(FACING)).forEach(other -> {
                BlockState there = level.getBlockState(other);
                if (there.is(this) && middle(there, other).equals(middle)) {
                    level.setBlock(other, Blocks.AIR.defaultBlockState(), 35);
                }
            });
        }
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
