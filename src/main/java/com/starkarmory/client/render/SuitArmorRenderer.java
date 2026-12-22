package com.starkarmory.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starkarmory.StarkArmory;
import com.starkarmory.client.ability.SuitSenses;
import com.starkarmory.item.SuitArmorItem;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.core.object.Color;
import software.bernie.geckolib.renderer.GeoArmorRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public final class SuitArmorRenderer extends GeoArmorRenderer<SuitArmorItem> {
    private static final ResourceLocation HOLOGRAM_TEXTURE = StarkArmory.id("textures/misc/hologram.png");
    private static int hologram;
    private static final float CHAMELEON_STRENGTH = 0.75F;
    private final Map<String, float[]> growth = new HashMap<>();

    public SuitArmorRenderer() {
        super(new SuitArmorModel());
        this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
        this.addRenderLayer(new SuitDamageLayer(this));
    }

    public void preRender(
        PoseStack poseStack,
        SuitArmorItem animatable,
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
        SuitBones.resetBelowRoots(model);
        ItemStack stack = this.getCurrentStack();
        EquipmentSlot slot = this.getCurrentSlot();
        if (stack != null && slot != null) {
            SuitBones.hideMissing(model, stack, slot);
        }

        SuitBones.applyAttachments(model, animatable.definition());
        this.growth.clear();
        Entity entity = this.getCurrentEntity();
        if (stack != null && slot != null && entity != null && NanoFormation.applies(animatable.definition())) {
            float[] parts = NanoFormation.progress(entity, slot, stack, NanoFormation.now());
            if (parts != null) {
                NanoFormation.growth(model, slot, parts, this.growth);
            }
        }
    }

    public void renderRecursively(
        PoseStack poseStack,
        SuitArmorItem animatable,
        GeoBone bone,
        RenderType renderType,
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
        float[] grow = this.growth.isEmpty() ? null : this.growth.get(bone.getName());
        if (grow == null) {
            super.renderRecursively(
                poseStack, animatable, bone, renderType, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha
            );
        } else {
            poseStack.pushPose();
            poseStack.translate(grow[0], grow[1], grow[2]);
            poseStack.scale(grow[3], grow[4], grow[5]);
            poseStack.translate(-grow[0], -grow[1], -grow[2]);
            super.renderRecursively(
                poseStack, animatable, bone, renderType, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha
            );
            poseStack.popPose();
        }
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        Entity entity = this.getCurrentEntity();
        if (hologram != 0 || entity == null || !SuitSenses.camouflaged(entity)) {
            super.renderToBuffer(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
        } else if (entity == Minecraft.getInstance().player) {
            hologram = 805306368 | this.animatable.definition().palette().glow() & 16777215;

            try {
                super.renderToBuffer(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
            } finally {
                hologram = 0;
            }
        }
    }

    public static void beginHologram(int argb) {
        hologram = argb;
    }

    public static void endHologram() {
        hologram = 0;
    }

    public RenderType getRenderType(SuitArmorItem animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        return hologram != 0 ? RenderType.entityTranslucentEmissive(HOLOGRAM_TEXTURE) : super.getRenderType(animatable, texture, bufferSource, partialTick);
    }

    public Color getRenderColor(SuitArmorItem animatable, float partialTick, int packedLight) {
        if (hologram != 0) {
            return new Color(hologram);
        }

        Entity entity = this.getCurrentEntity();
        int ground = entity == null ? -1 : SuitSenses.chameleonColor(entity);
        return ground != -1
            ? new Color(0xFF000000 | blend(ground >> 16) << 16 | blend(ground >> 8) << 8 | blend(ground))
            : super.getRenderColor(animatable, partialTick, packedLight);
    }

    private static int blend(int channel) {
        return Math.round(255.0F - 0.75F * (255 - (channel & 0xFF)));
    }

    public void applyRenderLayers(
        PoseStack poseStack,
        SuitArmorItem animatable,
        BakedGeoModel model,
        RenderType renderType,
        MultiBufferSource bufferSource,
        VertexConsumer buffer,
        float partialTick,
        int packedLight,
        int packedOverlay
    ) {
        if (hologram == 0) {
            super.applyRenderLayers(poseStack, animatable, model, renderType, bufferSource, buffer, partialTick, packedLight, packedOverlay);
        }
    }
}
