package com.starksolution.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.starksolution.StarkSolution;
import com.starksolution.entity.RepulsorBlastEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public class RepulsorBlastRenderer extends EntityRenderer<RepulsorBlastEntity> {
    private static final ResourceLocation TEXTURE = StarkSolution.id("textures/entity/repulsor_blast.png");
    private static final RenderType GLOW = RenderType.eyes(TEXTURE);

    public RepulsorBlastRenderer(Context context) {
        super(context);
    }

    public void render(RepulsorBlastEntity blast, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        int rgb = blast.color();
        float red = (rgb >> 16 & 0xFF) / 255.0F;
        float green = (rgb >> 8 & 0xFF) / 255.0F;
        float blue = (rgb & 0xFF) / 255.0F;
        float pulse = 1.0F + 0.12F * Mth.sin((blast.tickCount + partialTick) * 1.6F);
        float size = blast.size();
        poseStack.pushPose();
        if (blast.held() && blast.getOwner() instanceof net.minecraft.world.entity.LivingEntity owner) {
            // Glued to the hands: the entity itself is always a tick behind.
            net.minecraft.world.phys.Vec3 at = RepulsorBlastEntity.between(owner, partialTick).subtract(blast.getPosition(partialTick));
            poseStack.translate(at.x, at.y, at.z);
            sparks(blast, partialTick, poseStack, buffers.getBuffer(GLOW), red, green, blue);
        }

        poseStack.translate(0.0F, blast.getBbHeight() / 2.0F, 0.0F);
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        VertexConsumer consumer = buffers.getBuffer(GLOW);
        billboard(poseStack, consumer, size * 2.6F * pulse, red * 0.7F, green * 0.7F, blue * 0.7F);
        billboard(poseStack, consumer, size * 1.2F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();
        super.render(blast, yaw, partialTick, poseStack, buffers, light);
    }

    /** Light drawn in from all around while it grows. */
    private void sparks(RepulsorBlastEntity blast, float partialTick, PoseStack poseStack, VertexConsumer consumer, float red, float green, float blue) {
        float age = blast.tickCount + partialTick;
        for (int i = 0; i < 10; i++) {
            float share = (age * 0.09F + i * 0.1F) % 1.0F;
            float turn = i * 2.4F + age * 0.12F;
            float far = (1.0F - share) * (0.45F + blast.size());
            poseStack.pushPose();
            poseStack.translate(Mth.cos(turn) * far, blast.getBbHeight() / 2.0F + Mth.sin(i * 1.7F + age * 0.05F) * far, Mth.sin(turn) * far);
            poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
            billboard(poseStack, consumer, 0.05F + 0.1F * share, red, green, blue);
            poseStack.popPose();
        }
    }

    private static void billboard(PoseStack poseStack, VertexConsumer consumer, float size, float r, float g, float b) {
        Pose pose = poseStack.last();
        Matrix4f matrix = pose.pose();
        Matrix3f normal = pose.normal();
        float h = size / 2.0F;
        vertex(consumer, matrix, normal, -h, -h, 0.0F, 1.0F, r, g, b);
        vertex(consumer, matrix, normal, h, -h, 1.0F, 1.0F, r, g, b);
        vertex(consumer, matrix, normal, h, h, 1.0F, 0.0F, r, g, b);
        vertex(consumer, matrix, normal, -h, h, 0.0F, 0.0F, r, g, b);
        vertex(consumer, matrix, normal, -h, h, 0.0F, 0.0F, r, g, b);
        vertex(consumer, matrix, normal, h, h, 1.0F, 0.0F, r, g, b);
        vertex(consumer, matrix, normal, h, -h, 1.0F, 1.0F, r, g, b);
        vertex(consumer, matrix, normal, -h, -h, 0.0F, 1.0F, r, g, b);
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, Matrix3f normal, float x, float y, float u, float v, float r, float g, float b) {
        consumer.vertex(matrix, x, y, 0.0F)
            .color(r, g, b, 1.0F)
            .uv(u, v)
            .overlayCoords(OverlayTexture.NO_OVERLAY)
            .uv2(15728880)
            .normal(normal, 0.0F, 1.0F, 0.0F)
            .endVertex();
    }

    public ResourceLocation getTextureLocation(RepulsorBlastEntity blast) {
        return TEXTURE;
    }
}
