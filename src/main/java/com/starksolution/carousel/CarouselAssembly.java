package com.starksolution.carousel;

import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.block.CarouselModuleBlock;
import com.starksolution.block.CarouselPartBlock;
import com.starksolution.block.CarouselPostBlock;
import com.starksolution.block.CarouselSpaceBlock;
import com.starksolution.block.entity.CarouselBlockEntity;
import com.starksolution.block.entity.HallOfArmorBlockEntity;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.energy.ReactorShapes;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.suit.NanoReactors;
import com.starksolution.registry.ModBlocks;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Makes one machine of a rectangle of modules with a post on every corner, and takes it apart again. Whatever changes, the suits
 * come out first and go back in by the number of their seat; those without a place go to the deposit of the owner.
 */
public final class CarouselAssembly {
    /** Modules looked at in one heap: a carousel has at most 81. */
    private static final int HEAP = 1024;
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    private static final Comparator<CarouselShape> ORDER = Comparator.comparingInt((CarouselShape shape) -> -shape.volume())
        .thenComparingInt(shape -> shape.wide() - shape.deep())
        .thenComparing(CarouselShape::origin);
    /** Its own changes must not set it off again. */
    private static boolean working;

    public enum Result {
        NOTHING, MADE, OBSTACLE, PERSON
    }

    /** What stood on a seat, and where that seat was. */
    public record Kept(BlockPos at, List<ItemStack> suit, int energy) {
    }

    /** Everything a carousel holds while its blocks change. */
    public static final class Load {
        public final List<Kept> kept = new ArrayList<>();
        final Set<BlockPos> cells = new LinkedHashSet<>();
        public int position;
        public boolean powered;
        public String name = "";
        @Nullable
        public UUID owner;

        public void take(ServerLevel level, BlockPos at) {
            GlobalPos place = GlobalPos.of(level.dimension(), at.immutable());
            this.owner = this.owner == null ? ArmorySavedData.get(level.getServer()).hallOwner(place) : this.owner;
            if (level.getBlockEntity(at) instanceof HallOfArmorBlockEntity hall) {
                hall.ensureValidated();
                this.kept.add(new Kept(at.immutable(), List.copyOf(hall.rack().takeAll()), hall.energy().getEnergyStored()));
            } else {
                this.kept.add(new Kept(at.immutable(), List.of(), 0));
            }
        }
    }

    private CarouselAssembly() {
    }

    public static boolean working() {
        return working;
    }

    /** The carousel this block is a part of. */
    @Nullable
    public static CarouselBlockEntity at(BlockGetter level, BlockPos pos) {
        return at(level, pos, level.getBlockState(pos));
    }

    /** The same, for a block that is no longer there. */
    @Nullable
    public static CarouselBlockEntity at(BlockGetter level, BlockPos pos, BlockState state) {
        BlockPos.MutableBlockPos down = pos.mutable();
        BlockState there = state;
        for (int i = 0; i < CarouselShape.MOST && !(there.getBlock() instanceof CarouselModuleBlock); i++) {
            if (!(there.getBlock() instanceof CarouselPartBlock)) {
                return null;
            }

            down.move(Direction.DOWN);
            there = level.getBlockState(down);
        }

        if (!(there.getBlock() instanceof CarouselModuleBlock) || !there.getValue(CarouselPartBlock.FORMED)) {
            return null;
        }

        BlockPos origin = down.offset(-there.getValue(CarouselModuleBlock.EAST), 0, -there.getValue(CarouselModuleBlock.SOUTH));
        return level.getBlockEntity(origin) instanceof CarouselBlockEntity carousel && carousel.shape() != null && carousel.shape().contains(pos) ? carousel : null;
    }

    public static Result assemble(ServerLevel level, BlockPos pos, @Nullable UUID owner) {
        return assemble(level, pos, owner, Direction.NORTH);
    }

