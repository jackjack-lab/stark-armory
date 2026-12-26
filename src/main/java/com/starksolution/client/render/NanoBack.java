package com.starksolution.client.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Set;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;

/** The back of an empty suit withdrawing scale by scale, from the spine outwards, until a pilot fits through. */
final class NanoBack {
    /** One model unit in blocks, like all vertex positions here. */
    private static final float UNIT = 1.0F / 16.0F;
    private static final float BEHIND = 0.4F * UNIT;
    private static final float REACH = 4.3F * UNIT;
    private static final float RIM = 0.9F * UNIT;
    private static final Set<String> CLOSED = Set.of("right_arm", "left_arm", "right_boot", "left_boot", "faceplate");

    private NanoBack() {
    }

    static boolean opens(GeoBone bone) {
        for (GeoBone b = bone; b != null; b = b.getParent()) {
            if (CLOSED.contains(b.getName())) {
                return false;
            }
        }

        return true;
    }

    /** False when the quad has nothing to do with the back and is drawn as usual. */
    static boolean draw(
        GeoQuad quad, Matrix4f pose, Vector3f normal, VertexConsumer buffer, int light, int overlay,
        float red, float green, float blue, float alpha, float opened, float size
    ) {
        GeoVertex[] v = quad.vertices();
        float behind = Math.max(Math.max(v[0].position().z(), v[1].position().z()), Math.max(v[2].position().z(), v[3].position().z()));
        if (behind <= BEHIND * size) {
            return false;
        }

        float edge = opened * (REACH + RIM * 2.0F) * size;
        int across = steps(v[0].position(), v[1].position(), size);
        int down = steps(v[1].position(), v[2].position(), size);
        for (int i = 0; i < across; i++) {
            for (int j = 0; j < down; j++) {
                float a0 = (float)i / across;
                float a1 = (float)(i + 1) / across;
                float b0 = (float)j / down;
                float b1 = (float)(j + 1) / down;
                Vector3f middle = at(v, (a0 + a1) / 2.0F, (b0 + b1) / 2.0F);
                boolean glows = false;
                if (middle.z() > BEHIND * size && Math.abs(middle.x()) < REACH * size) {
                    float left = Math.abs(middle.x()) + noise(middle, size) * RIM * size - edge;
                    if (left < 0.0F) {
                        continue;
                    }

                    glows = opened < 1.0F && left < RIM * size;
                }

                int lit = glows ? LightTexture.FULL_BRIGHT : light;
                corner(v, a0, b0, pose, normal, buffer, lit, overlay, red, green, blue, alpha);
                corner(v, a1, b0, pose, normal, buffer, lit, overlay, red, green, blue, alpha);
                corner(v, a1, b1, pose, normal, buffer, lit, overlay, red, green, blue, alpha);
                corner(v, a0, b1, pose, normal, buffer, lit, overlay, red, green, blue, alpha);
            }
        }

        return true;
    }

    private static int steps(Vector3f from, Vector3f to, float size) {
        return Mth.clamp(Math.round(from.distance(to) / (UNIT * size * 0.75F)), 1, 16);
    }

    /** Corners 0, 1, 2, 3 go around the quad. */
    private static Vector3f at(GeoVertex[] v, float a, float b) {
        Vector3f top = new Vector3f(v[0].position()).lerp(v[1].position(), a);
        return top.lerp(new Vector3f(v[3].position()).lerp(v[2].position(), a), b);
    }

    private static void corner(
        GeoVertex[] v, float a, float b, Matrix4f pose, Vector3f normal, VertexConsumer buffer, int light, int overlay,
        float red, float green, float blue, float alpha
    ) {
        Vector3f p = at(v, a, b);
        Vector4f out = pose.transform(new Vector4f(p.x(), p.y(), p.z(), 1.0F));
        float texU = Mth.lerp(b, Mth.lerp(a, v[0].texU(), v[1].texU()), Mth.lerp(a, v[3].texU(), v[2].texU()));
        float texV = Mth.lerp(b, Mth.lerp(a, v[0].texV(), v[1].texV()), Mth.lerp(a, v[3].texV(), v[2].texV()));
        buffer.vertex(out.x(), out.y(), out.z(), red, green, blue, alpha, texU, texV, overlay, light, normal.x(), normal.y(), normal.z());
    }

    /** From 0 to 1, the same for every layer drawn at that spot. */
    private static float noise(Vector3f p, float size) {
        int h = Math.round(p.x() / (UNIT * size)) * 73856093 ^ Math.round(p.y() / (UNIT * size)) * 19349663;
        h = (h ^ h >>> 13) * 1274126177;
        return (h >>> 16 & 255) / 255.0F;
    }
}
