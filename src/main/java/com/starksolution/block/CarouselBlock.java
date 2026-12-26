package com.starksolution.block;

import com.starksolution.block.entity.CarouselBlockEntity;
import com.starksolution.block.entity.HallOfArmorBlockEntity;
import com.starksolution.carousel.CarouselAssembly;
import com.starksolution.carousel.CarouselShape;
import com.starksolution.registry.ModBlockEntities;
import java.util.Comparator;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;

/**
 * The carousel of before 1.2, always 7x7 and four high. In a loaded world it becomes one of modules on the same blocks, with
 * every suit on its seat. The item places a new one of that size, ready to use.
 */
public class CarouselBlock extends BaseEntityBlock implements SuitCase {
    /** Blocks from the middle to the rim. */
    public static final int REACH = 3;
    public static final int HEIGHT = 4;
    private static final int SIZE = 2 * REACH + 1;
    private static final int PARTS = SIZE * SIZE * HEIGHT;
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** To the right of the front, up, and away from the front. */
    public static final IntegerProperty SIDE = IntegerProperty.create("side", 0, SIZE - 1);
    public static final IntegerProperty LAYER = IntegerProperty.create("layer", 0, HEIGHT - 1);
    public static final IntegerProperty DEPTH = IntegerProperty.create("depth", 0, SIZE - 1);
    public static final int SEATS = 6;
    private static final int[][] CELLS = {{3, 1}, {5, 2}, {5, 4}, {3, 5}, {1, 4}, {1, 2}};

