package com.starksolution.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.starksolution.StarkSolution;
import com.starksolution.client.flight.FlightVisuals;
import com.starksolution.suit.Stabilizers;
import com.starksolution.suit.SuitCapabilities;
import com.starksolution.suit.SuitDefinition;
import java.util.List;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** The fins of a boost. They unfold one after the other from the back; those of a nanotech suit grow out of it. */
public final class StabilizerLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final RenderType METAL = RenderType.entityCutoutNoCull(StarkSolution.id("textures/entity/stabilizer.png"));
    private static final net.minecraft.resources.ResourceLocation GLOW = StarkSolution.id("textures/entity/stabilizer_glow.png");
    private static final float BACK = 3.1F;
    private static final float THICKNESS = 0.7F;
    /** Share of the opening taken by the wait of the last fin. */
    private static final float STAGGER = 0.4F;

    public StabilizerLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(
        PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing, float limbAmount, float partialTick, float age, float yaw, float pitch
    ) {
        FlightVisuals.Entry entry = FlightVisuals.get(player);
        float open = entry == null ? 0.0F : entry.fins(partialTick);
        SuitDefinition suit = open <= 0.0F || player.isInvisible() ? null : SuitCapabilities.mounted(player).suit();
        if (suit == null) {
            return;
        }

        List<Stabilizers.Blade> blades = Stabilizers.of(suit);
        pose.pushPose();
        this.getParentModel().body.translateAndRotate(pose);
        pose.scale(1.0F / 16.0F, 1.0F / 16.0F, 1.0F / 16.0F);
        for (int i = 0; i < blades.size(); i++) {
            float wait = blades.size() == 1 ? 0.0F : STAGGER * i / (blades.size() - 1);
            float t = Mth.clamp((open - wait) / (1.0F - STAGGER), 0.0F, 1.0F);
            float eased = 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
            if (eased > 0.0F) {
                // A little flutter in the wind.
                float shake = Mth.sin(age * 1.9F + i * 2.1F) * 0.7F * eased;
                blade(pose, buffers, light, suit, blades.get(i), eased, shake, 1);
                blade(pose, buffers, light, suit, blades.get(i), eased, -shake, -1);
            }
        }

        pose.popPose();
    }

    private static void blade(PoseStack pose, MultiBufferSource buffers, int light, SuitDefinition suit, Stabilizers.Blade blade, float open, float shake, int side) {
        boolean nano = suit.nanotech();
        float angle = (nano ? blade.angle() : Mth.lerp(open, 80.0F, blade.angle())) + shake;
        float length = blade.length() * (nano ? open : Mth.lerp(open, 0.45F, 1.0F));
        pose.pushPose();
        pose.translate(side * blade.x(), blade.y(), BACK);
        pose.mulPose(Axis.ZP.rotationDegrees(side * angle));
        pose.mulPose(Axis.YP.rotationDegrees(-side * blade.rise() * open));
        slab(pose, buffers.getBuffer(METAL), side * length, blade.root() / 2.0F, blade.tip() / 2.0F, blade.rgb(suit.palette()), light);
        edge(pose, buffers.getBuffer(com.starksolution.client.fx.Fx.glow(GLOW)), side * length, blade.root() / 2.0F, blade.tip() / 2.0F, suit.palette().glow(), open);
        pose.popPose();
    }

    /** A tapered plate from the root at x = 0 to the tip at x = length. */
    private static void slab(PoseStack pose, VertexConsumer buffer, float length, float root, float tip, int rgb, int light) {
        float z = THICKNESS / 2.0F;
        float thin = z * 0.4F;
        Vector3f[] front = {new Vector3f(0.0F, -root, -z), new Vector3f(0.0F, root, -z), new Vector3f(length, tip, -thin), new Vector3f(length, -tip, -thin)};
        Vector3f[] back = {new Vector3f(0.0F, -root, z), new Vector3f(0.0F, root, z), new Vector3f(length, tip, thin), new Vector3f(length, -tip, thin)};
        quad(pose, buffer, front[0], front[1], front[2], front[3], 0.0F, 1.0F, 0.0F, 1.0F, rgb, 0.86F, light, 0.0F, 0.0F, -1.0F);
        quad(pose, buffer, back[0], back[1], back[2], back[3], 0.0F, 1.0F, 0.0F, 1.0F, rgb, 1.0F, light, 0.0F, 0.0F, 1.0F);
        quad(pose, buffer, front[0], back[0], back[3], front[3], 0.0F, 1.0F, 0.0F, 0.06F, rgb, 0.7F, light, 0.0F, -1.0F, 0.0F);
        quad(pose, buffer, front[1], back[1], back[2], front[2], 0.0F, 1.0F, 0.0F, 0.06F, rgb, 0.6F, light, 0.0F, 1.0F, 0.0F);
        quad(pose, buffer, front[3], front[2], back[2], back[3], 0.9F, 1.0F, 0.0F, 1.0F, rgb, 0.75F, light, Math.signum(length), 0.0F, 0.0F);
    }

    /** Light along the trailing edge, on both faces. */
    private static void edge(PoseStack pose, VertexConsumer buffer, float length, float root, float tip, int rgb, float strength) {
        for (int face = -1; face <= 1; face += 2) {
            float z = face * (THICKNESS / 2.0F + 0.02F);
            float thin = face * (THICKNESS / 5.0F + 0.02F);
            Vector3f a = new Vector3f(length * 0.08F, root * 0.55F, z);
            Vector3f b = new Vector3f(length * 0.08F, root * 0.92F, z);
            Vector3f c = new Vector3f(length, tip * 0.92F, thin);
            Vector3f d = new Vector3f(length, tip * 0.45F, thin);
            // Glowing surfaces are seen from one side only: whichever way this fin is mirrored, one of the two is the right one.
            quad(pose, buffer, a, b, c, d, 0.0F, 1.0F, 0.0F, 1.0F, rgb, strength, LightTexture.FULL_BRIGHT, 0.0F, 0.0F, face);
            quad(pose, buffer, d, c, b, a, 1.0F, 0.0F, 0.0F, 1.0F, rgb, strength, LightTexture.FULL_BRIGHT, 0.0F, 0.0F, face);
        }
    }

    private static void quad(
        PoseStack pose, VertexConsumer buffer, Vector3f a, Vector3f b, Vector3f c, Vector3f d, float u0, float u1, float v0, float v1, int rgb, float shade, int light,
        float nx, float ny, float nz
    ) {
        float red = (rgb >> 16 & 0xFF) / 255.0F * shade;
        float green = (rgb >> 8 & 0xFF) / 255.0F * shade;
        float blue = (rgb & 0xFF) / 255.0F * shade;
        Vector3f[] corners = {a, b, c, d};
        float[] u = {u0, u0, u1, u1};
        float[] v = {v0, v1, v1, v0};
        for (int i = 0; i < 4; i++) {
            buffer.vertex(pose.last().pose(), corners[i].x, corners[i].y, corners[i].z).color(red, green, blue, 1.0F).uv(u[i], v[i])
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(pose.last().normal(), nx, ny, nz).endVertex();
        }
    }
}
