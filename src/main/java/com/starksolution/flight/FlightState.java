package com.starksolution.flight;

public enum FlightState {
    NONE,
    HOVER,
    FLY,
    BOOST,
    ICED,
    LANDING,
    /** About to hit the ground head down: the body turns for the impact. */
    SLAM,
    /** Feet just back on the ground after a normal landing. */
    TOUCHDOWN,
    /** Emergency brake: leaning back, every thruster against the motion. */
    BRAKE,
    /** Thrusters off, high above the ground: belly down, arms and legs wide in the wind. */
    FALL;

    private static final FlightState[] VALUES = values();

    public static FlightState byId(int id) {
        return id >= 0 && id < VALUES.length ? VALUES[id] : NONE;
    }

    public boolean thrusting() {
        return this == HOVER || this == FLY || this == BOOST || this == ICED || this == SLAM || this == BRAKE;
    }
}
