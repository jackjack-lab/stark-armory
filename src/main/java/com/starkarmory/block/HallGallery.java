package com.starkarmory.block;

import com.starkarmory.block.entity.HallOfArmorBlockEntity;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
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
        BlockState startState = level.getBlockState(start);
        if (!(startState.getBlock() instanceof HallOfArmorBlock)) {
            return found;
        }

        Deque<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        BlockPos first = HallOfArmorBlock.lowerPos(startState, start);
        queue.add(first);
        seen.add(first);

        while (!queue.isEmpty() && found.size() < 64) {
            BlockPos pos = queue.poll();
            if (level.getBlockEntity(pos) instanceof HallOfArmorBlockEntity hall) {
                found.add(hall);

                for (Direction direction : Plane.HORIZONTAL) {
                    BlockPos next = pos.relative(direction);
                    if (seen.add(next) && level.isLoaded(next) && level.getBlockState(next).getBlock() instanceof HallOfArmorBlock) {
                        queue.add(next);
                    }
                }
            }
        }

        return found;
    }

    @Nullable
    public static BlockPos adjacentCase(Level level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            BlockPos next = pos.relative(direction);
            BlockState state = level.getBlockState(next);
            if (state.getBlock() instanceof HallOfArmorBlock) {
                return HallOfArmorBlock.lowerPos(state, next);
            }
        }

        return null;
    }
}
