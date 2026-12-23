package com.starkarmory.block;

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
public class CarouselBlock extends SquareBlock implements SuitCase {
    public static final int SEATS = 6;
    private static final int[][] CELLS = {{1, 0}, {2, 0}, {2, 2}, {1, 2}, {0, 2}, {0, 0}};

    public CarouselBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected boolean tall() {
        return true;
    }

    public static BlockPos seat(BlockPos middle, Direction facing, int seat) {
        return part(middle, facing, CELLS[seat][0], 0, CELLS[seat][1]);
    }

    /** The seat a block of the floor holds, or -1. */
    private static int seatOf(BlockState state) {
        for (int i = 0; i < SEATS; i++) {
            if (layer(state) == 0 && state.getValue(SIDE) == CELLS[i][0] && state.getValue(DEPTH) == CELLS[i][1]) {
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

        // Every other block leads to a seat beside it, so that from any of them all six are found.
        int side = state.getValue(SIDE);
        return part(middle(state, pos), state.getValue(FACING), side, 0, side == 1 ? 0 : 2);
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
        super.setPlacedBy(level, pos, state, placer, stack);
        if (placer instanceof ServerPlayer owner) {
            for (int i = 0; i < SEATS; i++) {
                ArmorySavedData.get(owner.server).hallOwner(GlobalPos.of(level.dimension(), seat(middle(state, pos), state.getValue(FACING), i)), owner.getUUID(), false);
            }
        }
    }

    @Override
    protected void emptyOut(Level level, BlockPos middle, Direction facing) {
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
