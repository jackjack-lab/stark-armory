package com.starkarmory.client.flight;

import com.starkarmory.flight.FlightState;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

public final class FlightPoses {
    private static final float DEG = (float) (Math.PI / 180.0);

    private FlightPoses() {
    }

    public static void apply(HumanoidModel<?> model, LivingEntity entity, float ageInTicks, float headPitch) {
        if (ageInTicks != 0.0F) {
            FlightVisuals.Entry entry = FlightVisuals.get(entity);
            if (entry != null) {
                float partialTick = Mth.frac(ageInTicks);
                float pose = entry.pose(partialTick);
                float landing = entry.landing(partialTick);
                if (pose > 0.001F) {
                    applyFlight(model, entry.state(), pose, entry.stretch(partialTick), ageInTicks + entity.getId() * 7.3F);
                }

                if (landing > 0.001F) {
                    applyLanding(model, landing);
                }

                float tilt = entry.tilt(partialTick);
                if (Math.abs(tilt) > 0.5F) {
                    if (entry.free(entity)) {
                        model.head.yRot = 0.0F;
                    }

                    model.head.xRot = Mth.clamp(headPitch - tilt, -80.0F, 60.0F) * (float) (Math.PI / 180.0);
                }

                model.hat.copyFrom(model.head);
            }
        }
    }

    private static void applyFlight(HumanoidModel<?> model, FlightState state, float pose, float stretch, float age) {
        float bob = Mth.sin(age * 0.1F) * 0.04F * (1.0F - stretch);
        float armX = Mth.lerp(stretch, -0.15F, 0.28F);
        float armZ = Mth.lerp(stretch, 0.42F, 0.1F) + bob;
        float rightLegX = Mth.lerp(stretch, 0.08F, 0.12F);
        float leftLegX = Mth.lerp(stretch, -0.12F, 0.06F);
        float legZ = Mth.lerp(stretch, 0.06F, 0.02F);
        if (state == FlightState.ICED) {
            armX += Mth.sin(age * 0.9F) * 0.5F;
            armZ += 0.4F + Mth.cos(age * 0.7F) * 0.2F;
            rightLegX += Mth.sin(age * 0.8F) * 0.3F;
            leftLegX -= Mth.sin(age * 0.8F) * 0.3F;
        }

        blend(model.rightArm, pose, armX, 0.0F, armZ);
        blend(model.leftArm, pose, armX, 0.0F, -armZ);
        blend(model.rightLeg, pose, rightLegX, 0.0F, legZ);
        blend(model.leftLeg, pose, leftLegX, 0.0F, -legZ);
    }

    private static void applyLanding(HumanoidModel<?> model, float amount) {
        blend(model.rightLeg, amount, -1.3F, 0.1F, 0.05F);
        blend(model.leftLeg, amount, 0.45F, 0.0F, -0.05F);
        blend(model.rightArm, amount, -0.55F, 0.0F, 0.15F);
        blend(model.leftArm, amount, 0.35F, 0.0F, -0.85F);
    }

    private static void blend(ModelPart part, float amount, float x, float y, float z) {
        part.xRot = Mth.lerp(amount, part.xRot, x);
        part.yRot = Mth.lerp(amount, part.yRot, y);
        part.zRot = Mth.lerp(amount, part.zRot, z);
    }
}
