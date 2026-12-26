package com.starksolution.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starksolution.client.render.Boxes.Skin;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Loose nanites, as small pale cubes that float around a weapon while it grows and settle into it. In model units. */
final class NanoCubes {
    private static final Skin FACE = new Skin(0.5F, 0.5F, 1.0F, 1.0F);
    private static final int[] SHADES = {0xF4F8FB, 0xD3D9DF, 0xAEB6BF, 0xB6D6F2, 0xF4F8FB};
    /** How far ahead of the front the first ones fly. */
    private static final float REACH = 4.5F;

    private NanoCubes() {
    }

    static VertexConsumer buffer(MultiBufferSource buffers) {
        return buffers.getBuffer(RenderType.entityCutoutNoCull(NanoShapesLayer.PLATE));
    }

    /** Around a square column that grows down the arm from one height to the other; share: how much of it is there. */
    static void column(PoseStack pose, MultiBufferSource buffers, int light, float x, float half, float from, float to, float share, float now, int seed) {
        VertexConsumer buffer = buffer(buffers);
        for (int i = 0; i < 22; i++) {
            float ahead = random(seed, i, 0) * REACH - 1.0F;
            float y = Mth.lerp(share, from, to) + ahead;
            if (y > from - 0.5F && y < to + 1.5F) {
                float along = (random(seed, i, 1) * 2.0F - 1.0F) * half;
                float out = half + 0.3F + loose(ahead) * (0.6F + 1.6F * random(seed, i, 2));
                boolean across = (i & 1) == 0;
                float side = (i & 2) == 0 ? 1.0F : -1.0F;
                cube(pose, buffer, light, new Vec3(x + (across ? along : side * out), y, across ? side * out : along), ahead, now, seed, i);
            }
        }
    }

    /** Around the rim of a disc that widens at one height. */
    static void disc(PoseStack pose, MultiBufferSource buffers, int light, float x, float y, float radius, float share, float now, int seed) {
        VertexConsumer buffer = buffer(buffers);
        for (int i = 0; i < 22; i++) {
            float ahead = random(seed, i, 0) * REACH - 1.0F;
            float far = share * radius + ahead;
            float angle = random(seed, i, 1) * Mth.TWO_PI;
            if (far > 0.0F && far < radius + 1.5F) {
                cube(pose, buffer, light, new Vec3(x + Mth.cos(angle) * far, y + (random(seed, i, 2) - 0.5F) * 3.0F * loose(ahead), Mth.sin(angle) * far), ahead, now, seed, i);
            }
        }
    }

    static void cube(PoseStack pose, VertexConsumer buffer, int light, Vec3 at, float ahead, float now, int seed, int i) {
        float drift = loose(ahead) * 0.35F;
        float phase = now * 0.35F + i * 1.7F;
        float half = (0.32F + 0.26F * random(seed, i, 3)) * (1.0F - 0.45F * loose(ahead));
        Vec3 place = at.add(Mth.sin(phase) * drift, Mth.cos(phase * 0.8F) * drift, Mth.sin(phase * 1.3F) * drift);
        Boxes.cube(pose, buffer, place, half, FACE.tint(SHADES[(int)(random(seed, i, 4) * SHADES.length)]), light);
    }

    private static float loose(float ahead) {
        return Mth.clamp((ahead + 1.0F) / REACH, 0.0F, 1.0F);
    }

    /** Always the same for the same cube, from 0 to 1, 1 left out. */
    static float random(int seed, int i, int what) {
        int n = seed * 73856093 ^ i * 19349663 ^ what * 83492791;
        n = (n ^ n >>> 13) * 1274126177;
        return ((n ^ n >>> 16) & 0xFFFF) / 65536.0F;
    }
}
