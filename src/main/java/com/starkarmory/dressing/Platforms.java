package com.starkarmory.dressing;

import com.starkarmory.block.entity.DressingPlatformBlockEntity;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The loaded platforms of every level: where a called suit can land, and which ones stand in a row. */
public final class Platforms {
    private static final int LONGEST_ROW = 32;
    private static final Map<Level, Set<DressingPlatformBlockEntity>> LOADED = new WeakHashMap<>();

    private Platforms() {
    }

    public static void join(Level level, DressingPlatformBlockEntity platform) {
        LOADED.computeIfAbsent(level, k -> Collections.newSetFromMap(new WeakHashMap<>())).add(platform);
    }

    public static void leave(Level level, DressingPlatformBlockEntity platform) {
        Set<DressingPlatformBlockEntity> set = LOADED.get(level);
        if (set != null) {
            set.remove(platform);
        }
    }

    @Nullable
    public static DressingPlatformBlockEntity nearestFree(Level level, Vec3 to, double range) {
        DressingPlatformBlockEntity best = null;
        double bestDistance = range * range;
        for (DressingPlatformBlockEntity platform : LOADED.getOrDefault(level, Set.of())) {
            double distance = platform.floor().distanceToSqr(to);
            if (!platform.isRemoved() && platform.free() && distance <= bestDistance) {
                best = platform;
                bestDistance = distance;
            }
        }

        return best;
    }

    /** The platform and all those touching side to side, the nearest first. */
    public static List<DressingPlatformBlockEntity> row(DressingPlatformBlockEntity from) {
        List<DressingPlatformBlockEntity> row = new ArrayList<>();
        row.add(from);
        for (int i = 0; i < row.size() && row.size() < LONGEST_ROW; i++) {
            BlockPos at = row.get(i).getBlockPos();
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                BlockPos next = at.relative(direction, 3);
                if (from.getLevel().isLoaded(next) && from.getLevel().getBlockEntity(next) instanceof DressingPlatformBlockEntity other && !row.contains(other)) {
                    row.add(other);
                }
            }
        }

        return row;
    }
}
