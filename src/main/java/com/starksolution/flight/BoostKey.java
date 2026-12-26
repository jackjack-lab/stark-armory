package com.starksolution.flight;

/** The key of the boost is also the one of the suit list: once the wheel has moved, it counts for the list until it is let go. */
public final class BoostKey {
    private boolean cancelled;

    public boolean held(boolean down) {
        this.cancelled &= down;
        return down && !this.cancelled;
    }

    public void cancel() {
        this.cancelled = true;
    }
}
