package com.starksolution.ability;

public enum ActionPose {
    NONE,
    REPULSOR_RIGHT,
    REPULSOR_LEFT,
    UNIBEAM,
    LASER,
    CANNON,
    RECALL,
    /** Both hands forward. */
    TWIN,
    /** The arm is left to the swing, the hand holds the nanite hammer. */
    HAMMER,
    /** Both fists forward inside nanite rams. */
    RAM,
    /** The left arm holds a nanite clamp. */
    CLAMP,
    /** Emitters open on the back, the arms are free. */
    PANELS,
    /** Both palms aim; they fire in turn. */
    REPULSORS;

    /** Poses of a hand held in aim until told otherwise. */
    public static final int HELD = 72000;
    private static final ActionPose[] VALUES = values();

    /** Whether a repulsor pose raises this arm. */
    public boolean aims(boolean left) {
        return this == REPULSORS || this == (left ? REPULSOR_LEFT : REPULSOR_RIGHT);
    }

    /** Whether this arm is at work: it is not where a flying body keeps it, so its nozzle cannot push. */
    public boolean takes(boolean left) {
        return switch (this) {
            case REPULSORS, TWIN, RAM, CANNON, UNIBEAM -> true;
            case REPULSOR_LEFT, LASER, CLAMP -> left;
            case REPULSOR_RIGHT, HAMMER -> !left;
            // Which arm calls a suit depends on where it comes from: ActionPoses knows.
            case NONE, RECALL, PANELS -> false;
        };
    }

    public static ActionPose byId(int id) {
        return id >= 0 && id < VALUES.length ? VALUES[id] : NONE;
    }
}
