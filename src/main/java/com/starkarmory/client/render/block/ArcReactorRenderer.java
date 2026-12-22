package com.starkarmory.client.render.block;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.starkarmory.block.entity.ArcReactorBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class ArcReactorRenderer implements BlockEntityRenderer<ArcReactorBlockEntity> {
    private final ItemRenderer items;

    public ArcReactorRenderer(Context context) {
        this.items = context.getItemRenderer();
    }

    public void render(ArcReactorBlockEntity reactor, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        ItemStack stack = reactor.charging();
        Level level = reactor.getLevel();
        if (!stack.isEmpty() && level != null) {
            float time = (float)level.getGameTime() + partialTick;
            pose.pushPose();
            pose.translate(0.5, 1.25 + 0.05 * Math.sin(time * 0.1), 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(time * 2.0F));
            pose.scale(0.75F, 0.75F, 0.75F);
            this.items.renderStatic(stack, ItemDisplayContext.FIXED, 15728880, OverlayTexture.NO_OVERLAY, pose, buffers, level, 0);
            pose.popPose();
        }
    }
}
