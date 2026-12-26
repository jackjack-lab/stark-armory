package com.starksolution.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.starksolution.entity.MechEntity;
import com.starksolution.entity.MechGait;
import net.minecraft.util.Mth;
import software.bernie.geckolib.cache.object.GeoBone;

/** Moves the roots of the model; blows and grips move the bones below them and add up with it. */
final class MechWalk {
    private static final float KNEE = 6.0F;
    private static final float ARM_SWING = 0.3F;
    private static final float ROLL = 2.6F;
    private static final float TWIST = 5.0F;
    private static final float LEAN = 4.0F;

    private MechWalk() {
    }

    static void pose(MechEntity mech, GeoBone root, PoseStack pose, float partialTick) {
        float stride = mech.stride(partialTick);
        double way = mech.gait(partialTick);
        float sink = (float)(MechGait.sink(way, stride) * 16.0 / MechEntity.SCALE);
        String name = root.getName();
        boolean right = name.startsWith("armorRight");
        if (name.endsWith("Leg") || name.endsWith("Boot")) {
            MechGait.Leg leg = MechGait.leg(way, right, stride);
            float angle = leg.hip();
            float y = -sink;
            float z = 0.0F;
            if (name.endsWith("Boot")) {
                // The shin turns around the knee, but its bone hangs from the hip.
                angle = leg.hip() - leg.knee();
                y += KNEE * (Mth.cos(angle) - Mth.cos(leg.hip()));
                z = KNEE * (Mth.sin(angle) - Mth.sin(leg.hip()));
            }

            root.updateRotation(angle, 0.0F, 0.0F);
            root.updatePosition(0.0F, y, z);
            return;
        }

        float weight = MechGait.weight(way) * stride;
        float idle = Mth.sin((mech.tickCount + partialTick) * 0.055F) * (1.0F - stride);
        float swing = name.endsWith("Arm") ? (float)Math.asin(MechGait.leg(way, !right, stride).forward() / MechGait.LEG) * ARM_SWING * 2.0F : 0.0F;
        root.updateRotation(swing, 0.0F, 0.0F);
        root.updatePosition(0.0F, -sink + idle * 0.12F, 0.0F);
        // Everything above the hips leans over the foot that carries.
        float turn = name.equals("armorHead") ? 0.0F : (float)(MechGait.leg(way, true, stride).forward() / MechGait.REACH) * TWIST;
        pose.translate(0.0F, KNEE * 2.0F / 16.0F, 0.0F);
        pose.mulPose(Axis.ZP.rotationDegrees(weight * ROLL));
        pose.mulPose(Axis.YP.rotationDegrees(turn));
        pose.mulPose(Axis.XP.rotationDegrees(-stride * LEAN));
        pose.translate(0.0F, -KNEE * 2.0F / 16.0F, 0.0F);
    }
}
