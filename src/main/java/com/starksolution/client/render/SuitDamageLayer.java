package com.starksolution.client.render;

import java.util.HashMap;
import java.util.Map;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starksolution.StarkSolution;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.suit.SuitIntegrity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

public final class SuitDamageLayer extends GeoRenderLayer<SuitArmorItem> {
    private static final Map<String, ResourceLocation> CRACKS = new HashMap<>();
    private final SuitArmorRenderer armorRenderer;

    public SuitDamageLayer(SuitArmorRenderer renderer) {
        super(renderer);
        this.armorRenderer = renderer;
    }

    /** Drawn on the plates of that very suit: every model has its own texture layout. */
    private static ResourceLocation cracks(String suit, int level) {
        return CRACKS.computeIfAbsent(suit + "_damage_" + level, name -> StarkSolution.id("textures/armor/" + name + ".png"));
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
                RenderType cracks = RenderType.armorCutoutNoCull(cracks(animatable.definition().id(), ratio < 0.2F ? 2 : 1));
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
