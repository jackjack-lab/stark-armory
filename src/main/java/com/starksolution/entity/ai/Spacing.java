package com.starksolution.entity.ai;

import com.starksolution.entity.ShellMode;
import com.starksolution.entity.SuitShellEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;

/** Empty suits never stand inside one another: whoever is too close is moved aside, whatever its orders are. */
public final class Spacing {
    private static final double MAX_STEP = 0.35;
    /** A suit is wider than its hitbox: shoulders and arms stick out. */
    private static final double SHOULDERS = 0.35;

    private Spacing() {
    }

    /** The least distance between the middles of two suits. */
    public static double gap(LivingEntity a, LivingEntity b) {
        return (a.getBbWidth() + b.getBbWidth()) / 2.0 + 2.0 * SHOULDERS;
    }

    public static void apart(SuitShellEntity shell) {
        if (shell.isVehicle() || !shell.mode().fights() && shell.mode() != ShellMode.STANDING) {
            return;
        }

        Vec3 sum = Vec3.ZERO;
        for (SuitShellEntity other : shell.level().getEntitiesOfClass(SuitShellEntity.class, shell.getBoundingBox().inflate(1.5, 0.0, 1.5), e -> e != shell && e.isAlive())) {
            ShellMode mode = other.mode();
            if (mode.flying() || mode == ShellMode.CLOSING) {
                continue;
            }

            double dx = shell.getX() - other.getX();
            double dz = shell.getZ() - other.getZ();
            double distance = Math.sqrt(dx * dx + dz * dz);
            double missing = gap(shell, other) - distance;
            // Two suits left standing were put there by somebody; only one that arrives on top of another gives way.
            if (missing <= 0.0 || shell.mode() == ShellMode.STANDING && (mode != ShellMode.STANDING || distance > 0.6)) {
                continue;
            }

            if (distance < 0.05) {
                // On the very same spot each pair picks one direction, the two take opposite ways.
                double angle = Math.min(shell.getId(), other.getId()) * 2.4;
                double way = shell.getId() < other.getId() ? 1.0 : -1.0;
                dx = Math.cos(angle) * way;
                dz = Math.sin(angle) * way;
                distance = 1.0;
            }

            boolean yields = mode.fights() && !other.isVehicle() || shell.mode() == ShellMode.STANDING;
            double step = missing * (yields ? 0.5 : 1.0) / distance;
            sum = sum.add(dx * step, 0.0, dz * step);
        }

        double length = sum.length();
        if (length > 1.0E-3) {
            Vec3 speed = shell.getDeltaMovement();
            boolean ground = shell.onGround();
            shell.move(MoverType.SELF, sum.scale(Math.min(length, MAX_STEP) / length).add(0.0, ground ? -0.01 : 0.0, 0.0));
            shell.setDeltaMovement(speed);
        }
    }

    /** Whether somebody else's suit already stands there. */
    public static boolean taken(SuitShellEntity shell, Vec3 feet) {
        return !shell.level()
            .getEntitiesOfClass(
                SuitShellEntity.class,
                shell.getDimensions(shell.getPose()).makeBoundingBox(feet).inflate(1.0, 0.0, 1.0),
                e -> e != shell && e.isAlive() && !e.mode().flying() && Mth.length(e.getX() - feet.x, e.getZ() - feet.z) < gap(shell, e)
            )
            .isEmpty();
    }
}
