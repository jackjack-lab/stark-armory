package com.starksolution.entity;

import net.minecraft.util.Mth;

/**
 * How a mech walks: the cycle follows the blocks it has covered, so a foot on the ground stays where it is while the machine
 * passes over it. Lengths in blocks, angles in radians, forward is positive.
 */
public final class MechGait {
    /** Hip to sole of a machine drawn at one and a half times the size of a suit. */
    public static final double LEG = 12.0 / 16.0 * MechEntity.SCALE;
    /** How far in front of the hip a foot comes down. */
    public static final double REACH = 0.62;
    /** Blocks covered by a step of each leg. */
    public static final double CYCLE = 4.0 * REACH;
    private static final double LIFT = 0.62;

    private MechGait() {
    }

    /** One leg: thigh forward, knee bent back, and how much of the way through the air it is (0 = on the ground). */
    public record Leg(float hip, float knee, float air) {
        /** Where the sole is from the hip, forward and down, with the knee halfway. */
        public double forward() {
            return LEG / 2.0 * (Math.sin(this.hip) + Math.sin(this.hip - this.knee));
        }

        public double down() {
            return LEG / 2.0 * (Math.cos(this.hip) + Math.cos(this.hip - this.knee));
        }
    }

    /** @param blocks covered so far; the left leg is half a cycle later than the right one */
    public static Leg leg(double blocks, boolean right, float amount) {
        double at = Mth.positiveModulo(blocks / CYCLE + (right ? 0.0 : 0.5), 1.0);
        if (at < 0.5) {
            // On the ground: straight, and carried back exactly as fast as the machine goes forward.
            return new Leg((float)Math.asin((1.0 - 4.0 * at) * REACH / LEG) * amount, 0.0F, 0.0F);
        }

        double air = (at - 0.5) * 2.0;
        double up = Math.sin(air * Math.PI);
        double hip = Math.asin(-Math.cos(air * Math.PI) * REACH / LEG) + up * LIFT * 0.55;
        return new Leg((float)hip * amount, (float)(up * LIFT * 1.35) * amount, (float)up * amount);
    }

    /** How much lower the hips are than standing: the leg on the ground is at an angle. */
    public static double sink(double blocks, float amount) {
        Leg right = leg(blocks, true, amount);
        Leg left = leg(blocks, false, amount);
        return LEG - (right.air <= 0.0F && (left.air > 0.0F || right.down() > left.down()) ? right : left).down();
    }

    /** -1 = the weight is on the left foot, 1 = on the right one. */
    public static float weight(double blocks) {
        return (float)Math.sin(blocks / CYCLE * Math.PI * 2.0);
    }

    /** Counts up by one each time a foot comes down; even: the right one. */
    public static int steps(double blocks) {
        return Mth.floor(blocks / CYCLE * 2.0);
    }
}
