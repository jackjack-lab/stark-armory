package com.starksolution.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.starksolution.StarkSolution;
import com.starksolution.entity.HelperDroneEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** A flat body with one eye, a lamp underneath and three rotors on short arms. */
public class HelperDroneRenderer extends EntityRenderer<HelperDroneEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(StarkSolution.id("helper_drone"), "main");
    private static final ResourceLocation TEXTURE = StarkSolution.id("textures/entity/helper_drone.png");
    private static final net.minecraft.resources.ResourceLocation GLOW = StarkSolution.id("textures/entity/helper_drone_glow.png");
    private static final int ARMS = 3;
    private final ModelPart root;

    public HelperDroneRenderer(Context context) {
        super(context);
        this.root = context.bakeLayer(LAYER);
        this.shadowRadius = 0.2F;
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild(
            "body",
            CubeListBuilder.create()
                .texOffs(0, 0)
                .addBox(-3.0F, -1.5F, -3.0F, 6.0F, 3.0F, 6.0F)
                .texOffs(0, 9)
                .addBox(-1.5F, -1.0F, -3.6F, 3.0F, 2.0F, 1.0F)
                .texOffs(8, 9)
                .addBox(-1.0F, 1.5F, -1.0F, 2.0F, 1.0F, 2.0F)
                .texOffs(16, 9)
                .addBox(-2.0F, -2.1F, -2.0F, 4.0F, 1.0F, 3.0F),
            PartPose.ZERO
        );
        for (int i = 0; i < ARMS; i++) {
            PartDefinition arm = root.addOrReplaceChild(
                "arm" + i,
                CubeListBuilder.create().texOffs(0, 13).addBox(-0.5F, -0.8F, -7.0F, 1.0F, 1.0F, 4.5F).texOffs(12, 13).addBox(-0.5F, -1.6F, -7.0F, 1.0F, 1.0F, 1.0F),
                PartPose.rotation(0.0F, Mth.PI + i * Mth.TWO_PI / ARMS, 0.0F)
            );
            arm.addOrReplaceChild("rotor", CubeListBuilder.create().texOffs(0, 19).addBox(-3.0F, -0.2F, -0.5F, 6.0F, 0.2F, 1.0F), PartPose.offset(0.0F, -1.7F, -6.5F));
        }

        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    public void render(HelperDroneEntity drone, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        boolean off = drone.state() == HelperDroneEntity.DISRUPTED;
        float age = drone.tickCount + partialTick;
        for (int i = 0; i < ARMS; i++) {
            this.root.getChild("arm" + i).getChild("rotor").yRot = off ? i : age * (2.1F + i * 0.2F);
        }

        pose.pushPose();
        pose.translate(0.0F, drone.getBbHeight() / 2.0F, 0.0F);
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partialTick, drone.yRotO, drone.getYRot())));
        if (drone.state() == HelperDroneEntity.SILLY) {
            pose.mulPose(Axis.ZP.rotationDegrees(35.0F * Mth.sin(age * 0.7F)));
        } else if (off) {
            pose.mulPose(Axis.ZP.rotationDegrees(24.0F));
        }

        pose.scale(-1.0F, -1.0F, 1.0F);
        this.root.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, OverlayTexture.NO_OVERLAY);
        if (!off) {
            this.root.render(pose, buffers.getBuffer(com.starksolution.client.fx.Fx.glow(GLOW)), 15728880, OverlayTexture.NO_OVERLAY);
        }

        pose.popPose();
        super.render(drone, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(HelperDroneEntity drone) {
        return TEXTURE;
    }
}
