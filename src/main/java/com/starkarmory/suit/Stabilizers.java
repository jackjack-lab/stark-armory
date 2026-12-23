package com.starkarmory.suit;

import java.util.List;
import java.util.Map;
import org.jetbrains.annotations.Nullable;

/**
 * The fins that open on the back of the better suits when a boost starts. Each suit has its own set, in its own style.
 * Everything is in model units on the body part: x to the side, y down from the shoulders, z away from the back.
 */
public final class Stabilizers {
    public static final float SPEED = 1.15F;
    /** Turns with the fins out are this much tighter. */
    public static final float TIGHTER = 0.6F;
    public static final int OPEN_TICKS = 6;
    /** They have to stand out beyond the arms. */
    private static final float SIZE = 1.5F;
    private static final int PRIMARY = 0;
    private static final int SECONDARY = 1;
    private static final int TRIM = 2;
    private static final Map<String, List<Blade>> SETS = Map.ofEntries(
        // The flaps of the jet pack, broad and square.
        Map.entry("mark_7", List.of(blade(1.4, 2.6, 8, 4.6, 3.4, -18, 24, PRIMARY), blade(1.4, 7.6, 5, 3, 1.8, 28, 30, SECONDARY))),
        // Exhaust pipes of a dragster.
        Map.entry("mark_22", List.of(blade(1.6, 2, 7.5, 1.5, 1.5, -42, 34, SECONDARY), blade(1.8, 4.4, 8, 1.5, 1.5, -12, 34, SECONDARY), blade(1.6, 6.8, 6.5, 1.5, 1.5, 18, 34, SECONDARY))),
        // Points like the ones on its shoulders.
        Map.entry("mark_30", List.of(blade(1.2, 2.4, 11, 3, 0.4, -34, 18, PRIMARY), blade(1.4, 5.2, 7.5, 2.4, 0.4, 2, 22, SECONDARY))),
        // Control surfaces of a space shuttle, with two tails.
        Map.entry("mark_39", List.of(blade(1.6, 5, 10, 5.4, 3.6, 8, 10, PRIMARY), blade(2, 2.2, 5.5, 3.4, 2, -78, 62, TRIM))),
        // A delta wing swept towards the feet: the fastest of them all.
        Map.entry("mark_40", List.of(blade(1, 3.4, 12.5, 5, 0.5, 38, 8, PRIMARY), blade(1, 2, 5.5, 2, 0.4, -58, 40, SECONDARY))),
        // The petals already drawn on its back.
        Map.entry("mark_42", List.of(
            blade(1.4, 2, 6, 2.6, 2.2, -52, 28, SECONDARY), blade(1.6, 3.8, 6.6, 2.6, 2.2, -20, 28, PRIMARY),
            blade(1.6, 5.8, 6.4, 2.6, 2.2, 12, 28, SECONDARY), blade(1.4, 7.8, 5.4, 2.6, 2.2, 42, 28, PRIMARY))),
        Map.entry("mark_43", List.of(blade(1.4, 2.6, 8.5, 3.6, 1.8, -28, 20, PRIMARY), blade(1.4, 6.6, 6.2, 3, 1.4, 20, 26, SECONDARY))),
        // Smooth and rounded like the rest of the suit.
        Map.entry("mark_45", List.of(
            blade(1.4, 2.4, 7, 3, 1.6, -44, 26, PRIMARY), blade(1.7, 4.8, 8, 3.2, 1.6, -6, 20, PRIMARY), blade(1.4, 7.4, 6, 2.8, 1.4, 34, 26, TRIM))),
        // Thin plates that come out one after the other.
        Map.entry("mark_46", List.of(
            blade(1.4, 2.6, 8, 2.2, 1, -32, 22, PRIMARY), blade(1.5, 4.6, 8, 2.2, 1, -8, 22, TRIM), blade(1.4, 6.8, 7, 2.2, 1, 18, 22, PRIMARY))),
        Map.entry("mark_47", List.of(blade(1.3, 3, 9.5, 3, 1, -18, 18, PRIMARY), blade(1.4, 6.6, 6.5, 2.6, 0.8, 26, 24, SECONDARY))),
        // Three feathers a side.
        Map.entry("mark_49", List.of(
            blade(1.2, 2.2, 12.5, 3, 1, -36, 16, PRIMARY), blade(1.4, 4.4, 9.5, 2.8, 1, -12, 18, SECONDARY), blade(1.4, 6.6, 6.8, 2.6, 0.8, 14, 20, PRIMARY))),
        // Nanites: slivers that flow out of the back.
        Map.entry("mark_50", List.of(
            blade(1, 2.2, 10.5, 2.4, 0.2, -46, 22, PRIMARY), blade(1.2, 4.4, 9, 2.4, 0.2, -16, 20, PRIMARY), blade(1.2, 6.8, 7, 2.2, 0.2, 16, 22, PRIMARY))),
        Map.entry("mark_85", List.of(
            blade(1, 2, 11.5, 2.8, 0.4, -52, 24, PRIMARY), blade(1.2, 3.8, 10.5, 2.6, 0.4, -26, 20, SECONDARY),
            blade(1.3, 5.8, 8.5, 2.6, 0.4, 0, 20, PRIMARY), blade(1.2, 7.8, 6.5, 2.4, 0.4, 28, 24, SECONDARY)))
    );

    private Stabilizers() {
    }

    /**
     * One fin; the other side is its mirror image.
     * angle: where it points when open, 0 = straight out, positive towards the feet. rise: how far it stands off the back.
     */
    public record Blade(float x, float y, float length, float root, float tip, float angle, float rise, int color) {
        public int rgb(Palette palette) {
            return this.color == PRIMARY ? palette.primary() : (this.color == SECONDARY ? palette.secondary() : palette.trim());
        }
    }

    private static Blade blade(double x, double y, double length, double root, double tip, double angle, double rise, int color) {
        return new Blade((float)x, (float)y, (float)length * SIZE, (float)root * 1.15F, (float)tip * 1.15F, (float)angle, (float)rise, color);
    }

    public static boolean has(@Nullable SuitDefinition suit) {
        return suit != null && !suit.mech() && SETS.containsKey(suit.id());
    }

    public static List<Blade> of(SuitDefinition suit) {
        return SETS.getOrDefault(suit.id(), List.of());
    }
}
