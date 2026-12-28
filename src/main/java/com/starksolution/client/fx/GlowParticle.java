package com.starksolution.client.fx;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starksolution.StarkSolution;
import com.starksolution.client.plume.PlumeRenderer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * The light the mod adds to the world (beams, glowing palms), drawn in the pass of the particles for the packs that draw
 * added light as solid quads (Photon): there it would come out black, or not at all. One for the level, alive while
 * something glows.
 */
public final class GlowParticle extends Particle {
    /** Something that glows: whether it does now, and its light in one frame. */
    public interface Painter {
        boolean active(ClientLevel level);

        void paint(Sink sink, float partialTick);
    }

    private static final List<Painter> PAINTERS = new ArrayList<>();
    private static final net.minecraft.resources.ResourceLocation ROUND = StarkSolution.id("jet_glow");
    private static final net.minecraft.resources.ResourceLocation STRIP = StarkSolution.id("jet_core");
    private static GlowParticle live;
    private int idle;

    private GlowParticle(ClientLevel level, Vec3 at) {
        super(level, at.x, at.y, at.z);
        this.lifetime = Integer.MAX_VALUE;
        this.hasPhysics = false;
        this.gravity = 0.0F;
    }

    public static void register(Painter painter) {
        PAINTERS.add(painter);
    }

    /** Every client tick: makes sure the particle is there while something glows and the pack needs it. */
    public static void tick(ClientLevel level) {
        if (!wanted(level)) {
            return;
        }

        if (live == null || !live.isAlive() || live.level != level) {
            live = new GlowParticle(level, Minecraft.getInstance().gameRenderer.getMainCamera().getPosition());
            Minecraft.getInstance().particleEngine.add(live);
        }
    }

    private static boolean wanted(ClientLevel level) {
        if (!Fx.glowDrawnSolid()) {
            return false;
        }

        for (Painter painter : PAINTERS) {
            if (painter.active(level)) {
                return true;
            }
        }

        return false;
    }

    @Override
    public void tick() {
        Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        this.setPos(eye.x, eye.y, eye.z);
        this.idle = wanted(this.level) ? 0 : this.idle + 1;
        if (this.idle > 20) {
            this.remove();
        }
    }

    @Override
    public void render(VertexConsumer out, Camera camera, float partialTick) {
        Sink sink = new Sink(out, camera.getPosition());
        for (Painter painter : PAINTERS) {
            if (painter.active(this.level)) {
                painter.paint(sink, partialTick);
            }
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

    /** Writes light into the particles: round glows and straight beams, in the world, lit evenly. */
    public static final class Sink {
        private final VertexConsumer out;
        private final Vec3 camera;
        private final TextureAtlasSprite round;
        private final TextureAtlasSprite strip;
        /** The particles write depth: each layer a hair nearer than the one before, so none hides the next. */
        private float lift;

        Sink(VertexConsumer out, Vec3 camera) {
            this.out = out;
            this.camera = camera;
            TextureAtlas atlas = (TextureAtlas)Minecraft.getInstance().getTextureManager().getTexture(TextureAtlas.LOCATION_PARTICLES);
            this.round = atlas.getSprite(ROUND);
            this.strip = atlas.getSprite(STRIP);
        }

        /** A round glow facing the eyes, radius in blocks, brighter in the middle. */
        public void glow(Vec3 at, float radius, int rgb, float strength) {
            Vec3 toEye = this.camera.subtract(at);
            if (toEye.lengthSqr() < 1.0E-6) {
                return;
            }

            Vec3 side = toEye.cross(new Vec3(0.0, 1.0, 0.0));
            if (side.lengthSqr() < 1.0E-6) {
                side = new Vec3(1.0, 0.0, 0.0);
            }

            side = side.normalize().scale(radius);
            Vec3 up = side.cross(toEye).normalize().scale(radius);
            this.quad(this.round, at.subtract(side).subtract(up), at.add(side).subtract(up), at.add(side).add(up), at.subtract(side).add(up), 0.0F, 1.0F, 0.0F, 1.0F, rgb, strength, strength);
        }

        /** A straight beam from a to b, width in blocks, brightest along its middle. */
        public void beam(Vec3 a, Vec3 b, float width, int rgb, float strength) {
            Vec3 side = b.subtract(a).cross(a.add(b).scale(0.5).subtract(this.camera));
            if (side.lengthSqr() < 1.0E-8) {
                return;
            }

            side = side.normalize().scale(width / 2.0F);
            // Across the strip the light falls off; along it, only its even middle.
            this.quad(this.strip, a.add(side), a.subtract(side), b.subtract(side), b.add(side), 0.0F, 1.0F, 0.45F, 0.55F, rgb, strength, strength);
        }

        /** A flame from the nozzle to its tip: as wide as the nozzle at first, then to a point, fading all the way; a glow where it leaves. */
        public void flame(Vec3 nozzle, Vec3 tip, float width, int rgb, float strength) {
            int rings = 5;
            for (int ring = 0; ring < rings; ring++) {
                float a = (float)ring / rings;
                float b = (ring + 1.0F) / rings;
                Vec3 from = nozzle.lerp(tip, a);
                Vec3 to = nozzle.lerp(tip, b);
                Vec3 side = to.subtract(from).cross(from.add(to).scale(0.5).subtract(this.camera));
                if (side.lengthSqr() < 1.0E-8) {
                    continue;
                }

                side = side.normalize().scale(0.5);
                Vec3 sideA = side.scale(width * (1.0F - a * a));
                Vec3 sideB = side.scale(width * (1.0F - b * b));
                this.quad(this.strip, from.add(sideA), from.subtract(sideA), to.subtract(sideB), to.add(sideB), 0.0F, 1.0F, 0.45F, 0.55F, rgb, strength * (1.0F - a), strength * (1.0F - b));
            }

            // Seen from below the flame is a round light.
            this.glow(nozzle.lerp(tip, 0.08), width * 0.55F, rgb, strength * 0.8F);
        }

        /** The first two corners at one end, with its strength; the other two at the other. */
        private void quad(TextureAtlasSprite sprite, Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, float u0, float u1, float v0, float v1, int rgb, float strengthA, float strengthB) {
            int shown = PlumeRenderer.againstWarmLight(rgb);
            float r = (shown >> 16 & 0xFF) / 255.0F;
            float g = (shown >> 8 & 0xFF) / 255.0F;
            float b = (shown & 0xFF) / 255.0F;
            float[] alpha = {strengthA, strengthA, strengthB, strengthB};
            Vec3[] corners = {p0, p1, p2, p3};
            float[][] uv = {{u0, v0}, {u1, v0}, {u1, v1}, {u0, v1}};
            for (int face = 0; face < 2; face++) {
                for (int i = 0; i < 4; i++) {
                    int k = face == 0 ? i : 3 - i;
                    Vec3 local = corners[k].subtract(this.camera);
                    double away = local.length();
                    if (away > 0.05) {
                        local = local.scale(Math.max(0.0, away - this.lift) / away);
                    }

                    this.out.vertex(local.x, local.y, local.z)
                        .uv(sprite.getU(uv[k][0] * 16.0F), sprite.getV(uv[k][1] * 16.0F))
                        .color(r, g, b, Mth.clamp(alpha[k] * PlumeRenderer.WARM_ALPHA, 0.0F, 1.0F))
                        .uv2(PlumeRenderer.EVEN_LIGHT)
                        .endVertex();
                }
            }

            this.lift += 0.002F;
        }
    }
}
