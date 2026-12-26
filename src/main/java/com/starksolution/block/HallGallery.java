package com.starksolution.block;

import com.starksolution.block.entity.HallOfArmorBlockEntity;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public final class HallGallery {
    public static final int MAX_CASES = 64;

    private HallGallery() {
    }

    public static List<HallOfArmorBlockEntity> cases(Level level, BlockPos start) {
        List<HallOfArmorBlockEntity> found = new ArrayList<>();
        BlockPos first = baseAt(level, start);
        if (first == null) {
            return found;
        }

        Deque<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        queue.add(first);
        seen.add(first);

        while (!queue.isEmpty() && found.size() < MAX_CASES) {
            BlockPos pos = queue.poll();
            if (level.getBlockEntity(pos) instanceof HallOfArmorBlockEntity hall) {
                found.add(hall);

                for (BlockPos next : touching(level, pos)) {
                    if (seen.add(next)) {
                        queue.add(next);
                    }
                }
            }
        }

        return found;
    }

    /** The cases standing side by side with this one. */
    public static Set<BlockPos> touching(Level level, BlockPos base) {
        Set<BlockPos> cases = new LinkedHashSet<>();
        if (level.getBlockState(base).getBlock() instanceof SuitCase suitCase) {
            cases.addAll(suitCase.together(level, level.getBlockState(base), base));
            int reach = suitCase.big() ? 1 : 0;
            for (Direction direction : Plane.HORIZONTAL) {
                for (int along = -reach; along <= reach; along++) {
                    BlockPos next = baseAt(level, base.relative(direction, reach + 1).relative(direction.getClockWise(), along));
                    if (next != null) {
                        cases.add(next);
                    }
                }
            }
        }

        return cases;
    }

    @Nullable
    private static BlockPos baseAt(Level level, BlockPos pos) {
        if (!level.isLoaded(pos)) {
            return null;
        }

        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof SuitCase suitCase ? suitCase.basePos(level, state, pos) : null;
    }

    @Nullable
    public static BlockPos adjacentCase(Level level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            BlockPos base = baseAt(level, pos.relative(direction));
            if (base != null) {
                return base;
            }
        }

        return null;
    }
}
