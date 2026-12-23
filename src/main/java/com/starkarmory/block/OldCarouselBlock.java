package com.starkarmory.block;

import com.starkarmory.armory.ArmoryRecord;
import com.starkarmory.armory.ArmorySavedData;
import com.starkarmory.armory.SuitIds;
import com.starkarmory.block.entity.CarouselBlockEntity;
import com.starkarmory.block.entity.HallOfArmorBlockEntity;
import com.starkarmory.block.entity.SuitRack;
import com.starkarmory.registry.ModBlockEntities;
import com.starkarmory.registry.ModBlocks;
import com.starkarmory.suit.NanoReactors;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** The carousel of 3x3 blocks from before 0.9. As soon as it is loaded it becomes a large one, or an item if there is no room. */
public class OldCarouselBlock extends SquareBlock implements SuitCase {
    private static final int[][] CELLS = {{1, 0}, {2, 0}, {2, 2}, {1, 2}, {0, 2}, {0, 0}};

    public OldCarouselBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected boolean tall() {
        return true;
    }

    public static BlockPos seat(BlockPos middle, Direction facing, int seat) {
        return part(middle, facing, CELLS[seat][0], 0, CELLS[seat][1]);
    }

    private static boolean isSeat(BlockState state) {
        return layer(state) == 0 && state.getValue(DEPTH) != 1;
    }

    @Override
    public BlockPos basePos(BlockState state, BlockPos pos) {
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

    /** False while something is in the way for now: a chunk that is not loaded, or somebody standing there. */
    public static boolean convert(ServerLevel level, BlockPos middle) {
        BlockState state = level.getBlockState(middle);
        BlockPos low = middle.offset(-CarouselBlock.REACH, 0, -CarouselBlock.REACH);
        BlockPos high = middle.offset(CarouselBlock.REACH, CarouselBlock.HEIGHT - 1, CarouselBlock.REACH);
        if (!(state.getBlock() instanceof OldCarouselBlock block) || !level.hasChunksAt(low, high)) {
            return false;
        }

        if (level.players().stream().anyMatch(player -> player.getBoundingBox().intersects(new AABB(low, high.offset(1, 1, 1))))) {
            return false;
        }

        Direction facing = state.getValue(FACING);
        ArmorySavedData data = ArmorySavedData.get(level.getServer());
        UUID owner = null;
        List<ItemStack>[] suits = new List[CarouselBlock.SEATS];
        for (int i = 0; i < suits.length; i++) {
            BlockPos seat = seat(middle, facing, i);
            UUID host = data.hallOwner(GlobalPos.of(level.dimension(), seat));
            owner = owner == null ? host : owner;
            suits[i] = List.of();
            if (level.getBlockEntity(seat) instanceof HallOfArmorBlockEntity hall) {
                hall.ensureValidated();
                suits[i] = List.copyOf(hall.rack().takeAll());
            }
        }

        level.setBlock(middle, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 35);
        CarouselBlock large = ModBlocks.CAROUSEL.get();
        boolean room = large.parts(middle, facing).allMatch(pos -> level.isInWorldBounds(pos) && level.getBlockState(pos).canBeReplaced());
        if (room) {
            large.build(level, middle, facing);
            if (owner != null) {
                large.claim(level, middle, facing, owner);
            }
        } else {
            Containers.dropItemStack(level, middle.getX() + 0.5, middle.getY() + 0.5, middle.getZ() + 0.5, new ItemStack(large));
        }

        for (int i = 0; i < suits.length; i++) {
            if (suits[i].isEmpty()) {
                continue;
            }

            if (room && level.getBlockEntity(CarouselBlock.seat(middle, facing, i)) instanceof HallOfArmorBlockEntity hall) {
                hall.ensureValidated();
                for (ItemStack stack : suits[i]) {
                    hall.rack().set(((com.starkarmory.item.SuitArmorItem)stack.getItem()).getEquipmentSlot(), stack);
                }
            } else {
                store(level, middle, data, owner, suits[i]);
            }
        }

        ServerPlayer player = owner == null ? null : NanoReactors.online(level.getServer(), owner);
        if (player != null) {
            player.sendSystemMessage(Component.translatable(room ? "message.starkarmory.carousel_grown" : "message.starkarmory.carousel_no_room", middle.getX(), middle.getY(), middle.getZ()));
        }

        return true;
    }

    private static void store(ServerLevel level, BlockPos middle, ArmorySavedData data, @Nullable UUID host, List<ItemStack> suit) {
        ArmoryRecord record = data.get(SuitIds.any(suit));
        UUID owner = record != null ? record.owner() : host;
        if (owner == null) {
            suit.forEach(stack -> Containers.dropItemStack(level, middle.getX() + 0.5, middle.getY() + 0.5, middle.getZ() + 0.5, stack));
            return;
        }

        data.deposit(owner, record == null ? null : record.id(), suit);
        if (record != null) {
            record.forgetHome();
            if (suit.size() == SuitRack.SLOTS.length) {
                record.setDeposit(suit);
            }

            data.changed(record);
        }
    }

    @Override
    protected void emptyOut(Level level, BlockPos middle, Direction facing) {
        for (int i = 0; i < CELLS.length; i++) {
            BlockPos seat = seat(middle, facing, i);
            if (level.getBlockEntity(seat) instanceof HallOfArmorBlockEntity hall) {
                hall.dropContents(level, seat);
            }
        }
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
