package com.starksolution.client.render.block;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.logging.LogUtils;
import com.starksolution.StarkSolution;
import com.starksolution.block.GlassMirror;
import com.starksolution.client.fx.Fx;
import com.starksolution.config.ClientConfig;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The glass of the cases in the pass of the particles, which every pack draws see-through: with shaders the panes
 * themselves (some packs make the see-through things of block entities opaque), and always the faint reflection of
 * oneself standing in front of one. The cases hand in their glass while they are drawn; it goes out at the end of the frame.
 */
@Mod.EventBusSubscriber(modid = StarkSolution.MOD_ID, value = Dist.CLIENT)
public final class GlassPass {
    /** How far in front of the glass one still sees oneself, in blocks; the last ones fade. */
    private static final double REACH = 4.0;
    private static final double FADE = 1.5;
    /** How strong the reflection is up close: glass gives back little of the light. Packs light the particles more, so less with shaders. */
    private static final float STRENGTH = 0.2F;
    private static final float WITH_SHADERS = 0.8F;
    /** The particles drop what is fainter than a tenth: a reflection that faint is not drawn at all. */
    private static final float FAINTEST = 0.11F;
    /** The reflection lies in front of the glass, never behind it: the nearest of it this much more, the farthest none. */
    private static final double LIFT = 0.004;
    private static final double SLAB = 0.08;
    /** How far from the glass a thing must be to get no nearer than the glass itself. */
    private static final double DEEP = 5.0;
    /** Corners as caught from the model: x y z u v r g b a, normal x y z, light. */
    private static final int CAUGHT = 13;
    /** Corners as drawn: x y z u v r g b a light. */
    private static final int DRAWN = 10;
    private static final Pattern TEXTURE = Pattern.compile("Optional\\[([a-z0-9_.-]+:[a-z0-9_./-]+)\\]");
    private static final ResourceLocation UNDRAWN = new ResourceLocation(StarkSolution.MOD_ID, "undrawn");
    private static final Map<RenderType, ResourceLocation> TEXTURES = new IdentityHashMap<>();
    private static final List<Pane> PANES = new ArrayList<>();
    private static final List<Pane> SHEETS = new ArrayList<>();
    private static final Map<ResourceLocation, Floats> REFLECTIONS = new LinkedHashMap<>();
    private static boolean warned;
    /** Oneself as drawn this frame, caught before the world is drawn, and where one stood. */
    private static List<Caught> model = List.of();
    private static Vec3 feet = Vec3.ZERO;

    static final ParticleRenderType TYPE = new ParticleRenderType() {
        @Override
        public void begin(BufferBuilder builder, TextureManager textures) {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            // Seen from both sides, and a mirror turns faces over.
            RenderSystem.disableCull();
            RenderSystem.depthMask(false);
            RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_BLOCKS);
            builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
        }

        @Override
        public void end(Tesselator tesselator) {
            RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_BLOCKS);
            tesselator.end();
            if (!REFLECTIONS.isEmpty()) {
                // First only how near each bit is, then the colour of the nearest alone: what is behind in the mirror stays hidden.
                RenderSystem.colorMask(false, false, false, false);
                RenderSystem.depthMask(true);
                reflections(tesselator);
                RenderSystem.colorMask(true, true, true, true);
                RenderSystem.depthMask(false);
                reflections(tesselator);
            }

