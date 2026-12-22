package com.starkarmory.ability;

public enum ActionPose {
    NONE,
    REPULSOR_RIGHT,
    REPULSOR_LEFT,
    UNIBEAM,
    LASER,
    CANNON,
    RECALL;

    private static final ActionPose[] VALUES = values();

    public static ActionPose byId(int id) {
        return id >= 0 && id < VALUES.length ? VALUES[id] : NONE;
    }
}
