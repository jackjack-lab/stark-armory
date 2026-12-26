package com.starksolution.dressing;

import com.starksolution.block.DressingPlatformBlock;
import com.starksolution.block.RowPart;
import com.starksolution.block.entity.DressingPlatformBlockEntity;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Platforms in a line are one machine. Who belongs together is written in the blocks, so both sides read the same. */
public final class PlatformRow {
    public static final int MOST = 5;

    private PlatformRow() {
    }

    /** The whole row of a platform, in order; only what is loaded. */
    public static List<DressingPlatformBlockEntity> of(DressingPlatformBlockEntity platform) {
        List<DressingPlatformBlockEntity> row = new ArrayList<>(MOST);
        row.add(platform);
        Axis axis = platform.part().axis();
        if (axis != null) {
            for (int way = -1; way <= 1; way += 2) {
                DressingPlatformBlockEntity at = platform;
                while (at.part().goesOn(way) && row.size() < MOST) {
                    at = next(at, axis, way);
                    if (at == null || at.part().axis() != axis || !at.part().goesOn(-way)) {
                        break;
                    }

                    row.add(way < 0 ? 0 : row.size(), at);
                }
            }
        }

        return row;
    }

    @Nullable
    private static DressingPlatformBlockEntity next(DressingPlatformBlockEntity from, Axis axis, int way) {
        BlockPos at = from.getBlockPos().relative(axis, 3 * way);
        Level level = from.getLevel();
        return level != null && level.isLoaded(at) && level.getBlockEntity(at) instanceof DressingPlatformBlockEntity other ? other : null;
    }

    /** What ends right beside the platform and can go on with it. */
    private static List<DressingPlatformBlockEntity> ending(DressingPlatformBlockEntity platform, Axis axis, int way) {
        DressingPlatformBlockEntity other = next(platform, axis, way);
        if (other == null || other.part() != RowPart.SINGLE && (other.part().axis() != axis || other.part().goesOn(-way))) {
            return List.of();
        }

        return of(other);
    }

    /** A platform on its own becomes part of the longest row it fits in. */
    public static void join(DressingPlatformBlockEntity platform) {
        if (platform.part() != RowPart.SINGLE) {
            return;
        }

        List<DressingPlatformBlockEntity> best = List.of(platform);
        Axis along = Axis.X;
        for (Axis axis : new Axis[]{Axis.X, Axis.Z}) {
            List<DressingPlatformBlockEntity> before = ending(platform, axis, -1);
            List<DressingPlatformBlockEntity> after = ending(platform, axis, 1);
            if (before.size() + after.size() >= MOST) {
                if (before.size() >= after.size()) {
                    after = List.of();
                } else {
                    before = List.of();
                }
            }

            if (before.size() + after.size() < MOST && before.size() + after.size() + 1 > best.size()) {
                best = new ArrayList<>(before);
                best.add(platform);
                best.addAll(after);
                along = axis;
            }
        }

        if (best.size() > 1) {
            label(best, along);
        }
    }

    /** What is left on the two sides goes on as two rows. */
    public static void leave(DressingPlatformBlockEntity platform) {
        Axis axis = platform.part().axis();
        if (axis != null) {
            List<DressingPlatformBlockEntity> row = of(platform);
            int at = row.indexOf(platform);
            label(row.subList(0, at), axis);
            label(row.subList(at + 1, row.size()), axis);
        }
    }

    private static void label(List<DressingPlatformBlockEntity> row, Axis axis) {
        String name = row.stream().map(DressingPlatformBlockEntity::ownName).filter(own -> !own.isEmpty()).findFirst().orElse("");
        row.forEach(DressingPlatformBlockEntity::halt);
        for (int i = 0; i < row.size(); i++) {
            DressingPlatformBlockEntity platform = row.get(i);
            Level level = platform.getLevel();
            BlockPos middle = platform.getBlockPos();
            RowPart part = RowPart.of(axis, i, row.size());
            for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-1, 0, -1), middle.offset(1, 0, 1))) {
                BlockState state = level.getBlockState(pos);
                if (state.getBlock() instanceof DressingPlatformBlock && DressingPlatformBlock.middle(state, pos).equals(middle)) {
                    level.setBlock(pos, state.setValue(DressingPlatformBlock.ROW, part), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }

            platform.setOwnName(name);
        }

        row.forEach(Platforms::note);
    }
}
