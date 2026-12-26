package com.starksolution.block;

import com.starksolution.block.entity.HoloTableBlockEntity;
import com.starksolution.client.screen.AssistantScreen;
import com.starksolution.registry.ModBlockEntities;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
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
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import org.jetbrains.annotations.Nullable;

/** Two blocks by two, put down and broken as one. The front left one does the work. */
public class HoloTableBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Bit 0: to the right of the front. Bit 1: away from the front. */
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 3);
    private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 14.0, 16.0);

    public HoloTableBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, 0));
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        builder.add(FACING, PART);
    }

    public static BlockPos part(BlockPos main, Direction facing, int part) {
        return main.relative(facing.getClockWise(), part & 1).relative(facing.getOpposite(), part >> 1);
    }

    public static BlockPos main(BlockState state, BlockPos pos) {
        int part = state.getValue(PART);
        Direction facing = state.getValue(FACING);
        return pos.relative(facing.getCounterClockWise(), part & 1).relative(facing, part >> 1);
    }

    /** The middle of the four blocks, on the ground. */
    public static Vec3 center(BlockPos main, Direction facing) {
        return Vec3.atBottomCenterOf(main).lerp(Vec3.atBottomCenterOf(part(main, facing, 3)), 0.5);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        Level level = context.getLevel();
        return IntStream.range(0, 4)
            .mapToObj(i -> this.defaultBlockState().setValue(FACING, facing).setValue(PART, i))
            .filter(state -> IntStream.range(0, 4).mapToObj(i -> part(main(state, context.getClickedPos()), facing, i))
                .allMatch(pos -> level.isInWorldBounds(pos) && level.getWorldBorder().isWithinBounds(pos) && level.getBlockState(pos).canBeReplaced(context)))
            .findFirst()
            .orElseGet(() -> {
                if (level.isClientSide && context.getPlayer() != null) {
                    context.getPlayer().displayClientMessage(Component.translatable("message.starkarmory.needs_2x2"), true);
                }

                return null;
            });
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide) {
            this.build(level, main(state, pos), state.getValue(FACING));
        }
    }

    public void build(Level level, BlockPos main, Direction facing) {
        for (int i = 0; i < 4; i++) {
            level.setBlock(part(main, facing, i), this.defaultBlockState().setValue(FACING, facing).setValue(PART, i), 3);
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock())) {
            super.onRemove(state, level, pos, newState, moved);
            BlockPos main = main(state, pos);
            for (int i = 0; i < 4; i++) {
                BlockPos other = part(main, state.getValue(FACING), i);
                BlockState there = level.getBlockState(other);
                if (there.is(this) && main(there, other).equals(main)) {
                    level.setBlock(other, Blocks.AIR.defaultBlockState(), 35);
                }
            }
        }
    }

    /** Empty handed and crouching it turns the page above the table, otherwise it opens the screen. */
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        BlockPos main = main(state, pos);
        if (hand == InteractionHand.MAIN_HAND && level.getBlockEntity(main) instanceof HoloTableBlockEntity table) {
            if (player.isShiftKeyDown()) {
                if (!level.isClientSide) {
                    table.show(table.page() + 1);
                }
            } else if (level.isClientSide) {
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> AssistantScreen.open(main));
            }
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == 0 ? new HoloTableBlockEntity(pos, state) : null;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.HOLO_TABLE.get(), HoloTableBlockEntity::serverTick);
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