    /** Looks for the largest carousels the modules around this block can be. */
    public static Result assemble(ServerLevel level, BlockPos pos, @Nullable UUID owner, Direction front) {
        if (working) {
            return Result.NOTHING;
        }

        BlockPos.MutableBlockPos foot = pos.mutable();
        while (level.getBlockState(foot).getBlock() instanceof CarouselPostBlock) {
            foot.move(Direction.DOWN);
        }

        Set<BlockPos> heap = heap(level, foot.immutable());
        Map<BlockPos, Integer> columns = new HashMap<>();
        for (BlockPos module : heap) {
            int height = 1;
            while (height < CarouselShape.MOST && level.getBlockState(module.above(height)).getBlock() instanceof CarouselPostBlock) {
                height++;
            }

            if (height >= CarouselShape.LEAST) {
                columns.put(module, height);
            }
        }

        Result result = Result.NOTHING;
        boolean again = true;
        while (again) {
            again = false;
            Set<CarouselBlockEntity> standing = new LinkedHashSet<>();
            heap.forEach(module -> {
                CarouselBlockEntity carousel = at(level, module);
                if (carousel != null) {
                    standing.add(carousel);
                }
            });
            for (CarouselShape shape : candidates(heap, columns, standing, front)) {
                List<CarouselBlockEntity> inside = standing.stream().filter(other -> shape.covers(other.shape())).toList();
                Result room = room(level, shape);
                if (room == Result.MADE) {
                    Load load = new Load();
                    inside.forEach(other -> take(level, other, load));
                    CarouselShape made = inside.isEmpty() ? shape
                        : new CarouselShape(shape.origin(), shape.x(), shape.z(), shape.height(), CarouselShape.front(shape.x(), shape.z(), inside.get(0).shape().front()));
                    load.owner = load.owner == null ? owner : load.owner;
                    rebuild(level, load, made, null, pos);
                    result = Result.MADE;
                    again = true;
                    break;
                }

                result = result == Result.MADE || result == Result.PERSON ? result : room;
            }
        }

        return result;
    }

    private static Set<BlockPos> heap(ServerLevel level, BlockPos start) {
        Set<BlockPos> heap = new HashSet<>();
        Deque<BlockPos> queue = new ArrayDeque<>();
        if (level.getBlockState(start).getBlock() instanceof CarouselModuleBlock) {
            heap.add(start);
            queue.add(start);
        }

        while (!queue.isEmpty() && heap.size() < HEAP) {
            BlockPos pos = queue.poll();
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                BlockPos next = pos.relative(direction);
                if (!heap.contains(next) && level.isLoaded(next) && level.getBlockState(next).getBlock() instanceof CarouselModuleBlock) {
                    heap.add(next);
                    queue.add(next);
                }
            }
        }

