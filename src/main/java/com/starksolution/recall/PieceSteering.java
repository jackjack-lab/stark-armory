package com.starksolution.recall;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class PieceSteering {
    private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);
    private static final double SLOW_RADIUS = 4.0;
    private static final double AVOID_MIN_DISTANCE = 2.5;

    private PieceSteering() {
    }

    public static Vec3 step(Level level, Entity mover, Vec3 center, Vec3 velocity, Vec3 goal, double maxSpeed, double maxForce, boolean avoid, int seed) {
        Vec3 offset = goal.subtract(center);
        double distance = offset.length();
        if (distance < 1.0E-4) {
            return Vec3.ZERO;
        }

        Vec3 dir = offset.scale(1.0 / distance);
        double speed = Math.max(maxSpeed * Math.min(1.0, distance / 4.0), Math.min(distance, 0.06));
        Vec3 desired = dir.scale(speed);
        double weave = Math.min(1.0, (distance - 2.0) / 10.0) * maxSpeed * 0.3;
        if (weave > 0.0) {
            Vec3 side = dir.cross(UP);
            side = side.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : side.normalize();
            double t = (mover.tickCount + seed * 17) * 0.14;
            desired = desired.add(side.scale(Math.sin(t) * weave)).add(0.0, Math.cos(t * 0.7) * weave * 0.5, 0.0);
        }

        if (avoid && distance > 2.5) {
            Vec3 heading = velocity.lengthSqr() > 1.0E-4 ? velocity.normalize() : dir;
            double look = Math.max(1.5, velocity.length() * 8.0);
            BlockHitResult hit = level.clip(new ClipContext(center, center.add(heading.scale(look)), Block.COLLIDER, Fluid.NONE, mover));
            if (hit.getType() == Type.BLOCK) {
                double urgency = 1.0 - hit.getLocation().distanceTo(center) / look;
                Vec3 normal = Vec3.atLowerCornerOf(hit.getDirection().getNormal());
                Vec3 away = normal.add(UP).normalize();
                desired = desired.add(away.scale(maxSpeed * (0.6 + urgency)));
            }
        }

        Vec3 steer = desired.subtract(velocity);
        double force = steer.length();
        if (force > maxForce) {
            steer = steer.scale(maxForce / force);
        }

        Vec3 result = velocity.add(steer);
        double length = result.length();
        double cap = maxSpeed * 1.2;
        return length > cap ? result.scale(cap / length) : result;
    }
}
