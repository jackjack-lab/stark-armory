package com.starkarmory.client.render;

import com.starkarmory.client.flight.FlightPoseRenderer;
import com.starkarmory.entity.MechEntity;
import com.starkarmory.entity.ShellMode;
import software.bernie.geckolib.util.RenderUtils;
import software.bernie.geckolib.cache.object.GeoBone;
import net.minecraft.util.Mth;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.HumanoidModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starkarmory.entity.SuitShellEntity;
import com.starkarmory.suit.SuitDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class SuitShellRenderer<T extends SuitShellEntity> extends GeoEntityRenderer<T> {
    private final HumanoidModel<T> skeleton;
    private boolean posed;

    public SuitShellRenderer(Context context) {
        super(context, new SuitShellModel<>());
        this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
        this.shadowRadius = 0.45F;
        this.skeleton = new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER));
    }

    @Override
    public void render(T shell, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        boolean leaning = !(shell instanceof MechEntity) && FlightPoseRenderer.lean(poseStack, shell, partialTick);
        super.render(shell, yaw, partialTick, poseStack, buffers, light);
        if (leaning) {
            poseStack.popPose();
        }
    }

    /** Runs the very same pose code a pilot goes through, on a body nobody sees. */
    private void poseSkeleton(T shell, float partialTick) {
        ShellMode mode = shell.mode();
        this.posed = !(shell instanceof MechEntity) && mode != ShellMode.STANDING && mode != ShellMode.OPEN;
        if (this.posed) {
            float bodyYaw = Mth.rotLerp(partialTick, shell.yBodyRotO, shell.yBodyRot);
            float headYaw = Mth.rotLerp(partialTick, shell.yHeadRotO, shell.yHeadRot);
            float pitch = Mth.lerp(partialTick, shell.xRotO, shell.getXRot());
            float swing = shell.walkAnimation.position(partialTick);
            float amount = Math.min(1.0F, shell.walkAnimation.speed(partialTick));
            this.skeleton.young = false;
            this.skeleton.attackTime = shell.getAttackAnim(partialTick);
            this.skeleton.prepareMobModel(shell, swing, amount, partialTick);
            this.skeleton.setupAnim(shell, swing, amount, shell.tickCount + partialTick, Mth.wrapDegrees(headYaw - bodyYaw), pitch);
        }
    }

    @Override
    public void renderRecursively(
        PoseStack poseStack,
        T shell,
        GeoBone bone,
        RenderType renderType,
        MultiBufferSource buffers,
        VertexConsumer buffer,
        boolean isReRender,
        float partialTick,
        int light,
        int overlay,
        float red,
        float green,
        float blue,
        float alpha
    ) {
        if (this.posed && bone.getParent() == null) {
            switch (bone.getName()) {
                case "armorHead" -> match(this.skeleton.head, bone, 0.0F, 0.0F);
                case "armorBody" -> match(this.skeleton.body, bone, 0.0F, 0.0F);
                case "armorRightArm" -> match(this.skeleton.rightArm, bone, 5.0F, 2.0F);
                case "armorLeftArm" -> match(this.skeleton.leftArm, bone, -5.0F, 2.0F);
                case "armorRightLeg", "armorRightBoot" -> match(this.skeleton.rightLeg, bone, 2.0F, 12.0F);
                case "armorLeftLeg", "armorLeftBoot" -> match(this.skeleton.leftLeg, bone, -2.0F, 12.0F);
                default -> {
                }
            }
        }

        super.renderRecursively(
            poseStack, shell, bone, renderType, buffers, buffer, isReRender, partialTick, light, overlay, red, green, blue, alpha
        );
    }

    private static void match(ModelPart part, GeoBone bone, float x, float y) {
        RenderUtils.matchModelPartRot(part, bone);
        bone.updatePosition(part.x + x, y - part.y, part.z);
    }

    public void preRender(
        PoseStack poseStack,
        T shell,
        BakedGeoModel model,
        MultiBufferSource buffers,
        VertexConsumer buffer,
        boolean isReRender,
        float partialTick,
        int light,
        int overlay,
        float red,
        float green,
        float blue,
        float alpha
    ) {
        super.preRender(poseStack, shell, model, buffers, buffer, isReRender, partialTick, light, overlay, red, green, blue, alpha);
        if (!isReRender) {
            // The glow layer draws the same bones again: resetting them there left it behind in the rest pose.
            SuitBones.showAll(model);
            this.poseSkeleton(shell, partialTick);
        }

        SuitDefinition suit = shell.suit();
        if (suit != null) {
            SuitBones.applyAttachments(model, suit);
        }
    }
}
