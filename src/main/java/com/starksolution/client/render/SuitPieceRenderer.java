package com.starksolution.client.render;

import com.starksolution.client.render.block.SuitFit;
import com.starksolution.entity.MechEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.starksolution.entity.SuitPieceEntity;
import com.starksolution.recall.SuitPiece;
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
        float settled = piece.inCase(partialTick);
        SuitFit fit = settled == 0.0F || piece.suit() == null ? null : SuitFit.of(piece.suit(), SuitFit.Room.SLIM);
        if (fit != null) {
            // From the size of the suit to the one of the case, around the point the suit stands on.
            float scale = Mth.lerp(settled, 1.0F, fit.scale());
            double middle = piece.getBbHeight() / 2.0F;
            double high = (scale * (part.modelY() + settled * fit.offset().y) - part.modelY()) / 16.0;
            double side = (scale - 1.0F) * part.modelX() / 16.0;
            poseStack.translate(Mth.cos(yaw * Mth.DEG_TO_RAD) * side, middle + high, Mth.sin(yaw * Mth.DEG_TO_RAD) * side);
            poseStack.scale(scale, scale, scale);
            poseStack.translate(0.0, -middle, 0.0);
        }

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
