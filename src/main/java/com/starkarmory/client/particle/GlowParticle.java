package com.starkarmory.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

public final class GlowParticle extends TextureSheetParticle {
    private final SpriteSet sprites;
    private final float startSize;

    private GlowParticle(
        ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites, int lifetime, float size, float friction
    ) {
        super(level, x, y, z, vx, vy, vz);
        this.xd = vx;
        this.yd = vy;
        this.zd = vz;
        // As if it had already been moving in this tick: what leaves a fast suit stays at its nozzle.
        this.xo = x - vx;
        this.yo = y - vy;
        this.zo = z - vz;
        this.sprites = sprites;
        this.lifetime = lifetime + this.random.nextInt(4);
        this.startSize = size * (0.8F + this.random.nextFloat() * 0.4F);
        this.quadSize = this.startSize;
        this.friction = friction;
        this.hasPhysics = false;
        this.gravity = 0.0F;
        this.setSpriteFromAge(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.removed) {
            this.setSpriteFromAge(this.sprites);
        }

        float t = (float)this.age / this.lifetime;
        this.quadSize = this.startSize * (1.0F - t * 0.7F);
        this.alpha = Mth.clamp(1.2F - t, 0.0F, 1.0F);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    protected int getLightColor(float partialTick) {
        return 15728880;
    }

    public record Provider(SpriteSet sprites, int lifetime, float size, float friction) implements ParticleProvider<SimpleParticleType> {
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            return new GlowParticle(level, x, y, z, vx, vy, vz, this.sprites, this.lifetime, this.size, this.friction);
        }
    }
}
