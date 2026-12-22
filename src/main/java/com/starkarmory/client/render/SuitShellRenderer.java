package com.starkarmory.client.render;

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
    public SuitShellRenderer(Context context) {
        super(context, new SuitShellModel<>());
        this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
        this.shadowRadius = 0.45F;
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
        SuitBones.showAll(model);
        SuitDefinition suit = shell.suit();
        if (suit != null) {
            SuitBones.applyAttachments(model, suit);
        }
    }
}
