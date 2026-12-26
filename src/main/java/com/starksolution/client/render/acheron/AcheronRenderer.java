package com.starksolution.client.render.acheron;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.starksolution.StarkSolution;
import com.starksolution.acheron.AcheronKind;
import com.starksolution.acheron.AcheronMob;
import com.starksolution.acheron.AcheronBoss;
import com.starksolution.acheron.AcheronScout;
import com.starksolution.acheron.AcheronSniper;
import com.starksolution.client.hud.TroopMarks;
import java.util.function.Supplier;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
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
    private final ResourceLocation[] ranks = new ResourceLocation[2];

    public AcheronRenderer(Context context, AcheronKind kind) {
        super(context, new AcheronModel<>(context.bakeLayer(layer(kind)), kind), 0.45F * kind.scale());
        this.kind = kind;
        this.texture = StarkSolution.id("textures/entity/acheron/" + kind.id() + ".png");
        for (int i = 0; i < 2; i++) {
            this.ranks[i] = StarkSolution.id("textures/entity/acheron/" + kind.id() + "_" + (i + 1) + ".png");
        }

        RenderType glow = RenderType.eyes(StarkSolution.id("textures/entity/acheron/" + kind.id() + "_glow.png"));
        this.addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return glow;
            }
        });
    }

    private static ModelLayerLocation layer(AcheronKind kind) {
        return new ModelLayerLocation(StarkSolution.id("acheron_" + kind.id()), "main");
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
                case SHIELD -> AcheronLayers::shield;
                case SNIPER -> AcheronLayers::sniper;
                case RAIDER -> AcheronLayers::raider;
                case MORTAR -> AcheronLayers::mortar;
                case HOUND -> AcheronLayers::hound;
                case JAMMER -> AcheronLayers::jammer;
                case CAPTAIN -> AcheronLayers::captain;
                case CASTELLAN -> AcheronLayers::castellan;
            };
            event.registerLayerDefinition(layer(kind), body);
        }
    }

    @Override
    public void render(T mob, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(mob, yaw, partialTick, pose, buffers, light);
        if (this.kind.softBack() && mob.isAlive() && TroopMarks.marked(mob)) {
            this.weakPoint(mob, partialTick, pose, buffers.getBuffer(RenderType.lightning()));
        }

        if (mob instanceof AcheronScout scout && scout.lit() && scout.isAlive()) {
            pose.pushPose();
            pose.translate(0.0F, scout.getEyeHeight(), 0.0F);
            beam(pose, buffers.getBuffer(RenderType.lightning()), scout.getViewVector(partialTick), scout.alerted() ? ALARMED : AcheronMob.VIOLET);
            pose.popPose();
        } else if (mob instanceof AcheronSniper sniper && sniper.aiming() && sniper.isAlive()) {
            Vec3 at = sniper.getPosition(partialTick);
            Vec3 from = new Vec3(0.0, sniper.getBbHeight() * 0.7, 0.0);
            ray(pose, buffers.getBuffer(RenderType.lightning()), from, new Vec3(sniper.line()).subtract(at));
        }
    }

    /** A small light that turns behind its back. */
    private void weakPoint(T mob, float partialTick, PoseStack pose, VertexConsumer buffer) {
        float scale = this.kind.scale();
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - net.minecraft.util.Mth.rotLerp(partialTick, mob.yBodyRotO, mob.yBodyRot)));
        pose.translate(0.0F, 1.15F * scale, 0.62F * scale);
        pose.mulPose(Axis.YP.rotationDegrees((mob.tickCount + partialTick) * 6.0F));
        Matrix4f matrix = pose.last().pose();
        float size = 0.13F + 0.02F * net.minecraft.util.Mth.sin((mob.tickCount + partialTick) * 0.3F);
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 2.0 * i;
            double b = a + Math.PI / 2.0;
            for (int up = -1; up <= 1; up += 2) {
                float ax = (float)Math.cos(up > 0 ? a : b) * size;
                float az = (float)Math.sin(up > 0 ? a : b) * size;
                float bx = (float)Math.cos(up > 0 ? b : a) * size;
                float bz = (float)Math.sin(up > 0 ? b : a) * size;
                for (float[] at : new float[][]{{ax, 0.0F, az}, {0.0F, up * size * 1.6F, 0.0F}, {0.0F, up * size * 1.6F, 0.0F}, {bx, 0.0F, bz}}) {
                    buffer.vertex(matrix, at[0], at[1], at[2]).color(255, 190, 40, 230).endVertex();
                }
            }
        }

        pose.popPose();
    }

    @Override
    public boolean shouldRender(T mob, Frustum frustum, double x, double y, double z) {
        // Whoever is in the line has to see it, wherever they look.
        return super.shouldRender(mob, frustum, x, y, z) || mob instanceof AcheronSniper sniper && sniper.aiming();
    }

    private static void ray(PoseStack pose, VertexConsumer buffer, Vec3 from, Vec3 to) {
        Matrix4f matrix = pose.last().pose();
        Vec3 way = to.subtract(from).normalize();
        Vec3 right = (Math.abs(way.y) > 0.99 ? new Vec3(1.0, 0.0, 0.0) : way.cross(new Vec3(0.0, 1.0, 0.0))).normalize().scale(0.025);
        Vec3 up = right.cross(way).normalize().scale(0.025);
        for (Vec3 side : new Vec3[]{right, up}) {
            for (int face = -1; face <= 1; face += 2) {
                Vec3 a = side.scale(face);
                for (Vec3 at : new Vec3[]{from.subtract(a), from.add(a), to.add(a), to.subtract(a)}) {
                    buffer.vertex(matrix, (float)at.x, (float)at.y, (float)at.z).color(255, 40, 30, 200).endVertex();
                }
            }
        }
    }

    @Override
    protected float getFlipDegrees(T mob) {
        return mob instanceof AcheronBoss ? 0.0F : super.getFlipDegrees(mob);
    }

    /** Every boss has its own end: one melts, one spins down, one fades like paper, one falls on its face. */
    @Override
    protected void setupRotations(T mob, PoseStack pose, float age, float yaw, float partialTick) {
        super.setupRotations(mob, pose, age, yaw, partialTick);
        if (mob.deathTime > 0 && mob instanceof AcheronBoss) {
            float t = Math.min(1.0F, (mob.deathTime + partialTick) / AcheronBoss.DYING);
            switch (this.kind) {
                case SMELTER -> pose.scale(1.0F + 0.5F * t, 1.0F - 0.85F * t, 1.0F + 0.5F * t);
                case FLOCK -> pose.mulPose(Axis.YP.rotationDegrees(t * t * 1080.0F));
                case AUDITOR -> pose.scale(1.0F - 0.95F * t * t, 1.0F, 1.0F - 0.95F * t * t);
                default -> pose.mulPose(Axis.XP.rotationDegrees(-90.0F * Math.min(1.0F, t * t * 2.5F)));
            }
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
        return mob.rank() == 0 ? this.texture : this.ranks[Math.min(2, mob.rank()) - 1];
    }
}
