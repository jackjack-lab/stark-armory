package com.starkarmory.flight;

import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import com.starkarmory.data.StarkPlayerData;
import java.util.function.BiFunction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** How far a flying body leans forward and rolls, in degrees. The same numbers on both sides, so shots leave from the drawn hand. */
public record BodyLean(float tilt, float roll, @Nullable Attitude attitude) {
    public static final BodyLean NONE = new BodyLean(0.0F, 0.0F);
    /** Nine tenths of any change of pose happen within five ticks. */
    public static final float SMOOTHING = 0.38F;
    /** Height of the point the body turns around. */
    public static final float PIVOT = 0.9F;
    /** The most a body and the camera lean into a turn. */
    public static final float MAX_BANK = 65.0F;
    /** Pull of the turn, in blocks per tick squared, that brings the bank two thirds of the way: a soft turn at cruising speed leans by 25 degrees. */
    private static final double BANK_PULL = 0.0926;
    /** Turns are read and followed softly: the hand on the mouse is not steady. */
    private static final float TURN_SMOOTHING = 0.3F;
    private static final float BANK_SMOOTHING = 0.22F;
    private static final double FULL_TILT_SPEED = 0.9;
    private static BiFunction<LivingEntity, Float, BodyLean> drawn = (entity, partialTick) -> NONE;

    /** The client hands over what it draws. */
    public static void drawnBy(BiFunction<LivingEntity, Float, BodyLean> source) {
        drawn = source;
    }

    public static BodyLean of(LivingEntity entity, float partialTick) {
        if (entity.level().isClientSide) {
            return drawn.apply(entity, partialTick);
        }

        return entity instanceof Player player ? StarkPlayerData.get(player).map(StarkPlayerData::lean).orElse(NONE) : NONE;
    }

    public BodyLean(float tilt, float roll) {
        this(tilt, roll, null);
    }

    public BodyLean towards(float targetTilt, float targetRoll, @Nullable Attitude attitude) {
        return new BodyLean(this.tilt + (targetTilt - this.tilt) * SMOOTHING, bank(this.roll, targetRoll), attitude);
    }

    /** The body in the world, front towards +z and head towards +y before turning. */
    public Quaternionf world(float bodyYaw) {
        Quaternionf world = new Quaternionf();
        if (this.attitude == null) {
            world.rotateY(-bodyYaw * Mth.DEG_TO_RAD);
        } else {
            // The bank goes around the line of sight, on top of the usual lean.
            world.set(this.attitude.view()).rotateX(-this.attitude.pitch() * Mth.DEG_TO_RAD);
        }

        return world.rotateZ(this.roll * Mth.DEG_TO_RAD).rotateX(this.tilt * Mth.DEG_TO_RAD);
    }

    /** The same as a turn to apply on top of a body already facing bodyYaw. */
    public Quaternionf turned(float bodyYaw) {
        return this.world(bodyYaw).rotateY(bodyYaw * Mth.DEG_TO_RAD);
    }

    /** Free flight: the body stretches along the line of sight whatever way is up. */
    public static float freeTilt(FlightState state, Stance stance, float pitch, double forwardSpeed) {
        if (state == FlightState.BRAKE) {
            return brakeTilt(pitch);
        }

        double share = Mth.clamp(forwardSpeed / FULL_TILT_SPEED, -0.3, 1.0);
        return pitch + (float)((state == FlightState.BOOST ? Math.max(share, 0.85) : share) * (share < 0.0 ? 50.0 : 85.0) * stance.lean());
    }

    /** forwardSpeed: blocks per tick along the line of sight. */
    public static float targetTilt(FlightState state, Stance stance, float pitch, double forwardSpeed, int age) {
        double share = Mth.clamp(forwardSpeed / FULL_TILT_SPEED, -0.3, 1.0);
        return switch (state) {
            case FLY, BOOST -> {
                if (state == FlightState.BOOST) {
                    share = Math.max(share, 0.85);
                }

                yield stance.lean() * (share < 0.0 ? (float)(share * 50.0) : (float)(share * Mth.clamp(90.0F + pitch, 15.0F, 165.0F))) + sway(stance, age);
            }
            case HOVER -> (float)(share * 14.0) * stance.lean() + sway(stance, age);
            case BRAKE -> brakeTilt(pitch);
            case ICED -> Mth.sin(age * 0.4F) * 12.0F;
            case LANDING, SLAM -> 22.0F;
            case TOUCHDOWN -> 8.0F;
            case NONE -> 0.0F;
        };
    }

    /** Leaning back from the way the suit is going. */
    private static float brakeTilt(float pitch) {
        return Mth.clamp(pitch - 35.0F, -70.0F, 55.0F);
    }

    /** Looking for the balance. */
    private static float sway(Stance stance, int age) {
        return (Mth.sin(age * 0.13F) * 3.0F + Mth.sin(age * 0.31F) * 1.5F) * stance.wobble();
    }

    /** Leaning into the turns: the faster and the tighter, the more. turn: degrees per tick, smoothed; speed: blocks per tick. */
    public static float targetRoll(FlightState state, Stance stance, float turn, double speed) {
        if (state != FlightState.FLY && state != FlightState.BOOST) {
            return 0.0F;
        }

        double pull = speed * Math.abs(turn) * Mth.DEG_TO_RAD;
        return Math.signum(turn) * MAX_BANK * (float)(1.0 - Math.exp(-pull / BANK_PULL)) * (1.0F - 0.6F * stance.wobble());
    }

    /** One tick more of a turn. Near the vertical the yaw runs while the path hardly bends. */
    public static float turning(float turn, float yawChange, float pitch) {
        return turn + (Mth.wrapDegrees(yawChange) * Mth.cos(pitch * Mth.DEG_TO_RAD) - turn) * TURN_SMOOTHING;
    }

    public static float bank(float roll, float target) {
        return roll + (target - roll) * BANK_SMOOTHING;
    }
}