            REFLECTIONS.clear();
            RenderSystem.depthMask(true);
            RenderSystem.enableCull();
        }

        private void reflections(Tesselator tesselator) {
            for (Map.Entry<ResourceLocation, Floats> reflection : REFLECTIONS.entrySet()) {
                Floats corners = reflection.getValue();
                if (corners.size == 0) {
                    continue;
                }

                RenderSystem.setShaderTexture(0, reflection.getKey());
                BufferBuilder builder = tesselator.getBuilder();
                builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
                float[] f = corners.values;
                for (int i = 0; i + DRAWN <= corners.size; i += DRAWN) {
                    builder.vertex(f[i], f[i + 1], f[i + 2]).uv(f[i + 3], f[i + 4]).color(f[i + 5], f[i + 6], f[i + 7], f[i + 8])
                        .uv2(Float.floatToRawIntBits(f[i + 9])).endVertex();
                }

                tesselator.end();
            }
        }

        @Override
        public String toString() {
            return StarkSolution.MOD_ID + ":case_glass";
        }
    };

    private GlassPass() {
    }

    /** A pane of glass of a case, drawn here instead of with the case. Corners are seen from the middle of the block's floor, turned by angle. */
    static void pane(BlockPos pos, float angle, float left, float right, float low, float high, float z, float u0, float u1, float v0, float v1, int light) {
        if (GlassParticle.keep()) {
            PANES.add(new Pane(pos, angle, left, right, low, high, z, u0, u1, v0, v1, light));
        }
    }

    /** The glass in front of a case, which mirrors whoever stands before it. */
    static void mirror(BlockPos pos, float angle, float left, float right, float low, float high, float z) {
        Minecraft mc = Minecraft.getInstance();
        if (!ClientConfig.CASE_REFLECTION.get() || mc.player == null
            || mc.player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5) > (REACH + 2.0) * (REACH + 2.0)) {
            return;
        }

        if (GlassParticle.keep()) {
            SHEETS.add(new Pane(pos, angle, left, right, low, high, z, 0.0F, 0.0F, 0.0F, 0.0F, 0));
        }
    }

    @SubscribeEvent
    public static void frame(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            boolean wanted = !SHEETS.isEmpty();
            PANES.clear();
            SHEETS.clear();
            REFLECTIONS.clear();
            model = List.of();
            // Oneself is caught before the world is drawn, when a glass in front wanted one the frame before: drawn in the
            // middle of the world, a suit leaves the pack's state of the things drawn after it wrong (a suit in a case vanished).
            Player player = Minecraft.getInstance().player;
            if (wanted && player != null && !player.isInvisible() && !player.isSpectator()) {
                model = capture(player, event.renderTickTime);
                feet = player.getPosition(event.renderTickTime);
            }
        }
    }

    private static void draw(VertexConsumer out, Camera camera) {
        Vec3 eye = camera.getPosition();
        for (Pane pane : PANES) {
            Quaternionf turn = new Quaternionf().rotationY(pane.angle * Mth.DEG_TO_RAD);
            corner(out, pane, turn, eye, pane.left, pane.low, pane.u0, pane.v0);
            corner(out, pane, turn, eye, pane.right, pane.low, pane.u1, pane.v0);
            corner(out, pane, turn, eye, pane.right, pane.high, pane.u1, pane.v1);
            corner(out, pane, turn, eye, pane.left, pane.high, pane.u0, pane.v1);
        }

        REFLECTIONS.clear();
        if (!SHEETS.isEmpty() && !model.isEmpty()) {
            reflect(eye);
        }
    }

    private static void corner(VertexConsumer out, Pane pane, Quaternionf turn, Vec3 eye, float x, float y, float u, float v) {
        Vector3f at = turn.transform(new Vector3f(x, y, pane.z));
        out.vertex(pane.pos.getX() + 0.5 + at.x - eye.x, pane.pos.getY() + at.y - eye.y, pane.pos.getZ() + 0.5 + at.z - eye.z)
            .uv(u, v).color(255, 255, 255, 255).uv2(pane.light).endVertex();
    }

    /** Oneself, mirrored on every glass one stands in front of. */
    private static void reflect(Vec3 eye) {
        Vec3 chest = feet.add(0.0, 1.1, 0.0);
        List<GlassMirror> mirrors = new ArrayList<>();
        List<Float> strengths = new ArrayList<>();
        for (Pane sheet : SHEETS) {
            GlassMirror mirror = sheet.mirror(eye);
            double ahead = mirror.ahead(chest);
            float strength = STRENGTH * (Fx.shaders() ? WITH_SHADERS : 1.0F) * (float)Mth.clamp((REACH - ahead) / FADE, 0.0, 1.0);
            if (mirror.seen() && ahead > 0.05 && strength >= FAINTEST) {
                mirrors.add(mirror);
                strengths.add(strength);
            }
        }

        if (mirrors.isEmpty()) {
            return;
        }

        for (int m = 0; m < mirrors.size(); m++) {
            GlassMirror mirror = mirrors.get(m);
            float strength = strengths.get(m);
            for (Caught part : model) {
                Floats drawn = REFLECTIONS.computeIfAbsent(part.texture, texture -> new Floats());
                mirror(mirror, part.corners, feet, eye, strength, drawn);
            }
        }
    }

    private static void mirror(GlassMirror mirror, Floats caught, Vec3 feet, Vec3 eye, float strength, Floats drawn) {
        float[] f = caught.values;
        List<double[]> polygon = new ArrayList<>(4);
        for (int quad = 0; quad + 4 * CAUGHT <= caught.size; quad += 4 * CAUGHT) {
            polygon.clear();
            Vec3 centre = Vec3.ZERO;
            for (int k = 0; k < 4; k++) {
                int i = quad + k * CAUGHT;
                Vec3 at = feet.add(f[i], f[i + 1], f[i + 2]);
                double[] onGlass = mirror.onGlass(at);
                if (onGlass == null) {
                    break;
                }

                centre = centre.add(at.scale(0.25));
                polygon.add(new double[]{onGlass[0], onGlass[1], f[i + 3], f[i + 4], f[i + 5], f[i + 6], f[i + 7], f[i + 8], mirror.ahead(at)});
            }

            if (polygon.size() < 4 || !mirror.facesEye(centre, new Vec3(f[quad + 9], f[quad + 10], f[quad + 11]))) {
                continue;
            }

            List<double[]> kept = mirror.clip(polygon);
            float light = f[quad + 12];
            // Cut corners make up to eight sides: drawn as quads around the first corner, the last one folded.
            for (int i = 1; i + 1 < kept.size(); i += 2) {
                put(drawn, mirror, eye, kept.get(0), strength, light);
                put(drawn, mirror, eye, kept.get(i), strength, light);
                put(drawn, mirror, eye, kept.get(i + 1), strength, light);
                put(drawn, mirror, eye, kept.get(Math.min(i + 2, kept.size() - 1)), strength, light);
            }
        }
    }

    private static void put(Floats drawn, GlassMirror mirror, Vec3 eye, double[] corner, float strength, float light) {
        Vec3 at = mirror.towardEye(corner[0], corner[1], LIFT + SLAB * Mth.clamp(1.0 - corner[8] / DEEP, 0.0, 1.0)).subtract(eye);
        // A little colder than the thing itself, as glass gives it back.
        drawn.add((float)at.x, (float)at.y, (float)at.z, (float)corner[2], (float)corner[3],
            (float)corner[4] * 0.86F, (float)corner[5] * 0.93F, (float)corner[6], (float)corner[7] * strength, light);
    }

    /** The player as the game draws it this frame, caught instead of drawn, by texture; seen from the feet. */
    private static List<Caught> capture(Player player, float partialTick) {
        List<Caught> model = new ArrayList<>();
        Map<RenderType, VertexConsumer> catches = new IdentityHashMap<>();
        Catch dropped = new Catch(null);
        MultiBufferSource source = type -> catches.computeIfAbsent(type, kind -> {
            ResourceLocation texture = texture(kind);
            if (texture == null) {
                return dropped;
            }

            Caught part = new Caught(texture, new Floats());
            model.add(part);
            return new Catch(part.corners);
        });
        var dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        com.starksolution.client.render.SuitArmorRenderer.redirect(source);
        try {
            dispatcher.render(player, 0.0, 0.0, 0.0, Mth.lerp(partialTick, player.yRotO, player.getYRot()), partialTick, new PoseStack(), source,
                dispatcher.getPackedLightCoords(player, partialTick));
        } catch (RuntimeException failed) {
            if (!warned) {
                warned = true;
                LogUtils.getLogger().warn("The reflection in the glass of the cases could not be drawn", failed);
            }

            return List.of();
        } finally {
            com.starksolution.client.render.SuitArmorRenderer.redirect(null);
        }

        // Under a suit one's own skin is hidden: flat on the glass it would show through the plates.
        if (player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).getItem() instanceof com.starksolution.item.SuitArmorItem
            && player instanceof net.minecraft.client.player.AbstractClientPlayer client) {
            ResourceLocation skin = client.getSkinTextureLocation();
            model.removeIf(part -> part.texture.equals(skin));
        }

        return model;
    }

    /** The picture a kind of drawing paints with; null for what a reflection leaves out (shadow, glint, text, lines). */
    private static ResourceLocation texture(RenderType type) {
        if (TEXTURES.size() > 512) {
            TEXTURES.clear();
        }

        ResourceLocation found = TEXTURES.computeIfAbsent(type, kind -> {
            String said = kind.toString();
            int name = said.indexOf("RenderType[");
            String called = name < 0 ? "" : said.substring(name + 11, Math.max(name + 11, said.indexOf(':', name)));
            boolean left = kind.mode() != VertexFormat.Mode.QUADS || called.startsWith("text") || said.contains("glint") || said.contains("shadow")
                || said.contains("lines") || said.contains("lightning") || said.contains("leash") || said.contains("crumbling");
            Matcher texture = TEXTURE.matcher(said);
            return !left && texture.find() ? new ResourceLocation(texture.group(1)) : UNDRAWN;
        });
        return found == UNDRAWN ? null : found;
    }

    private record Pane(BlockPos pos, float angle, float left, float right, float low, float high, float z, float u0, float u1, float v0, float v1, int light) {
        GlassMirror mirror(Vec3 eye) {
            Quaternionf turn = new Quaternionf().rotationY(this.angle * Mth.DEG_TO_RAD);
            Vector3f across = turn.transform(new Vector3f(1.0F, 0.0F, 0.0F));
            Vector3f out = turn.transform(new Vector3f(0.0F, 0.0F, 1.0F));
            Vec3 outward = new Vec3(out.x, out.y, out.z);
            Vec3 origin = new Vec3(this.pos.getX() + 0.5, this.pos.getY(), this.pos.getZ() + 0.5).add(outward.scale(this.z));
            return new GlassMirror(origin, new Vec3(across.x, across.y, across.z), new Vec3(0.0, 1.0, 0.0), outward, this.left, this.right, this.low, this.high, eye);
        }
    }

    private record Caught(ResourceLocation texture, Floats corners) {
    }

    /** Floats in a row that grows. */
    private static final class Floats {
        private float[] values = new float[256];
        private int size;

        void add(float... more) {
            if (this.size + more.length > this.values.length) {
                this.values = Arrays.copyOf(this.values, Math.max(this.values.length * 2, this.size + more.length));
            }

            System.arraycopy(more, 0, this.values, this.size, more.length);
            this.size += more.length;
        }
    }

    /** Takes down the corners the game draws instead of drawing them; with nowhere to put them, forgets them. */
    private static final class Catch implements VertexConsumer {
        private final Floats into;
        private float x;
        private float y;
        private float z;
        private float u;
        private float v;
        private float nx;
        private float ny;
        private float nz;
        private float r = 1.0F;
        private float g = 1.0F;
        private float b = 1.0F;
        private float a = 1.0F;
        private int light;
        private boolean fixed;
        private final float[] fixedColor = new float[4];

        Catch(Floats into) {
            this.into = into;
        }

        @Override
        public VertexConsumer vertex(double x, double y, double z) {
            this.x = (float)x;
            this.y = (float)y;
            this.z = (float)z;
            return this;
        }

        @Override
        public VertexConsumer color(int r, int g, int b, int a) {
            this.r = r / 255.0F;
            this.g = g / 255.0F;
            this.b = b / 255.0F;
            this.a = a / 255.0F;
            return this;
        }

        @Override
        public VertexConsumer uv(float u, float v) {
            this.u = u;
            this.v = v;
            return this;
        }

        @Override
        public VertexConsumer overlayCoords(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer uv2(int u, int v) {
            this.light = u & 0xFFFF | (v & 0xFFFF) << 16;
            return this;
        }

        @Override
        public VertexConsumer normal(float x, float y, float z) {
            this.nx = x;
            this.ny = y;
            this.nz = z;
            return this;
        }

        @Override
        public void endVertex() {
            if (this.into == null) {
                return;
            }

            float[] c = this.fixed ? this.fixedColor : new float[]{this.r, this.g, this.b, this.a};
            this.into.add(this.x, this.y, this.z, this.u, this.v, c[0], c[1], c[2], c[3], this.nx, this.ny, this.nz, Float.intBitsToFloat(this.light));
        }

        @Override
        public void defaultColor(int r, int g, int b, int a) {
            this.fixed = true;
            this.fixedColor[0] = r / 255.0F;
            this.fixedColor[1] = g / 255.0F;
            this.fixedColor[2] = b / 255.0F;
            this.fixedColor[3] = a / 255.0F;
        }

        @Override
        public void unsetDefaultColor() {
            this.fixed = false;
        }
    }

    /** Stands for all the glass in the pass of the particles; goes away when no case has handed any in for a while. */
    private static final class GlassParticle extends Particle {
        private static GlassParticle live;
        private int idle;

        private GlassParticle(ClientLevel level) {
            super(level, 0.0, 0.0, 0.0);
            this.lifetime = Integer.MAX_VALUE;
            this.hasPhysics = false;
            this.gravity = 0.0F;
        }

        /** Makes sure the glass handed in now is drawn; false while the pack draws its shadows, where glass casts none. */
        static boolean keep() {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null || Fx.shadowPass()) {
                return false;
            }

            if (live == null || !live.isAlive() || live.level != mc.level) {
                live = new GlassParticle(mc.level);
                mc.particleEngine.add(live);
            }

            live.idle = 0;
            return true;
        }

        @Override
        public void tick() {
            if (++this.idle > 40) {
                this.remove();
            }
        }

        @Override
        public void render(VertexConsumer out, Camera camera, float partialTick) {
            draw(out, camera);
        }

        @Override
        public ParticleRenderType getRenderType() {
            return TYPE;
        }

        @Override
        public boolean shouldCull() {
            return false;
        }
    }
}
