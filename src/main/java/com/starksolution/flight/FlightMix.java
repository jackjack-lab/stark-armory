package com.starksolution.flight;

import net.minecraft.util.Mth;

/**
 * Loudness and pitch of the three layers of a flying suit: deep thrust, turbine, wind.
 * They follow what the suit does - gaining speed, gliding, braking - but never the raw movement of a tick: that jitter was the
 * noise heard in the turns. A falling body makes no sound of its own.
 */
public final class FlightMix {
    public static final int THRUST = 0;
    public static final int TURBINE = 1;
    public static final int WIND = 2;
    public static final int LAYERS = 3;
    /** The most a turn may bend the pitch. */
    public static final float TURN_PITCH = 0.02F;
    private static final double FULL_SPEED = 2.2;
    /** The speed is the mean of so many ticks. */
    private static final int WINDOW = 6;
    /** Gaining this much per tick is full thrust, losing as much is none. */
    private static final float FULL_GAIN = 0.05F;
    private final float[] recent = new float[WINDOW];
    private int ticks;
    private float gain;
    private float thrust;
    private float speed;
    private float strain;
    private float engines = 1.0F;
    private float turbine = 1.0F;

    /** With only some of the nozzles there is less to hear, and without the chest no turbine at all. */
    public void engines(float loudness, boolean turbine) {
        this.engines += (loudness - this.engines) * 0.2F;
        this.turbine += ((turbine ? 1.0F : 0.0F) - this.turbine) * 0.2F;
    }

    /** Somebody else's suit: how far its throttle is open shows in the speed it gains or loses. */
    public void tick(FlightState state, double speed, float turn) {
        this.tick(state, speed, turn, Mth.clamp(0.5F + this.gain / (2.0F * FULL_GAIN), 0.0F, 1.0F));
    }

    /** speed: blocks per tick; turn: degrees the body turned in this tick; throttle: from 0 to 1. */
    public void tick(FlightState state, double speed, float turn, float throttle) {
        this.recent[this.ticks++ % WINDOW] = (float)Math.min(speed, 4.0);
        float mean = 0.0F;
        for (float one : this.recent) {
            mean += one / WINDOW;
        }

        float step = (mean - this.speed) * 0.35F;
        this.speed += step;
        this.gain += (step - this.gain) * 0.45F;
        float rush = this.rush();
        // Hovering and cruising are one curve, so crossing from one to the other is not heard.
        float target = switch (state) {
            case HOVER, FLY, SLAM -> 0.32F + 0.2F * rush + 0.36F * throttle;
            case BOOST -> 1.0F;
            case BRAKE -> 0.3F + 0.7F * rush;
            case ICED -> 0.3F;
            case NONE, LANDING, TOUCHDOWN, FALL -> 0.0F;
        };
        this.thrust += (target - this.thrust) * (target < this.thrust ? 0.35F : 0.25F);
        this.strain += (Mth.clamp(Math.abs(turn) / 12.0F, 0.0F, 1.0F) - this.strain) * 0.1F;
    }

    private float rush() {
        return Mth.clamp((float)(this.speed / FULL_SPEED), 0.0F, 1.0F);
    }

    public float volume(int layer) {
        float rush = this.rush();
        return switch (layer) {
            case THRUST -> this.engines * this.thrust * (0.55F + 0.25F * rush);
            case TURBINE -> this.turbine * this.thrust * (0.07F + 0.11F * rush);
            default -> Math.min(1.0F, this.thrust * 3.0F) * 0.18F * rush * Mth.sqrt(rush);
        };
    }

    public float pitch(int layer) {
        float rush = this.rush();
        float base = switch (layer) {
            case THRUST -> 0.74F + 0.26F * this.thrust + 0.18F * rush;
            case TURBINE -> 0.66F + 0.28F * this.thrust + 0.42F * rush;
            default -> 0.8F + 0.4F * rush;
        };
        return base * (1.0F + TURN_PITCH * this.strain);
    }

    public boolean silent() {
        return this.thrust < 0.01F;
    }
}
