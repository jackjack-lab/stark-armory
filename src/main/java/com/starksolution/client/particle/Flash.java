package com.starksolution.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

/** A glow that lasts a moment: a shot, the jets lighting up, a blast. */
public final class Flash extends TextureSheetParticle {
    private static SpriteSet look;
    /** Closer to the eyes than this a flash is moved away. */
    private static final double NEAR = 2.2;
    private final float size;

    private Flash(ClientLevel level, double x, double y, double z, SpriteSet sprites, int rgb, float size, int lifetime) {
        super(level, x, y, z);
        this.size = size;
        this.quadSize = size;
        this.lifetime = lifetime;
        this.hasPhysics = false;
        this.gravity = 0.0F;
        this.xd = 0.0;
        this.yd = 0.0;
        this.zd = 0.0;
        this.setColor((rgb >> 16 & 0xFF) / 255.0F, (rgb >> 8 & 0xFF) / 255.0F, (rgb & 0xFF) / 255.0F);
        this.setSprite(sprites.get(0, 1));
    }

    public static void look(SpriteSet sprites) {
        look = sprites;
    }

    public static Flash of(ClientLevel level, double x, double y, double z, int rgb, float size, int lifetime) {
        return new Flash(level, x, y, z, look, rgb, size, lifetime);
    }

    @Override
    public void tick() {
        super.tick();
        float t = Mth.clamp((float)this.age / this.lifetime, 0.0F, 1.0F);
        this.quadSize = this.size * (1.0F - 0.4F * t);
        this.alpha = (1.0F - t) * (1.0F - t);
    }

    @Override
    public float getQuadSize(float partialTick) {
        float t = Mth.clamp((this.age + partialTick) / this.lifetime, 0.0F, 1.0F);
        return this.size * (1.0F - 0.4F * t);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    protected int getLightColor(float partialTick) {
        return 15728880;
    }

    /** vx: size, vy: ticks, vz: colour as 0xRRGGBB; zero for the usual ones. */
    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            float size = vx > 0.0 ? (float)vx : 0.8F;
            // Right in front of the eyes (a shot from one's own palm) it would cover half the screen: further along the same line, and smaller.
            net.minecraft.client.Camera camera = net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera();
            net.minecraft.world.phys.Vec3 eye = camera.getPosition();
            net.minecraft.world.phys.Vec3 away = new net.minecraft.world.phys.Vec3(x, y, z).subtract(eye);
            if (!camera.isDetached() && away.length() < NEAR) {
                net.minecraft.world.phys.Vec3 line = away.lengthSqr() < 1.0E-4 ? new net.minecraft.world.phys.Vec3(camera.getLookVector()) : away.normalize();
                net.minecraft.world.phys.Vec3 at = eye.add(line.scale(NEAR));
                x = at.x;
                y = at.y;
                z = at.z;
                size *= 0.45F;
            }

            return new Flash(level, x, y, z, this.sprites, vz > 0.0 ? (int)vz : 0xFFFFFF, size, vy > 0.0 ? (int)vy : 3);
        }
    }

    /** A blast, vx its radius: a flash, a ball of dark smoke that rises slowly, sparks. Nothing at all if the shot details are off. */
    public static final class BlastProvider implements ParticleProvider<SimpleParticleType> {
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            if (!com.starksolution.client.fx.Fx.on(com.starksolution.config.ClientConfig.SHOT_DETAILS)) {
                return null;
            }

            float radius = (float)Math.max(1.0, vx);
            net.minecraft.client.particle.ParticleEngine engine = net.minecraft.client.Minecraft.getInstance().particleEngine;
            net.minecraft.util.RandomSource random = level.random;
            int puffs = com.starksolution.client.fx.Fx.count(Math.round(6.0F + radius * 4.0F));
            for (int i = 0; i < puffs; i++) {
                double ox = (random.nextDouble() - 0.5) * radius;
                double oy = random.nextDouble() * radius * 0.6;
                double oz = (random.nextDouble() - 0.5) * radius;
                engine.add(Vapor.smoke(level, x + ox, y + oy, z + oz, ox * 0.06, 0.02 + random.nextDouble() * 0.03, oz * 0.06, 0.6F + radius * 0.25F));
            }

            for (int i = 0; i < com.starksolution.client.fx.Fx.count(12); i++) {
                double ox = random.nextGaussian() * 0.3;
                double oz = random.nextGaussian() * 0.3;
                level.addParticle(net.minecraft.core.particles.ParticleTypes.LAVA, x, y, z, ox, 0.2, oz);
            }

            // Raised by its own size, or the ground would cut it in half.
            float size = 1.0F + radius * 0.6F;
            return new Flash(level, x, y + size * 0.7F, z, look, 0xFFE3B8, size, 6);
        }
    }
}
