package com.starksolution.assistant;

/** A list one scrolls through, of which only a part is seen. */
public final class SuitChoice {
    private SuitChoice() {
    }

    /** The first of those that fit when the choice is kept in the middle, except at both ends. */
    public static int first(int at, int size, int shown) {
        return Math.max(0, Math.min(at - shown / 2, size - shown));
    }
}
