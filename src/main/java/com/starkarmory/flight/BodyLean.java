package com.starkarmory.flight;

import com.starkarmory.data.StarkPlayerData;
import java.util.function.BiFunction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** How far a flying body leans forward and rolls, in degrees. The same numbers on both sides, so shots leave from the drawn hand. */
public record BodyLean(float tilt, float roll) {
    public static final BodyLean NONE = new BodyLean(0.0F, 0.0F);
    /** Nine tenths of any change of pose happen within five ticks. */
    public static final float SMOOTHING = 0.38F;
    /** Height of the point the body turns around. */
    public static final float PIVOT = 0.9F;
    private static final float ROLL_PER_DEGREE = 3.5F;
    private static final float MAX_ROLL = 35.0F;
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

    public BodyLean towards(float targetTilt, float targetRoll) {
        return new BodyLean(this.tilt + (targetTilt - this.tilt) * SMOOTHING, this.roll + (targetRoll - this.roll) * SMOOTHING);
    }

    /** forwardSpeed: blocks per tick along the direction the body faces. */
    public static float targetTilt(FlightState state, float pitch, double forwardSpeed, int age) {
        double share = Mth.clamp(forwardSpeed / FULL_TILT_SPEED, -0.3, 1.0);
        return switch (state) {
            case FLY, BOOST -> {
                if (state == FlightState.BOOST) {
                    share = Math.max(share, 0.85);
                }

                yield share < 0.0 ? (float)(share * 50.0) : (float)(share * Mth.clamp(90.0F + pitch, 15.0F, 165.0F));
            }
            case HOVER -> (float)(share * 20.0);
            case ICED -> Mth.sin(age * 0.4F) * 12.0F;
            case LANDING, SLAM -> 22.0F;
            case TOUCHDOWN -> 8.0F;
            case NONE -> 0.0F;
        };
    }

    /** Leaning into the turns. turn: degrees the body turned in this tick. */
    public static float targetRoll(FlightState state, float turn, double horizontalSpeed) {
        if (state != FlightState.FLY && state != FlightState.BOOST) {
            return 0.0F;
        }

        return Mth.clamp(turn * ROLL_PER_DEGREE, -MAX_ROLL, MAX_ROLL) * Mth.clamp((float)horizontalSpeed / 0.6F, 0.0F, 1.0F);
    }
}
