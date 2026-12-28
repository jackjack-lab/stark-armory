package com.starksolution.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

/** A puff that swells and thins out: steam over hot plates and water, the dust the jets raise, the smoke of a blast. */
public final class Vapor extends TextureSheetParticle {
    private static SpriteSet look;
    private final float size;
    private final float opacity;
    /** Light it gives off itself, 0 to 15: steam over the jets is lit by them. */
    private int glow;

    private Vapor(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites, int rgb, float size, float opacity, int lifetime, float rise) {
        super(level, x, y, z);
        this.xd = vx;
        this.yd = vy;
        this.zd = vz;
        this.size = size * (0.8F + this.random.nextFloat() * 0.4F);
        this.quadSize = this.size;
        this.opacity = opacity;
        this.alpha = 0.0F;
        this.lifetime = lifetime + this.random.nextInt(Math.max(1, lifetime / 4));
        this.gravity = -rise;
        this.friction = 0.9F;
        this.hasPhysics = false;
        this.roll = this.random.nextFloat() * Mth.TWO_PI;
        this.oRoll = this.roll;
        this.setColor((rgb >> 16 & 0xFF) / 255.0F, (rgb >> 8 & 0xFF) / 255.0F, (rgb & 0xFF) / 255.0F);
        this.pickSprite(sprites);
    }

    public static void look(SpriteSet sprites) {
        look = sprites;
    }

    /** White steam that goes up. */
    public static Vapor steam(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, float size) {
        return new Vapor(level, x, y, z, vx, vy, vz, look, 0xF2F6FA, size, 0.45F, 22, 0.012F);
    }

    /** Steam over the jets, lit by them. */
    public static Vapor hotSteam(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, float size) {
        Vapor steam = steam(level, x, y, z, vx, vy, vz, size);
        steam.glow = 10;
        return steam;
    }

    /** The vapour of the sound barrier: white and thin, carried along with the suit, gone in a moment. */
    public static Vapor shock(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, float size, int lifetime) {
        Vapor vapour = new Vapor(level, x, y, z, vx, vy, vz, look, 0xF4F8FC, size, 0.42F, lifetime, 0.0F);
        vapour.friction = 0.97F;
        return vapour;
    }

    /** Dust of that colour, that settles slowly. */
    public static Vapor dust(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, int rgb) {
        return new Vapor(level, x, y, z, vx, vy, vz, look, rgb, 0.45F, 0.55F, 30, -0.004F);
    }

    /** Thick dark smoke that rises slowly and lasts. */
    public static Vapor smoke(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, float size) {
        return new Vapor(level, x, y, z, vx, vy, vz, look, 0x3A3836, size, 0.7F, 70, 0.004F);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.removed) {
            return;
        }

        float t = Mth.clamp((float)this.age / this.lifetime, 0.0F, 1.0F);
        this.quadSize = this.size * (1.0F + 2.2F * t);
        this.alpha = this.opacity * Math.min(1.0F, t * 6.0F) * (1.0F - t);
        this.oRoll = this.roll;
        this.roll += 0.02F;
    }

    @Override
    protected int getLightColor(float partialTick) {
        int light = super.getLightColor(partialTick);
        if (this.glow == 0) {
            return light;
        }

        // Less and less as it moves away from the jets.
        int own = Math.round(this.glow * (1.0F - (float)this.age / this.lifetime));
        return Math.max(light & 0xFFFF, own << 4) | light & 0xFFFF0000;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    /** Grey smoke left behind by a missile. */
    public record SmokeProvider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            return new Vapor(level, x, y, z, vx, vy, vz, this.sprites, 0x8C8A88, 0.22F, 0.5F, 36, 0.003F);
        }
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            return new Vapor(level, x, y, z, vx, vy, vz, this.sprites, 0xF2F6FA, 0.35F, 0.45F, 22, 0.012F);
        }
    }
}
