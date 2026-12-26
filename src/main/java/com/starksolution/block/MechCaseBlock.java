package com.starksolution.block;

import com.starksolution.armory.ArmorySavedData;
import com.starksolution.block.entity.CasePartBlockEntity;
import com.starksolution.block.entity.HallOfArmorBlockEntity;
import com.starksolution.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/** The case of the mechs: 3x3x3 blocks put down and broken as one. The suit is held by the middle block of the floor. */
public class MechCaseBlock extends BaseEntityBlock implements SuitCase {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** To the right of the front, up, and away from the front. */
    public static final IntegerProperty SIDE = IntegerProperty.create("side", 0, 2);
    public static final IntegerProperty LAYER = IntegerProperty.create("layer", 0, 2);
    public static final IntegerProperty DEPTH = IntegerProperty.create("depth", 0, 2);

    public MechCaseBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(SIDE, 1).setValue(LAYER, 0).setValue(DEPTH, 1));
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        builder.add(FACING, SIDE, LAYER, DEPTH);
    }

    private static BlockPos part(BlockPos base, Direction facing, int side, int layer, int depth) {
        return base.relative(facing.getClockWise(), side - 1).above(layer).relative(facing.getOpposite(), depth - 1);
    }

    @Override
    public BlockPos basePos(Level level, BlockState state, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        return pos.relative(facing.getClockWise(), 1 - state.getValue(SIDE)).below(state.getValue(LAYER)).relative(facing.getOpposite(), 1 - state.getValue(DEPTH));
    }

    @Override
    public Direction front(BlockState state) {
        return state.getValue(FACING);
    }

    @Override
    public boolean big() {
        return true;
    }

    private static boolean isBase(BlockState state) {
        return state.getValue(SIDE) == 1 && state.getValue(LAYER) == 0 && state.getValue(DEPTH) == 1;
    }

    /** The clicked block becomes the middle of the front: the case grows away from the player. */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        Level level = context.getLevel();
        BlockPos base = context.getClickedPos().relative(facing.getOpposite());

        for (int i = 0; i < 27; i++) {
            BlockPos pos = part(base, facing, i % 3, i / 9, i / 3 % 3);
            if (pos.getY() >= level.getMaxBuildHeight() || !level.getWorldBorder().isWithinBounds(pos) || !level.getBlockState(pos).canBeReplaced(context)) {
                return null;
            }
        }

        return this.defaultBlockState().setValue(FACING, facing).setValue(DEPTH, 0);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide) {
            BlockPos base = this.basePos(level, state, pos);
            this.build(level, base, state.getValue(FACING));
            if (placer instanceof ServerPlayer owner) {
                ArmorySavedData.get(owner.server).hallOwner(GlobalPos.of(level.dimension(), base), owner.getUUID(), true);
            }
        }
    }

    public void build(Level level, BlockPos base, Direction facing) {
        for (int i = 0; i < 27; i++) {
            BlockState state = this.defaultBlockState().setValue(FACING, facing).setValue(SIDE, i % 3).setValue(LAYER, i / 9).setValue(DEPTH, i / 3 % 3);
            level.setBlock(part(base, facing, i % 3, i / 9, i / 3 % 3), state, 3);
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock())) {
            BlockPos base = this.basePos(level, state, pos);
            // First the suit, while the block that holds it is still known; then the other parts, without drops of their own.
            if (level.getBlockEntity(base) instanceof HallOfArmorBlockEntity hall) {
                hall.dropContents(level, base);
            }

            super.onRemove(state, level, pos, newState, moved);
            Direction facing = state.getValue(FACING);
            for (int i = 0; i < 27; i++) {
                BlockPos other = part(base, facing, i % 3, i / 9, i / 3 % 3);
                BlockState there = level.getBlockState(other);
                if (there.is(this) && this.basePos(level, there, other).equals(base)) {
                    level.setBlock(other, Blocks.AIR.defaultBlockState(), 35);
                }
            }
        }
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        } else {
            return level.getBlockEntity(this.basePos(level, state, pos)) instanceof HallOfArmorBlockEntity hall ? hall.use(player, hand) : InteractionResult.PASS;
        }
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        if (isBase(state)) {
            return new HallOfArmorBlockEntity(pos, state);
        } else {
            return state.getValue(LAYER) == 0 ? new CasePartBlockEntity(pos, state) : null;
        }
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return isBase(state)
            ? createTickerHelper(type, ModBlockEntities.HALL_OF_ARMOR.get(), level.isClientSide ? HallOfArmorBlockEntity::clientTick : HallOfArmorBlockEntity::serverTick)
            : null;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1.0F;
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }
}
