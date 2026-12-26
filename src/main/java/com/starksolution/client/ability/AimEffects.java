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
    private static final int RAYS = 10;

    private AimEffects() {
    }

    public static void startSound(LivingEntity entity) {
        if (entity instanceof SuitShellEntity shell && shell.getId() % 4 != 0) {
            return;
        }

        Minecraft.getInstance().getSoundManager().play(new ChargeHum(entity));
    }

    public static void render(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (event.getStage() == Stage.AFTER_PARTICLES && level != null && ActionPoses.anyAiming()) {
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
        glow(
            new Matrix4f(), buffers.getBuffer(RenderType.lightning()), palm, new Vector3f(0.0F, 1.0F, 0.0F), new Vector3f(-1.0F, 0.0F, 0.0F),
            color(entity), ActionPoses.charge(entity, left, partialTick), ActionPoses.raised(entity, left, partialTick)
        );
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
