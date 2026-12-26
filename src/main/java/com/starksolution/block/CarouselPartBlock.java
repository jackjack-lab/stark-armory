package com.starksolution.block;

import com.starksolution.block.entity.CarouselBlockEntity;
import com.starksolution.block.entity.HallOfArmorBlockEntity;
import com.starksolution.carousel.CarouselAssembly;
import com.starksolution.client.screen.CarouselScreen;
import com.starksolution.item.NanoReactorItem;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.registry.ModBlockEntities;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

/** Module, post or the room between them. Alone they are building material; together they are one carousel, and each block acts for all. */
public abstract class CarouselPartBlock extends Block implements SuitCase {
    public static final BooleanProperty FORMED = BooleanProperty.create("formed");
    /** False for the corners outside of a round plate. */
    public static final BooleanProperty SOLID = BooleanProperty.create("solid");
    /** Who placed the last block of a carousel that waits for somebody to step out of it. */
    private static final Map<GlobalPos, UUID> WAITING = new HashMap<>();

    protected CarouselPartBlock(Properties properties) {
        super(properties);
    }

    protected boolean formed(BlockState state) {
        return state.getValue(FORMED);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return this.formed(state) ? RenderShape.INVISIBLE : RenderShape.MODEL;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level instanceof ServerLevel server && placer instanceof ServerPlayer player) {
            CarouselAssembly.Result result = CarouselAssembly.assemble(server, pos, player.getUUID(), player.getDirection().getOpposite());
            CarouselBlockEntity carousel = CarouselAssembly.at(level, pos);
            if (result == CarouselAssembly.Result.MADE && carousel != null) {
                player.displayClientMessage(
                    Component.translatable("message.starkarmory.carousel_made", carousel.shape().x(), carousel.shape().z(), carousel.shape().floors(), carousel.seats()), true
                );
            } else if (result == CarouselAssembly.Result.OBSTACLE) {
                player.displayClientMessage(Component.translatable("message.starkarmory.carousel_blocked"), true);
            } else if (result == CarouselAssembly.Result.PERSON) {
                player.displayClientMessage(Component.translatable("message.starkarmory.carousel_step_out"), true);
                WAITING.put(GlobalPos.of(level.dimension(), pos.immutable()), player.getUUID());
            }
        }
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, level, pos, old, moved);
        this.lookAgain(level, pos, state, 2);
    }

    private void lookAgain(Level level, BlockPos pos, BlockState state, int delay) {
        if (!level.isClientSide && !CarouselAssembly.working() && !this.formed(state)) {
            level.scheduleTick(pos, this, delay);
        }
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!this.formed(state)) {
            GlobalPos here = GlobalPos.of(level.dimension(), pos.immutable());
            UUID owner = WAITING.remove(here);
            if (CarouselAssembly.assemble(level, pos, owner) == CarouselAssembly.Result.PERSON) {
                if (owner != null) {
                    WAITING.put(here, owner);
                }

                level.scheduleTick(pos, this, 10);
            }
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        if (level instanceof ServerLevel server && !CarouselAssembly.working() && this.formed(state) && !state.is(now.getBlock())) {
            CarouselBlockEntity carousel = CarouselAssembly.at(level, pos, state);
            if (carousel != null) {
                CarouselAssembly.broken(server, carousel, pos, now);
            }
        }

        // Its block may already be there again.
        if (!level.getBlockState(pos).is(state.getBlock())) {
            super.onRemove(state, level, pos, now, moved);
        }
    }

    @Nullable
    @Override
    public BlockPos basePos(Level level, BlockState state, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof HallOfArmorBlockEntity) {
            return pos;
        }

        CarouselBlockEntity carousel = CarouselAssembly.at(level, pos, state);
        return carousel == null ? null : carousel.seatPos(carousel.position());
    }

    @Override
    public Direction front(BlockState state) {
        return Direction.NORTH;
    }

    @Override
    public boolean big() {
        return false;
    }

    /** From one seat all the others are found, though they do not touch. */
    @Override
    public List<BlockPos> together(Level level, BlockState state, BlockPos base) {
        CarouselBlockEntity carousel = CarouselAssembly.at(level, base, state);
        return carousel == null ? List.of() : carousel.seatBlocks();
    }

    @Override
    public Vec3 feet(Level level, BlockState state, BlockPos base) {
        CarouselBlockEntity carousel = CarouselAssembly.at(level, base, state);
        int seat = carousel == null ? -1 : carousel.seatBlocks().indexOf(base);
        return seat < 0 ? SuitCase.super.feet(level, state, base) : carousel.feet(seat, 1.0F);
    }

    @Override
    public float yaw(Level level, BlockState state, BlockPos base) {
        CarouselBlockEntity carousel = CarouselAssembly.at(level, base, state);
        int seat = carousel == null ? -1 : carousel.seatBlocks().indexOf(base);
        return seat < 0 ? 0.0F : carousel.yaw(seat, 1.0F);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        CarouselBlockEntity carousel = this.formed(state) ? CarouselAssembly.at(level, pos, state) : null;
        if (carousel == null) {
            return InteractionResult.PASS;
        }

        ItemStack held = player.getItemInHand(hand);
        if (held.isEmpty() && player.isShiftKeyDown()) {
            if (level.isClientSide) {
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> CarouselScreen.open(carousel.getBlockPos()));
            }

            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (!held.isEmpty() && !(held.getItem() instanceof SuitArmorItem) && !(held.getItem() instanceof NanoReactorItem)) {
            return InteractionResult.PASS;
        }

        return level.isClientSide ? InteractionResult.SUCCESS : carousel.use(player, hand);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moved) {
        if (level.isClientSide || CarouselAssembly.working()) {
            return;
        }

        CarouselBlockEntity carousel = this.formed(state) ? CarouselAssembly.at(level, pos, state) : null;
        if (carousel != null) {
            carousel.powered(carousel.shape().cells().anyMatch(level::hasNeighborSignal));
        } else {
            this.lookAgain(level, pos, state, 4);
        }
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return this.formed(state);
    }

    /** From 1 on: the suit now in front. Redstone ends at 15. */
    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        CarouselBlockEntity carousel = CarouselAssembly.at(level, pos, state);
        return carousel == null ? 0 : Math.min(15, carousel.position() + 1);
    }

    @Nullable
    @SuppressWarnings("unchecked")
    protected static <T extends BlockEntity> BlockEntityTicker<T> caseTicker(Level level, BlockEntityType<T> type) {
        return level.isClientSide || type != ModBlockEntities.HALL_OF_ARMOR.get() ? null
            : (BlockEntityTicker<T>)(BlockEntityTicker<HallOfArmorBlockEntity>)HallOfArmorBlockEntity::serverTick;
    }
}
