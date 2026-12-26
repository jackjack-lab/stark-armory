package com.starksolution.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starksolution.StarkSolution;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.RenderType;

public class MicroMissileModel extends Model {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(StarkSolution.id("micro_missile"), "main");
    private final ModelPart root;

    public MicroMissileModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        this.root = root;
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot()
            .addOrReplaceChild(
                "body",
                CubeListBuilder.create()
                    .texOffs(0, 0)
                    .addBox(-1.0F, -1.0F, -4.0F, 2.0F, 2.0F, 8.0F)
                    .texOffs(0, 12)
                    .addBox(-0.5F, -0.5F, 4.0F, 1.0F, 1.0F, 2.0F)
                    .texOffs(0, 16)
                    .addBox(-2.5F, -0.5F, -4.0F, 5.0F, 1.0F, 2.0F)
                    .texOffs(0, 20)
                    .addBox(-0.5F, -2.5F, -4.0F, 1.0F, 5.0F, 2.0F),
                PartPose.ZERO
            );
        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer consumer, int light, int overlay, float red, float green, float blue, float alpha) {
        this.root.render(poseStack, consumer, light, overlay, red, green, blue, alpha);
    }
}
