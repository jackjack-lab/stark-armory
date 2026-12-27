package com.starksolution.client.particle;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A dark mark lying on the ground where the jets burned, that fades in a few seconds. The block under it never changes. */
public final class Scorch extends TextureSheetParticle {
    private static final int LIFE = 200;
    private static final int FADE = 80;
    private static SpriteSet look;
    private final float turn;
    private final float strength;

    private Scorch(ClientLevel level, double x, double y, double z, SpriteSet sprites, float size, float strength) {
        super(level, x, y, z);
        this.quadSize = size;
        this.strength = strength;
        this.lifetime = LIFE;
        this.hasPhysics = false;
        this.gravity = 0.0F;
        this.xd = 0.0;
        this.yd = 0.0;
        this.zd = 0.0;
        this.turn = this.random.nextFloat() * Mth.TWO_PI;
        this.setSprite(sprites.get(0, 1));
        this.alpha = strength;
    }

    public static void look(SpriteSet sprites) {
        look = sprites;
    }

    /** A mark on the top of the ground at that point. */
    public static Scorch on(ClientLevel level, Vec3 ground, float size, float strength) {
        return new Scorch(level, ground.x, ground.y + 0.012 + level.random.nextFloat() * 0.004, ground.z, look, size, strength);
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime) {
            this.remove();
            return;
        }

        int left = this.lifetime - this.age;
        this.alpha = this.strength * Math.min(1.0F, (float)left / FADE);
    }

    /** Flat on the ground instead of facing the camera, seen from both sides. */
    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTick) {
        Vec3 eye = camera.getPosition();
        float x = (float)(this.x - eye.x);
        float y = (float)(this.y - eye.y);
        float z = (float)(this.z - eye.z);
        float cos = Mth.cos(this.turn) * this.quadSize;
        float sin = Mth.sin(this.turn) * this.quadSize;
        float[] cx = {-cos + sin, -cos - sin, cos - sin, cos + sin};
        float[] cz = {-sin - cos, -sin + cos, sin + cos, sin - cos};
        float u0 = this.getU0();
        float u1 = this.getU1();
        float v0 = this.getV0();
        float v1 = this.getV1();
        float[] u = {u1, u1, u0, u0};
        float[] v = {v1, v0, v0, v1};
        int light = this.getLightColor(partialTick);
        for (int i = 0; i < 4; i++) {
            buffer.vertex(x + cx[i], y, z + cz[i]).uv(u[i], v[i]).color(this.rCol, this.gCol, this.bCol, this.alpha).uv2(light).endVertex();
        }

        for (int i = 3; i >= 0; i--) {
            buffer.vertex(x + cx[i], y, z + cz[i]).uv(u[i], v[i]).color(this.rCol, this.gCol, this.bCol, this.alpha).uv2(light).endVertex();
        }
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            return new Scorch(level, x, y, z, this.sprites, 0.6F, 0.8F);
        }
    }
}
