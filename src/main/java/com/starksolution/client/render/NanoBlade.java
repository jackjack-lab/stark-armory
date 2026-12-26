package com.starksolution.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starksolution.client.render.Boxes.Skin;
import com.starksolution.suit.Palette;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The blade of the nanotech suits: a bow of plates across the fist with an edge of blue energy, in steps of half a pixel. Drawn in the space of the right arm. */
final class NanoBlade {
    private static final Skin SHELL = new Skin(0.0F, 0.0F, 0.5F, 0.5F);
    private static final Skin INNER = new Skin(0.5F, 0.0F, 1.0F, 0.5F);
    private static final Skin LIGHT = new Skin(0.625F, 0.625F, 0.875F, 0.875F);
    private static final Skin ENERGY = LIGHT.tint(0x46AEEB);
    private static final Skin EDGE = LIGHT.tint(0xD9F6FF);
    /** Slices of one unit; the long end is the one that points down when the arm is raised. */
    private static final int FIRST = -8;
    private static final int LAST = 13;
    private static final float MIDDLE = 2.5F;
    private static final float HALF = 11.0F;
    private static final float X = -1.0F;

    private NanoBlade() {
    }

    /** open: 0 nothing, 1 whole. */
    static void draw(PoseStack pose, MultiBufferSource buffers, int light, Palette palette, float open, float now) {
        VertexConsumer buffer = NanoCubes.buffer(buffers);
        Skin spine = SHELL.tint(palette.primary());
        Skin inlay = SHELL.tint(palette.secondary());
        pose.pushPose();
        pose.scale(1.0F / 16.0F, 1.0F / 16.0F, 1.0F / 16.0F);
        float grip = Math.min(1.0F, open * 4.0F);
        Boxes.box(pose, buffer, X - 1.3F, 9.6F, -1.8F, X + 1.3F, 9.6F + 1.6F * grip, 1.8F, INNER, light);
        for (int z = FIRST; z < LAST; z++) {
            float u = (z + 0.5F - MIDDLE) / HALF;
            float grown = Mth.clamp((open * 1.3F - Math.abs(u)) * 4.0F, 0.0F, 1.0F);
            float back = step(11.0F - 5.5F * u * u);
            if (grown <= 0.0F) {
                continue;
            }

            float bone = back + step(1.0F + 0.8F * (1.0F - Math.abs(u)));
            Boxes.box(pose, buffer, X - 0.6F, back, z, X + 0.6F, bone, z + 1.0F, spine, light);
            if (Math.floorMod(z, 4) != 3 && Math.abs(u) < 0.85F) {
                Boxes.box(pose, buffer, X - 0.7F, back + 0.5F, z, X + 0.7F, back + 1.0F, z + 1.0F, inlay, light);
            }

            float deep = step(4.5F * (float)Math.sqrt(Math.max(0.0F, 1.0F - u * u)) * grown);
            Boxes.box(pose, buffer, X - 0.25F, bone, z, X + 0.25F, bone + deep, z + 1.0F, ENERGY, LightTexture.FULL_BRIGHT);
            Boxes.box(pose, buffer, X - 0.3F, bone + deep, z, X + 0.3F, bone + deep + (grown < 1.0F ? 0.5F : 1.0F), z + 1.0F, EDGE, LightTexture.FULL_BRIGHT);
        }

        if (open < 1.0F) {
            for (int i = 0; i < 28; i++) {
                float ahead = NanoCubes.random(7, i, 0) * 4.0F - 1.0F;
                float u = ((i & 1) == 0 ? 1.0F : -1.0F) * (open * 1.3F + ahead / HALF);
                if (Math.abs(u) < 1.1F) {
                    Vec3 at = new Vec3(X + (NanoCubes.random(7, i, 1) - 0.5F) * 3.0F, 11.0F - 5.5F * u * u + NanoCubes.random(7, i, 2) * 6.0F, MIDDLE + u * HALF);
                    NanoCubes.cube(pose, buffer, light, at, ahead, now, 7, i);
                }
            }
        }

        pose.popPose();
    }

    private static float step(float size) {
        return Math.round(size * 2.0F) / 2.0F;
    }
}
