package com.starkarmory.suit;

import java.util.Locale;

public enum ModelFamily {
    CAVE,
    PROTOTYPE,
    CLASSIC,
    LEGION_LIGHT,
    LEGION_STANDARD,
    LEGION_HEAVY,
    MODERN,
    NANO,
    WAR_MACHINE,
    MECH;

    public String fileName() {
        return this.name().toLowerCase(Locale.ROOT);
    }
}
