package com.starksolution.suit;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jetbrains.annotations.Nullable;

/**
 * The better suits are steadier in a boost: faster, tighter in turns, rolling without a wait. Those made of nanites show it with fins on their back.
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
    private static final Set<String> SUITS = Set.of(
        "mark_7", "mark_22", "mark_30", "mark_39", "mark_40", "mark_42", "mark_43", "mark_45", "mark_46", "mark_47", "mark_49", "mark_50", "mark_85"
    );
    /** Only nanites can grow fins; the other suits steer better without showing any. */
    private static final Map<String, List<Blade>> SETS = Map.ofEntries(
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
            return this.color == PRIMARY ? palette.primary() : palette.secondary();
        }
    }

    private static Blade blade(double x, double y, double length, double root, double tip, double angle, double rise, int color) {
        return new Blade((float)x, (float)y, (float)length * SIZE, (float)root * 1.15F, (float)tip * 1.15F, (float)angle, (float)rise, color);
    }

    public static boolean has(@Nullable SuitDefinition suit) {
        return suit != null && !suit.mech() && SUITS.contains(suit.id());
    }

    public static List<Blade> of(SuitDefinition suit) {
        return SETS.getOrDefault(suit.id(), List.of());
    }
}
