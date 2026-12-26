package com.starksolution.client.render.block;

import com.starksolution.block.CarouselPartBlock;
import com.starksolution.block.CarouselBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.starksolution.block.SuitCase;
import com.starksolution.block.entity.HallOfArmorBlockEntity;
import com.starksolution.suit.SuitDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;

public class HallOfArmorRenderer implements BlockEntityRenderer<HallOfArmorBlockEntity> {
    public HallOfArmorRenderer(Context context) {
    }

    public void render(HallOfArmorBlockEntity hall, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (hall.getLevel() != null && hall.hasGlass()) {
            CaseGlass.render(hall, partialTick, pose, buffers, light);
        }

        if (hall.getLevel() != null && !hall.rack().isEmpty() && !(hall.getBlockState().getBlock() instanceof CarouselPartBlock) && !(hall.getBlockState().getBlock() instanceof CarouselBlock) && !(hall.getBlockState().getBlock() instanceof com.starksolution.block.OldCarouselBlock)) {
            pose.pushPose();
            pose.translate(0.5, 0.0625, 0.5);
            SuitDefinition suit = hall.rack().suit();
            SuitFit.Room room = hall.big() ? SuitFit.Room.BIG : SuitFit.Room.SLIM;
            SuitDisplay.renderInCase(hall.getLevel(), suit, room, hall.rack()::get, SuitCase.yaw(hall.getBlockState()), partialTick, pose, buffers, light);
            pose.popPose();
        }
    }

    @Override
    public int getViewDistance() {
        return 96;
    }
}
