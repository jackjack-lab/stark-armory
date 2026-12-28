package com.starksolution.client.ability;

import com.starksolution.suit.SuitPoints;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starksolution.ability.AbilityFx;
import com.starksolution.ability.AbilityTargets;
import com.starksolution.ability.ArmAim;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import org.joml.Matrix4f;

public final class BeamEffects {
    private static final Map<Integer, BeamEffects.Beam> BEAMS = new HashMap<>();

    private BeamEffects() {
    }

    public static void start(int entityId, AbilityFx type, int duration, float power) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            BEAMS.put(entityId, new BeamEffects.Beam(type, mc.level.getGameTime(), duration, power));
        }
    }

    public static void clear() {
        BEAMS.clear();
    }

    public static void tick(ClientLevel level) {
        long now = level.getGameTime();
        BEAMS.entrySet()
            .removeIf(
                ex -> now - ((BeamEffects.Beam)ex.getValue()).start >= ((BeamEffects.Beam)ex.getValue()).duration
                    || !(level.getEntity((Integer)ex.getKey()) instanceof LivingEntity)
            );
        RandomSource random = level.random;

        for (Entry<Integer, BeamEffects.Beam> e : BEAMS.entrySet()) {
            LivingEntity entity = (LivingEntity)level.getEntity(e.getKey());
            BeamEffects.Beam beam = e.getValue();
            Vec3 start = origin(entity, beam.type, 1.0F);
            Vec3 end = AbilityTargets.beamEnd(level, entity, start, entity.getViewVector(1.0F), beam.range());
            if (beam.type == AbilityFx.UNIBEAM_BEAM) {
                level.addParticle(
                    ParticleTypes.END_ROD, end.x, end.y, end.z, random.nextGaussian() * 0.08, random.nextDouble() * 0.1, random.nextGaussian() * 0.08
                );
                level.addParticle(ParticleTypes.CLOUD, end.x, end.y, end.z, 0.0, 0.02, 0.0);
            } else {
                level.addParticle(ParticleTypes.SMALL_FLAME, end.x, end.y, end.z, random.nextGaussian() * 0.03, 0.03, random.nextGaussian() * 0.03);
                level.addParticle(ParticleTypes.SMOKE, end.x, end.y, end.z, 0.0, 0.02, 0.0);
            }
        }
    }

    /** For the packs that draw added light solid: the same beams, through the particles. */
    public static final com.starksolution.client.fx.GlowParticle.Painter PAINTER = new com.starksolution.client.fx.GlowParticle.Painter() {
        @Override
        public boolean active(ClientLevel level) {
            return !BEAMS.isEmpty();
        }

        @Override
        public void paint(com.starksolution.client.fx.GlowParticle.Sink sink, float partialTick) {
            ClientLevel level = Minecraft.getInstance().level;
            if (level == null) {
                return;
            }

            long now = level.getGameTime();
            for (Entry<Integer, BeamEffects.Beam> e : BEAMS.entrySet()) {
                if (level.getEntity(e.getKey()) instanceof LivingEntity entity) {
                    BeamEffects.Beam beam = e.getValue();
                    float fade = beam.fade((float)(now - beam.start) + partialTick);
                    if (fade > 0.0F) {
                        Vec3 start = origin(entity, beam.type, partialTick);
                        Vec3 end = AbilityTargets.beamEnd(level, entity, start, entity.getViewVector(partialTick), beam.range());
                        if (beam.type == AbilityFx.UNIBEAM_BEAM) {
                            float width = AbilityFx.beamWidth(beam.power);
                            sink.beam(start, end, width * 2.4F, 0x4DB3FF, 0.35F * fade);
                            sink.beam(start, end, width, 0xB3EBFF, 0.8F * fade);
                            sink.beam(start, end, width * 0.35F, 0xFFFFFF, fade);
                        } else {
                            sink.beam(start, end, 0.16F, 0xFF401A, 0.45F * fade);
                            sink.beam(start, end, 0.05F, 0xFFD9CC, fade);
                        }
                    }
                }
            }
        }
    };

    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() == Stage.AFTER_PARTICLES && !BEAMS.isEmpty() && !com.starksolution.client.fx.Fx.glowDrawnSolid()) {
            Minecraft mc = Minecraft.getInstance();
            ClientLevel level = mc.level;
            if (level != null) {
                float partialTick = event.getPartialTick();
                Vec3 camera = event.getCamera().getPosition();
                PoseStack poseStack = event.getPoseStack();
                BufferSource buffers = mc.renderBuffers().bufferSource();
                VertexConsumer consumer = buffers.getBuffer(RenderType.lightning());
                long now = level.getGameTime();

                for (Entry<Integer, BeamEffects.Beam> e : BEAMS.entrySet()) {
                    if (level.getEntity(e.getKey()) instanceof LivingEntity entity) {
                        BeamEffects.Beam beam = e.getValue();
                        float fade = beam.fade((float)(now - beam.start) + partialTick);
                        if (!(fade <= 0.0F)) {
                            Vec3 start = origin(entity, beam.type, partialTick);
                            Vec3 end = AbilityTargets.beamEnd(level, entity, start, entity.getViewVector(partialTick), beam.range());
                            if (beam.type == AbilityFx.UNIBEAM_BEAM) {
                                float width = AbilityFx.beamWidth(beam.power);
                                ribbon(poseStack, consumer, camera, start, end, width * 2.4F, 0.3F, 0.7F, 1.0F, 0.35F * fade);
                                ribbon(poseStack, consumer, camera, start, end, width, 0.7F, 0.92F, 1.0F, 0.8F * fade);
                                ribbon(poseStack, consumer, camera, start, end, width * 0.35F, 1.0F, 1.0F, 1.0F, fade);
                            } else {
                                ribbon(poseStack, consumer, camera, start, end, 0.16F, 1.0F, 0.25F, 0.1F, 0.45F * fade);
                                ribbon(poseStack, consumer, camera, start, end, 0.05F, 1.0F, 0.85F, 0.8F, fade);
                            }
                        }
                    }
                }

                buffers.endBatch(RenderType.lightning());
            }
        }
    }

    private static Vec3 origin(LivingEntity entity, AbilityFx type, float partialTick) {
        if (type == AbilityFx.UNIBEAM_BEAM) {
            float bodyYaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
            return AbilityTargets.chestPos(SuitPoints.of(entity), entity.getPosition(partialTick), entity.getBbHeight(), bodyYaw);
        } else {
            return ArmAim.palm(entity, partialTick, true);
        }
    }

    static void ribbon(
        PoseStack poseStack, VertexConsumer consumer, Vec3 camera, Vec3 a, Vec3 b, float width, float red, float green, float blue, float alpha
    ) {
        Vec3 side = b.subtract(a).cross(a.add(b).scale(0.5).subtract(camera));
        if (!(side.lengthSqr() < 1.0E-8)) {
            side = side.normalize().scale(width / 2.0F);
            Vec3 a1 = a.subtract(camera).add(side);
            Vec3 a2 = a.subtract(camera).subtract(side);
            Vec3 b1 = b.subtract(camera).add(side);
            Vec3 b2 = b.subtract(camera).subtract(side);
            Matrix4f matrix = poseStack.last().pose();
            Vec3[] corners = new Vec3[]{a1, a2, b2, b1, b1, b2, a2, a1};

            for (Vec3 corner : corners) {
                consumer.vertex(matrix, (float)corner.x, (float)corner.y, (float)corner.z).color(red, green, blue, alpha).endVertex();
            }
        }
    }

    private record Beam(AbilityFx type, long start, int duration, float power) {
        /** In over two ticks, out over the last three. */
        float fade(float age) {
            return Mth.clamp(Math.min(age / 2.0F, (this.duration - age) / 3.0F), 0.0F, 1.0F);
        }

        double range() {
            return this.type == AbilityFx.LASER_BEAM ? this.type.beamRange() * this.power : this.type.beamRange();
        }
    }
}
