package com.starksolution.client.render.block;

import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.starksolution.StarkSolution;
import com.starksolution.block.MachineBlock;
import com.starksolution.block.entity.CrudeFrameBlockEntity;
import com.starksolution.client.render.Boxes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;

/** The suit hanging in the frame and the crank on its side. */
public final class CrudeFrameRenderer implements BlockEntityRenderer<CrudeFrameBlockEntity> {
    private static final RenderType IRON = RenderType.entityCutoutNoCull(StarkSolution.id("textures/block/crude_frame.png"));
    private static final Boxes.Skin SKIN = new Boxes.Skin(0.0F, 0.0F, 0.5F, 0.5F);

    public CrudeFrameRenderer(Context context) {
    }

    @Override
    public void render(CrudeFrameBlockEntity frame, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        float yaw = frame.getBlockState().getValue(MachineBlock.FACING).toYRot();
        pose.pushPose();
        pose.translate(0.5, 0.0, 0.5);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
        pose.translate(0.47, 1.05, 0.375);
        pose.mulPose(Axis.XP.rotationDegrees(frame.crank(partialTick)));
        VertexConsumer iron = buffers.getBuffer(IRON);
        Boxes.box(pose, iron, 0.0F, -0.03F, -0.03F, 0.08F, 0.03F, 0.03F, SKIN, light);
        Boxes.box(pose, iron, 0.05F, -0.03F, -0.03F, 0.09F, 0.24F, 0.03F, SKIN, light);
        Boxes.box(pose, iron, 0.09F, 0.18F, -0.03F, 0.22F, 0.24F, 0.03F, SKIN, light);
        pose.popPose();
        if (!frame.rack().isEmpty()) {
            // It makes room for whoever stands in the frame.
            Vec3 back = occupied(frame) ? Vec3.atLowerCornerOf(frame.getBlockState().getValue(MachineBlock.FACING).getNormal()).scale(-0.75) : Vec3.ZERO;
            pose.translate(back.x, 0.125, back.z);
            pose.scale(0.92F, 0.92F, 0.92F);
            SuitDisplay.render(frame.getLevel(), frame.rack()::get, yaw, partialTick, pose, buffers, light);
        }

        pose.popPose();
    }

    private static boolean occupied(CrudeFrameBlockEntity frame) {
        AABB inside = new AABB(frame.getBlockPos());
        return frame.getLevel().players().stream().anyMatch(player -> inside.contains(player.position()));
    }
}
