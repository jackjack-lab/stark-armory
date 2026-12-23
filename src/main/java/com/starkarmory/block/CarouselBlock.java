package com.starkarmory.block;

import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.chat.Component;
import java.util.stream.Stream;
import java.util.stream.IntStream;
import java.util.UUID;
import java.util.List;
import java.util.Comparator;
import com.starkarmory.armory.ArmorySavedData;
import com.starkarmory.block.entity.CarouselBlockEntity;
import com.starkarmory.block.entity.HallOfArmorBlockEntity;
import com.starkarmory.client.screen.CarouselScreen;
import com.starkarmory.registry.ModBlockEntities;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

/**
 * Six suits on a turning plate. Six blocks of its floor are cases like any other, so recall, charging, registration and the
 * way home need nothing of their own; the middle turns them.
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
    private static final VoxelShape CORNER = Block.box(0.0, 0.0, 0.0, 16.0, 2.0, 16.0);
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

    public static BlockPos part(BlockPos middle, Direction facing, int side, int layer, int depth) {
        return middle.relative(facing.getClockWise(), side - REACH).above(layer).relative(facing.getOpposite(), depth - REACH);
    }

    public static BlockPos middle(BlockState state, BlockPos pos) {
        return part(pos.below(state.getValue(LAYER)), state.getValue(FACING), SIZE - 1 - state.getValue(SIDE), 0, SIZE - 1 - state.getValue(DEPTH));
    }

    private static boolean isMiddle(BlockState state) {
        return state.getValue(SIDE) == REACH && state.getValue(DEPTH) == REACH && state.getValue(LAYER) == 0;
    }

    private BlockState state(Direction facing, int part) {
        return this.defaultBlockState().setValue(FACING, facing).setValue(SIDE, part % SIZE).setValue(DEPTH, part / SIZE % SIZE).setValue(LAYER, part / (SIZE * SIZE));
    }

    private static BlockPos part(BlockPos middle, Direction facing, int part) {
        return part(middle, facing, part % SIZE, part / (SIZE * SIZE), part / SIZE % SIZE);
    }

    public Stream<BlockPos> parts(BlockPos middle, Direction facing) {
        return IntStream.range(0, PARTS).mapToObj(i -> part(middle, facing, i));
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
                AABB space = new AABB(middle.offset(-REACH, 0, -REACH), middle.offset(REACH + 1, HEIGHT, REACH + 1));
                return level.players().stream().noneMatch(player -> !player.isSpectator() && player.getBoundingBox().intersects(space))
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

    /** Without telling the neighbours of every single block: the blocks of the carousel are all the same to each other. */
    public void build(Level level, BlockPos middle, Direction facing) {
        for (int i = 0; i < PARTS; i++) {
            level.setBlock(part(middle, facing, i), this.state(facing, i), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    public void claim(ServerLevel level, BlockPos middle, Direction facing, UUID owner) {
        for (int i = 0; i < SEATS; i++) {
            ArmorySavedData.get(level.getServer()).hallOwner(GlobalPos.of(level.dimension(), seat(middle, facing, i)), owner, false);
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
                    level.setBlock(other, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
                }
            });
        }
    }

    /** The plate is round: over the corners of the base one can walk. */
    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int x = Math.abs(state.getValue(SIDE) - REACH);
        int z = Math.abs(state.getValue(DEPTH) - REACH);
        return x + z < 5 ? Shapes.block() : state.getValue(LAYER) == 0 ? CORNER : Shapes.empty();
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state;
    }

    public static BlockPos seat(BlockPos middle, Direction facing, int seat) {
        return part(middle, facing, CELLS[seat][0], 0, CELLS[seat][1]);
    }

    /** The seat a block of the floor holds, or -1. */
    private static int seatOf(BlockState state) {
        for (int i = 0; i < SEATS; i++) {
            if (state.getValue(LAYER) == 0 && state.getValue(SIDE) == CELLS[i][0] && state.getValue(DEPTH) == CELLS[i][1]) {
                return i;
            }
        }

        return -1;
    }

    @Override
    public BlockPos basePos(BlockState state, BlockPos pos) {
        if (seatOf(state) >= 0) {
            return pos;
        }

        // Every other block leads to the nearest seat.
        BlockPos middle = middle(state, pos);
        int nearest = 0;
        for (int i = 1; i < SEATS; i++) {
            if (away(state, i) < away(state, nearest)) {
                nearest = i;
            }
        }

        return seat(middle, state.getValue(FACING), nearest);
    }

    private static int away(BlockState state, int seat) {
        int side = state.getValue(SIDE) - CELLS[seat][0];
        int depth = state.getValue(DEPTH) - CELLS[seat][1];
        return side * side + depth * depth;
    }

    /** From one seat all the others are found, though they do not touch. */
    @Override
    public List<BlockPos> together(BlockState state, BlockPos base) {
        return IntStream.range(0, SEATS).mapToObj(i -> seat(middle(state, base), state.getValue(FACING), i)).toList();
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
    public Vec3 feet(Level level, BlockState state, BlockPos base) {
        return level.getBlockEntity(middle(state, base)) instanceof CarouselBlockEntity carousel && seatOf(state) >= 0
            ? carousel.feet(seatOf(state), 1.0F)
            : SuitCase.super.feet(level, state, base);
    }

    @Override
    public float yaw(Level level, BlockState state, BlockPos base) {
        return level.getBlockEntity(middle(state, base)) instanceof CarouselBlockEntity carousel && seatOf(state) >= 0
            ? carousel.yaw(seatOf(state), 1.0F)
            : SuitCase.super.yaw(level, state, base);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level instanceof ServerLevel server) {
            BlockPos middle = middle(state, pos);
            this.build(level, middle, state.getValue(FACING));
            if (placer instanceof ServerPlayer owner) {
                this.claim(server, middle, state.getValue(FACING), owner.getUUID());
            }
        }
    }

    private void emptyOut(Level level, BlockPos middle, Direction facing) {
        for (int i = 0; i < SEATS; i++) {
            BlockPos seat = seat(middle, facing, i);
            if (level.getBlockEntity(seat) instanceof HallOfArmorBlockEntity hall) {
                hall.dropContents(level, seat);
            }
        }
    }

    @Nullable
    private static CarouselBlockEntity carousel(Level level, BlockState state, BlockPos pos) {
        return level.getBlockEntity(middle(state, pos)) instanceof CarouselBlockEntity carousel ? carousel : null;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        CarouselBlockEntity carousel = carousel(level, state, pos);
        if (carousel == null) {
            return InteractionResult.PASS;
        }

        if (player.getItemInHand(hand).isEmpty() && player.isShiftKeyDown()) {
            if (level.isClientSide) {
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> CarouselScreen.open(carousel.getBlockPos()));
            }

            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        return level.isClientSide ? InteractionResult.SUCCESS : carousel.use(player, hand);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moved) {
        CarouselBlockEntity carousel = level.isClientSide ? null : carousel(level, state, pos);
        if (carousel != null) {
            carousel.powered(this.parts(carousel.getBlockPos(), state.getValue(FACING)).anyMatch(level::hasNeighborSignal));
        }
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    /** From 1 to 6: the suit now in front. */
    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        CarouselBlockEntity carousel = carousel(level, state, pos);
        return carousel == null ? 0 : carousel.position() + 1;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return isMiddle(state) ? new CarouselBlockEntity(pos, state) : (seatOf(state) >= 0 ? new HallOfArmorBlockEntity(pos, state) : null);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || isMiddle(state) ? null : createTickerHelper(type, ModBlockEntities.HALL_OF_ARMOR.get(), HallOfArmorBlockEntity::serverTick);
    }
}
