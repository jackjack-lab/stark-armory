package com.starksolution.flight;

import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/** Points of a flying body in the world, from the pose it is drawn with. Local points are in blocks, feet at zero and front towards +z. */
public record BodyFrame(Vec3 pivot, Quaternionf turn) {
    private static final Vec3 PIVOT = new Vec3(0.0, BodyLean.PIVOT, 0.0);

    /** As everybody else sees it. */
    public static BodyFrame of(Vec3 feet, BodyLean lean, float bodyYaw) {
        return new BodyFrame(feet.add(PIVOT), lean.world(bodyYaw));
    }

    /**
     * As its own pilot sees it. The camera stays where the eyes of a standing player are, the head of a body lying in the air is
     * elsewhere: here the head goes to the camera, and the rest of the body behind it.
     */
    public static BodyFrame inside(Vec3 eye, double eyeHeight, BodyLean lean, float yaw) {
        Quaternionf turn = lean.world(yaw);
        return new BodyFrame(eye.subtract(turned(turn, new Vec3(0.0, eyeHeight, 0.0).subtract(PIVOT))), turn);
    }

    public Vec3 point(Vec3 local) {
        return this.pivot.add(turned(this.turn, local.subtract(PIVOT)));
    }

    public Vec3 direction(Vec3 local) {
        return turned(this.turn, local);
    }

    private static Vec3 turned(Quaternionf turn, Vec3 local) {
        return new Vec3(turn.transform(local.toVector3f()));
    }
}
