package com.starkarmory.flight;

import com.starkarmory.config.CommonConfig;
import net.minecraft.world.phys.Vec3;

/**
 * Hovering or flying. A suit starts to fly when it moves fast enough where it looks and goes back to hovering when it is slow;
 * the gap between the two speeds keeps it from flickering. Client and server each keep one, with the same rules.
 */
public final class FlightRegime {
    private boolean flying;
    private int hovering = 1000;

    /** velocity: blocks per tick. A suit that climbs or slides sideways is still hovering: only going forward is flying. */
    public void update(boolean airborne, Vec3 velocity, Vec3 look) {
        this.update(airborne, velocity, look, false);
    }

    /** boosting: turning round in a boost goes through standing still, and is flying all the same. */
    public void update(boolean airborne, Vec3 velocity, Vec3 look, boolean boosting) {
        if (!airborne) {
            this.flying = false;
        } else if (this.flying && boosting) {
            this.flying = true;
        } else if (this.flying) {
            this.flying = velocity.length() * 20.0 >= CommonConfig.HOVER_BELOW.get();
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
        this.hovering = 1000;
    }
}
