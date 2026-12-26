package com.starksolution.flight;

import com.starksolution.config.CommonConfig;
import net.minecraft.world.phys.Vec3;

/**
 * Hovering or flying. A suit starts to fly when it moves fast enough where it looks and goes back to hovering when it is slow;
 * the gap between the two speeds keeps it from flickering. Client and server each keep one, with the same rules.
 */
public final class FlightRegime {
    /** Ticks a suit still counts as flying after it went against the sight: whoever turns right round goes through standing still. */
    private static final int TURNING = 15;
    private boolean flying;
    private int turning;
    private int hovering = 1000;

    /** velocity: blocks per tick. A suit that climbs or slides sideways is still hovering: only going forward is flying. */
    public void update(boolean airborne, Vec3 velocity, Vec3 look) {
        this.update(airborne, velocity, look, false, false);
    }

    /** boosting: a boost is flying at any speed. braking: whoever brakes wants to stand still. */
    public void update(boolean airborne, Vec3 velocity, Vec3 look, boolean boosting, boolean braking) {
        boolean fast = velocity.length() * 20.0 >= CommonConfig.HOVER_BELOW.get();
        if (braking) {
            this.turning = 0;
        } else if (this.flying && fast && velocity.dot(look) < 0.0) {
            this.turning = TURNING;
        } else {
            this.turning = Math.max(0, this.turning - 1);
        }

        if (!airborne) {
            this.flying = false;
        } else if (this.flying && (boosting || this.turning > 0)) {
            this.flying = true;
        } else if (this.flying) {
            this.flying = fast;
        } else {
            this.flying = velocity.dot(look) * 20.0 > Math.max(CommonConfig.FLIGHT_ABOVE.get(), CommonConfig.HOVER_BELOW.get());
        }

        this.hovering = this.flying ? 0 : Math.min(this.hovering + 1, 1000);
    }

    public boolean flying() {
        return this.flying;
    }

    /** Ticks since the suit stopped flying. */
    public int hovering() {
        return this.hovering;
    }

    public void reset() {
        this.flying = false;
        this.turning = 0;
        this.hovering = 1000;
    }
}
