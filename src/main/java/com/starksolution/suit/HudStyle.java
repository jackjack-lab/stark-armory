package com.starksolution.suit;

public enum HudStyle {
    CYAN(5232895),
    AMBER(16751164);

    private final int color;

    HudStyle(int color) {
        this.color = color;
    }

    public int color() {
        return this.color;
    }
}
