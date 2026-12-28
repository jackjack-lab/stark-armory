package com.starksolution.client.particle;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.starksolution.client.flight.FlightVisuals;
import com.starksolution.flight.BodyFrame;
import com.starksolution.flight.Jet;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * The whole flame of one nozzle, narrow and steady like the one of a torch: a blue jet that ends in a point, with a white cone inside.
 * It lasts one tick and the next one takes over. Its place comes from the pose of the body in the very frame it is drawn, whatever the suit does meanwhile.
 */
public final class ThrusterFlame extends TextureSheetParticle {
    private static final int SKY = 0x5CD6FF;
    private static final int DEEP = 0x1E7BFF;
    /** In turbo, the colours of an afterburner: yellow at the nozzle, violet at the end. */
    private static final int BURN_NEAR = 0xFFD24A;
    private static final int BURN_FAR = 0x9A4CFF;
    /** Where the bright rings stand along the jet, as a share of its length: always the same places, like real shock diamonds. */
    private static final float[] DIAMONDS = {0.13F, 0.29F, 0.44F, 0.58F, 0.71F};
    /** Without writing depth: the slices melt into one another instead of cutting each other out. */
    private static final ParticleRenderType JET = new ParticleRenderType() {
        @Override
        public void begin(BufferBuilder buffer, TextureManager textures) {
            RenderSystem.depthMask(false);
            RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_PARTICLES);
            RenderSystem.enableBlend();
            RenderSystem.blendFuncSeparate(
                GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA
            );
            buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
        }

        @Override
        public void end(Tesselator tesselator) {
            tesselator.end();
            RenderSystem.depthMask(true);
        }

        @Override
        public String toString() {
            return "starkarmory:jet";
        }
    };
    private static SpriteSet look;
    private final LivingEntity pilot;
    private final Jet jet;
    private final float length;
    private final float radius;
    private final int slices;
    private final float heat;
    private final boolean details;
    private List<Vec3> drawn = List.of();

    /** length and radius in blocks. spacing: between one slice and the next, wider for the suits far away. */
    public ThrusterFlame(ClientLevel level, LivingEntity pilot, Jet jet, float length, float radius, float spacing) {
        this(level, pilot, jet, length, radius, spacing, 0.0F, false);
    }

    /** heat: 1 in turbo. details: the halo and the bright rings of the turbo. */
    public ThrusterFlame(ClientLevel level, LivingEntity pilot, Jet jet, float length, float radius, float spacing, float heat, boolean details) {
        super(level, pilot.getX(), pilot.getY(), pilot.getZ());
        this.pilot = pilot;
        this.jet = jet;
        this.length = length * (0.94F + this.random.nextFloat() * 0.12F);
        this.radius = radius * (0.95F + this.random.nextFloat() * 0.1F);
        this.slices = Math.max(5, Mth.ceil(this.length / spacing));
        this.lifetime = 1;
        this.heat = heat;
        this.details = details;
        this.hasPhysics = false;
        this.setSprite(look.get(0, 1));
    }

    public static void look(SpriteSet sprites) {
        look = sprites;
    }

    @Override
    public void tick() {
        this.remove();
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTick) {
        BodyFrame body = FlightVisuals.frame(this.pilot, partialTick);
        Vec3 from = body.point(this.jet.at());
        Vec3 way = body.direction(this.jet.out()).scale(this.length);
        List<Vec3> points = new ArrayList<>();
        float heat = this.heat;
        int near = mix(SKY, BURN_NEAR, heat);
        int far = mix(DEEP, BURN_FAR, heat);
        if (this.details) {
            // The air around the nozzle glows too, softly: with the picture of the jet it would be a disc.
            this.setSprite(look.get(1, 1));
            this.slice(buffer, camera, partialTick, from.add(way.scale(0.06)), this.radius * (3.0F + 0.4F * heat), mix(SKY, 0xFFB45A, heat), 0.22F + 0.08F * heat);
            this.setSprite(look.get(0, 1));
        }

        // From the tip to the nozzle. With the details the jet narrows at every ring, as a real one does between its shock diamonds.
        for (int i = this.slices; i >= 0; i--) {
            float t = (float)i / this.slices;
            float width = this.radius * (t < 0.12F ? 0.8F + t / 0.6F : (1.0F - t) / 0.88F * 0.88F + 0.12F);
            int rgb = mix(near, far, (float)Math.pow(t, 0.8));
            float alpha = 0.6F * (1.0F - t * t * 0.75F) * (1.0F - 0.3F * heat * t);
            if (this.details) {
                width *= 1.0F - (0.12F + 0.14F * heat) * pinch(t);
            }

            this.slice(buffer, camera, partialTick, from.add(way.scale(t)), width, rgb, alpha);
            points.add(new Vec3(this.x, this.y, this.z));
        }

        if (this.details) {
            // The rings: a soft glow and a small bright disc in it. Faint in flight, strong in turbo, weaker towards the end.
            int glow = mix(0xD8F2FF, 0xFFF0B0, heat);
            for (int k = DIAMONDS.length - 1; k >= 0; k--) {
                float strength = (0.22F + 0.78F * heat) * (1.0F - 0.16F * k);
                Vec3 at = from.add(way.scale(DIAMONDS[k]));
                this.slice(buffer, camera, partialTick, at, this.radius * (0.95F - 0.1F * k) * (1.0F + 0.2F * heat), glow, 0.32F * strength);
                this.slice(buffer, camera, partialTick, at, this.radius * (0.42F - 0.05F * k), 0xFFFFFF, 0.9F * strength);
            }
        }

        // The white-hot cone over the nozzle; in turbo shorter, the first ring takes over.
        int core = Math.max(3, this.slices * 2 / 3);
        float reach = 0.55F - 0.15F * heat;
        int coreEnd = mix(0xDDF7FF, 0xFFF0B0, heat);
        for (int i = core; i >= 0; i--) {
            float t = (float)i / core;
            this.slice(buffer, camera, partialTick, from.add(way.scale(t * reach)), this.radius * (0.72F - 0.62F * t), mix(0xFFFFFF, coreEnd, t), 1.0F);
        }

        this.drawn = points;
    }

    /** 1 on a ring, 0 halfway between two. */
    private static float pinch(float t) {
        float best = 0.0F;
        for (float ring : DIAMONDS) {
            float d = (t - ring) / 0.045F;
            best = Math.max(best, (float)Math.exp(-d * d));
        }

        return best;
    }

    private void slice(VertexConsumer buffer, Camera camera, float partialTick, Vec3 at, float size, int rgb, float alpha) {
        this.x = this.xo = at.x;
        this.y = this.yo = at.y;
        this.z = this.zo = at.z;
        this.quadSize = size;
        this.alpha = alpha;
        this.setColor((rgb >> 16 & 0xFF) / 255.0F, (rgb >> 8 & 0xFF) / 255.0F, (rgb & 0xFF) / 255.0F);
        super.render(buffer, camera, partialTick);
    }

    private static int mix(int a, int b, float t) {
        int out = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            out |= Math.round(Mth.lerp(t, a >> shift & 0xFF, b >> shift & 0xFF)) << shift;
        }

        return out;
    }

    /** Where the last frame drew it, from the tip to the nozzle. */
    public List<Vec3> drawn() {
        return this.drawn;
    }

    /** Its box is never where it is drawn. */
    @Override
    public boolean shouldCull() {
        return false;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return JET;
    }

    @Override
    protected int getLightColor(float partialTick) {
        return 15728880;
    }
}
