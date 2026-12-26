package com.starksolution.client.flight;

import com.starksolution.flight.FlightState;
import com.starksolution.flight.Jet;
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
                    applyFlight(model, entry.state(), pose, entry.stretch(partialTick), entry.wobble(partialTick), ageInTicks + entity.getId() * 7.3F);
                }

                float brake = entry.brake(partialTick);
                if (brake > 0.001F) {
                    applyBrake(model, brake, ageInTicks);
                }

                float fall = entry.fall(partialTick);
                if (fall > 0.001F) {
                    float wind = (float)Mth.clamp(new net.minecraft.world.phys.Vec3(entity.getX() - entity.xo, entity.getY() - entity.yo, entity.getZ() - entity.zo).length() / 1.5, 0.2, 1.0);
                    applyFall(model, fall, wind, ageInTicks + entity.getId() * 7.3F);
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

    private static void applyFlight(HumanoidModel<?> model, FlightState state, float pose, float stretch, float wobble, float age) {
        float bob = Mth.sin(age * 0.1F) * 0.04F * (1.0F - stretch);
        float armX = Mth.lerp(stretch, -0.15F, 0.28F);
        float armZ = Mth.lerp(stretch, 0.42F, 0.1F) + bob;
        float rightLegX = Mth.lerp(stretch, 0.08F, 0.12F);
        float leftLegX = Mth.lerp(stretch, -0.12F, 0.06F);
        float legZ = Mth.lerp(stretch, 0.06F, 0.02F);
        if (wobble > 0.001F) {
            // Arms wide like on a rope, each side correcting on its own; the feet stay under the body.
            float left = Mth.sin(age * 0.17F) * 0.16F + Mth.sin(age * 0.29F) * 0.08F;
            float right = Mth.sin(age * 0.19F + 1.7F) * 0.16F + Mth.sin(age * 0.33F) * 0.08F;
            rightLegX = Mth.lerp(wobble, rightLegX, 0.05F + right * 0.5F);
            leftLegX = Mth.lerp(wobble, leftLegX, -0.05F + left * 0.5F);
            blend(model.rightArm, pose, Mth.lerp(wobble, armX, left * 0.6F), 0.0F, Mth.lerp(wobble, armZ, 1.3F + right));
            blend(model.leftArm, pose, Mth.lerp(wobble, armX, right * 0.6F), 0.0F, -Mth.lerp(wobble, armZ, 1.3F + left));
            blend(model.rightLeg, pose, rightLegX, 0.0F, legZ);
            blend(model.leftLeg, pose, leftLegX, 0.0F, -legZ);
            if (state != FlightState.ICED) {
                return;
            }
        }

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

    private static void applyBrake(HumanoidModel<?> model, float amount, float age) {
        float strain = Mth.sin(age * 2.3F) * 0.03F;
        blend(model.rightArm, amount, -Jet.BRAKE_ARM + strain, 0.0F, 0.16F);
        blend(model.leftArm, amount, -Jet.BRAKE_ARM - strain, 0.0F, -0.16F);
        blend(model.rightLeg, amount, -Jet.BRAKE_LEG - strain, 0.0F, 0.09F);
        blend(model.leftLeg, amount, -Jet.BRAKE_LEG + strain, 0.0F, -0.09F);
    }

    /** Arms out at the height of the head, legs apart, all four bent back by the wind that comes from below. */
    private static void applyFall(HumanoidModel<?> model, float amount, float wind, float age) {
        float right = (Mth.sin(age * 1.7F) * 0.05F + Mth.sin(age * 0.23F) * 0.07F) * wind;
        float left = (Mth.sin(age * 1.9F + 1.3F) * 0.05F + Mth.sin(age * 0.19F + 2.1F) * 0.07F) * wind;
        blend(model.rightArm, amount, 0.25F + 0.3F * wind + right, 0.0F, 1.95F + left);
        blend(model.leftArm, amount, 0.25F + 0.3F * wind + left, 0.0F, -1.95F - right);
        blend(model.rightLeg, amount, 0.2F + 0.3F * wind + left * 0.8F, 0.0F, 0.3F);
        blend(model.leftLeg, amount, 0.2F + 0.3F * wind + right * 0.8F, 0.0F, -0.3F);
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