        return heap;
    }

    /** Whole rectangles with a post on each corner that do not cut a standing carousel, and are more than what stands there. */
    private static List<CarouselShape> candidates(Set<BlockPos> heap, Map<BlockPos, Integer> columns, Set<CarouselBlockEntity> standing, Direction front) {
        List<BlockPos> corners = new ArrayList<>(columns.keySet());
        List<CarouselShape> out = new ArrayList<>();
        for (int i = 0; i < corners.size(); i++) {
            for (int j = i + 1; j < corners.size(); j++) {
                BlockPos a = corners.get(i);
                BlockPos b = corners.get(j);
                int x = Math.abs(a.getX() - b.getX()) + 1;
                int z = Math.abs(a.getZ() - b.getZ()) + 1;
                Integer third = columns.get(new BlockPos(a.getX(), a.getY(), b.getZ()));
                Integer fourth = columns.get(new BlockPos(b.getX(), a.getY(), a.getZ()));
                if (third == null || fourth == null || !CarouselShape.possible(x, z, CarouselShape.LEAST)) {
                    continue;
                }

                int height = Math.min(Math.min(columns.get(a), columns.get(b)), Math.min(third, fourth));
                BlockPos origin = new BlockPos(Math.min(a.getX(), b.getX()), a.getY(), Math.min(a.getZ(), b.getZ()));
                CarouselShape shape = new CarouselShape(origin, x, z, height, CarouselShape.front(x, z, front));
                if (!out.contains(shape) && standing.stream().allMatch(other -> !shape.meets(other.shape()) || shape.covers(other.shape()) && shape.volume() > other.shape().volume())
                    && shape.base().allMatch(heap::contains) && !(shape.deep() == 1 && unfinished(heap, standing, shape))) {
                    out.add(shape);
                }
            }
        }

        out.sort(ORDER);
        return out;
    }

    /** One block deep with more modules all along it: the first two posts of something larger, not a row. */
    private static boolean unfinished(Set<BlockPos> heap, Set<CarouselBlockEntity> standing, CarouselShape row) {
        Direction across = row.x() > row.z() ? Direction.SOUTH : Direction.EAST;
        return java.util.stream.Stream.of(across, across.getOpposite()).anyMatch(way -> row.base().map(pos -> pos.relative(way))
            .allMatch(pos -> heap.contains(pos) && standing.stream().noneMatch(other -> other.shape().contains(pos))));
    }

    private static Result room(ServerLevel level, CarouselShape shape) {
        boolean free = shape.cells().skip((long)shape.x() * shape.z()).allMatch(pos -> {
            BlockState state = level.getBlockState(pos);
            return state.getBlock() instanceof CarouselPartBlock || state.canBeReplaced() && state.getFluidState().isEmpty();
        });
        if (!free) {
            return Result.OBSTACLE;
        }

        AABB space = shape.box().deflate(0.05);
        return level.players().stream().anyMatch(player -> !player.isSpectator() && player.getBoundingBox().intersects(space)) ? Result.PERSON : Result.MADE;
    }

    /** With all its blocks, on a place that is free. */
    public static void build(ServerLevel level, CarouselShape shape, @Nullable UUID owner) {
        Load load = new Load();
        load.owner = owner;
        rebuild(level, load, shape, null, shape.origin());
    }

    private static void take(ServerLevel level, CarouselBlockEntity carousel, Load load) {
        if (load.cells.isEmpty()) {
            load.position = carousel.position();
            load.powered = carousel.isPowered();
        }

        load.name = load.name.isEmpty() ? carousel.name() : load.name;
        carousel.shape().seatBlocks().forEach(at -> load.take(level, at));
        carousel.shape().cells().forEach(load.cells::add);
    }

    /** A block of it is gone, or something else is in its place: what is left becomes the largest carousel it still can be. */
    public static void broken(ServerLevel level, CarouselBlockEntity carousel, BlockPos pos, BlockState now) {
        if (working) {
            return;
        }

        CarouselShape old = carousel.shape();
        int layer = pos.getY() - old.origin().getY();
        CarouselShape left = null;
        if (layer == 0) {
            left = ReactorShapes.split(old.base().filter(cell -> !cell.equals(pos)).toList(), CarouselShape.MOST).stream()
                .filter(rest -> CarouselShape.possible(rest.x(), rest.z(), old.height()))
                .findFirst()
                .map(rest -> new CarouselShape(rest.origin(), rest.x(), rest.z(), old.height(), CarouselShape.front(rest.x(), rest.z(), old.front())))
                .orElse(null);
        } else if (old.corner(pos)) {
            left = layer < CarouselShape.LEAST ? null : new CarouselShape(old.origin(), old.x(), old.z(), layer, old.front());
        } else if (now.isAir()) {
            left = old;
        }

        Load load = new Load();
        take(level, carousel, load);
        rebuild(level, load, left, pos, pos);
    }

    /** Puts the given carousel, or none, where the load came from. The posts of corners that moved come along. */
    public static void rebuild(ServerLevel level, Load load, @Nullable CarouselShape shape, @Nullable BlockPos gone, BlockPos drop) {
        working = true;
        try {
            int spare = 0;
            boolean narrower = shape != null && gone != null && gone.getY() == shape.origin().getY();
            for (BlockPos cell : load.cells) {
                if (cell.equals(gone) || shape != null && shape.contains(cell)) {
                    continue;
                }

                BlockState there = level.getBlockState(cell);
                if (there.getBlock() instanceof CarouselModuleBlock) {
                    level.setBlock(cell, ModBlocks.CAROUSEL_MODULE.get().defaultBlockState(), QUIET);
                } else if (there.getBlock() instanceof CarouselPostBlock) {
                    spare += narrower ? 1 : 0;
                    level.setBlock(cell, narrower ? Blocks.AIR.defaultBlockState() : there.setValue(CarouselPartBlock.FORMED, false), QUIET);
                } else if (there.getBlock() instanceof CarouselSpaceBlock) {
                    level.setBlock(cell, Blocks.AIR.defaultBlockState(), QUIET);
                }
            }

            if (shape != null) {
                List<BlockPos> seats = shape.seatBlocks();
                for (BlockPos cell : shape.cells().toList()) {
                    BlockState next = ModBlocks.carousel(shape, cell, seats);
                    spare += level.getBlockState(cell).getBlock() instanceof CarouselPostBlock ? 1 : 0;
                    spare -= next.getBlock() instanceof CarouselPostBlock ? 1 : 0;
                    level.setBlock(cell, next, QUIET);
                }
            }

            fill(level, load, shape);
            if (spare > 0 && !load.cells.isEmpty()) {
                Containers.dropItemStack(level, drop.getX() + 0.5, drop.getY() + 0.5, drop.getZ() + 0.5, new ItemStack(ModBlocks.CAROUSEL_POST.get(), spare));
            }
        } finally {
            working = false;
        }

        if (shape != null) {
            shape.cells().forEach(pos -> level.updateNeighbourForOutputSignal(pos, level.getBlockState(pos).getBlock()));
        }
    }

    private static void fill(ServerLevel level, Load load, @Nullable CarouselShape shape) {
        ArmorySavedData data = ArmorySavedData.get(level.getServer());
        List<BlockPos> seats = shape == null ? List.of() : shape.seatBlocks();
        long since = load.kept.stream().mapToLong(kept -> data.hallSince(GlobalPos.of(level.dimension(), kept.at()))).min().orElse(Long.MAX_VALUE);
        Map<ArmoryRecord, Integer> away = new HashMap<>();
        for (int i = 0; i < load.kept.size(); i++) {
            GlobalPos old = GlobalPos.of(level.dimension(), load.kept.get(i).at());
            for (ArmoryRecord record : data.all()) {
                if (old.equals(record.home())) {
                    away.put(record, i);
                }
            }

            data.hallGone(old);
        }

        if (shape != null) {
            ((CarouselBlockEntity)level.getBlockEntity(shape.origin())).stand(shape, load.position, load.powered, load.name);
            if (load.owner != null) {
                claim(level, shape, load.owner);
            }
        }

        // First every suit on its own seat, then the others wherever there is room.
        List<List<ItemStack>> others = new ArrayList<>();
        for (int i = 0; i < Math.max(load.kept.size(), seats.size()); i++) {
            Kept kept = i < load.kept.size() ? load.kept.get(i) : null;
            if (i < seats.size() && level.getBlockEntity(seats.get(i)) instanceof HallOfArmorBlockEntity hall) {
                hall.ensureValidated();
                hall.energy().set(kept == null ? 0 : kept.energy());
                if (kept != null) {
                    put(hall, kept.suit());
                }
            } else if (kept != null && !kept.suit().isEmpty()) {
                others.add(kept.suit());
            }
        }

        away.forEach((record, seat) -> {
            if (record.state() != com.starksolution.armory.ArmoryState.HALL) {
                record.setHome(seat < seats.size() ? GlobalPos.of(level.dimension(), seats.get(seat)) : null);
                data.changed(record);
            }
        });
        int stored = 0;
        for (List<ItemStack> suit : others) {
            HallOfArmorBlockEntity free = seats.stream().map(level::getBlockEntity).filter(HallOfArmorBlockEntity.class::isInstance).map(HallOfArmorBlockEntity.class::cast)
                .filter(hall -> hall.rack().isEmpty()).findFirst().orElse(null);
            if (free != null) {
                put(free, suit);
            } else {
                store(level, load.kept.get(0).at(), load.owner, suit);
                stored++;
            }
        }

        for (BlockPos seat : seats) {
            GlobalPos at = GlobalPos.of(level.dimension(), seat);
            data.hallMachine(at, shape.origin(), load.name);
            data.hallSince(at, since);
        }

        ServerPlayer owner = load.owner == null || stored == 0 ? null : NanoReactors.online(level.getServer(), load.owner);
        if (owner != null) {
            owner.sendSystemMessage(Component.translatable("message.starkarmory.carousel_excess", stored));
        }
    }

    private static void put(HallOfArmorBlockEntity hall, List<ItemStack> suit) {
        for (ItemStack stack : suit) {
            hall.rack().set(((SuitArmorItem)stack.getItem()).getEquipmentSlot(), stack);
        }
    }

    public static void claim(ServerLevel level, CarouselShape shape, UUID owner) {
        ArmorySavedData data = ArmorySavedData.get(level.getServer());
        shape.seatBlocks().forEach(at -> data.hallOwner(GlobalPos.of(level.dimension(), at), owner, false));
    }

    /** Into the deposit of whoever it belongs to; a suit of nobody falls to the ground, since nobody could take it out. */
    public static void store(ServerLevel level, BlockPos at, @Nullable UUID host, List<ItemStack> suit) {
        ArmorySavedData data = ArmorySavedData.get(level.getServer());
        ArmoryRecord record = data.get(com.starksolution.armory.SuitIds.any(suit));
        UUID owner = record != null ? record.owner() : host;
        if (owner == null) {
            NanoReactors.asItems(suit).forEach(stack -> Containers.dropItemStack(level, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, stack));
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
}
