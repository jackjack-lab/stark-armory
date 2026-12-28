package com.starksolution.client.render.block;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starksolution.block.entity.AcheronEngineBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/** The jet under an engine: a white cone in a violet one, never quite still, to be seen from the ground. */
public class AcheronEngineRenderer implements BlockEntityRenderer<AcheronEngineBlockEntity> {
    private static final int SIDES = 12;
    private static final int RINGS = 5;
    /** For the packs that draw added light solid: the flames in sight, drawn with the particles instead. */
    private static final java.util.Map<net.minecraft.core.BlockPos, Flame> SEEN = new java.util.HashMap<>();

    private record Flame(net.minecraft.world.phys.Vec3 nozzle, float wide, float length, long seen) {
    }

    public static final com.starksolution.client.fx.GlowParticle.Painter PAINTER = new com.starksolution.client.fx.GlowParticle.Painter() {
        @Override
        public boolean active(net.minecraft.client.multiplayer.ClientLevel level) {
            SEEN.values().removeIf(flame -> Math.abs(level.getGameTime() - flame.seen) > 2L);
            return !SEEN.isEmpty();
        }

        @Override
        public void paint(com.starksolution.client.fx.GlowParticle.Sink sink, float partialTick) {
            for (Flame flame : SEEN.values()) {
                net.minecraft.world.phys.Vec3 down = new net.minecraft.world.phys.Vec3(0.0, -1.0, 0.0);
                sink.flame(flame.nozzle, flame.nozzle.add(down.scale(flame.length)), flame.wide * 3.3F, 0x7A3CFF, 0.55F);
                sink.flame(flame.nozzle, flame.nozzle.add(down.scale(flame.length * 0.8F)), flame.wide * 2.4F, 0xB070FF, 0.8F);
                sink.flame(flame.nozzle, flame.nozzle.add(down.scale(flame.length * 0.5F)), flame.wide * 1.3F, 0xFFFFFF, 1.0F);
            }
        }
    };

    public AcheronEngineRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(AcheronEngineBlockEntity engine, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (engine.length() == 0 || engine.getLevel() == null) {
            return;
        }

        float time = (engine.getLevel().getGameTime() % 24000L + partialTick) * 0.9F + (engine.getBlockPos().getX() + engine.getBlockPos().getZ()) * 1.7F;
        float beat = 1.0F + 0.05F * Mth.sin(time) + 0.03F * Mth.sin(time * 2.7F);
        float wide = engine.width() * 0.42F;
        if (com.starksolution.client.fx.Fx.glowDrawnSolid()) {
            net.minecraft.core.BlockPos at = engine.getBlockPos();
            SEEN.put(at, new Flame(new net.minecraft.world.phys.Vec3(at.getX() + 0.5, at.getY(), at.getZ() + 0.5), wide, engine.length() * beat, engine.getLevel().getGameTime()));
            return;
        }

        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        VertexConsumer buffer = buffers.getBuffer(RenderType.lightning());
        Matrix4f matrix = pose.last().pose();
        cone(matrix, buffer, wide * 1.15F, engine.length() * beat, 0x7A3CFF, 70);
        cone(matrix, buffer, wide * 0.85F, engine.length() * 0.8F * beat, 0xB070FF, 110);
        cone(matrix, buffer, wide * 0.5F, engine.length() * 0.5F * beat, 0xFFFFFF, 200);
        pose.popPose();
    }

    /** Straight at first, then to a point, fading all the way. */
    private static void cone(Matrix4f matrix, VertexConsumer buffer, float radius, float length, int rgb, int alpha) {
        int red = rgb >> 16 & 0xFF;
        int green = rgb >> 8 & 0xFF;
        int blue = rgb & 0xFF;
        for (int ring = 0; ring < RINGS; ring++) {
            float a = (float)ring / RINGS;
            float b = (ring + 1.0F) / RINGS;
            float ra = radius * (1.0F - a * a);
            float rb = radius * (1.0F - b * b);
            int from = Math.round(alpha * (1.0F - a));
            int to = Math.round(alpha * (1.0F - b));
            for (int i = 0; i < SIDES; i++) {
                float s = Mth.TWO_PI * i / SIDES;
                float t = Mth.TWO_PI * (i + 1) / SIDES;
                // Both faces: from below one looks into it.
                corner(matrix, buffer, ra, s, -a * length, red, green, blue, from);
                corner(matrix, buffer, ra, t, -a * length, red, green, blue, from);
                corner(matrix, buffer, rb, t, -b * length, red, green, blue, to);
                corner(matrix, buffer, rb, s, -b * length, red, green, blue, to);
                corner(matrix, buffer, rb, s, -b * length, red, green, blue, to);
                corner(matrix, buffer, rb, t, -b * length, red, green, blue, to);
                corner(matrix, buffer, ra, t, -a * length, red, green, blue, from);
                corner(matrix, buffer, ra, s, -a * length, red, green, blue, from);
            }
        }
    }

    private static void corner(Matrix4f matrix, VertexConsumer buffer, float radius, float turn, float y, int red, int green, int blue, int alpha) {
        buffer.vertex(matrix, Mth.cos(turn) * radius, y, Mth.sin(turn) * radius).color(red, green, blue, alpha).endVertex();
    }

    @Override
    public boolean shouldRenderOffScreen(AcheronEngineBlockEntity engine) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 256;
    }
}