    public CarouselBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(SIDE, REACH).setValue(LAYER, 0).setValue(DEPTH, REACH));
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        builder.add(FACING, SIDE, LAYER, DEPTH);
    }

    private static BlockPos part(BlockPos middle, Direction facing, int side, int layer, int depth) {
        return middle.relative(facing.getClockWise(), side - REACH).above(layer).relative(facing.getOpposite(), depth - REACH);
    }

    private static BlockPos middle(BlockState state, BlockPos pos) {
        return part(pos.below(state.getValue(LAYER)), state.getValue(FACING), SIZE - 1 - state.getValue(SIDE), 0, SIZE - 1 - state.getValue(DEPTH));
    }

    private static boolean isMiddle(BlockState state) {
        return state.getValue(SIDE) == REACH && state.getValue(DEPTH) == REACH && state.getValue(LAYER) == 0;
    }

    private BlockState state(Direction facing, int part) {
        return this.defaultBlockState().setValue(FACING, facing).setValue(SIDE, part % SIZE).setValue(DEPTH, part / SIZE % SIZE).setValue(LAYER, part / (SIZE * SIZE));
    }

    public Stream<BlockPos> parts(BlockPos middle, Direction facing) {
        return IntStream.range(0, PARTS).mapToObj(i -> part(middle, facing, i % SIZE, i / (SIZE * SIZE), i / SIZE % SIZE));
    }

    public static CarouselShape shape(BlockPos middle, Direction facing) {
        return new CarouselShape(middle.offset(-REACH, 0, -REACH), SIZE, SIZE, HEIGHT, facing);
    }

    private static boolean occupied(Level level, BlockPos middle) {
        AABB space = new AABB(middle.offset(-REACH, 0, -REACH), middle.offset(REACH + 1, HEIGHT, REACH + 1)).deflate(0.05);
        return level.players().stream().anyMatch(player -> !player.isSpectator() && player.getBoundingBox().intersects(space));
    }

    /** With its front edge at the clicked block if it can, else wherever it fits around it; never over somebody. */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        Level level = context.getLevel();
        return IntStream.range(0, SIZE * SIZE)
            .boxed()
            .sorted(Comparator.comparingInt(i -> Math.abs(i % SIZE - REACH) + i / SIZE))
            .map(i -> this.state(facing, i))
            .filter(state -> {
                BlockPos middle = middle(state, context.getClickedPos());
                return !occupied(level, middle)
                    && this.parts(middle, facing).allMatch(pos -> level.isInWorldBounds(pos) && level.getWorldBorder().isWithinBounds(pos) && level.getBlockState(pos).canBeReplaced(context));
            })
            .findFirst()
            .orElseGet(() -> {
                if (level.isClientSide && context.getPlayer() != null) {
                    context.getPlayer().displayClientMessage(Component.translatable("message.starkarmory.needs_7x7"), true);
                }

                return null;
            });
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level instanceof ServerLevel server) {
            CarouselAssembly.build(server, shape(middle(state, pos), state.getValue(FACING)), placer instanceof Player owner ? owner.getUUID() : null);
        }
    }

    /** All the blocks an old world has in the place of one. */
    public void build(Level level, BlockPos middle, Direction facing) {
        for (int i = 0; i < PARTS; i++) {
            level.setBlock(part(middle, facing, i % SIZE, i / (SIZE * SIZE), i / SIZE % SIZE), this.state(facing, i), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    /** False while something is in the way for now: a chunk that is not loaded, or somebody in the space of the new corners. */
    public static boolean convert(ServerLevel level, BlockPos middle) {
        BlockState state = level.getBlockState(middle);
        if (!(state.getBlock() instanceof CarouselBlock) || !level.hasChunksAt(middle.offset(-REACH, 0, -REACH), middle.offset(REACH, HEIGHT - 1, REACH)) || occupied(level, middle)) {
            return false;
        }

        CarouselAssembly.Load load = new CarouselAssembly.Load();
        for (int i = 0; i < SEATS; i++) {
            load.take(level, seat(middle, state.getValue(FACING), i));
        }

        if (level.getBlockEntity(middle) instanceof CarouselBlockEntity old) {
            load.position = old.position();
            load.powered = old.isPowered();
        }

        CarouselAssembly.rebuild(level, load, shape(middle, state.getValue(FACING)), null, middle);
        return true;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && !CarouselAssembly.working()) {
            BlockPos middle = middle(state, pos);
            for (int i = 0; i < SEATS; i++) {
                BlockPos seat = seat(middle, state.getValue(FACING), i);
                if (level.getBlockEntity(seat) instanceof HallOfArmorBlockEntity hall) {
                    hall.dropContents(level, seat);
                }
            }

            super.onRemove(state, level, pos, newState, moved);
            this.parts(middle, state.getValue(FACING)).forEach(other -> {
                BlockState there = level.getBlockState(other);
                if (there.is(this) && middle(there, other).equals(middle)) {
                    level.removeBlockEntity(other);
                    level.setBlock(other, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
                }
            });
        } else {
            super.onRemove(state, level, pos, newState, moved);
        }
    }

    public static BlockPos seat(BlockPos middle, Direction facing, int seat) {
        return part(middle, facing, CELLS[seat][0], 0, CELLS[seat][1]);
    }

    private static boolean isSeat(BlockState state) {
        return state.getValue(LAYER) == 0 && Stream.of(CELLS).anyMatch(cell -> state.getValue(SIDE) == cell[0] && state.getValue(DEPTH) == cell[1]);
    }

    @Override
    public BlockPos basePos(Level level, BlockState state, BlockPos pos) {
        return isSeat(state) ? pos : seat(middle(state, pos), state.getValue(FACING), 0);
    }

    @Override
    public Direction front(BlockState state) {
        return state.getValue(FACING);
    }

    @Override
    public boolean big() {
        return false;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return isMiddle(state) ? new CarouselBlockEntity(pos, state) : isSeat(state) ? new HallOfArmorBlockEntity(pos, state) : null;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || !isMiddle(state) ? null : createTickerHelper(type, ModBlockEntities.CAROUSEL.get(), (l, pos, s, carousel) -> {
            if (l.getGameTime() % 20 == 0) {
                convert((ServerLevel)l, pos);
            }
        });
    }
}
