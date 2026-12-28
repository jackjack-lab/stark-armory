package com.starksolution.client.plume;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import com.starksolution.StarkSolution;
import com.starksolution.client.ability.ActionPoses;
import com.starksolution.client.flight.FlightVisuals;
import com.starksolution.client.fx.Fx;
import com.starksolution.config.ClientConfig;
import com.starksolution.flight.BodyFrame;
import com.starksolution.flight.FlightModifiers;
import com.starksolution.flight.Jet;
import com.starksolution.suit.SuitPoints;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * With a shader pack every nozzle burns like the engine of a jet: a glow in the nozzle, a white core, a row of Mach disks
 * standing still, and a plume whose texture flows away. How long, how wide and in what colours comes from the state of
 * the flight (PlumeFlow). Without shaders nothing here is drawn and the old flames stay as they are.
 *
 * Two ways to draw the same jet:
 * - with the body, in the pass of the entities (never in the one of the shadows), the core added to the light behind;
 * - through the particles, for the packs that draw added light as solid quads (Photon) and for one's own suit seen from
 *   inside, whose body is not drawn.
 */
public final class PlumeRenderer {
    private static final int LIGHT = 15728880;
    /** Beyond this only the plume and the nozzle; beyond FAR a single long glow. */
    private static final double NEAR = 48.0;
    private static final double FAR = 96.0;
    private static final int[] SEGMENTS = {8, 12, 20};
    private static final float[][] END_ON = {{0.15F, 0.6F}, {0.1F, 0.4F, 0.75F}, {0.06F, 0.24F, 0.44F, 0.64F, 0.84F}};
    private static boolean told;

    /** The four textures of a jet, grey on black: the light is in the grey. */
    enum Layer {
        PLUME("jet_plume"),
        CORE("jet_core"),
        DISK("jet_disk"),
        GLOW("jet_glow");

        final ResourceLocation texture;
        final ResourceLocation sprite;

        Layer(String name) {
            this.texture = StarkSolution.id("textures/particle/" + name + ".png");
            this.sprite = StarkSolution.id(name);
        }
    }

    private PlumeRenderer() {
    }

    /** With shaders and the details on, the old flames give way to these jets. */
    public static boolean takesOver() {
        return ClientConfig.THRUSTER_DETAILS.get() && Fx.shaders();
    }

    /** These jets go through the particles: packs that draw added light solid, and one's own suit seen from inside. */
    public static boolean throughParticles(LivingEntity pilot) {
        return Fx.glowDrawnSolid() || FlightVisuals.inside(pilot);
    }

    /** After the body of a pilot is drawn: its jets, in the same buffers. */
    public static void render(LivingEntity pilot, PoseStack pose, MultiBufferSource buffers, float partialTick) {
        if (!takesOver() || Fx.shadowPass() || throughParticles(pilot)) {
            return;
        }

        draw(pilot, new WithBody(pose, buffers, pilot.getPosition(partialTick)), partialTick);
    }

    /** From the particle that stands for the jets of a pilot. */
    static void render(LivingEntity pilot, VertexConsumer out, Camera camera, float partialTick) {
        if (!takesOver() || !throughParticles(pilot)) {
            return;
        }

        draw(pilot, new AsParticles(out, camera.getPosition()), partialTick);
    }

    private static void draw(LivingEntity pilot, Target target, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }

        PlumeFlow flow = PlumeFlow.of(pilot);
        flow.update(pilot, (mc.level.getGameTime() + (double)partialTick) / 20.0, partialTick);
        if (flow.out()) {
            return;
        }

        if (!told) {
            told = true;
            LogUtils.getLogger().info("Jets drawn for the shader pack ({})", target.name());
        }

