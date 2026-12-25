package com.starkarmory.client.particle;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starkarmory.client.flight.FlightVisuals;
import com.starkarmory.flight.FlightState;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Sparks left in the air behind a suit. They stay where they are: whoever turns round flies back into their own, and does not have to see them. */
public final class ThrusterWake extends GlowParticle {
    private static SpriteSet look;
    private final LivingEntity pilot;
    private boolean skipped;

    public ThrusterWake(ClientLevel level, LivingEntity pilot, Vec3 at, Vec3 velocity, int lifetime) {
        super(level, at.x, at.y, at.z, velocity.x, velocity.y, velocity.z, look, lifetime, 0.09F, 0.9F);
        this.pilot = pilot;
    }

    public static void look(SpriteSet sprites) {
        look = sprites;
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTick) {
        this.skipped = this.behindTheTurn(camera, partialTick);
        if (!this.skipped) {
            super.render(buffer, camera, partialTick);
        }
    }

    /** Hovering, going backwards and braking show everything; so do the eyes of everybody else. */
    private boolean behindTheTurn(Camera camera, float partialTick) {
        FlightState state = FlightVisuals.state(this.pilot);
        if (state != FlightState.FLY && state != FlightState.BOOST || !FlightVisuals.inside(this.pilot)) {
            return false;
        }

        Vec3 at = new Vec3(Mth.lerp(partialTick, this.xo, this.x), Mth.lerp(partialTick, this.yo, this.y), Mth.lerp(partialTick, this.zo, this.z));
        return at.subtract(camera.getPosition()).dot(new Vec3(camera.getLookVector())) > 0.0;
    }

    /** Not drawn in the last frame. */
    public boolean skipped() {
        return this.skipped;
    }
}
