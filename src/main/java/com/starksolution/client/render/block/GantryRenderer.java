package com.starksolution.client.render.block;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.starksolution.StarkSolution;
import com.starksolution.block.MachineBlock;
import com.starksolution.block.entity.GantryBlockEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

public class GantryRenderer implements BlockEntityRenderer<GantryBlockEntity> {
    public static final ModelLayerLocation ARM_LAYER = new ModelLayerLocation(StarkSolution.id("gantry_arm"), "main");
    private static final ResourceLocation ARM_TEXTURE = StarkSolution.id("textures/block/gantry_arm.png");
    private static final float[] SLOT_HEIGHTS = new float[]{27.0F, 21.0F, 12.0F, 6.0F};
    private static final float REST_HEIGHT = 20.0F;
    private final ModelPart arm;
    private final ModelPart upper;
    private final ModelPart lower;

    public GantryRenderer(Context context) {
        this.arm = context.bakeLayer(ARM_LAYER);
        this.upper = this.arm.getChild("upper");
        this.lower = this.upper.getChild("lower");
    }

    public static LayerDefinition createArmLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition upper = root.addOrReplaceChild(
            "upper", CubeListBuilder.create().texOffs(0, 0).addBox(0.0F, -1.5F, -1.5F, 5.0F, 3.0F, 3.0F), PartPose.ZERO
        );
        PartDefinition lower = upper.addOrReplaceChild(
            "lower", CubeListBuilder.create().texOffs(0, 6).addBox(0.0F, -1.0F, -1.0F, 4.0F, 2.0F, 2.0F), PartPose.offset(5.0F, 0.0F, 0.0F)
        );
        lower.addOrReplaceChild("claw", CubeListBuilder.create().texOffs(0, 10).addBox(0.0F, -2.0F, -2.0F, 1.0F, 4.0F, 4.0F), PartPose.offset(4.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 32, 32);
    }

    public void render(GantryBlockEntity gantry, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = gantry.getLevel();
        if (level != null) {
            Direction facing = gantry.getBlockState().getValue(MachineBlock.FACING);
            if (!gantry.rack().isEmpty()) {
                pose.pushPose();
                pose.translate(0.5, 0.1875, 0.5);
                SuitDisplay.render(level, gantry.rack()::get, facing.toYRot(), partialTick, pose, buffers, light);
                pose.popPose();
            }

            float t = ((float)(level.getGameTime() - gantry.lastStepTime()) + partialTick) / 14.0F;
            boolean active = t >= 0.0F && t <= 1.0F;
            float reach = active ? Mth.sin(t * (float) Math.PI) : 0.0F;
            int slot = Mth.clamp(gantry.lastStepSlot(), 0, SLOT_HEIGHTS.length - 1);
            float height = Mth.lerp(reach, 20.0F, SLOT_HEIGHTS[slot]);
            this.upper.zRot = (1.0F - reach) * 1.35F;
            this.lower.zRot = -(1.0F - reach) * 1.9F;
            pose.pushPose();
            pose.translate(0.5, 0.0, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(-((facing.toYRot() + 180.0F) % 360.0F)));
            pose.translate(-0.5, 0.0, -0.5);
            VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutout(ARM_TEXTURE));
            pose.pushPose();
            pose.translate(0.125, height / 16.0, 0.5);
            this.arm.render(pose, consumer, light, overlay);
            pose.popPose();
            pose.pushPose();
            pose.translate(0.875, height / 16.0, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(180.0F));
            this.arm.render(pose, consumer, light, overlay);
            pose.popPose();
            pose.popPose();
        }
    }
}