        FlightVisuals.Entry entry = FlightVisuals.get(pilot);
        float stretch = entry == null ? 0.0F : entry.stretch(partialTick);
        float brake = entry == null ? 0.0F : entry.brake(partialTick);
        boolean single = FlightModifiers.megaThruster(pilot) || PlumeLibrary.MEGA.equals(PlumeTuner.lockedState(pilot));
        BodyFrame body = FlightVisuals.frame(pilot, partialTick);
        Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
        PlumeParams p = flow.now();
        // In normal flight the length follows the push.
        boolean pushed = PlumeLibrary.FLIGHT.equals(flow.state()) || PlumeLibrary.CHARGE.equals(flow.state());
        float length = (pushed ? 0.6F + 0.4F * PlumeFlow.push(pilot) : 1.0F) * flow.on();
        List<Vec3> boots = new ArrayList<>();
        int index = 0;
        for (Jet jet : Jet.of(SuitPoints.of(pilot), ActionPoses.burning(pilot), single, stretch, brake)) {
            index++;
            if (jet.nozzle() == Jet.Nozzle.BOOT) {
                // The mega thruster is one jet for both feet.
                if (single && boots.stream().anyMatch(at -> at.distanceToSqr(jet.at()) < 1.0E-4)) {
                    continue;
                }

                boots.add(jet.at());
            }

            float d = switch (jet.nozzle()) {
                case BOOT -> p.f("diameter_boot") * (single ? 3.0F : 1.0F);
                case HAND -> p.f("diameter_hand");
                case BACK -> p.f("diameter_back");
            };
            Vec3 nozzle = body.point(jet.at());
            Vec3 axis = body.direction(jet.out()).normalize();
            new Draw(p, flow, target, nozzle, axis, d, pilot.getId() * 31 + index, partialTick, length, nozzle.distanceTo(eye)).all();
        }
    }

    /** Width (D), colour, strength and texture height along a strip, for t from 0 at the nozzle to 1 at its end. */
    private interface Strip {
        float[] at(float t);
    }

    /** Where the quads of a jet go. */
    private interface Target {
        /** The buffer of a layer: added light for the core, disks and nozzle, the plume see-through. */
        VertexConsumer buffer(Layer layer, boolean added);

        /** Whether the strength goes in the alpha, or in the colour (added light, where black adds nothing). */
        boolean seeThrough(boolean added);

        /** Whether the texture repeats along the jet by itself. */
        boolean wraps();

        void vertex(VertexConsumer out, Layer layer, boolean seeThrough, Vec3 world, float u, float v, int rgb, float strength);

        /** Both faces where the buffer drops the ones turned away. */
        boolean bothFaces();

        /** A new layer starts: where depth is written, it is drawn a hair nearer, over the ones before. */
        default void nextLayer() {
        }

        String name();
    }

    /** With the body, in the pass of the entities. */
    private static final class WithBody implements Target {
        private final Matrix4f matrix;
        private final Matrix3f normals;
        private final MultiBufferSource buffers;
        private final Vec3 origin;
        private final boolean addedPlume = ClientConfig.JET_PLUME_ADDED.get();

        WithBody(PoseStack pose, MultiBufferSource buffers, Vec3 origin) {
            this.matrix = pose.last().pose();
            this.normals = pose.last().normal();
            this.buffers = buffers;
            this.origin = origin;
        }

        @Override
        public VertexConsumer buffer(Layer layer, boolean added) {
            RenderType type = added
                ? PlumeRenderTypes.glow(layer.texture)
                : this.addedPlume ? PlumeRenderTypes.hazeAdded(layer.texture) : PlumeRenderTypes.haze(layer.texture);
            return this.buffers.getBuffer(type);
        }

        @Override
        public boolean seeThrough(boolean added) {
            return !added && !this.addedPlume;
        }

        @Override
        public boolean wraps() {
            return true;
        }

        @Override
        public boolean bothFaces() {
            return false;
        }

        @Override
        public void vertex(VertexConsumer out, Layer layer, boolean seeThrough, Vec3 world, float u, float v, int rgb, float strength) {
            float[] c = colour(rgb, strength, seeThrough);
            Vec3 local = world.subtract(this.origin);
            out.vertex(this.matrix, (float)local.x, (float)local.y, (float)local.z)
                .color(c[0], c[1], c[2], c[3])
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LIGHT)
                .normal(this.normals, 0.0F, 1.0F, 0.0F)
                .endVertex();
        }

        @Override
        public String name() {
            return "added light with the body";
        }
    }

    /** Through the particles: one sheet, see-through, the textures from the particle atlas. */
    private static final class AsParticles implements Target {
        private final VertexConsumer out;
        private final Vec3 camera;
        private final TextureAtlas atlas;
        private final TextureAtlasSprite[] sprites = new TextureAtlasSprite[Layer.values().length];
        /** The pack lights particles with the warm light of a lamp, which bleaches blue and pink to white. */
        private final boolean warm;
        /** The particles write depth: each layer a hair nearer than the one before, so none hides the next. */
        private float lift;

        AsParticles(VertexConsumer out, Vec3 camera) {
            this.out = out;
            this.camera = camera;
            this.warm = Fx.glowDrawnSolid();
            this.atlas = (TextureAtlas)Minecraft.getInstance().getTextureManager().getTexture(TextureAtlas.LOCATION_PARTICLES);
        }

        @Override
        public VertexConsumer buffer(Layer layer, boolean added) {
            return this.out;
        }

        @Override
        public boolean seeThrough(boolean added) {
            return true;
        }

        @Override
        public boolean wraps() {
            return false;
        }

        @Override
        public boolean bothFaces() {
            return true;
        }

        @Override
        public void nextLayer() {
            this.lift += 0.002F;
        }

        @Override
        public void vertex(VertexConsumer out, Layer layer, boolean seeThrough, Vec3 world, float u, float v, int rgb, float strength) {
            TextureAtlasSprite sprite = this.sprites[layer.ordinal()];
            if (sprite == null) {
                sprite = this.sprites[layer.ordinal()] = this.atlas.getSprite(layer.sprite);
            }

            float[] c = colour(this.warm ? againstWarmLight(rgb) : rgb, strength * (this.warm ? WARM_ALPHA : 1.0F), true);
            Vec3 local = world.subtract(this.camera);
            double away = local.length();
            if (away > 0.05) {
                local = local.scale(Math.max(0.0, away - this.lift) / away);
            }

            out.vertex(local.x, local.y, local.z)
                .uv(sprite.getU(u * 16.0F), sprite.getV(v * 16.0F))
                .color(c[0], c[1], c[2], c[3])
                .uv2(this.warm ? EVEN_LIGHT : LIGHT)
                .endVertex();
        }

        @Override
        public String name() {
            return Fx.glowDrawnSolid() ? "particles, the pack draws added light solid" : "particles, seen from inside";
        }
    }

    /** How much of the strength the particles keep under a warm light: more see-through, less like a solid blade. */
    public static final float WARM_ALPHA = 0.65F;
    /** Under a warm light: lit as by a lamp at 14 and no sky, the same by day and by night, never burnt to white. */
    public static final int EVEN_LIGHT = 14 << 4;

    /**
     * The colour to give a particle so that, once lit by a warm lamp light, it still looks the colour wanted: more
     * saturated, and leaning to blue against the orange of the light.
     */
    public static int againstWarmLight(int rgb) {
        float r = (rgb >> 16 & 0xFF) / 255.0F;
        float g = (rgb >> 8 & 0xFF) / 255.0F;
        float b = (rgb & 0xFF) / 255.0F;
        float grey = 0.3F * r + 0.59F * g + 0.11F * b;
        r = Mth.clamp(grey + (r - grey) * 2.2F, 0.0F, 1.0F) * 0.7F;
        g = Mth.clamp(grey + (g - grey) * 2.2F, 0.0F, 1.0F) * 0.92F;
        b = Mth.clamp((grey + (b - grey) * 2.2F) * 1.3F, 0.0F, 1.0F);
        return Math.round(r * 255.0F) << 16 | Math.round(g * 255.0F) << 8 | Math.round(b * 255.0F);
    }

    /**
     * Added light carries its strength in the colour, since black adds nothing; the see-through layers keep their colour
     * and carry it in the alpha.
     */
    private static float[] colour(int rgb, float strength, boolean seeThrough) {
        float s = Mth.clamp(strength, 0.0F, 2.0F);
        float r = (rgb >> 16 & 0xFF) / 255.0F;
        float g = (rgb >> 8 & 0xFF) / 255.0F;
        float b = (rgb & 0xFF) / 255.0F;
        if (seeThrough) {
            return new float[]{r, g, b, Math.min(1.0F, s)};
        }

        return new float[]{Math.min(1.0F, r * s), Math.min(1.0F, g * s), Math.min(1.0F, b * s), 1.0F};
    }

    /** One jet in one frame. */
    private static final class Draw {
        private final PlumeParams p;
        private final PlumeFlow flow;
        private final Target target;
        private final Vec3 nozzle;
        private final Vec3 axis;
        private final float d;
        private final float seconds;
        private final float phase;
        /** Brightness of everything: flicker, the flash of a new turbo, the option. */
        private final float bright;
        private final Camera camera;
        /** 1 seen from the side, 0 from straight behind or ahead, where the strips turn into round glows. */
        private final float side;
        private final float[] disks;
        /** How many disks show, with the last one fading in or out. */
        private final float shown;
        private final float length;
        private final double distance;
        private final int quality;

        Draw(PlumeParams p, PlumeFlow flow, Target target, Vec3 nozzle, Vec3 axis, float d, int seed, float partialTick, float length, double distance) {
            Minecraft mc = Minecraft.getInstance();
            this.p = p;
            this.flow = flow;
            this.target = target;
            this.nozzle = nozzle;
            this.axis = axis;
            this.d = d;
            this.length = length;
            this.distance = distance;
            this.quality = ClientConfig.JET_QUALITY.get();
            this.camera = mc.gameRenderer.getMainCamera();
            this.seconds = mc.level == null ? 0.0F : ((mc.level.getGameTime() % 24000L) + partialTick) / 20.0F;
            this.phase = (seed * 0.6180339F) % 1.0F * Mth.TWO_PI;
            float flicker = 1.0F + p.f("flicker") * (0.6F * Mth.sin(this.seconds * 23.0F + this.phase) + 0.4F * Mth.sin(this.seconds * 37.0F + this.phase * 1.7F));
            this.bright = flicker * (1.0F + 1.5F * flow.flash()) * ClientConfig.JET_INTENSITY.get().floatValue();
            Vec3 sight = nozzle.subtract(this.camera.getPosition()).normalize();
            float along = (float)Math.abs(sight.dot(axis));
            this.side = 1.0F - smooth((along - 0.82F) / 0.14F);
            // Higher up the air is thinner: the disks stand further apart and fewer of them show.
            float high = Mth.clamp((float)((nozzle.y - p.get("altitude_from")) / (p.get("altitude_to") - p.get("altitude_from"))), 0.0F, 1.0F);
            float count = Math.max(0.0F, p.f("disk_count") - p.f("altitude_disks_lost") * high);
            this.disks = new float[Mth.ceil(count)];
            // Going off, the disks go from the tail.
            this.shown = count * flow.on();
            float spread = 1.0F + p.f("altitude_spacing") * high;
            float at = p.f("disk_first") * spread;
            float gap = p.f("disk_spacing") * spread;
            for (int k = 0; k < this.disks.length; k++) {
                this.disks[k] = at;
                at += gap;
                gap *= 1.0F - p.f("disk_shrink");
            }
        }

        void all() {
            if (this.distance > FAR) {
                this.far();
                return;
            }

            if (this.length > 0.001F) {
                this.plume();
                if (this.distance <= NEAR) {
                    this.core();
                    this.mach();
                }
            }

            this.mouth();
        }

        /** Very far: one long glow and the nozzle. */
        private void far() {
            float length = this.p.f("plume_length") * this.length;
            if (length > 0.001F) {
                int from = this.p.colour("plume_color_start");
                int to = this.p.colour("plume_color_end");
                float strength = (this.p.f("plume_intensity") + 0.3F * this.p.f("core_intensity")) * this.bright;
                this.strip(Layer.GLOW, false, length, t -> new float[]{this.p.f("plume_width") * 1.2F, mix(from, to, t), strength * (1.0F - smooth((t - 0.6F) / 0.4F)), t * 0.999F});
            }

            this.mouth();
        }

        /** 1 on a disk, 0 halfway between two: where the core is full and bright. */
        private float onDisk(float alongD) {
            float best = 0.0F;
            for (int k = 0; k < this.disks.length; k++) {
                float gap = k + 1 < this.disks.length ? this.disks[k + 1] - this.disks[k] : (k > 0 ? this.disks[k] - this.disks[k - 1] : 1.0F);
                float x = (alongD - this.disks[k]) / (0.35F * gap);
                best = Math.max(best, (float)Math.exp(-x * x) * Mth.clamp(this.shown - k, 0.0F, 1.0F));
            }

            return best;
        }

        private void plume() {
            float length = this.p.f("plume_length") * this.length;
            if (length <= 0.001F) {
                return;
            }

            float fade = Math.max(0.05F, this.p.f("plume_fade"));
            float repeat = Math.max(0.5F, this.p.f("plume_repeat"));
            float flow = this.seconds * this.p.f("scroll") / repeat;
            int from = this.p.colour("plume_color_start");
            int to = this.p.colour("plume_color_end");
            float strength = this.p.f("plume_intensity") * this.bright;
            Strip strip = t -> {
                float width = t < 0.5F
                    ? Mth.lerp(t / 0.5F, this.p.f("plume_width"), this.p.f("plume_width_mid"))
                    : Mth.lerp((t - 0.5F) / 0.5F, this.p.f("plume_width_mid"), this.p.f("plume_width_end"));
                float tail = t < 1.0F - fade ? 1.0F : 1.0F - smooth((t - (1.0F - fade)) / fade);
                return new float[]{width, mix(from, to, t), strength * tail, t * length / repeat - flow};
            };
            this.strip(Layer.PLUME, false, length, strip);
            // From straight behind the strip is a line: round glows along it take over.
            if (this.side < 1.0F) {
                for (float t : END_ON[this.quality]) {
                    float[] at = strip.at(t);
                    this.facing(Layer.GLOW, this.point(t * length), at[0] * 1.2F * this.d, (int)at[1], at[2] * 1.4F * (1.0F - this.side));
                }
            }
        }

        private void core() {
            float length = this.p.f("core_length") * this.length;
            if (length <= 0.001F) {
                return;
            }

            float flow = this.seconds * this.p.f("scroll") * this.p.f("core_scroll") / 2.0F;
            int from = this.p.colour("core_color_start");
            int to = this.p.colour("core_color_end");
            float strength = this.p.f("core_intensity") * this.bright;
            float pinch = this.p.f("core_pinch");
            float darken = this.p.f("core_darken");
            boolean disks = this.disks.length > 0;
            Strip strip = t -> {
                float alongD = t * length;
                // Between the disks the core is narrower and a little darker: the alternation makes the diamonds.
                float near = disks ? this.onDisk(alongD) : 1.0F;
                float width = Mth.lerp(t, this.p.f("core_width"), this.p.f("core_width_end")) * (1.0F - pinch * (1.0F - near));
                float end = 1.0F - smooth((t - 0.7F) / 0.3F);
                return new float[]{width, mix(from, to, t), strength * end * (1.0F - darken * (1.0F - near)), alongD / 2.0F - flow};
            };
            this.strip(Layer.CORE, true, length, strip);
            // The first stretch twice: the sum is what lights up the bloom of the pack.
            float twice = Math.min(length, this.p.f("core_double") * this.length);
            if (twice > 0.001F && this.quality > 0) {
                this.strip(Layer.CORE, true, twice, t -> strip.at(t * twice / length));
            }
        }

        private void mach() {
            float length = Math.max(this.p.f("plume_length"), this.p.f("core_length")) * this.length;
            float size = this.p.f("disk_size");
            float light = this.p.f("disk_intensity");
            int from = this.p.colour("disk_color_start");
            int to = this.p.colour("disk_color_end");
            for (int k = 0; k < this.disks.length; k++) {
                float at = this.disks[k];
                float there = Mth.clamp(this.shown - k, 0.0F, 1.0F);
                if (at > length || there <= 0.0F) {
                    break;
                }

                // A little unsteady, each disk on its own; they stand still, only the plume flows.
                float wobble = Mth.sin(this.seconds * 17.0F + k * 2.1F + this.phase);
                float shake = Mth.sin(this.seconds * 29.0F + k * 1.3F + this.phase * 0.7F);
                float gap = k + 1 < this.disks.length ? this.disks[k + 1] - at : this.p.f("disk_spacing");
                Vec3 centre = this.point(at + wobble * this.p.f("disk_jitter") * gap);
                float strength = light * there * (1.0F + this.p.f("disk_flicker") * shake) * this.bright;
                int rgb = mix(from, to, this.disks.length > 1 ? (float)k / (this.disks.length - 1) : 0.0F);
                float wide = size * this.d;
                this.facing(Layer.GLOW, centre, wide * 1.3F, rgb, strength * 0.6F);
                if (this.quality > 0) {
                    this.across(Layer.DISK, centre, wide, rgb, strength * this.side);
                }

                size *= this.p.f("disk_size_step");
                light *= this.p.f("disk_intensity_step");
            }
        }

        /** The nozzle: a bright disc set inside it and a glow around it; it stays hot a little after the jet is gone. */
        private void mouth() {
            float strength = this.p.f("nozzle_intensity") * Math.max(this.flow.on(), 0.6F * this.flow.hot()) * this.bright;
            int inside = this.p.colour("nozzle_color_in");
            int outside = this.p.colour("nozzle_color_out");
            float size = this.p.f("nozzle_size") * this.d;
            this.across(Layer.DISK, this.point(-0.12F), 0.85F * this.d, inside, strength);
            this.facing(Layer.GLOW, this.point(0.05F), size, outside, strength * 0.8F);
            this.facing(Layer.GLOW, this.point(0.05F), size * 0.5F, inside, strength * 0.7F);
        }

        /** A point on the axis, so many diameters past the nozzle. */
        private Vec3 point(float alongD) {
            return this.nozzle.add(this.axis.scale(alongD * this.d));
        }

        /**
         * A strip along the axis, turned towards the eye, in pieces so its colour and width change smoothly. Where the
         * texture cannot repeat by itself the pieces are cut where it starts again.
         */
        private void strip(Layer layer, boolean added, float lengthD, Strip strip) {
            if (this.side <= 0.001F) {
                return;
            }

            VertexConsumer out = this.target.buffer(layer, added);
            boolean seeThrough = this.target.seeThrough(added);
            this.target.nextLayer();
            Vec3 eye = this.camera.getPosition();
            int pieces = SEGMENTS[this.quality];
            float[] previous = null;
            Vec3 previousAt = null;
            Vec3 previousSide = null;
            for (int i = 0; i <= pieces; i++) {
                float t = (float)i / pieces;
                float[] now = strip.at(t);
                Vec3 at = this.point(t * lengthD);
                Vec3 side = across(this.axis, at.subtract(eye)).scale(now[0] * this.d / 2.0F);
                if (previous != null && (previous[2] > 0.002F || now[2] > 0.002F)) {
                    if (this.target.wraps() || previous[3] == now[3]) {
                        this.piece(out, layer, seeThrough, previousAt, previousSide, previous, previous[3], at, side, now, now[3]);
                    } else {
                        // Cut where the texture starts again, so each part takes its own stretch of it.
                        float low = Math.min(previous[3], now[3]);
                        float high = Math.max(previous[3], now[3]);
                        for (int k = Mth.floor(low); k < high; k++) {
                            float v0 = Math.max(low, k);
                            float v1 = Math.min(high, k + 1);
                            float f0 = (v0 - previous[3]) / (now[3] - previous[3]);
                            float f1 = (v1 - previous[3]) / (now[3] - previous[3]);
                            this.piece(
                                out, layer, seeThrough,
                                previousAt.lerp(at, f0), previousSide.lerp(side, f0), lerp(previous, now, f0), v0 - k,
                                previousAt.lerp(at, f1), previousSide.lerp(side, f1), lerp(previous, now, f1), v1 - k
                            );
                        }
                    }
                }

                previous = now;
                previousAt = at;
                previousSide = side;
            }
        }

        private void piece(VertexConsumer out, Layer layer, boolean seeThrough, Vec3 a, Vec3 aSide, float[] aLook, float aV, Vec3 b, Vec3 bSide, float[] bLook, float bV) {
            float sa = aLook[2] * this.side;
            float sb = bLook[2] * this.side;
            this.quad(
                out, layer, seeThrough,
                new Vec3[]{a.subtract(aSide), a.add(aSide), b.add(bSide), b.subtract(bSide)},
                new float[]{0.0F, 1.0F, 1.0F, 0.0F}, new float[]{aV, aV, bV, bV},
                new int[]{(int)aLook[1], (int)aLook[1], (int)bLook[1], (int)bLook[1]}, new float[]{sa, sa, sb, sb}
            );
        }

        private void quad(VertexConsumer out, Layer layer, boolean seeThrough, Vec3[] at, float[] u, float[] v, int[] rgb, float[] strength) {
            for (int i = 0; i < 4; i++) {
                this.target.vertex(out, layer, seeThrough, at[i], u[i], v[i], rgb[i], strength[i]);
            }

            if (this.target.bothFaces()) {
                for (int i = 3; i >= 0; i--) {
                    this.target.vertex(out, layer, seeThrough, at[i], u[i], v[i], rgb[i], strength[i]);
                }
            }
        }

        private static float[] lerp(float[] a, float[] b, float f) {
            return new float[]{Mth.lerp(f, a[0], b[0]), mix((int)a[1], (int)b[1], f), Mth.lerp(f, a[2], b[2]), Mth.lerp(f, a[3], b[3])};
        }

        /** A square turned towards the eye. */
        private void facing(Layer layer, Vec3 centre, float size, int rgb, float strength) {
            if (strength <= 0.002F) {
                return;
            }

            Vector3f left = this.camera.getLeftVector();
            Vector3f up = this.camera.getUpVector();
            this.square(layer, centre, new Vec3(left.x(), left.y(), left.z()), new Vec3(up.x(), up.y(), up.z()), size / 2.0F, rgb, strength);
        }

        /** A square across the axis, like a slice of the jet. */
        private void across(Layer layer, Vec3 centre, float size, int rgb, float strength) {
            if (strength <= 0.002F) {
                return;
            }

            Vec3 u = across(this.axis, Math.abs(this.axis.y) < 0.9 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.0, 0.0));
            Vec3 v = this.axis.cross(u).normalize();
            this.square(layer, centre, u, v, size / 2.0F, rgb, strength);
        }

        private void square(Layer layer, Vec3 centre, Vec3 u, Vec3 v, float half, int rgb, float strength) {
            VertexConsumer out = this.target.buffer(layer, true);
            boolean seeThrough = this.target.seeThrough(true);
            this.target.nextLayer();
            Vec3 a = u.scale(half);
            Vec3 b = v.scale(half);
            this.quad(
                out, layer, seeThrough,
                new Vec3[]{centre.subtract(a).subtract(b), centre.add(a).subtract(b), centre.add(a).add(b), centre.subtract(a).add(b)},
                new float[]{0.0F, 1.0F, 1.0F, 0.0F}, new float[]{1.0F, 1.0F, 0.0F, 0.0F},
                new int[]{rgb, rgb, rgb, rgb}, new float[]{strength, strength, strength, strength}
            );
        }

        /** Across the axis and across the line of sight; when they line up, any way across the axis. */
        private static Vec3 across(Vec3 axis, Vec3 sight) {
            Vec3 side = axis.cross(sight);
            if (side.lengthSqr() < 1.0E-8) {
                side = axis.cross(Math.abs(axis.y) < 0.9 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.0, 0.0));
            }

            return side.normalize();
        }

        private static float smooth(float t) {
            float x = Mth.clamp(t, 0.0F, 1.0F);
            return x * x * (3.0F - 2.0F * x);
        }

        private static int mix(int a, int b, float t) {
            return PlumeParams.blend(a, b, t);
        }
    }
}
