package com.starksolution.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

/** Water torn off the surface: mist that swells and thins out, or drops that fall back. */
public final class WaterSpray extends TextureSheetParticle {
    private final boolean mist;
    private final float size;

    private WaterSpray(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites, boolean mist) {
        super(level, x, y, z);
        this.xd = vx;
        this.yd = vy;
        this.zd = vz;
        this.mist = mist;
        this.lifetime = (mist ? 16 : 14) + this.random.nextInt(10);
        this.size = mist ? 0.3F + this.random.nextFloat() * 0.25F : 0.07F + this.random.nextFloat() * 0.06F;
        this.quadSize = this.size;
        this.gravity = mist ? 0.35F : 1.0F;
        this.friction = mist ? 0.92F : 0.98F;
        this.hasPhysics = false;
        this.alpha = mist ? 0.5F : 0.9F;
        this.setColor(0.93F, 0.98F, 1.0F);
        this.pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.mist) {
            float t = Mth.clamp((float)this.age / this.lifetime, 0.0F, 1.0F);
            this.quadSize = this.size * (1.0F + 2.6F * t);
            this.alpha = 0.5F * (1.0F - t) * Math.min(1.0F, 0.4F + t * 4.0F);
        }
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public record Provider(SpriteSet sprites, boolean mist) implements ParticleProvider<SimpleParticleType> {
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            return new WaterSpray(level, x, y, z, vx, vy, vz, this.sprites, this.mist);
        }
    }
}
