package com.starksolution.data;

import net.minecraft.world.phys.Vec3;

public final class MotionTracker {
    private static final double TELEPORT_DISTANCE = 12.0;
    private static final double SMOOTHING = 0.45;
    private static final double DESCENT_MEMORY = 0.9;
    private boolean initialized;
    private double lastX;
    private double lastY;
    private double lastZ;
    private double rawHorizontal;
    private double speed;
    private double previousSpeed;
    private double verticalSpeed;
    private double dirX;
    private double dirZ;
    private double descent;
    private Vec3 airVelocity = Vec3.ZERO;
    private boolean wasSuitFlying;

    public void update(Vec3 position, boolean onGround) {
        double dx = 0.0;
        double dy = 0.0;
        double dz = 0.0;
        if (this.initialized) {
            dx = position.x - this.lastX;
            dy = position.y - this.lastY;
            dz = position.z - this.lastZ;
            if (dx * dx + dy * dy + dz * dz > 144.0) {
                dz = 0.0;
                dy = 0.0;
                dx = 0.0;
            }
        }

        // The tick of the impact covers only part of the way, and ticks without packets none: neither may count.
        if (!onGround && dx * dx + dy * dy + dz * dz > 1.0E-6) {
            this.airVelocity = new Vec3(dx, dy, dz);
        }

        this.initialized = true;
        this.lastX = position.x;
        this.lastY = position.y;
        this.lastZ = position.z;
        this.rawHorizontal = Math.sqrt(dx * dx + dz * dz);
        this.previousSpeed = this.speed;
        this.speed = this.speed + (this.rawHorizontal - this.speed) * 0.45;
        this.verticalSpeed = this.verticalSpeed + (dy - this.verticalSpeed) * 0.45;
        if (this.rawHorizontal > 0.05) {
            this.dirX = dx / this.rawHorizontal;
            this.dirZ = dz / this.rawHorizontal;
        }

        this.descent = Math.min(dy, this.descent * 0.9);
    }

    public void setSuitFlying(boolean suitFlying) {
        this.wasSuitFlying = suitFlying;
    }

    public double rawHorizontal() {
        return this.rawHorizontal;
    }

    public double speed() {
        return this.speed;
    }

    public double previousSpeed() {
        return this.previousSpeed;
    }

    public double verticalSpeed() {
        return this.verticalSpeed;
    }

    public double dirX() {
        return this.dirX;
    }

    public double dirZ() {
        return this.dirZ;
    }

    /** Smoothed blocks per tick. */
    public Vec3 velocity() {
        return new Vec3(this.dirX * this.speed, this.verticalSpeed, this.dirZ * this.speed);
    }

    public double descent() {
        return this.descent;
    }

    /** Blocks per tick of the last full tick in the air. */
    public Vec3 airVelocity() {
        return this.airVelocity;
    }

    public boolean wasSuitFlying() {
        return this.wasSuitFlying;
    }
}
