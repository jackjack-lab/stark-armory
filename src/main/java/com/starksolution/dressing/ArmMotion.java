package com.starksolution.dressing;

import com.starksolution.block.entity.DressingPlatformBlockEntity;
import com.starksolution.dressing.DressingPlan.Mode;
import com.starksolution.dressing.DressingPlan.Step;
import com.starksolution.recall.SuitPiece;
import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Where an arm is at a given moment of its step.
 *
 * @param base where it comes out of the floor
 * @param elbow found by inverse kinematics from base and wrist
 * @param wrist end of the second segment
 * @param tip what touches the piece
 * @param out from the tip back along the last segment
 * @param carried how the piece in the claw is turned, in degrees from how it sits on the body; NaN with an empty claw
 */
public record ArmMotion(Vec3 base, Vec3 elbow, Vec3 wrist, Vec3 tip, Vec3 out, float carried, boolean screwing) {
    public static final double HAND = 0.36;
    private static final double LONGEST = 1.4;
    private static final Vec3 DOWN = new Vec3(0.0, -1.0, 0.0);

    /** Half the thickness of a piece along the way it comes from. */
    public static double half(SuitPiece piece) {
        return switch (piece) {
            case CHEST -> 0.2;
            case HELMET -> 0.32;
            default -> 0.16;
        };
    }

    @Nullable
    public static ArmMotion of(DressingPlatformBlockEntity platform, Step step, float partialTick) {
        Mode mode = step.mode();
        float now = platform.elapsed(partialTick) - step.start();
        float stop = platform.working() ? Float.MAX_VALUE : platform.stopped() - step.start();
        if (now <= 0.0F || stop <= 0.0F) {
            return null;
        }

        Vec3 base = platform.carriage().add(DressingPlan.base(step.arm(), platform.direction()));
        Vec3 out = DressingPlan.side(step.piece(), platform.bodyYaw()).normalize();
        Vec3 touch = step.piece().anchor(platform.feet(), platform.bodyYaw()).add(out.scale(half(step.piece())));
        if (stop < mode.touch) {
            // Called off: back under the floor from wherever it had got, with whatever it was holding.
            float back = (now - stop) / 12.0F;
            return back >= 1.0F ? null : at(mode, stop, base, touch, out, smooth(back));
        }

        return now >= mode.end ? null : at(mode, now, base, touch, out, 0.0F);
    }

    private static ArmMotion at(Mode mode, float t, Vec3 base, Vec3 touch, Vec3 out, float back) {
        Vec3 below = base.add(0.0, -0.45, 0.0);
        Vec3 raised = base.add(0.0, 0.75, 0.0);
        Vec3 near = touch.add(out.scale(0.35));
        Vec3 tip;
        float aim;
        float carried = Float.NaN;
        boolean screwing = false;
        if (mode.dressing()) {
            float up = mode.touch * 0.4F;
            float there = mode.touch * 0.85F;
            if (t < up) {
                tip = below.lerp(raised, smooth(t / up));
                aim = 0.0F;
                carried = 150.0F;
            } else if (t < there) {
                float q = smooth((t - up) / (there - up));
                tip = raised.lerp(near, q).add(out.scale(0.25 * Mth.sin(q * Mth.PI)));
                aim = q;
                carried = 150.0F * (1.0F - q);
            } else if (t < mode.touch) {
                tip = near.lerp(touch, (t - there) / (mode.touch - there));
                aim = 1.0F;
                carried = 0.0F;
            } else if (t < mode.release) {
                tip = touch;
                aim = 1.0F;
                screwing = true;
            } else {
                float q = smooth((t - mode.release) / (mode.end - mode.release));
                tip = touch.lerp(below, q).add(out.scale(0.5 * Mth.sin(q * Mth.PI)));
                aim = 1.0F - q;
            }
        } else {
            float reach = mode == Mode.WALK ? mode.touch : mode.touch * 0.6F;
            if (t < reach) {
                float q = smooth(t / reach);
                tip = below.lerp(touch, q).add(out.scale(0.35 * Mth.sin(q * Mth.PI)));
                aim = q;
            } else if (t < mode.touch) {
                tip = touch;
                aim = 1.0F;
                screwing = true;
            } else {
                float q = smooth((t - mode.touch) / (mode.end - mode.touch));
                tip = touch.lerp(below, q).add(out.scale(0.6 * Mth.sin(q * Mth.PI)));
                aim = 1.0F - q;
                carried = 120.0F * q;
            }
        }

        if (back > 0.0F) {
            tip = tip.lerp(below, back);
            aim *= 1.0F - back;
            screwing = false;
        }

        Vec3 hand = DOWN.lerp(out, aim).normalize();
        Vec3 wrist = tip.add(hand.scale(HAND));
        return new ArmMotion(base, elbow(base.add(0.0, -0.1, 0.0), wrist), wrist, tip, hand, carried, screwing);
    }

    /** Two segments of the same length, which telescope: long when they have to reach far, short enough to fold under the floor. */
    private static Vec3 elbow(Vec3 from, Vec3 to) {
        Vec3 way = to.subtract(from);
        double distance = Math.max(way.length(), 1.0E-4);
        double length = Mth.clamp(distance * 0.62, 0.3, LONGEST);
        double bulge = Math.sqrt(Math.max(0.0, length * length - distance * distance / 4.0));
        Vec3 axis = way.scale(1.0 / distance);
        // The elbow points up, or to the side away from the pilot when the arm itself is upright.
        Vec3 flat = new Vec3(-way.x, 0.0, -way.z);
        Vec3 pole = new Vec3(0.0, 0.6, 0.0).add(flat.lengthSqr() < 1.0E-6 ? new Vec3(1.0, 0.0, 0.0) : flat.normalize());
        Vec3 bend = pole.subtract(axis.scale(pole.dot(axis)));
        return from.add(way.scale(0.5)).add(bend.lengthSqr() < 1.0E-6 ? Vec3.ZERO : bend.normalize().scale(bulge));
    }

    private static float smooth(float q) {
        float c = Mth.clamp(q, 0.0F, 1.0F);
        return c * c * (3.0F - 2.0F * c);
    }
}
