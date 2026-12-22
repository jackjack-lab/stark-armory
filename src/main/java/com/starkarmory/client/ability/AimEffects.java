package com.starkarmory.client.ability;

import com.starkarmory.suit.SuitPoints;
import com.starkarmory.entity.SuitShellEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starkarmory.ability.AbilityTargets;
import com.starkarmory.registry.ModSounds;
import com.starkarmory.suit.SuitAccess;
import com.starkarmory.suit.SuitDefinition;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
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
                float charge = ActionPoses.charge(entity, partialTick);
                SuitDefinition suit = entity instanceof SuitShellEntity shell ? shell.suit() : SuitAccess.active(entity);
                int rgb = suit == null ? 0x9FE8FF : suit.palette().glow();
                Vec3 hand = AbilityTargets.handPos(
                    SuitPoints.of(entity), entity.getEyePosition(partialTick), entity.getViewVector(partialTick), entity.getViewYRot(partialTick), left
                );
                float flicker = 1.0F + 0.08F * Mth.sin((entity.tickCount + partialTick) * 1.9F);
                float size = (0.05F + 0.13F * charge) * flicker;
                disc(poseStack, consumer, camera, hand, size * 1.9F, rgb, 0.12F + 0.3F * charge);
                disc(poseStack, consumer, camera, hand, size * 0.7F, 0xFFFFFF, 0.35F + 0.6F * charge);
            });
            buffers.endBatch(RenderType.lightning());
        }
    }

    private static void disc(PoseStack poseStack, VertexConsumer consumer, Camera camera, Vec3 at, float radius, int rgb, float alpha) {
        Vector3f center = at.subtract(camera.getPosition()).toVector3f();
        Vector3f up = camera.getUpVector();
        Vector3f side = camera.getLeftVector();
        Matrix4f matrix = poseStack.last().pose();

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
                float charge = ActionPoses.charge(this.entity, 0.0F);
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
