package com.starksolution.client.screen;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.jetbrains.annotations.Nullable;

/** Which rows of a list are picked, with the same keys as in a file window. */
public final class Selection {
    private Selection() {
    }

    /**
     * A click picks one row alone, CTRL adds it or takes it away, SHIFT picks everything from the last row clicked without SHIFT.
     *
     * @return the row the next SHIFT starts from
     */
    public static UUID click(List<UUID> rows, Set<UUID> chosen, UUID clicked, @Nullable UUID anchor, boolean ctrl, boolean shift) {
        int from = shift && anchor != null ? rows.indexOf(anchor) : -1;
        if (from >= 0) {
            if (!ctrl) {
                chosen.clear();
            }

            int to = rows.indexOf(clicked);
            chosen.addAll(rows.subList(Math.min(from, to), Math.max(from, to) + 1));
            return anchor;
        }

        if (!ctrl) {
            chosen.clear();
            chosen.add(clicked);
        } else if (!chosen.remove(clicked)) {
            chosen.add(clicked);
        }

        return clicked;
    }
}
