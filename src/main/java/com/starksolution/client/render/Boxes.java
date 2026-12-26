package com.starksolution.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Plain textured boxes for machines whose parts change length. Every face shows the same piece of the texture. */
public final class Boxes {
    /** Part of a texture, from 0 to 1. */
    public record Skin(float u0, float v0, float u1, float v1, int rgb) {
        public Skin(float u0, float v0, float u1, float v1) {
            this(u0, v0, u1, v1, 0xFFFFFF);
        }

        public Skin tint(int rgb) {
            return new Skin(this.u0, this.v0, this.u1, this.v1, rgb);
        }
    }

    private Boxes() {
    }

    public static void box(PoseStack pose, VertexConsumer buffer, float x0, float y0, float z0, float x1, float y1, float z1, Skin skin, int light) {
        quad(pose, buffer, skin, light, 0, 0, -1, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0);
        quad(pose, buffer, skin, light, 0, 0, 1, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1);
        quad(pose, buffer, skin, light, -1, 0, 0, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1);
        quad(pose, buffer, skin, light, 1, 0, 0, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0);
        quad(pose, buffer, skin, light, 0, 1, 0, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
        quad(pose, buffer, skin, light, 0, -1, 0, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1);
    }

    /** A bar of the given half width between two points. */
    public static void bar(PoseStack pose, VertexConsumer buffer, Vec3 from, Vec3 to, float half, Skin skin, int light) {
        Vec3 way = to.subtract(from);
        float length = (float)way.length();
        if (length > 1.0E-4F) {
            pose.pushPose();
            pose.translate(from.x, from.y, from.z);
            pose.mulPose(new Quaternionf().rotationTo(new Vector3f(0.0F, 1.0F, 0.0F), way.normalize().toVector3f()));
            box(pose, buffer, -half, 0.0F, -half, half, length, half, skin, light);
            pose.popPose();
        }
    }

    public static void cube(PoseStack pose, VertexConsumer buffer, Vec3 at, float half, Skin skin, int light) {
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        box(pose, buffer, -half, -half, -half, half, half, half, skin, light);
        pose.popPose();
    }

    public static void quad(
        PoseStack pose, VertexConsumer buffer, Skin skin, int light, float nx, float ny, float nz,
        float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz
    ) {
        vertex(pose, buffer, ax, ay, az, skin.u0, skin.v0, skin.rgb, light, nx, ny, nz);
        vertex(pose, buffer, bx, by, bz, skin.u0, skin.v1, skin.rgb, light, nx, ny, nz);
        vertex(pose, buffer, cx, cy, cz, skin.u1, skin.v1, skin.rgb, light, nx, ny, nz);
        vertex(pose, buffer, dx, dy, dz, skin.u1, skin.v0, skin.rgb, light, nx, ny, nz);
    }

    private static void vertex(PoseStack pose, VertexConsumer buffer, float x, float y, float z, float u, float v, int rgb, int light, float nx, float ny, float nz) {
        buffer.vertex(pose.last().pose(), x, y, z).color(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, 255).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
            .normal(pose.last().normal(), nx, ny, nz).endVertex();
    }
}
