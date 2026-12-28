package com.starksolution.client.plume;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.world.entity.LivingEntity;

/**
 * Stands for all the jets of one pilot in the pass of the particles: for the packs that draw added light as solid quads,
 * and for one's own suit seen from inside. It follows the pilot and goes away once the jets are out.
 */
public final class PlumeParticle extends Particle {
    private static final Map<LivingEntity, PlumeParticle> LIVE = new WeakHashMap<>();
    private final LivingEntity pilot;
    private int idle;

    private PlumeParticle(ClientLevel level, LivingEntity pilot) {
        super(level, pilot.getX(), pilot.getY(), pilot.getZ());
        this.pilot = pilot;
        this.lifetime = Integer.MAX_VALUE;
        this.hasPhysics = false;
        this.gravity = 0.0F;
    }

    /** Every tick a pilot burns: makes sure its jets have their particle. */
    public static void keep(ClientLevel level, LivingEntity pilot) {
        PlumeParticle particle = LIVE.get(pilot);
        if (particle == null || !particle.isAlive() || particle.level != level) {
            particle = new PlumeParticle(level, pilot);
            LIVE.put(pilot, particle);
            Minecraft.getInstance().particleEngine.add(particle);
        }
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        this.setPos(this.pilot.getX(), this.pilot.getY(), this.pilot.getZ());
        PlumeFlow flow = PlumeFlow.existing(this.pilot);
        boolean done = flow == null || flow.out() && PlumeFlow.wanted(this.pilot) == null;
        this.idle = done ? this.idle + 1 : 0;
        if (this.pilot.isRemoved() || !PlumeRenderer.takesOver() || !PlumeRenderer.throughParticles(this.pilot) || this.idle > 40) {
            this.remove();
            LIVE.remove(this.pilot, this);
        }
    }

    @Override
    public void render(VertexConsumer out, Camera camera, float partialTick) {
        if (!this.pilot.isInvisible()) {
            PlumeRenderer.render(this.pilot, out, camera, partialTick);
        }
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    public boolean shouldCull() {
        return false;
    }
}
