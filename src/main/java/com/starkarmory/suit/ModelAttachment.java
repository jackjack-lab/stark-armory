package com.starkarmory.suit;

import java.util.Locale;

public enum ModelAttachment {
    SHOULDER_PODS,
    BACK_CANNON,
    MINIGUN,
    CLAWS,
    BOOSTERS,
    TRIANGLE_REACTOR,
    WRIST_SHIELD,
    SHOULDER_RIFLE,
    GAUNTLET;

    public String boneName() {
        return this.name().toLowerCase(Locale.ROOT);
    }
}
