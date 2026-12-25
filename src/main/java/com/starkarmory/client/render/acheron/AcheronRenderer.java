package com.starkarmory.client.render.acheron;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starkarmory.StarkArmory;
import com.starkarmory.acheron.AcheronKind;
import com.starkarmory.acheron.AcheronMob;
import com.starkarmory.acheron.AcheronScout;
import java.util.function.Supplier;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.EntityRenderersEvent.RegisterLayerDefinitions;
import org.joml.Matrix4f;

public class AcheronRenderer<T extends AcheronMob> extends MobRenderer<T, AcheronModel<T>> {
    private static final int ALARMED = 0xFF3020;
    private static final double BEAM = 9.0;
    private static final int SIDES = 16;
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
    public void render(T mob, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(mob, yaw, partialTick, pose, buffers, light);
        if (mob instanceof AcheronScout scout && scout.lit() && scout.isAlive()) {
            pose.pushPose();
            pose.translate(0.0F, scout.getEyeHeight(), 0.0F);
            beam(pose, buffers.getBuffer(RenderType.lightning()), scout.getViewVector(partialTick), scout.alerted() ? ALARMED : AcheronMob.VIOLET);
            pose.popPose();
        }
    }

    /** What the drone sees, as a cone of light that fades with the distance. */
    private static void beam(PoseStack pose, VertexConsumer buffer, Vec3 way, int color) {
        Vec3 right = (Math.abs(way.y) > 0.99 ? new Vec3(1.0, 0.0, 0.0) : way.cross(new Vec3(0.0, 1.0, 0.0))).normalize();
        Vec3 up = right.cross(way).normalize();
        double wide = BEAM * Math.tan(Math.acos(AcheronScout.SPREAD));
        Matrix4f matrix = pose.last().pose();
        int red = color >> 16 & 0xFF;
        int green = color >> 8 & 0xFF;
        int blue = color & 0xFF;
        for (int i = 0; i < SIDES; i++) {
            Vec3 a = rim(way, right, up, wide, i);
            Vec3 b = rim(way, right, up, wide, i + 1);
            // Only from outside: whoever stands in it must not see the whole world tinted.
            buffer.vertex(matrix, 0.0F, 0.0F, 0.0F).color(red, green, blue, 60).endVertex();
            buffer.vertex(matrix, 0.0F, 0.0F, 0.0F).color(red, green, blue, 60).endVertex();
            buffer.vertex(matrix, (float)a.x, (float)a.y, (float)a.z).color(red, green, blue, 0).endVertex();
            buffer.vertex(matrix, (float)b.x, (float)b.y, (float)b.z).color(red, green, blue, 0).endVertex();
        }
    }

    private static Vec3 rim(Vec3 way, Vec3 right, Vec3 up, double wide, int i) {
        double turn = Math.PI * 2.0 * i / SIDES;
        return way.scale(BEAM).add(right.scale(Math.cos(turn) * wide)).add(up.scale(Math.sin(turn) * wide));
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
