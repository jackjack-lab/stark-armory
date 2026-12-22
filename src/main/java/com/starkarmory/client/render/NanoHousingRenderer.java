package com.starkarmory.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starkarmory.StarkArmory;
import com.starkarmory.item.NanoHousingItem;
import com.starkarmory.suit.ModelFamily;
import com.starkarmory.suit.SuitDefinition;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoArmorRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public final class NanoHousingRenderer extends GeoArmorRenderer<NanoHousingItem> {
    private static final String FALLBACK_SUIT = "mark_50";
    private static final Map<String, ResourceLocation> TEXTURES = new HashMap<>();

    public NanoHousingRenderer() {
        super(new NanoHousingRenderer.Model());
        this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    public ResourceLocation getTextureLocation(NanoHousingItem animatable) {
        ItemStack stack = this.getCurrentStack();
        SuitDefinition suit = stack == null ? null : NanoHousingItem.suit(stack);
        return texture(suit == null ? "mark_50" : suit.id());
    }

    private static ResourceLocation texture(String suitId) {
        return TEXTURES.computeIfAbsent(suitId, id -> StarkArmory.id("textures/armor/" + id + ".png"));
    }

    public void preRender(
        PoseStack poseStack,
        NanoHousingItem animatable,
        BakedGeoModel model,
        MultiBufferSource bufferSource,
        VertexConsumer buffer,
        boolean isReRender,
        float partialTick,
        int packedLight,
        int packedOverlay,
        float red,
        float green,
        float blue,
        float alpha
    ) {
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
        SuitBones.reactorOnly(model);
    }

    private static final class Model extends GeoModel<NanoHousingItem> {
        private static final ResourceLocation GEO = StarkArmory.id("geo/armor/" + ModelFamily.NANO.fileName() + ".geo.json");
        private static final ResourceLocation ANIMATIONS = StarkArmory.id("animations/armor/suit.animation.json");

        public ResourceLocation getModelResource(NanoHousingItem animatable) {
            return GEO;
        }

        public ResourceLocation getTextureResource(NanoHousingItem animatable) {
            return NanoHousingRenderer.texture("mark_50");
        }

        public ResourceLocation getAnimationResource(NanoHousingItem animatable) {
            return ANIMATIONS;
        }
    }
}
