package com.starkarmory.flight;

public enum FlightState {
    NONE,
    HOVER,
    FLY,
    BOOST,
    ICED,
    LANDING;

    private static final FlightState[] VALUES = values();

    public static FlightState byId(int id) {
        return id >= 0 && id < VALUES.length ? VALUES[id] : NONE;
    }

    public boolean thrusting() {
        return this == HOVER || this == FLY || this == BOOST || this == ICED;
    }
}
