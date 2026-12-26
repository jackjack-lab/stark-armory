package com.starksolution.client.ability;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import org.joml.Matrix4f;

/** The wave of a scan: rings of light that leave a suit; whoever it was told about is outlined once it gets there. */
public final class ScanWave {
    /** Blocks a tick. */
    private static final float SPEED = 1.6F;
    private static final int SIDES = 72;
    private static final int RINGS = 3;
    private static final List<Wave> WAVES = new ArrayList<>();
    /** Until when, in game time, and from when. */
    private static final Map<Integer, long[]> MARKED = new HashMap<>();

    private record Wave(Vec3 center, float radius, long start) {
    }

    private ScanWave() {
    }

    public static void start(int source, int radius, int ticks, int[] found) {
        ClientLevel level = Minecraft.getInstance().level;
        Entity from = level == null ? null : level.getEntity(source);
        if (from == null) {
            return;
        }

        long now = level.getGameTime();
        WAVES.add(new Wave(from.position().add(0.0, from.getBbHeight() * 0.6, 0.0), radius, now));
        for (int id : found) {
            Entity entity = level.getEntity(id);
            if (entity != null) {
                long reached = now + (long)(entity.distanceTo(from) / SPEED);
                MARKED.put(id, new long[]{reached, reached + ticks});
            }
        }
    }

    public static void tick(ClientLevel level) {
        long now = level.getGameTime();
        WAVES.removeIf(wave -> now < wave.start || (now - wave.start) * SPEED > wave.radius + 8.0F);
        MARKED.values().removeIf(ticks -> now > ticks[1] || now < ticks[0] - 200L);
    }

    public static boolean marked(Entity entity) {
        long[] ticks = MARKED.isEmpty() ? null : MARKED.get(entity.getId());
        return ticks != null && entity.level().getGameTime() >= ticks[0];
    }

    /** Red for enemies, blue for players, green for the rest. */
    public static int color(Entity entity) {
        return entity instanceof Enemy ? 0xFF4A3D : entity instanceof Player ? 0x4AB8FF : 0x5CFF8A;
    }

    public static void render(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != Stage.AFTER_PARTICLES || WAVES.isEmpty() || mc.level == null) {
            return;
        }

        Vec3 camera = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer consumer = buffers.getBuffer(RenderType.lightning());
        for (Wave wave : WAVES) {
            float age = (mc.level.getGameTime() - wave.start + event.getPartialTick()) * SPEED;
            for (int ring = 0; ring < RINGS; ring++) {
                float radius = age - ring * 2.5F;
                float fade = Mth.clamp((wave.radius - radius) / 12.0F, 0.0F, 1.0F) * (1.0F - 0.3F * ring);
                if (radius > 0.3F && fade > 0.0F) {
                    band(poseStack.last().pose(), consumer, wave.center.subtract(camera), radius, 0.25F + 0.05F * radius, 0.55F * fade);
                }
            }
        }

        buffers.endBatch(RenderType.lightning());
    }

    /** Bright in the middle, nothing at both edges; seen from inside and outside. */
    private static void band(Matrix4f matrix, VertexConsumer consumer, Vec3 at, float radius, float half, float alpha) {
        for (int i = 0; i < SIDES; i++) {
            float a = Mth.TWO_PI * i / SIDES;
            float b = Mth.TWO_PI * (i + 1) / SIDES;
            float ax = (float)at.x + Mth.cos(a) * radius;
            float az = (float)at.z + Mth.sin(a) * radius;
            float bx = (float)at.x + Mth.cos(b) * radius;
            float bz = (float)at.z + Mth.sin(b) * radius;
            float y = (float)at.y;
            for (int side = -1; side <= 1; side += 2) {
                float edge = y + side * half;
                corner(matrix, consumer, ax, y, az, alpha);
                corner(matrix, consumer, bx, y, bz, alpha);
                corner(matrix, consumer, bx, edge, bz, 0.0F);
                corner(matrix, consumer, ax, edge, az, 0.0F);
                corner(matrix, consumer, ax, edge, az, 0.0F);
                corner(matrix, consumer, bx, edge, bz, 0.0F);
                corner(matrix, consumer, bx, y, bz, alpha);
                corner(matrix, consumer, ax, y, az, alpha);
            }
        }
    }

    private static void corner(Matrix4f matrix, VertexConsumer consumer, float x, float y, float z, float alpha) {
        consumer.vertex(matrix, x, y, z).color(0.35F, 0.85F, 1.0F, alpha).endVertex();
    }
}
