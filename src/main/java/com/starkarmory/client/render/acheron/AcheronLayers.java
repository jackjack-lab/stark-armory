package com.starkarmory.client.render.acheron;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Written by tools/gen_acheron.py together with the textures: change it there. */
public final class AcheronLayers {
    private AcheronLayers() {
    }

    public static LayerDefinition soldier() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild(
            "head",
            CubeListBuilder.create()
                .texOffs(0, 0)
                .addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F)
                .texOffs(22, 28)
                .addBox(-1.0F, -10.0F, -3.0F, 2.0F, 2.0F, 7.0F)
                .texOffs(40, 28)
                .addBox(-5.0F, -5.0F, -2.0F, 1.0F, 4.0F, 4.0F)
                .texOffs(50, 28)
                .addBox(4.0F, -5.0F, -2.0F, 1.0F, 4.0F, 4.0F),
            PartPose.offset(0.0F, 0.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "body",
            CubeListBuilder.create()
                .texOffs(32, 0)
                .addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F)
                .texOffs(0, 16)
                .addBox(-5.0F, 0.0F, -3.0F, 10.0F, 6.0F, 6.0F)
                .texOffs(72, 16)
                .addBox(-3.0F, 1.0F, 3.0F, 6.0F, 8.0F, 3.0F)
                .texOffs(60, 28)
                .addBox(-4.0F, 9.0F, -3.0F, 8.0F, 2.0F, 6.0F),
            PartPose.offset(0.0F, 0.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "right_arm",
            CubeListBuilder.create()
                .texOffs(32, 16)
                .addBox(-3.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F)
                .texOffs(90, 16)
                .addBox(-4.0F, -3.0F, -3.0F, 5.0F, 4.0F, 6.0F)
                .texOffs(48, 16)
                .addBox(-4.0F, 5.0F, -3.0F, 6.0F, 6.0F, 6.0F),
            PartPose.offset(-5.0F, 2.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "left_arm",
            CubeListBuilder.create()
                .texOffs(56, 0)
                .addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F)
                .texOffs(0, 28)
                .addBox(-1.0F, -3.0F, -3.0F, 5.0F, 4.0F, 6.0F)
                .texOffs(104, 0)
                .addBox(2.0F, 3.0F, -3.0F, 2.0F, 7.0F, 6.0F),
            PartPose.offset(5.0F, 2.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "right_leg",
            CubeListBuilder.create()
                .texOffs(72, 0)
                .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F)
                .texOffs(88, 28)
                .addBox(-2.0F, 5.0F, -3.0F, 4.0F, 4.0F, 1.0F),
            PartPose.offset(-2.0F, 12.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "left_leg",
            CubeListBuilder.create()
                .texOffs(88, 0)
                .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F)
                .texOffs(98, 28)
                .addBox(-2.0F, 5.0F, -3.0F, 4.0F, 4.0F, 1.0F),
            PartPose.offset(2.0F, 12.0F, 0.0F)
        );
        return LayerDefinition.create(mesh, 128, 64);
    }

    public static LayerDefinition technician() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild(
            "head",
            CubeListBuilder.create()
                .texOffs(0, 0)
                .addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F)
                .texOffs(28, 29)
                .addBox(-3.0F, -6.0F, -5.0F, 6.0F, 5.0F, 1.0F)
                .texOffs(0, 29)
                .addBox(-4.0F, -9.0F, -2.0F, 8.0F, 1.0F, 6.0F),
            PartPose.offset(0.0F, 0.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "body",
            CubeListBuilder.create()
                .texOffs(32, 0)
                .addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F)
                .texOffs(0, 16)
                .addBox(-4.0F, 0.0F, 2.0F, 8.0F, 9.0F, 4.0F)
                .texOffs(68, 16)
                .addBox(-5.0F, 9.0F, -3.0F, 10.0F, 3.0F, 6.0F),
            PartPose.offset(0.0F, 0.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "crane",
            CubeListBuilder.create()
                .texOffs(24, 16)
                .addBox(-1.0F, -9.0F, -1.0F, 2.0F, 9.0F, 2.0F)
                .texOffs(32, 16)
                .addBox(-1.0F, -10.0F, -8.0F, 2.0F, 2.0F, 9.0F)
                .texOffs(42, 29)
                .addBox(-1.0F, -8.0F, -8.0F, 2.0F, 3.0F, 2.0F),
            PartPose.offset(3.0F, 1.0F, 5.0F)
        );
        root.addOrReplaceChild(
            "right_arm",
            CubeListBuilder.create()
                .texOffs(104, 0)
                .addBox(-3.0F, -2.0F, -2.0F, 4.0F, 10.0F, 4.0F)
                .texOffs(54, 16)
                .addBox(-2.0F, 8.0F, -3.0F, 2.0F, 5.0F, 5.0F),
            PartPose.offset(-5.0F, 2.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "left_arm",
            CubeListBuilder.create()
                .texOffs(56, 0)
                .addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F)
                .texOffs(100, 16)
                .addBox(-1.0F, 6.0F, -3.0F, 4.0F, 3.0F, 6.0F),
            PartPose.offset(5.0F, 2.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "right_leg",
            CubeListBuilder.create()
                .texOffs(72, 0)
                .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F),
            PartPose.offset(-2.0F, 12.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "left_leg",
            CubeListBuilder.create()
                .texOffs(88, 0)
                .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F),
            PartPose.offset(2.0F, 12.0F, 0.0F)
        );
        return LayerDefinition.create(mesh, 128, 64);
    }

    public static LayerDefinition scout() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild(
            "body",
            CubeListBuilder.create()
                .texOffs(0, 0)
                .addBox(-4.0F, -3.0F, -4.0F, 8.0F, 6.0F, 8.0F)
                .texOffs(0, 14)
                .addBox(-3.0F, -4.0F, -3.0F, 6.0F, 1.0F, 6.0F)
                .texOffs(24, 14)
                .addBox(-2.0F, 3.0F, -2.0F, 4.0F, 2.0F, 4.0F)
                .texOffs(40, 14)
                .addBox(-1.0F, -7.0F, 2.0F, 2.0F, 4.0F, 1.0F),
            PartPose.offset(0.0F, 18.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "fin_r",
            CubeListBuilder.create()
                .texOffs(72, 0)
                .addBox(-6.0F, -1.0F, -3.0F, 6.0F, 2.0F, 6.0F)
                .texOffs(32, 0)
                .addBox(-7.0F, -3.0F, -2.0F, 1.0F, 6.0F, 4.0F),
            PartPose.offset(-4.0F, 18.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "fin_l",
            CubeListBuilder.create()
                .texOffs(96, 0)
                .addBox(0.0F, -1.0F, -3.0F, 6.0F, 2.0F, 6.0F)
                .texOffs(42, 0)
                .addBox(6.0F, -3.0F, -2.0F, 1.0F, 6.0F, 4.0F),
            PartPose.offset(4.0F, 18.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "cargo",
            CubeListBuilder.create()
                .texOffs(52, 0)
                .addBox(-3.0F, 0.0F, -2.0F, 6.0F, 5.0F, 4.0F),
            PartPose.offset(0.0F, 24.0F, 0.0F)
        );
        return LayerDefinition.create(mesh, 128, 64);
    }

    public static LayerDefinition turret() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild(
            "base",
            CubeListBuilder.create()
                .texOffs(40, 0)
                .addBox(-6.0F, -3.0F, -6.0F, 12.0F, 3.0F, 12.0F)
                .texOffs(88, 0)
                .addBox(-3.0F, -10.0F, -3.0F, 6.0F, 7.0F, 6.0F)
                .texOffs(84, 18)
                .addBox(-7.0F, -5.0F, -2.0F, 2.0F, 5.0F, 4.0F)
                .texOffs(96, 18)
                .addBox(5.0F, -5.0F, -2.0F, 2.0F, 5.0F, 4.0F),
            PartPose.offset(0.0F, 24.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "head",
            CubeListBuilder.create()
                .texOffs(0, 0)
                .addBox(-5.0F, -5.0F, -5.0F, 10.0F, 8.0F, 10.0F)
                .texOffs(48, 18)
                .addBox(-8.0F, -3.0F, -3.0F, 3.0F, 5.0F, 6.0F)
                .texOffs(66, 18)
                .addBox(5.0F, -3.0F, -3.0F, 3.0F, 5.0F, 6.0F)
                .texOffs(0, 18)
                .addBox(-8.0F, -2.0F, -13.0F, 2.0F, 2.0F, 10.0F)
                .texOffs(24, 18)
                .addBox(6.0F, -2.0F, -13.0F, 2.0F, 2.0F, 10.0F)
                .texOffs(108, 18)
                .addBox(-2.0F, -7.0F, 0.0F, 4.0F, 2.0F, 4.0F),
            PartPose.offset(0.0F, 11.0F, 0.0F)
        );
        return LayerDefinition.create(mesh, 128, 64);
    }

    public static LayerDefinition smelter() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild(
            "head",
            CubeListBuilder.create()
                .texOffs(0, 33)
                .addBox(-3.0F, -5.0F, -4.0F, 6.0F, 6.0F, 6.0F)
                .texOffs(0, 45)
                .addBox(-4.0F, -6.0F, -5.0F, 8.0F, 2.0F, 8.0F),
            PartPose.offset(0.0F, 0.0F, -2.0F)
        );
        root.addOrReplaceChild(
            "body",
            CubeListBuilder.create()
                .texOffs(0, 0)
                .addBox(-7.0F, -2.0F, -4.0F, 14.0F, 9.0F, 9.0F)
                .texOffs(72, 33)
                .addBox(-5.0F, 7.0F, -3.0F, 10.0F, 5.0F, 6.0F)
                .texOffs(90, 0)
                .addBox(-6.0F, -4.0F, 5.0F, 12.0F, 11.0F, 6.0F)
                .texOffs(24, 33)
                .addBox(-5.0F, -13.0F, 6.0F, 3.0F, 9.0F, 3.0F)
                .texOffs(36, 33)
                .addBox(2.0F, -13.0F, 6.0F, 3.0F, 9.0F, 3.0F),
            PartPose.offset(0.0F, 0.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "right_arm",
            CubeListBuilder.create()
                .texOffs(30, 18)
                .addBox(-5.0F, -4.0F, -4.0F, 6.0F, 6.0F, 8.0F)
                .texOffs(32, 45)
                .addBox(-4.0F, 2.0F, -2.0F, 4.0F, 6.0F, 4.0F)
                .texOffs(48, 33)
                .addBox(-5.0F, 7.0F, -3.0F, 6.0F, 6.0F, 6.0F),
            PartPose.offset(-7.0F, 1.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "left_arm",
            CubeListBuilder.create()
                .texOffs(58, 18)
                .addBox(-1.0F, -4.0F, -4.0F, 6.0F, 6.0F, 8.0F)
                .texOffs(104, 33)
                .addBox(0.0F, 2.0F, -2.0F, 4.0F, 7.0F, 4.0F)
                .texOffs(86, 18)
                .addBox(1.0F, 9.0F, -7.0F, 2.0F, 2.0F, 12.0F)
                .texOffs(0, 18)
                .addBox(-2.0F, 6.0F, -14.0F, 8.0F, 8.0F, 7.0F),
            PartPose.offset(7.0F, 1.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "right_leg",
            CubeListBuilder.create()
                .texOffs(46, 0)
                .addBox(-3.0F, 0.0F, -3.0F, 5.0F, 12.0F, 6.0F)
                .texOffs(48, 45)
                .addBox(-3.0F, 4.0F, -4.0F, 5.0F, 4.0F, 1.0F),
            PartPose.offset(-3.0F, 12.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "left_leg",
            CubeListBuilder.create()
                .texOffs(68, 0)
                .addBox(-2.0F, 0.0F, -3.0F, 5.0F, 12.0F, 6.0F)
                .texOffs(60, 45)
                .addBox(-2.0F, 4.0F, -4.0F, 5.0F, 4.0F, 1.0F),
            PartPose.offset(3.0F, 12.0F, 0.0F)
        );
        return LayerDefinition.create(mesh, 128, 64);
    }

    public static LayerDefinition flock() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild(
            "head",
            CubeListBuilder.create()
                .texOffs(72, 0)
                .addBox(-3.0F, -8.0F, -4.0F, 6.0F, 8.0F, 7.0F)
                .texOffs(118, 18)
                .addBox(-1.0F, -6.0F, -6.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(80, 18)
                .addBox(-1.0F, -12.0F, 0.0F, 2.0F, 5.0F, 3.0F)
                .texOffs(90, 18)
                .addBox(-4.0F, -11.0F, 0.0F, 1.0F, 6.0F, 2.0F)
                .texOffs(96, 18)
                .addBox(3.0F, -11.0F, 0.0F, 1.0F, 6.0F, 2.0F),
            PartPose.offset(0.0F, 0.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "body",
            CubeListBuilder.create()
                .texOffs(16, 18)
                .addBox(-4.0F, 0.0F, -2.0F, 8.0F, 7.0F, 4.0F)
                .texOffs(60, 18)
                .addBox(-3.0F, 7.0F, -2.0F, 6.0F, 5.0F, 4.0F)
                .texOffs(114, 0)
                .addBox(-2.0F, 0.0F, 2.0F, 4.0F, 9.0F, 3.0F),
            PartPose.offset(0.0F, 0.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "wing_r",
            CubeListBuilder.create()
                .texOffs(0, 30)
                .addBox(-9.0F, -3.0F, 0.0F, 9.0F, 3.0F, 1.0F)
                .texOffs(20, 30)
                .addBox(-17.0F, -5.0F, 0.0F, 8.0F, 3.0F, 1.0F)
                .texOffs(0, 18)
                .addBox(-9.0F, 0.0F, 0.0F, 3.0F, 11.0F, 1.0F)
                .texOffs(98, 0)
                .addBox(-13.0F, -2.0F, 0.0F, 3.0F, 14.0F, 1.0F)
                .texOffs(0, 0)
                .addBox(-17.0F, -2.0F, 0.0F, 3.0F, 17.0F, 1.0F),
            PartPose.offset(-2.0F, 2.0F, 4.0F)
        );
        root.addOrReplaceChild(
            "wing_l",
            CubeListBuilder.create()
                .texOffs(38, 30)
                .addBox(0.0F, -3.0F, 0.0F, 9.0F, 3.0F, 1.0F)
                .texOffs(58, 30)
                .addBox(9.0F, -5.0F, 0.0F, 8.0F, 3.0F, 1.0F)
                .texOffs(8, 18)
                .addBox(6.0F, 0.0F, 0.0F, 3.0F, 11.0F, 1.0F)
                .texOffs(106, 0)
                .addBox(10.0F, -2.0F, 0.0F, 3.0F, 14.0F, 1.0F)
                .texOffs(8, 0)
                .addBox(14.0F, -2.0F, 0.0F, 3.0F, 17.0F, 1.0F),
            PartPose.offset(2.0F, 2.0F, 4.0F)
        );
        root.addOrReplaceChild(
            "right_arm",
            CubeListBuilder.create()
                .texOffs(16, 0)
                .addBox(-2.0F, -2.0F, -2.0F, 3.0F, 12.0F, 4.0F)
                .texOffs(40, 18)
                .addBox(-3.0F, 4.0F, -2.0F, 1.0F, 7.0F, 4.0F),
            PartPose.offset(-5.0F, 2.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "left_arm",
            CubeListBuilder.create()
                .texOffs(30, 0)
                .addBox(-1.0F, -2.0F, -2.0F, 3.0F, 12.0F, 4.0F)
                .texOffs(50, 18)
                .addBox(2.0F, 4.0F, -2.0F, 1.0F, 7.0F, 4.0F),
            PartPose.offset(5.0F, 2.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "right_leg",
            CubeListBuilder.create()
                .texOffs(44, 0)
                .addBox(-2.0F, 0.0F, -2.0F, 3.0F, 12.0F, 4.0F)
                .texOffs(102, 18)
                .addBox(-2.0F, 6.0F, 2.0F, 3.0F, 5.0F, 1.0F),
            PartPose.offset(-2.0F, 12.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "left_leg",
            CubeListBuilder.create()
                .texOffs(58, 0)
                .addBox(-1.0F, 0.0F, -2.0F, 3.0F, 12.0F, 4.0F)
                .texOffs(110, 18)
                .addBox(-1.0F, 6.0F, 2.0F, 3.0F, 5.0F, 1.0F),
            PartPose.offset(2.0F, 12.0F, 0.0F)
        );
        return LayerDefinition.create(mesh, 128, 64);
    }

    public static LayerDefinition auditor() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild(
            "head",
            CubeListBuilder.create()
                .texOffs(68, 0)
                .addBox(-4.0F, -9.0F, -4.0F, 8.0F, 9.0F, 7.0F)
                .texOffs(14, 33)
                .addBox(-5.0F, -10.0F, -1.0F, 10.0F, 3.0F, 5.0F),
            PartPose.offset(0.0F, 0.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "body",
            CubeListBuilder.create()
                .texOffs(98, 0)
                .addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F)
                .texOffs(32, 17)
                .addBox(-5.0F, -1.0F, -3.0F, 4.0F, 9.0F, 6.0F)
                .texOffs(52, 17)
                .addBox(1.0F, -1.0F, -3.0F, 4.0F, 9.0F, 6.0F)
                .texOffs(44, 33)
                .addBox(-1.0F, 2.0F, -3.0F, 2.0F, 7.0F, 1.0F)
                .texOffs(94, 33)
                .addBox(-6.0F, -2.0F, -2.0F, 12.0F, 2.0F, 5.0F),
            PartPose.offset(0.0F, 0.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "skirt",
            CubeListBuilder.create()
                .texOffs(0, 0)
                .addBox(-5.0F, 0.0F, -3.0F, 3.0F, 11.0F, 6.0F)
                .texOffs(18, 0)
                .addBox(2.0F, 0.0F, -3.0F, 3.0F, 11.0F, 6.0F)
                .texOffs(72, 17)
                .addBox(-2.0F, 0.0F, 2.0F, 4.0F, 12.0F, 1.0F),
            PartPose.offset(0.0F, 11.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "right_arm",
            CubeListBuilder.create()
                .texOffs(36, 0)
                .addBox(-3.0F, -2.0F, -2.0F, 4.0F, 13.0F, 4.0F)
                .texOffs(50, 33)
                .addBox(-4.0F, 6.0F, -3.0F, 5.0F, 2.0F, 6.0F),
            PartPose.offset(-5.0F, 2.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "left_arm",
            CubeListBuilder.create()
                .texOffs(52, 0)
                .addBox(-1.0F, -2.0F, -2.0F, 4.0F, 13.0F, 4.0F)
                .texOffs(72, 33)
                .addBox(-1.0F, 6.0F, -3.0F, 5.0F, 2.0F, 6.0F),
            PartPose.offset(5.0F, 2.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "right_leg",
            CubeListBuilder.create()
                .texOffs(0, 17)
                .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F),
            PartPose.offset(-2.0F, 12.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "left_leg",
            CubeListBuilder.create()
                .texOffs(16, 17)
                .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F),
            PartPose.offset(2.0F, 12.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "seal0",
            CubeListBuilder.create()
                .texOffs(82, 17)
                .addBox(-3.0F, -4.0F, -16.0F, 6.0F, 8.0F, 1.0F),
            PartPose.offset(0.0F, 4.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "seal1",
            CubeListBuilder.create()
                .texOffs(96, 17)
                .addBox(-3.0F, -4.0F, -16.0F, 6.0F, 8.0F, 1.0F),
            PartPose.offset(0.0F, 4.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "seal2",
            CubeListBuilder.create()
                .texOffs(110, 17)
                .addBox(-3.0F, -4.0F, -16.0F, 6.0F, 8.0F, 1.0F),
            PartPose.offset(0.0F, 4.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "seal3",
            CubeListBuilder.create()
                .texOffs(0, 33)
                .addBox(-3.0F, -4.0F, -16.0F, 6.0F, 8.0F, 1.0F),
            PartPose.offset(0.0F, 4.0F, 0.0F)
        );
        return LayerDefinition.create(mesh, 128, 64);
    }
}
