package com.starksolution.suit;

public record Palette(int primary, int secondary, int trim, int glow) {
    public static Palette of(int primary, int secondary, int trim, int glow) {
        return new Palette(primary, secondary, trim, glow);
    }
}
