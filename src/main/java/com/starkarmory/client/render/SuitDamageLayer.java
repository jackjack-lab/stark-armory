package com.starkarmory.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starkarmory.StarkArmory;
import com.starkarmory.item.SuitArmorItem;
import com.starkarmory.suit.SuitIntegrity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

public final class SuitDamageLayer extends GeoRenderLayer<SuitArmorItem> {
    private static final ResourceLocation CRACKS = StarkArmory.id("textures/armor/damage_1.png");
    private static final ResourceLocation HEAVY_CRACKS = StarkArmory.id("textures/armor/damage_2.png");
    private final SuitArmorRenderer armorRenderer;

    public SuitDamageLayer(SuitArmorRenderer renderer) {
        super(renderer);
        this.armorRenderer = renderer;
    }

    public void render(
        PoseStack poseStack,
        SuitArmorItem animatable,
        BakedGeoModel bakedModel,
        RenderType renderType,
        MultiBufferSource bufferSource,
        VertexConsumer buffer,
        float partialTick,
        int packedLight,
        int packedOverlay
    ) {
        ItemStack stack = this.armorRenderer.getCurrentStack();
        if (stack != null && !stack.isEmpty()) {
            float ratio = SuitIntegrity.ratio(stack);
            if (!(ratio >= 0.5F)) {
                RenderType cracks = RenderType.armorCutoutNoCull(ratio < 0.2F ? HEAVY_CRACKS : CRACKS);
                this.armorRenderer.drawingCracks = true;
                this.getRenderer()
                    .reRender(
                        bakedModel,
                        poseStack,
                        bufferSource,
                        animatable,
                        cracks,
                        bufferSource.getBuffer(cracks),
                        partialTick,
                        packedLight,
                        packedOverlay,
                        1.0F,
                        1.0F,
                        1.0F,
                        1.0F
                    );
                this.armorRenderer.drawingCracks = false;
            }
        }
    }
}
