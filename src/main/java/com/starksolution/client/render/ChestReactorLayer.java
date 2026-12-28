package com.starksolution.client.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starksolution.StarkSolution;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.energy.ChestReactor;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.recall.SuitPiece;
import com.starksolution.suit.SuitDefinition;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;

/**
 * The reactor in the chest of a player, a solid body with walls of its own. Alone it is set into the skin, or into the jacket over it;
 * while a nanotech suit grows it rides out to the place it has on the armor, whose own reactor takes over when the chest is done.
 */
public final class ChestReactorLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    // In pixels, like everything below.
    private static final float SKIN = 2.0F;
    private static final float JACKET = 0.25F;
    private static final float SUNK = 0.25F;
    private static final float STANDS_OUT = 0.9F;
    /** The surface of an ordinary chestplate. */
    private static final float PLATE = 3.0F;
    /** The share of the chest that grows, or melts, while the reactor moves. */
    private static final float RIDE = 0.25F;
    private static final Seat BODY = new Seat(SKIN + STANDS_OUT, 4.0F, 2.6F);
    private static final Map<String, Seat> SUITS = new HashMap<>();
    private static final Map<ResourceLocation, List<Wall>> WALLS = new HashMap<>();

    /** Where the front of a reactor is: how far out, how far below the neck, half its side. */
    private record Seat(float front, float y, float half) {
        Seat toward(Seat other, float t) {
            return new Seat(Mth.lerp(t, this.front, other.front), Mth.lerp(t, this.y, other.y), Mth.lerp(t, this.half, other.half));
        }
    }

    /** One side of a texel at the rim: from and to along the outline, both from 0 to 1, and the colour it has. */
    private record Wall(float x0, float y0, float x1, float y1, float u, float v, float nx, float ny) {
    }

    public ChestReactorLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    /** While this is true the reactor of the armor is not drawn: the one of the player is on its way to its place. */
    static boolean replaces(Entity entity) {
        return entity instanceof Player player && StarkPlayerData.get(player).map(data -> data.reactor().installed()).orElse(false);
    }

    @Override
    public void render(
        PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing, float limbAmount, float partialTick, float age, float yaw, float pitch
    ) {
        ChestReactor reactor = StarkPlayerData.get(player).map(StarkPlayerData::reactor).orElse(null);
        if (reactor == null || !reactor.installed() || player.isInvisible()) {
            return;
        }
        boolean jacket = player.isModelPartShown(PlayerModelPart.JACKET);
        float surface = jacket ? SKIN + JACKET : SKIN;
        Seat seat = new Seat(surface + STANDS_OUT, BODY.y, BODY.half);
        float base = surface - SUNK;
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        boolean covered = false;
        if (chest.getItem() instanceof SuitArmorItem armor) {
            NanoFormation.Cut[] cuts = NanoFormation.applies(armor.definition()) ? NanoFormation.progress(player, EquipmentSlot.CHEST, chest, NanoFormation.now()) : null;
            NanoFormation.Cut cut = cuts == null ? null : cuts[SuitPiece.CHEST.ordinal()];
            if (cut == null) {
                return;
            }
            // The first plates close right around it: it has to be out by then, or they would swallow it.
            float t = Math.min(1.0F, (cut.melt() ? 1.0F - cut.progress() : cut.progress()) / RIDE);
            seat = seat.toward(onSuit(armor.definition()), t * t * (3.0F - 2.0F * t));
        } else {
            covered = chest.getItem() instanceof ArmorItem;
        }
        pose.pushPose();
        this.getParentModel().body.translateAndRotate(pose);
        String path = "textures/entity/" + (reactor.nano() != null ? "nano_reactor_" + reactor.nano().id() : "chest_reactor_" + reactor.level());
        float strength = reactor.exhausted() || reactor.out() && !(chest.getItem() instanceof SuitArmorItem) ? 0.12F : 0.45F + 0.55F * reactor.ratio();
        strength *= 0.92F + 0.08F * Mth.sin(age * 0.15F);
        VertexConsumer glow;
        if (covered) {
            // Only what shines through the plate.
            seat = new Seat(PLATE, seat.y, seat.half * 0.75F);
            strength *= 0.22F;
        } else {
            ResourceLocation texture = StarkSolution.id(path + ".png");
            VertexConsumer frame = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
            front(pose, frame, seat, 0.0F, light, 1.0F);
            for (Wall wall : WALLS.computeIfAbsent(texture, ChestReactorLayer::outline)) {
                side(pose, frame, seat, base, wall, light);
            }
        }
        glow = buffers.getBuffer(com.starksolution.client.fx.Fx.glow(StarkSolution.id(path + "_glow.png")));
        front(pose, glow, seat, 0.02F, LightTexture.FULL_BRIGHT, strength);
        pose.popPose();
    }

    private static Seat onSuit(SuitDefinition suit) {
        return SUITS.computeIfAbsent(suit.id(), id -> {
            BakedGeoModel model = GeckoLibCache.getBakedModels().get(StarkSolution.id("geo/armor/" + id + ".geo.json"));
            float front = 0.0F;
            float low = Float.MAX_VALUE;
            float high = -Float.MAX_VALUE;
            float half = 0.0F;
            if (model != null && model.getBone("reactor").isPresent()) {
                for (GeoCube cube : model.getBone("reactor").get().getCubes()) {
                    for (GeoQuad quad : cube.quads()) {
                        for (GeoVertex vertex : quad == null ? new GeoVertex[0] : quad.vertices()) {
                            front = Math.max(front, -vertex.position().z() * 16.0F);
                            low = Math.min(low, vertex.position().y() * 16.0F);
                            high = Math.max(high, vertex.position().y() * 16.0F);
                            half = Math.max(half, Math.abs(vertex.position().x() * 16.0F));
                        }
                    }
                }
            }
            return front == 0.0F ? BODY : new Seat(front, 24.0F - (low + high) / 2.0F, half);
        });
    }

    /** Every texel side that has nothing beside it. */
    private static List<Wall> outline(ResourceLocation texture) {
        List<Wall> walls = new ArrayList<>();
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(texture); NativeImage image = NativeImage.read(in)) {
            int size = image.getWidth();
            for (int y = 0; y < size; y++) {
                for (int x = 0; x < size; x++) {
                    if (solid(image, x, y)) {
                        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                            if (!solid(image, x + d[0], y + d[1])) {
                                float x0 = d[0] == 1 ? x + 1 : x;
                                float y0 = d[1] == 1 ? y + 1 : y;
                                walls.add(new Wall(x0 / size, y0 / size, (x0 + Math.abs(d[1])) / size, (y0 + Math.abs(d[0])) / size, (x + 0.5F) / size, (y + 0.5F) / size, d[0], d[1]));
                            }
                        }
                    }
                }
            }
        } catch (java.io.IOException e) {
            StarkSolution.LOGGER.warn("No outline for {}", texture, e);
        }
        return walls;
    }

    private static boolean solid(NativeImage image, int x, int y) {
        return x >= 0 && y >= 0 && x < image.getWidth() && y < image.getHeight() && (image.getPixelRGBA(x, y) >>> 24) > 25;
    }

    private static void front(PoseStack pose, VertexConsumer buffer, Seat seat, float lift, int light, float shade) {
        float x = seat.half / 16.0F;
        float top = (seat.y - seat.half) / 16.0F;
        float bottom = (seat.y + seat.half) / 16.0F;
        float z = -(seat.front + lift) / 16.0F;
        vertex(pose, buffer, -x, top, z, 0.0F, 0.0F, light, shade, 0.0F, 0.0F, -1.0F);
        vertex(pose, buffer, -x, bottom, z, 0.0F, 1.0F, light, shade, 0.0F, 0.0F, -1.0F);
        vertex(pose, buffer, x, bottom, z, 1.0F, 1.0F, light, shade, 0.0F, 0.0F, -1.0F);
        vertex(pose, buffer, x, top, z, 1.0F, 0.0F, light, shade, 0.0F, 0.0F, -1.0F);
    }

    private static void side(PoseStack pose, VertexConsumer buffer, Seat seat, float base, Wall wall, int light) {
        float x0 = (wall.x0 * 2.0F - 1.0F) * seat.half / 16.0F;
        float x1 = (wall.x1 * 2.0F - 1.0F) * seat.half / 16.0F;
        float y0 = (seat.y + (wall.y0 * 2.0F - 1.0F) * seat.half) / 16.0F;
        float y1 = (seat.y + (wall.y1 * 2.0F - 1.0F) * seat.half) / 16.0F;
        float near = -seat.front / 16.0F;
        float far = -base / 16.0F;
        vertex(pose, buffer, x0, y0, near, wall.u, wall.v, light, 0.8F, wall.nx, wall.ny, 0.0F);
        vertex(pose, buffer, x1, y1, near, wall.u, wall.v, light, 0.8F, wall.nx, wall.ny, 0.0F);
        vertex(pose, buffer, x1, y1, far, wall.u, wall.v, light, 0.8F, wall.nx, wall.ny, 0.0F);
        vertex(pose, buffer, x0, y0, far, wall.u, wall.v, light, 0.8F, wall.nx, wall.ny, 0.0F);
    }

    private static void vertex(PoseStack pose, VertexConsumer buffer, float x, float y, float z, float u, float v, int light, float shade, float nx, float ny, float nz) {
        Matrix4f at = pose.last().pose();
        Matrix3f normal = pose.last().normal();
        buffer.vertex(at, x, y, z).color(shade, shade, shade, 1.0F).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(normal, nx, ny, nz).endVertex();
    }
}
