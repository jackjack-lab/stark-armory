package com.starksolution.client.render;

import com.starksolution.client.render.block.ClippedBuffers;
import com.starksolution.client.hud.SuitBlackout;
import com.starksolution.recall.SuitPiece;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starksolution.StarkSolution;
import com.starksolution.client.ability.SuitSenses;
import com.starksolution.item.SuitArmorItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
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
    @Nullable
    private static MultiBufferSource redirected;
    private static final ResourceLocation HOLOGRAM_TEXTURE = StarkSolution.id("textures/misc/hologram.png");
    private static int hologram;
    private static boolean displayed;
    @Nullable
    private static ClippedBuffers cut;
    private static float armShift;
    private static float armAngle;
    private static final float CHAMELEON_STRENGTH = 0.75F;
    @Nullable
    private NanoFormation.Cut[] cuts;
    @Nullable
    private String onlyArm;
    /** Set while the crack layer draws: nanites that are still moving have no cracks. */
    boolean drawingCracks;

    /** Until endDisplay every suit is drawn at rest, with the arms this many pixels closer to the body and opened by this angle. */
    public static void beginDisplay(float shift, float angle) {
        displayed = true;
        armAngle = angle;
        armShift = shift;
    }

    public static void endDisplay() {
        displayed = false;
    }

    /** Until it is set to null only what lies between two heights is drawn. GeckoLib takes its own buffers, so they are wrapped here. */
    public static void cut(@Nullable ClippedBuffers between) {
        cut = between;
    }

    /** What Oculus had before this suit was drawn as metal: see ShaderLook. */
    private long shaderBefore = ShaderLook.NONE;

    @Override
    public void renderCubesOfBone(PoseStack pose, GeoBone bone, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
        super.renderCubesOfBone(pose, bone, cut == null ? buffer : cut.wrap(buffer), light, overlay, red, green, blue, alpha);
    }

    public SuitArmorRenderer() {
        super(new SuitArmorModel());
        // Frost first: the eyes and the reactor keep shining through it.
        this.addRenderLayer(new SuitFrostLayer(this));
        this.addRenderLayer(new AutoGlowingGeoLayer<>(this) {
            @Override
            public void render(
                PoseStack pose, SuitArmorItem item, BakedGeoModel model, RenderType type, MultiBufferSource buffers, VertexConsumer buffer, float partialTick, int light, int overlay
            ) {
                Entity entity = SuitArmorRenderer.this.getCurrentEntity();
                if (!SuitBlackout.lit(entity) || SuitShine.blinkedOff(entity)) {
                    return;
                }

                super.render(pose, item, model, type, buffers, buffer, partialTick, light, overlay);
                // In the dark the lights shine stronger: the same glow once more, added on top.
                float night = SuitShine.night(entity, light);
                if (night > 0.02F) {
                    RenderType glow = this.getRenderType(item);
                    this.getRenderer().reRender(model, pose, buffers, item, glow, buffers.getBuffer(glow), partialTick, 15728640, overlay, night, night, night, 1.0F);
                }
            }
        });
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
        if (displayed) {
            // An armor stand spreads its arms and has its head and legs a pixel off.
            for (GeoBone root : new GeoBone[]{this.head, this.body, this.rightArm, this.leftArm, this.rightLeg, this.leftLeg, this.rightBoot, this.leftBoot}) {
                if (root != null) {
                    float side = root == this.rightArm ? armShift : (root == this.leftArm ? -armShift : 0.0F);
                    root.updateRotation(0.0F, 0.0F, root == this.rightArm ? armAngle : root == this.leftArm ? -armAngle : 0.0F);
                    root.updatePosition(side, 0.0F, 0.0F);
                }
            }
        }

        ItemStack stack = this.getCurrentStack();
        EquipmentSlot slot = this.getCurrentSlot();
        if (stack != null && slot != null) {
            SuitBones.hideMissing(model, stack, slot);
        }

        this.cuts = null;
        Entity entity = this.getCurrentEntity();
        if (stack != null && slot != null && entity != null && NanoFormation.applies(animatable.definition())) {
            this.cuts = NanoFormation.progress(entity, slot, stack, NanoFormation.now());
        }

        if (slot == EquipmentSlot.HEAD && stack != null && entity != null && NanoFormation.retracts(animatable.definition())) {
            NanoFormation.Cut helmet = NanoFormation.helmet(entity, stack, NanoFormation.now());
            int at = SuitPiece.HELMET.ordinal();
            if (helmet != null && (helmet.gone() || this.cuts == null || this.cuts[at] == null)) {
                this.cuts = this.cuts == null ? new NanoFormation.Cut[SuitPiece.values().length] : this.cuts;
                this.cuts[at] = helmet;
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
        if (this.onlyArm != null && bone.getParent() == null && !bone.getName().equals(this.onlyArm)) {
            return;
        }

        if (this.cuts != null && hologram == 0 && this.cuts[SuitPiece.CHEST.ordinal()] != null && bone.getName().equals("reactor") && ChestReactorLayer.replaces(this.getCurrentEntity())) {
            return;
        }
        SuitPiece piece = this.cuts == null || hologram != 0 ? null : SuitBones.pieceOf(bone.getName());
        if (piece == null) {
            super.renderRecursively(
                poseStack, animatable, bone, renderType, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha
            );
        } else {
            NanoFormation.Cut cut = this.cuts[piece.ordinal()];
            if (cut != null && (this.drawingCracks || cut.gone())) {
                return;
            }

            RenderType type = renderType;
            float swell = 1.0F;
            if (cut != null) {
                ResourceLocation texture = NanoFront.suit(
                    this.getTextureLocation(animatable), cut.step(), cut.way(), isReRender, animatable.definition().palette().glow()
                );
                type = isReRender ? RenderType.eyes(texture) : RenderType.armorCutoutNoCull(texture);
                swell = cut.swell();
            }

            // Every piece can be at its own step: the buffer is fetched again because changing texture closes the previous one.
            VertexConsumer own = bufferSource.getBuffer(type);
            float x = (float)(-piece.modelX() / 16.0);
            float y = (float)(piece.modelY() / 16.0);
            poseStack.pushPose();
            poseStack.translate(x, y, 0.0F);
            poseStack.scale(swell, swell, swell);
            poseStack.translate(-x, -y, 0.0F);
            super.renderRecursively(
                poseStack, animatable, bone, type, bufferSource, own, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha
            );
            poseStack.popPose();
        }
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        Entity entity = this.getCurrentEntity();
        if (hologram != 0 || entity == null || !SuitSenses.camouflaged(entity)) {
            this.shaderBefore = hologram == 0 ? ShaderLook.asMetal() : ShaderLook.NONE;
            try {
                this.whole(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
            } finally {
                ShaderLook.giveBack(this.shaderBefore);
                this.shaderBefore = ShaderLook.NONE;
            }
        } else if (entity == Minecraft.getInstance().player) {
            hologram = 805306368 | this.animatable.definition().palette().glow() & 16777215;

            try {
                this.whole(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
            } finally {
                hologram = 0;
            }
        }
    }

    /** Where the suits go instead of the buffers of the world while something catches them (the reflection in the cases); null gives them back. */
    public static void redirect(@Nullable MultiBufferSource buffers) {
        redirected = buffers;
    }

    private void whole(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        MultiBufferSource buffers = redirected;
        if (buffers == null) {
            super.renderToBuffer(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
            return;
        }

        // GeckoLib would take the buffers of the world.
        float partialTick = Minecraft.getInstance().getFrameTime();
        RenderType type = this.getRenderType(this.animatable, this.getTextureLocation(this.animatable), buffers, partialTick);
        ItemStack stack = this.getCurrentStack();
        this.defaultRender(poseStack, this.animatable, buffers, type, ItemRenderer.getArmorFoilBuffer(buffers, type, false, stack != null && stack.hasFoil()), 0.0F,
            partialTick, packedLight);
    }

    /** One arm alone, in the space of the first-person hand. */
    public void renderArm(PoseStack poseStack, MultiBufferSource buffers, int light, boolean right) {
        Entity entity = this.getCurrentEntity();
        boolean camouflaged = hologram == 0 && entity != null && SuitSenses.camouflaged(entity);
        this.onlyArm = right ? "armorRightArm" : "armorLeftArm";
        if (camouflaged) {
            hologram = 805306368 | this.animatable.definition().palette().glow() & 16777215;
        }

        this.shaderBefore = camouflaged ? ShaderLook.NONE : ShaderLook.asMetal();
        try {
            // GeckoLib would take the buffers of the world: with shaders the hand has buffers of its own, and an arm drawn in the others came out white and misplaced.
            float partialTick = Minecraft.getInstance().getFrameTime();
            RenderType type = this.getRenderType(this.animatable, this.getTextureLocation(this.animatable), buffers, partialTick);
            ItemStack stack = this.getCurrentStack();
            VertexConsumer buffer = ItemRenderer.getArmorFoilBuffer(buffers, type, false, stack != null && stack.hasFoil());
            this.defaultRender(poseStack, this.animatable, buffers, type, buffer, 0.0F, partialTick, light);
        } finally {
            ShaderLook.giveBack(this.shaderBefore);
            this.shaderBefore = ShaderLook.NONE;
            this.onlyArm = null;
            if (camouflaged) {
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
        if (hologram != 0) {
            return RenderType.entityTranslucentEmissive(HOLOGRAM_TEXTURE);
        }

        // Wet plates have a texture of their own only for the shaders, which read from it how much they shine.
        if (SuitShine.wet(this.getCurrentEntity()) && texture.equals(this.getTextureLocation(animatable))) {
            return super.getRenderType(animatable, WetTextures.wet(texture), bufferSource, partialTick);
        }

        return super.getRenderType(animatable, texture, bufferSource, partialTick);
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
        // The layers (the glow) keep the look the shader pack gives them.
        ShaderLook.giveBack(this.shaderBefore);
        if (hologram == 0) {
            super.applyRenderLayers(poseStack, animatable, model, renderType, bufferSource, buffer, partialTick, packedLight, packedOverlay);
        }
    }
}
