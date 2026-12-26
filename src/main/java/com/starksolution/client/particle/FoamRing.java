package com.starksolution.client.particle;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A crest of foam lying on the water, widening until it is gone. Its edge is never a perfect circle. */
public final class FoamRing extends TextureSheetParticle {
    private static final int SIDES = 36;
    private static final double OVER = 0.03;
    private static final ParticleRenderType FLAT = new ParticleRenderType() {
        @Override
        public void begin(BufferBuilder buffer, TextureManager textures) {
            RenderSystem.depthMask(false);
            RenderSystem.disableCull();
            RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_PARTICLES);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
        }

        @Override
        public void end(Tesselator tesselator) {
            tesselator.end();
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
        }

        @Override
        public String toString() {
            return "starkarmory:foam";
        }
    };
    private static SpriteSet look;
    private final float from;
    private final float to;
    private final float crest;
    private final float strength;
    private final float turn;

    /** from, to: radius at the beginning and at the end. crest: how wide the foam is, up to the whole radius for a patch. */
    public FoamRing(ClientLevel level, Vec3 at, float from, float to, float crest, float strength, int lifetime) {
        super(level, at.x, at.y + OVER, at.z);
        this.from = from;
        this.to = to;
        this.crest = crest;
        this.strength = strength;
        this.lifetime = lifetime;
        this.turn = this.random.nextFloat() * Mth.TWO_PI;
        this.hasPhysics = false;
        this.setSprite(look.get(0, 1));
    }

    public static void look(SpriteSet sprites) {
        look = sprites;
    }

    @Override
    public void tick() {
        if (this.age++ >= this.lifetime) {
            this.remove();
        }
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTick) {
        float t = Mth.clamp((this.age + partialTick) / this.lifetime, 0.0F, 1.0F);
        // Quick at first, then it slows down like a wave.
        float radius = Mth.lerp(1.0F - (1.0F - t) * (1.0F - t), this.from, this.to);
        float wide = Math.min(radius, this.crest * (0.6F + 0.8F * t));
        float alpha = this.strength * Math.min(1.0F, t * 6.0F) * (1.0F - t);
        Vec3 eye = camera.getPosition();
        float cx = (float)(this.x - eye.x);
        float cy = (float)(this.y - eye.y);
        float cz = (float)(this.z - eye.z);
        int light = this.getLightColor(partialTick);
        for (int i = 0; i < SIDES; i++) {
            float a = Mth.TWO_PI * i / SIDES;
            float b = Mth.TWO_PI * (i + 1) / SIDES;
            this.strip(buffer, cx, cy, cz, a, b, radius - wide, radius, 0.0F, alpha, light);
            this.strip(buffer, cx, cy, cz, a, b, radius, radius + wide * 0.35F, alpha, 0.0F, light);
        }
    }

    private void strip(VertexConsumer buffer, float cx, float cy, float cz, float a, float b, float in, float out, float alphaIn, float alphaOut, int light) {
        this.point(buffer, cx, cy, cz, a, in, alphaIn, light);
        this.point(buffer, cx, cy, cz, b, in, alphaIn, light);
        this.point(buffer, cx, cy, cz, b, out, alphaOut, light);
        this.point(buffer, cx, cy, cz, a, out, alphaOut, light);
    }

    private void point(VertexConsumer buffer, float cx, float cy, float cz, float angle, float radius, float alpha, int light) {
        // Whole numbers of waves, so that the ring closes.
        float wave = Mth.sin(angle * 5.0F + this.turn) * 0.6F + Mth.sin(angle * 9.0F - this.turn * 2.0F) * 0.4F;
        float r = radius * (1.0F + 0.05F * wave);
        float shade = alpha * (0.72F + 0.28F * Mth.sin(angle * 7.0F + this.turn * 3.0F));
        buffer.vertex(cx + Mth.cos(angle) * r, cy, cz + Mth.sin(angle) * r)
            .uv((this.getU0() + this.getU1()) / 2.0F, (this.getV0() + this.getV1()) / 2.0F)
            .color(0.93F, 0.98F, 1.0F, shade)
            .uv2(light)
            .endVertex();
    }

    @Override
    public boolean shouldCull() {
        return false;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return FLAT;
    }
}
