package com.starkarmory.client.render.block;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starkarmory.block.HallOfArmorBlock;
import com.starkarmory.block.entity.HallOfArmorBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.core.Direction;

public class HallOfArmorRenderer implements BlockEntityRenderer<HallOfArmorBlockEntity> {
    public HallOfArmorRenderer(Context context) {
    }

    public void render(HallOfArmorBlockEntity hall, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (hall.getLevel() != null && !hall.rack().isEmpty()) {
            Direction facing = hall.getBlockState().getValue(HallOfArmorBlock.FACING);
            pose.pushPose();
            pose.translate(0.5, 0.125, 0.5);
            SuitDisplay.render(hall.getLevel(), hall.rack()::get, facing.toYRot(), partialTick, pose, buffers, light);
            pose.popPose();
        }
    }

    @Override
    public int getViewDistance() {
        return 96;
    }
}
