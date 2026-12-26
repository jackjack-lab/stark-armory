package com.starksolution.flight;

import com.starksolution.suit.SuitPoints;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** One nozzle on the body: where it is and which way its fire goes. In blocks, feet at zero and front towards +z. */
public record Jet(Jet.Nozzle nozzle, Vec3 at, Vec3 out) {
    /** How far arms and legs swing forward in an emergency brake: the flames of the hands and boots leave along them. */
    public static final float BRAKE_ARM = 1.15F;
    public static final float BRAKE_LEG = 0.95F;
    private static final Vec3 SHOULDER = new Vec3(0.0, 1.29, 0.0);
    private static final Vec3 HIP = new Vec3(0.0, 0.7, 0.0);
    private static final Vec3 DOWN = new Vec3(0.0, -1.0, 0.0);
    private static final Vec3 BEHIND = new Vec3(0.0, -1.0, -0.25).normalize();

    public enum Nozzle {
        BOOT,
        BACK,
        HAND
    }

    /** single: both feet are one rocket. stretch: 0 upright, 1 lying in the air. brake: 1 with arms and legs thrown forward. */
    public static List<Jet> of(SuitPoints points, Thrusters mounted, boolean single, float stretch, float brake) {
        List<Jet> jets = new ArrayList<>();
        for (Vec3 boot : points.boots()) {
            if (mounted.foot(boot.x > 0.0)) {
                Vec3 at = local(single ? new Vec3(0.0, boot.y - 1.5, boot.z) : boot);
                jets.add(new Jet(Nozzle.BOOT, swung(at, HIP, brake * BRAKE_LEG), swung(DOWN, Vec3.ZERO, brake * BRAKE_LEG)));
            }
        }

        if (mounted.back()) {
            for (Vec3 back : points.back()) {
                jets.add(new Jet(Nozzle.BACK, local(back), BEHIND));
            }
        }

        for (int side = -1; side <= 1; side += 2) {
            if (mounted.hand(side > 0)) {
                Vec3 hand = new Vec3(side * Mth.lerp(stretch, 0.62, 0.39), Mth.lerp(stretch, 0.69, 0.65), Mth.lerp(stretch, 0.0, -0.18));
                Vec3 out = new Vec3(side * Mth.lerp(stretch, 0.35, 0.05), -1.0, Mth.lerp(stretch, 0.0, -0.2)).normalize();
                if (brake > 0.01F) {
                    hand = hand.lerp(swung(new Vec3(side * 0.42, 0.62, 0.0), SHOULDER, BRAKE_ARM), brake);
                    out = out.lerp(swung(DOWN, Vec3.ZERO, BRAKE_ARM), brake).normalize();
                }

                jets.add(new Jet(Nozzle.HAND, hand, out));
            }
        }

        return jets;
    }

    /** A limb thrown forward around its joint; front is +z here. */
    private static Vec3 swung(Vec3 point, Vec3 joint, float angle) {
        if (angle < 0.001F) {
            return point;
        }

        Vec3 arm = point.subtract(joint);
        double sin = Math.sin(angle);
        double cos = Math.cos(angle);
        return joint.add(arm.x, arm.y * cos + arm.z * sin, -arm.y * sin + arm.z * cos);
    }

    /** From model units to blocks, front = +z. */
    private static Vec3 local(Vec3 model) {
        return new Vec3(model.x * SuitPoints.UNIT, model.y * SuitPoints.UNIT, -model.z * SuitPoints.UNIT);
    }
}
