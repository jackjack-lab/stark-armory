package com.starksolution.flight;

import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** A complete orientation of the view: the two vanilla angles and the bank around the line of sight, positive to the right. */
public record Attitude(float yaw, float pitch, float bank) {
    public Quaternionf view() {
        return new Quaternionf().rotateY(-this.yaw * Mth.DEG_TO_RAD).rotateX(this.pitch * Mth.DEG_TO_RAD).rotateZ(this.bank * Mth.DEG_TO_RAD);
    }

    /** Every orientation has these three angles; looking straight up or down the yaw comes from the smallest trace of heading left. */
    public static Attitude of(Quaternionf view) {
        Vector3f ahead = view.transform(new Vector3f(0.0F, 0.0F, 1.0F));
        float pitch = (float)Math.asin(Mth.clamp(-ahead.y, -1.0F, 1.0F));
        float yaw = (float)Math.atan2(-ahead.x, ahead.z);
        Quaternionf level = new Quaternionf().rotateY(-yaw).rotateX(pitch).conjugate().mul(view);
        float bank = 2.0F * (float)Math.atan2(level.z, level.w);
        return new Attitude(yaw * Mth.RAD_TO_DEG, pitch * Mth.RAD_TO_DEG, Mth.wrapDegrees(bank * Mth.RAD_TO_DEG));
    }

    public Vector3f up() {
        return this.view().transform(new Vector3f(0.0F, 1.0F, 0.0F));
    }

    public Attitude rolled(float degrees) {
        return new Attitude(this.yaw, this.pitch, this.bank + degrees);
    }

    /** How far a barrel roll has turned, in degrees: quick in the middle, soft at both ends. */
    public static float spin(float ticks, int direction) {
        float t = Mth.clamp(ticks / FlightControl.ROLL_TICKS, 0.0F, 1.0F);
        return direction * 360.0F * (t + t * t * (3.0F - 2.0F * t)) / 2.0F;
    }
}
