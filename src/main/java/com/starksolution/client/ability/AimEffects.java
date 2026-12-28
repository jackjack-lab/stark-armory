package com.starksolution.client.ability;

import com.starksolution.entity.SuitShellEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starksolution.ability.ArmAim;
import com.starksolution.registry.ModSounds;
import com.starksolution.suit.SuitAccess;
import com.starksolution.suit.SuitDefinition;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Glow in the palm and rising hum of a hand that is aiming, for every wearer in sight. */
public final class AimEffects {
    private static final RenderType HAND_GLOW = RenderType.eyes(com.starksolution.StarkSolution.id("textures/misc/palm_glow.png"));
    private static final int RAYS = 10;

    private AimEffects() {
    }

    public static void startSound(LivingEntity entity) {
        if (entity instanceof SuitShellEntity shell && shell.getId() % 4 != 0) {
            return;
        }

        Minecraft.getInstance().getSoundManager().play(new ChargeHum(entity));
    }

    /** For the packs that draw added light solid: the same palms, through the particles. */
    public static final com.starksolution.client.fx.GlowParticle.Painter PAINTER = new com.starksolution.client.fx.GlowParticle.Painter() {
        @Override
        public boolean active(ClientLevel level) {
            return ActionPoses.anyAiming();
        }

        @Override
        public void paint(com.starksolution.client.fx.GlowParticle.Sink sink, float partialTick) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) {
                return;
            }

