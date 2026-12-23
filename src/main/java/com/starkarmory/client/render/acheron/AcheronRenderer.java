package com.starkarmory.client.render.acheron;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starkarmory.StarkArmory;
import com.starkarmory.acheron.AcheronKind;
import com.starkarmory.acheron.AcheronMob;
import java.util.function.Supplier;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.EntityRenderersEvent.RegisterLayerDefinitions;

public class AcheronRenderer<T extends AcheronMob> extends MobRenderer<T, AcheronModel<T>> {
    private final AcheronKind kind;
    private final ResourceLocation texture;

    public AcheronRenderer(Context context, AcheronKind kind) {
        super(context, new AcheronModel<>(context.bakeLayer(layer(kind)), kind), 0.45F * kind.scale());
        this.kind = kind;
        this.texture = StarkArmory.id("textures/entity/acheron/" + kind.id() + ".png");
        RenderType glow = RenderType.eyes(StarkArmory.id("textures/entity/acheron/" + kind.id() + "_glow.png"));
        this.addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return glow;
            }
        });
    }

    private static ModelLayerLocation layer(AcheronKind kind) {
        return new ModelLayerLocation(StarkArmory.id("acheron_" + kind.id()), "main");
    }

    public static void registerLayers(RegisterLayerDefinitions event) {
        for (AcheronKind kind : AcheronKind.values()) {
            Supplier<LayerDefinition> body = switch (kind) {
                case SOLDIER -> AcheronLayers::soldier;
                case TECHNICIAN -> AcheronLayers::technician;
                case SCOUT -> AcheronLayers::scout;
                case TURRET -> AcheronLayers::turret;
                case SMELTER -> AcheronLayers::smelter;
                case FLOCK -> AcheronLayers::flock;
                case AUDITOR -> AcheronLayers::auditor;
            };
            event.registerLayerDefinition(layer(kind), body);
        }
    }

    @Override
    protected void scale(T mob, PoseStack pose, float partialTick) {
        pose.scale(this.kind.scale(), this.kind.scale(), this.kind.scale());
    }

    @Override
    public ResourceLocation getTextureLocation(T mob) {
        return this.texture;
    }
}
