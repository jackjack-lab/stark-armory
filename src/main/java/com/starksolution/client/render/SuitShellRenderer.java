package com.starksolution.client.render;

import com.starksolution.suit.SuitDefinition;
import com.starksolution.client.render.block.SuitDisplay;
import com.starksolution.client.render.block.SuitFit;
import software.bernie.geckolib.cache.object.GeoQuad;
import org.joml.Vector3f;
import org.joml.Matrix4f;
import com.starksolution.client.flight.FlightPoseRenderer;
import com.starksolution.entity.MechEntity;
import com.starksolution.entity.ShellMode;
import software.bernie.geckolib.util.RenderUtils;
import software.bernie.geckolib.cache.object.GeoBone;
import net.minecraft.util.Mth;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.HumanoidModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starksolution.entity.SuitShellEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class SuitShellRenderer<T extends SuitShellEntity> extends GeoEntityRenderer<T> {
    /** Up to this part of the way out nothing about the suit moves. */
    private static final float AT_REST = 0.35F;
    private final HumanoidModel<T> skeleton;
    private boolean posed;
    private float opened;
    private boolean opens;

    public SuitShellRenderer(Context context) {
        super(context, new SuitShellModel<>());
        this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
        this.shadowRadius = 0.45F;
        this.skeleton = new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER));
    }

    @Override
    public void render(T shell, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        boolean leaning = !(shell instanceof MechEntity) && FlightPoseRenderer.lean(poseStack, shell, partialTick);
        float door = shell.door(partialTick);
        SuitDefinition suit = door < 0.0F ? null : shell.suit();
        SuitFit.Room room = suit != null && suit.mech() ? SuitFit.Room.BIG : SuitFit.Room.SLIM;
        SuitFit fit = suit == null ? null : SuitFit.of(suit, room);
        if (fit != null && door < AT_REST) {
            // Behind the glass it is still the suit on show, and the case shows its suits smaller.
            SuitDisplay.renderInCase(shell.level(), suit, room, SuitDisplay.pieces(suit)::get, Mth.rotLerp(partialTick, shell.yBodyRotO, shell.yBodyRot), partialTick, poseStack, buffers, light);
        } else {
            poseStack.pushPose();
            if (fit != null) {
                float shown = fit.scale() / (suit.mech() ? MechEntity.SCALE : 1.0F);
                float scale = Mth.lerp((door - AT_REST) / (1.0F - AT_REST), shown, 1.0F);
                poseStack.scale(scale, scale, scale);
            }

            super.render(shell, yaw, partialTick, poseStack, buffers, light);
            poseStack.popPose();
        }

        if (leaning) {
            poseStack.popPose();
        }

        // With a shader pack its jets burn like the ones of a pilot.
        com.starksolution.client.plume.PlumeRenderer.render(shell, poseStack, buffers, partialTick);
    }

    @Override
    public Vec3 getRenderOffset(T shell, float partialTick) {
        return super.getRenderOffset(shell, partialTick).add(shell.aroundPilot(partialTick));
    }

    /** Runs the very same pose code a pilot goes through, on a body nobody sees. */
    private void poseSkeleton(T shell, float partialTick) {
        ShellMode mode = shell.mode();
        this.posed = !(shell instanceof MechEntity) && mode != ShellMode.STANDING && mode != ShellMode.OPEN;
        if (this.posed) {
            float bodyYaw = Mth.rotLerp(partialTick, shell.yBodyRotO, shell.yBodyRot);
            float headYaw = Mth.rotLerp(partialTick, shell.yHeadRotO, shell.yHeadRot);
            float pitch = Mth.lerp(partialTick, shell.xRotO, shell.getXRot());
            LivingEntity walker = shell.pilot() == null ? shell : shell.pilot();
            float swing = walker.walkAnimation.position(partialTick);
            float amount = Math.min(1.0F, walker.walkAnimation.speed(partialTick));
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
        if (bone.getName().equals("armorHead") && shell.pilot() != null && shell.pilot() == Minecraft.getInstance().getCameraEntity()
            && Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
            // Nobody looks at the inside of their own helmet.
            return;
        }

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

        boolean walks = shell instanceof MechEntity && bone.getParent() == null;
        if (walks) {
            poseStack.pushPose();
            MechWalk.pose((MechEntity)shell, bone, poseStack, partialTick);
        }

        super.renderRecursively(
            poseStack, shell, bone, renderType, buffers, buffer, isReRender, partialTick, light, overlay, red, green, blue, alpha
        );
        if (walks) {
            poseStack.popPose();
        }
    }

    @Override
    public void renderCubesOfBone(
        PoseStack poseStack, GeoBone bone, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha
    ) {
        this.opens = this.opened > 0.0F && NanoBack.opens(bone);
        super.renderCubesOfBone(poseStack, bone, buffer, light, overlay, red, green, blue, alpha);
    }

    @Override
    public void createVerticesOfQuad(
        GeoQuad quad, Matrix4f pose, Vector3f normal, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha
    ) {
        float size = this.animatable instanceof MechEntity ? 2.0F : 1.0F;
        if (!this.opens || !NanoBack.draw(quad, pose, normal, buffer, light, overlay, red, green, blue, alpha, this.opened, size)) {
            super.createVerticesOfQuad(quad, pose, normal, buffer, light, overlay, red, green, blue, alpha);
        }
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
            this.opened = shell.opened(partialTick);
        }
    }
}
