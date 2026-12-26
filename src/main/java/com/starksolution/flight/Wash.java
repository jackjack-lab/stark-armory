package com.starksolution.flight;

import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** What the jets do to the water below, from 0 to 1: rings that widen under whoever stands in the air, a trail of spray behind whoever goes by fast. */
public record Wash(float rings, float spray) {
    public static final Wash NONE = new Wash(0.0F, 0.0F);
    /** Blocks of air after which the water feels nothing. */
    private static final double REACH = 10.0;
    /** Blocks for each tick: up to the first it is standing, from the second on it is going by. */
    private static final double STANDING = 0.15;
    private static final double PASSING = 0.75;

    /** height over the water in blocks, speed in blocks for each tick. */
    public static Wash of(double height, double speed) {
        float near = (float)Mth.clamp(1.0 - height / REACH, 0.0, 1.0);
        float passing = (float)Mth.smoothstep(Mth.clamp((speed - STANDING) / (PASSING - STANDING), 0.0, 1.0));
        return near == 0.0F ? NONE : new Wash(near * (1.0F - passing), near * passing);
    }

    /** Where the jets meet the water; null when there is none within reach, or something else before it. */
    @Nullable
    public static Vec3 water(Level level, LivingEntity entity) {
        if (entity.isInWater()) {
            return null;
        }

        Vec3 from = entity.position().add(0.0, 0.2, 0.0);
        BlockHitResult hit = level.clip(new ClipContext(from, from.subtract(0.0, REACH, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, entity));
        return hit.getType() != HitResult.Type.MISS && level.getFluidState(hit.getBlockPos()).is(FluidTags.WATER) ? hit.getLocation() : null;
    }
}
