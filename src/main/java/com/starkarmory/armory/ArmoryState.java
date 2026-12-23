package com.starkarmory.armory;

public enum ArmoryState {
    HALL,
    WORN,
    IN_FLIGHT,
    SHELL,
    STOWED,
    LOOSE,
    DESTROYED,
    // Saved by position: new states only at the end.
    DEPOSIT;

    private static final ArmoryState[] VALUES = values();

    public static ArmoryState byId(int id) {
        return id >= 0 && id < VALUES.length ? VALUES[id] : LOOSE;
    }

    public boolean recallable() {
        return this == HALL || this == SHELL || this == STOWED;
    }
}
