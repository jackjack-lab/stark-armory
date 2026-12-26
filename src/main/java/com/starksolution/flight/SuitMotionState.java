package com.starksolution.flight;

/** What a suit is doing. The server works it out for the pilot, the Legion copies it. */
public enum SuitMotionState {
    IDLE,
    WALK,
    RUN,
    JUMP,
    HOVER,
    FLY,
    BOOST,
    DIVE,
    AIM,
    FIRE,
    UNIBEAM,
    LAND,
    SLAM;

    private static final SuitMotionState[] VALUES = values();

    public static SuitMotionState byId(int id) {
        return id >= 0 && id < VALUES.length ? VALUES[id] : IDLE;
    }

    public boolean airborne() {
        return this == HOVER || this == FLY || this == BOOST || this == DIVE;
    }

    /** The body pose this movement is drawn with, the same for pilots and suits. */
    public FlightState pose() {
        return switch (this) {
            case HOVER -> FlightState.HOVER;
            case FLY, DIVE -> FlightState.FLY;
            case BOOST -> FlightState.BOOST;
            case LAND -> FlightState.TOUCHDOWN;
            case SLAM -> FlightState.LANDING;
            default -> FlightState.NONE;
        };
    }
}
