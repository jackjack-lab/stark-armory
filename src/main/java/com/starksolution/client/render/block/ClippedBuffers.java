package com.starksolution.client.render.block;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Cuts off what is below one height and above another: every point beyond is moved back to the cut. */
public record ClippedBuffers(MultiBufferSource buffers, Vector3f up, float low, float high) implements MultiBufferSource {
    static ClippedBuffers of(MultiBufferSource buffers, PoseStack pose, double low, double high) {
        Matrix4f at = pose.last().pose();
        Vector3f up = at.transformDirection(new Vector3f(0.0F, 1.0F, 0.0F)).normalize();
        return new ClippedBuffers(buffers, up, up.dot(at.transformPosition(new Vector3f(0.0F, (float)low, 0.0F))), up.dot(at.transformPosition(new Vector3f(0.0F, (float)high, 0.0F))));
    }

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        return this.wrap(this.buffers.getBuffer(type));
    }

    public VertexConsumer wrap(VertexConsumer out) {
        return new Clipped(out, this);
    }

    private record Clipped(VertexConsumer out, ClippedBuffers cut) implements VertexConsumer {
        @Override
        public VertexConsumer vertex(double x, double y, double z) {
            Vector3f up = this.cut.up;
            double height = up.x * x + up.y * y + up.z * z;
            double by = Math.max(this.cut.low, Math.min(this.cut.high, height)) - height;
            this.out.vertex(x + up.x * by, y + up.y * by, z + up.z * by);
            return this;
        }

        @Override
        public VertexConsumer color(int red, int green, int blue, int alpha) {
            this.out.color(red, green, blue, alpha);
            return this;
        }

        @Override
        public VertexConsumer uv(float u, float v) {
            this.out.uv(u, v);
            return this;
        }

        @Override
        public VertexConsumer overlayCoords(int u, int v) {
            this.out.overlayCoords(u, v);
            return this;
        }

        @Override
        public VertexConsumer uv2(int u, int v) {
            this.out.uv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer normal(float x, float y, float z) {
            this.out.normal(x, y, z);
            return this;
        }

        @Override
        public void endVertex() {
            this.out.endVertex();
        }

        @Override
        public void defaultColor(int red, int green, int blue, int alpha) {
            this.out.defaultColor(red, green, blue, alpha);
        }

        @Override
        public void unsetDefaultColor() {
            this.out.unsetDefaultColor();
        }
    }
}
