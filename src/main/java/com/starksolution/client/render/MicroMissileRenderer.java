package com.starksolution.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.starksolution.StarkSolution;
import com.starksolution.entity.MicroMissileEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class MicroMissileRenderer extends EntityRenderer<MicroMissileEntity> {
    private static final ResourceLocation TEXTURE = StarkSolution.id("textures/entity/micro_missile.png");
    private final MicroMissileModel model;

    public MicroMissileRenderer(Context context) {
        super(context);
        this.model = new MicroMissileModel(context.bakeLayer(MicroMissileModel.LAYER));
    }

    public void render(MicroMissileEntity missile, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        poseStack.pushPose();
        poseStack.translate(0.0F, missile.getBbHeight() / 2.0F, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(Mth.rotLerp(partialTick, missile.yRotO, missile.getYRot())));
        poseStack.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(partialTick, missile.xRotO, missile.getXRot())));
        this.model.renderToBuffer(poseStack, buffers.getBuffer(this.model.renderType(TEXTURE)), light, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();
        super.render(missile, yaw, partialTick, poseStack, buffers, light);
    }

    public ResourceLocation getTextureLocation(MicroMissileEntity missile) {
        return TEXTURE;
    }
}