            ActionPoses.forEachAiming(mc.level, (entity, left) -> {
                if (entity == mc.player && mc.options.getCameraType().isFirstPerson()) {
                    return;
                }

                Vec3 palm = ArmAim.palm(entity, partialTick, left).add(entity.getViewVector(partialTick).scale(0.04));
                float charge = ActionPoses.charge(entity, left, partialTick);
                float raised = ActionPoses.raised(entity, left, partialTick);
                float size = 0.05F + 0.13F * charge;
                sink.glow(palm, size * 1.9F, color(entity), raised * (0.12F + 0.3F * charge) * 2.0F);
                sink.glow(palm, size * 0.7F, 0xFFFFFF, raised * (0.35F + 0.6F * charge) * 2.0F);
            });
        }
    };

    public static void render(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (event.getStage() == Stage.AFTER_PARTICLES && level != null && ActionPoses.anyAiming() && !com.starksolution.client.fx.Fx.glowDrawnSolid()) {
            float partialTick = event.getPartialTick();
            Camera camera = event.getCamera();
            PoseStack poseStack = event.getPoseStack();
            BufferSource buffers = mc.renderBuffers().bufferSource();
            VertexConsumer consumer = buffers.getBuffer(RenderType.lightning());
            ActionPoses.forEachAiming(level, (entity, left) -> {
                if (entity == mc.player && mc.options.getCameraType().isFirstPerson()) {
                    return;
                }

                Vec3 palm = ArmAim.palm(entity, partialTick, left).add(entity.getViewVector(partialTick).scale(0.04)).subtract(camera.getPosition());
                glow(
                    poseStack.last().pose(), consumer, palm.toVector3f(), camera.getUpVector(), camera.getLeftVector(),
                    color(entity), ActionPoses.charge(entity, left, partialTick), ActionPoses.raised(entity, left, partialTick)
                );
            });
            buffers.endBatch(RenderType.lightning());
        }
    }

    /** The same light on the first-person hand, which is drawn in the space of the camera. */
    public static void inHand(MultiBufferSource buffers, LivingEntity entity, boolean left, Vector3f palm, float partialTick) {
        // Shaders draw the hand on its own and leave out untextured light there: a glowing texture is drawn by every pipeline.
        // Packs that draw added light solid draw the hand without blending, see-through or not: its dark edges would come
        // out as big discs in front of the eyes. There the palm keeps only the light of its own texture.
        if (com.starksolution.client.fx.Fx.glowDrawnSolid()) {
            return;
        }

        VertexConsumer consumer = buffers.getBuffer(HAND_GLOW);
        float charge = ActionPoses.charge(entity, left, partialTick);
        float raised = ActionPoses.raised(entity, left, partialTick);
        float size = 0.05F + 0.13F * charge;
        sprite(consumer, palm, size * 3.8F, color(entity), raised * (0.12F + 0.3F * charge));
        sprite(consumer, palm, size * 1.4F, 0xFFFFFF, raised * (0.35F + 0.6F * charge));
    }

    /** A square facing the eyes, brighter in the middle; added to what is behind, so dark means transparent. */
    private static void sprite(VertexConsumer consumer, Vector3f at, float half, int rgb, float strength) {
        float r = (rgb >> 16 & 0xFF) / 255.0F * strength;
        float g = (rgb >> 8 & 0xFF) / 255.0F * strength;
        float b = (rgb & 0xFF) / 255.0F * strength;
        float[][] corners = {{-1, -1, 0, 1}, {1, -1, 1, 1}, {1, 1, 1, 0}, {-1, 1, 0, 0}};
        for (int face = 0; face < 2; face++) {
            for (int i = 0; i < 4; i++) {
                float[] c = corners[face == 0 ? i : 3 - i];
                consumer.vertex(at.x + c[0] * half, at.y + c[1] * half, at.z)
                    .color(r, g, b, 1.0F)
                    .uv(c[2], c[3])
                    .overlayCoords(OverlayTexture.NO_OVERLAY)
                    .uv2(LightTexture.FULL_BRIGHT)
                    .normal(0.0F, 0.0F, 1.0F)
                    .endVertex();
            }
        }
    }

    private static int color(LivingEntity entity) {
        SuitDefinition suit = entity instanceof SuitShellEntity shell ? shell.suit() : SuitAccess.active(entity);
        return suit == null ? 0x9FE8FF : suit.palette().glow();
    }

    private static void glow(
        Matrix4f matrix, VertexConsumer consumer, Vector3f at, Vector3f up, Vector3f side, int rgb, float charge, float raised
    ) {
        float size = 0.05F + 0.13F * charge;
        disc(matrix, consumer, at, up, side, size * 1.9F, rgb, raised * (0.12F + 0.3F * charge));
        disc(matrix, consumer, at, up, side, size * 0.7F, 0xFFFFFF, raised * (0.35F + 0.6F * charge));
    }

    private static void disc(Matrix4f matrix, VertexConsumer consumer, Vector3f center, Vector3f up, Vector3f side, float radius, int rgb, float alpha) {
        for (int i = 0; i < RAYS; i++) {
            Vector3f a = rim(center, up, side, radius, i);
            Vector3f b = rim(center, up, side, radius, i + 1);
            vertex(matrix, consumer, center, rgb, alpha);
            vertex(matrix, consumer, a, rgb, 0.0F);
            vertex(matrix, consumer, b, rgb, 0.0F);
            vertex(matrix, consumer, center, rgb, alpha);
            vertex(matrix, consumer, center, rgb, alpha);
            vertex(matrix, consumer, b, rgb, 0.0F);
            vertex(matrix, consumer, a, rgb, 0.0F);
            vertex(matrix, consumer, center, rgb, alpha);
        }
    }

    private static Vector3f rim(Vector3f center, Vector3f up, Vector3f side, float radius, int step) {
        float angle = step * Mth.TWO_PI / RAYS;
        return new Vector3f(center).add(new Vector3f(up).mul(Mth.sin(angle) * radius)).add(new Vector3f(side).mul(Mth.cos(angle) * radius));
    }

    private static void vertex(Matrix4f matrix, VertexConsumer consumer, Vector3f at, int rgb, float alpha) {
        consumer.vertex(matrix, at.x, at.y, at.z)
            .color((rgb >> 16 & 0xFF) / 255.0F, (rgb >> 8 & 0xFF) / 255.0F, (rgb & 0xFF) / 255.0F, alpha)
            .endVertex();
    }

    private static final class ChargeHum extends AbstractTickableSoundInstance {
        private final LivingEntity entity;

        private ChargeHum(LivingEntity entity) {
            super(ModSounds.REPULSOR_CHARGE.get(), SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
            this.entity = entity;
            this.looping = true;
            this.delay = 0;
            this.volume = 0.05F;
            this.follow();
        }

        @Override
        public void tick() {
            if (this.entity.isRemoved() || !ActionPoses.aiming(this.entity)) {
                this.stop();
            } else {
                // Every shot takes one hand's part out of the hum.
                boolean both = ActionPoses.aiming(this.entity, false) && ActionPoses.aiming(this.entity, true);
                float charge = (ActionPoses.charge(this.entity, false, 0.0F) + ActionPoses.charge(this.entity, true, 0.0F)) / (both ? 2.0F : 1.0F);
                this.volume = 0.12F + 0.6F * charge;
                this.pitch = 0.7F + 0.8F * charge;
                this.follow();
            }
        }

        private void follow() {
            this.x = this.entity.getX();
            this.y = this.entity.getEyeY();
            this.z = this.entity.getZ();
        }
    }
}
