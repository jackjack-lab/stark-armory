package com.starkarmory.vesper;

import java.util.List;
import java.util.UUID;
import org.jetbrains.annotations.Nullable;

/** The suit picked in a list one scrolls through. */
public final class SuitChoice {
    private SuitChoice() {
    }

    /** The first of those that fit when the choice is kept in the middle, except at both ends. */
    public static int first(int at, int size, int shown) {
        return Math.max(0, Math.min(at - shown / 2, size - shown));
    }

    /** Round and round; the first one when the last choice is gone. */
    @Nullable
    public static UUID next(List<UUID> suits, @Nullable UUID now, int steps) {
        if (suits.isEmpty()) {
            return null;
        }

        int at = now == null ? -1 : suits.indexOf(now);
        return at < 0 ? suits.get(0) : suits.get(Math.floorMod(at + steps, suits.size()));
    }
}
