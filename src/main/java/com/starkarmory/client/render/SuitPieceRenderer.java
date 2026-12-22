package com.starkarmory.client.render;

import com.starkarmory.entity.MechEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.starkarmory.entity.SuitPieceEntity;
import com.starkarmory.recall.SuitPiece;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.util.Mth;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class SuitPieceRenderer extends GeoEntityRenderer<SuitPieceEntity> {
    public SuitPieceRenderer(Context context) {
        super(context, new SuitPieceModel());
        this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
        this.shadowRadius = 0.2F;
    }

    public void preRender(
        PoseStack poseStack,
        SuitPieceEntity piece,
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
        super.preRender(poseStack, piece, model, buffers, buffer, isReRender, partialTick, light, overlay, red, green, blue, alpha);
        SuitBones.showOnly(model, piece.piece());
    }

    protected void applyRotations(SuitPieceEntity piece, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick) {
        float yaw = Mth.rotLerp(partialTick, piece.yRotO, piece.getYRot());
        float lean = Mth.lerp(partialTick, piece.xRotO, piece.getXRot());
        SuitPiece part = piece.piece();
        poseStack.translate(0.0F, piece.getBbHeight() / 2.0F, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(-lean));
        if (piece.suit() != null && piece.suit().mech()) {
            poseStack.scale(MechEntity.SCALE, MechEntity.SCALE, MechEntity.SCALE);
        }

        poseStack.translate(part.modelX() / 16.0, -part.modelY() / 16.0, 0.0);
    }

    public boolean shouldShowName(SuitPieceEntity piece) {
        return false;
    }
}
