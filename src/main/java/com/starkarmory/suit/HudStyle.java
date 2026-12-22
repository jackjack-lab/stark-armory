package com.starkarmory.suit;

public enum HudStyle {
    JARVIS(5232895),
    FRIDAY(16751164);

    private final int color;

    HudStyle(int color) {
        this.color = color;
    }

    public int color() {
        return this.color;
    }
}
