package com.starkarmory.client.particle;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starkarmory.client.flight.FlightVisuals;
import com.starkarmory.flight.BodyFrame;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Fire that belongs to its nozzle: its place comes from the pose of the body in the very frame it is drawn, whatever the suit does meanwhile. */
public final class ThrusterFlame extends TextureSheetParticle {
    private static SpriteSet look;
    private final LivingEntity pilot;
    private final Vec3 nozzle;
    private final Vec3 out;
    private final double start;
    private final double startSize;

    /** nozzle and out are on the body, see BodyFrame. start: blocks from the nozzle; speed: blocks per tick. */
    public ThrusterFlame(ClientLevel level, LivingEntity pilot, Vec3 nozzle, Vec3 out, double start, double speed) {
        super(level, pilot.getX(), pilot.getY(), pilot.getZ());
        this.pilot = pilot;
        this.nozzle = nozzle.add(this.random.nextGaussian() * 0.015, this.random.nextGaussian() * 0.015, this.random.nextGaussian() * 0.015);
        this.out = out.scale(speed).add(this.random.nextGaussian() * 0.012, this.random.nextGaussian() * 0.012, this.random.nextGaussian() * 0.012);
        this.start = start / speed;
        this.lifetime = 4 + this.random.nextInt(4);
        this.startSize = 0.105F * (0.8F + this.random.nextFloat() * 0.4F);
        this.quadSize = (float)this.startSize;
        this.hasPhysics = false;
        this.setSpriteFromAge(look);
    }

    public static void look(SpriteSet sprites) {
        look = sprites;
    }

    @Override
    public void tick() {
        if (this.age++ >= this.lifetime || this.pilot.isRemoved()) {
            this.remove();
            return;
        }

        this.setSpriteFromAge(look);
        float t = (float)this.age / this.lifetime;
        this.quadSize = (float)this.startSize * (1.0F - t * 0.7F);
        this.alpha = Mth.clamp(1.2F - t, 0.0F, 1.0F);
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTick) {
        BodyFrame body = FlightVisuals.frame(this.pilot, partialTick);
        Vec3 at = body.point(this.nozzle).add(body.direction(this.out.scale(Math.max(0.0, this.start + this.age - 1.0 + partialTick))));
        this.x = this.xo = at.x;
        this.y = this.yo = at.y;
        this.z = this.zo = at.z;
        super.render(buffer, camera, partialTick);
    }

    /** Its box is never where it is drawn. */
    @Override
    public boolean shouldCull() {
        return false;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    protected int getLightColor(float partialTick) {
        return 15728880;
    }
}
