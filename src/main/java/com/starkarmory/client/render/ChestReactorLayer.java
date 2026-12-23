package com.starkarmory.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starkarmory.StarkArmory;
import com.starkarmory.data.StarkPlayerData;
import com.starkarmory.energy.ChestReactor;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** The reactor set in the chest of a player, thick as a few stacked slices, brighter the fuller it is. */
public final class ChestReactorLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final float HALF = 2.6F / 16.0F;
    private static final float CENTER_Y = 4.0F / 16.0F;

    public ChestReactorLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(
        PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing, float limbAmount, float partialTick, float age, float yaw, float pitch
    ) {
        ChestReactor reactor = StarkPlayerData.get(player).map(StarkPlayerData::reactor).orElse(null);
        if (reactor != null && reactor.installed() && !player.isInvisible() && !(player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof ArmorItem)) {
            pose.pushPose();
            this.getParentModel().body.translateAndRotate(pose);
            String path = "textures/entity/chest_reactor_" + reactor.level();
            VertexConsumer frame = buffers.getBuffer(RenderType.entityCutoutNoCull(StarkArmory.id(path + ".png")));
            for (float depth = 2.3F; depth < 2.75F; depth += 0.1F) {
                quad(pose, frame, -depth / 16.0F, light, 1.0F);
            }

            ResourceLocation glow = StarkArmory.id(path + "_glow.png");
            float strength = reactor.exhausted() ? 0.12F : 0.45F + 0.55F * reactor.ratio();
            quad(pose, buffers.getBuffer(RenderType.eyes(glow)), -2.76F / 16.0F, LightTexture.FULL_BRIGHT, strength * (0.92F + 0.08F * (float)Math.sin(age * 0.15F)));
            pose.popPose();
        }
    }

    private static void quad(PoseStack pose, VertexConsumer buffer, float z, int light, float shade) {
        Matrix4f at = pose.last().pose();
        Matrix3f normal = pose.last().normal();
        vertex(buffer, at, normal, -HALF, CENTER_Y - HALF, z, 0.0F, 0.0F, light, shade);
        vertex(buffer, at, normal, -HALF, CENTER_Y + HALF, z, 0.0F, 1.0F, light, shade);
        vertex(buffer, at, normal, HALF, CENTER_Y + HALF, z, 1.0F, 1.0F, light, shade);
        vertex(buffer, at, normal, HALF, CENTER_Y - HALF, z, 1.0F, 0.0F, light, shade);
    }

    private static void vertex(VertexConsumer buffer, Matrix4f at, Matrix3f normal, float x, float y, float z, float u, float v, int light, float shade) {
        buffer.vertex(at, x, y, z).color(shade, shade, shade, 1.0F).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(normal, 0.0F, 0.0F, -1.0F).endVertex();
    }
}
