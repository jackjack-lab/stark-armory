package com.starksolution.block;

import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.StringRepresentable;

/** Where a platform stands in a row that runs along X or Z; the start is on the side of the smaller coordinates. */
public enum RowPart implements StringRepresentable {
    SINGLE(null, false, false),
    X_START(Axis.X, false, true),
    X_MIDDLE(Axis.X, true, true),
    X_END(Axis.X, true, false),
    Z_START(Axis.Z, false, true),
    Z_MIDDLE(Axis.Z, true, true),
    Z_END(Axis.Z, true, false);

    @Nullable
    private final Axis axis;
    private final boolean before;
    private final boolean after;

    RowPart(@Nullable Axis axis, boolean before, boolean after) {
        this.axis = axis;
        this.before = before;
        this.after = after;
    }

    public static RowPart of(Axis axis, int index, int size) {
        if (size < 2) {
            return SINGLE;
        }

        int first = axis == Axis.X ? 1 : 4;
        return values()[index == 0 ? first : index == size - 1 ? first + 2 : first + 1];
    }

    @Nullable
    public Axis axis() {
        return this.axis;
    }

    /** Whether the row goes on towards the smaller (-1) or larger (1) coordinates. */
    public boolean goesOn(int way) {
        return way < 0 ? this.before : this.after;
    }

    @Override
    public String getSerializedName() {
        return this.name().toLowerCase(Locale.ROOT);
    }
}
