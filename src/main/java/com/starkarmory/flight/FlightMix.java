package com.starkarmory.flight;

import net.minecraft.util.Mth;

/**
 * Loudness and pitch of the three layers of a flying suit: deep thrust, turbine, wind.
 * They follow smoothed speed and thrust, never the raw movement of a tick: that jitter was the noise heard in the turns.
 */
public final class FlightMix {
    public static final int THRUST = 0;
    public static final int TURBINE = 1;
    public static final int WIND = 2;
    public static final int LAYERS = 3;
    /** The most a turn may bend the pitch. */
    public static final float TURN_PITCH = 0.02F;
    private static final double FULL_SPEED = 2.2;
    private static final double CRUISE_SPEED = 0.6;
    private float thrust;
    private float speed;
    private float strain;

    /** speed: blocks per tick; turn: degrees the body turned in this tick. */
    public void tick(FlightState state, double speed, float turn) {
        float share = (float)Mth.clamp(this.speed / CRUISE_SPEED, 0.0, 1.0);
        // Hovering and cruising are one curve, so crossing from one to the other is not heard.
        float target = switch (state) {
            case HOVER, FLY, SLAM -> 0.45F + 0.25F * share;
            case BOOST -> 1.0F;
            case ICED -> 0.3F;
            case NONE, LANDING, TOUCHDOWN -> 0.0F;
        };
        this.thrust += (target - this.thrust) * (target == 0.0F ? 0.2F : 0.1F);
        this.speed += (float)(Math.min(speed, 4.0) - this.speed) * 0.12F;
        this.strain += (Mth.clamp(Math.abs(turn) / 12.0F, 0.0F, 1.0F) - this.strain) * 0.1F;
    }

    private float rush() {
        return Mth.clamp((float)(this.speed / FULL_SPEED), 0.0F, 1.0F);
    }

    public float volume(int layer) {
        float rush = this.rush();
        return switch (layer) {
            case THRUST -> this.thrust * (0.6F + 0.2F * rush);
            case TURBINE -> this.thrust * (0.16F + 0.2F * rush);
            default -> Math.min(1.0F, this.thrust * 3.0F) * 0.55F * rush * Mth.sqrt(rush);
        };
    }

    public float pitch(int layer) {
        float rush = this.rush();
        float base = switch (layer) {
            case THRUST -> 0.86F + 0.16F * this.thrust + 0.1F * rush;
            case TURBINE -> 0.74F + 0.2F * this.thrust + 0.4F * rush;
            default -> 0.8F + 0.4F * rush;
        };
        return base * (1.0F + TURN_PITCH * this.strain);
    }

    public boolean silent() {
        return this.thrust < 0.01F;
    }
}
