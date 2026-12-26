package com.starksolution.entity;

public enum ShellMode {
    STANDING,
    DRONE,
    OPEN,
    CATCH,
    RETURNING,
    SENTRY,
    LEGION,
    REMOTE,
    CLEAN_SLATE,
    /** The pilot is inside, the plates are shutting. */
    CLOSING,
    /** Counting down on the spot. */
    SELF_DESTRUCT;

    private static final ShellMode[] VALUES = values();

    public static ShellMode byId(int id) {
        return id >= 0 && id < VALUES.length ? VALUES[id] : STANDING;
    }

    public boolean flying() {
        return this == DRONE || this == CATCH || this == RETURNING || this == CLEAN_SLATE;
    }

    public boolean fights() {
        return this == SENTRY || this == LEGION;
    }
}
