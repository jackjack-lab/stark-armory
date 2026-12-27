package com.starksolution.client.hud;

import com.starksolution.acheron.AcheronMob;
import com.starksolution.config.ClientConfig;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector4f;

public final class TargetTracker {
    private static final double RANGE = 48.0;
    private static final double CONE_COS = Math.cos(Math.toRadians(30.0));
    private static final int MAX_TARGETS = 6;
    private static final List<LivingEntity> TARGETS = new ArrayList<>();
    private static final Matrix4f VIEW = new Matrix4f();
    private static final Matrix4f PROJECTION = new Matrix4f();
    private static Vec3 cameraPosition = Vec3.ZERO;

    private TargetTracker() {
    }

    public static List<LivingEntity> targets() {
        return List.copyOf(TARGETS);
    }

    /** Those with a frame around them: the missiles know of all of them all the same. */
    public static List<LivingEntity> shown() {
        return ClientConfig.RADAR.get() ? targets() : List.of();
    }

    /** Where to strike the one nearest to the crosshair, if it is of the Consortium. */
    @Nullable
    public static Component weakness(LivingEntity target) {
        List<LivingEntity> shown = shown();
        return !shown.isEmpty() && shown.get(0) == target && target instanceof AcheronMob troop ? TroopMarks.weakness(troop.kind()) : null;
    }

    public static void tick(Minecraft mc) {
        TARGETS.clear();
        LocalPlayer player = mc.player;
        if (player != null && mc.level != null && HudState.visorActive(mc)) {
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getViewVector(1.0F);

            record Candidate(LivingEntity entity, double alignment) {
            }

            List<Candidate> candidates = new ArrayList<>();

            for (LivingEntity entity : mc.level
                .getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(48.0), e -> e instanceof Enemy && e.isAlive() && !e.isInvisible())) {
                Vec3 toTarget = entity.getBoundingBox().getCenter().subtract(eye);
                double distance = toTarget.length();
                if (!(distance > 48.0) && !(distance < 0.5)) {
                    double alignment = toTarget.dot(look) / distance;
                    if (!(alignment < CONE_COS) && player.hasLineOfSight(entity)) {
                        candidates.add(new Candidate(entity, alignment));
                    }
                }
            }

            candidates.sort(Comparator.comparingDouble(Candidate::alignment).reversed());

            for (int i = 0; i < candidates.size() && i < 6; i++) {
                TARGETS.add(candidates.get(i).entity());
            }
        }
    }

    public static void captureMatrices(RenderLevelStageEvent event) {
        if (event.getStage() == Stage.AFTER_PARTICLES) {
            VIEW.set(event.getPoseStack().last().pose());
            PROJECTION.set(event.getProjectionMatrix());
            cameraPosition = event.getCamera().getPosition();
        }
    }

    public static void clear() {
        TARGETS.clear();
    }

    public static void render(GuiGraphics graphics, Font font, LocalPlayer player, int width, int height, float partialTick, int color) {
        int argb = 0xFF000000 | color;

        for (LivingEntity target : shown()) {
            if (!target.isRemoved()) {
                float[] box = screenBox(target, partialTick, width, height);
                if (box != null) {
                    int x1 = Mth.floor(box[0]) - 2;
                    int y1 = Mth.floor(box[1]) - 2;
                    int x2 = Mth.ceil(box[2]) + 2;
                    int y2 = Mth.ceil(box[3]) + 2;
                    if (x2 >= 0 && y2 >= 0 && x1 <= width && y1 <= height) {
                        drawBrackets(graphics, x1, y1, x2, y2, argb);
                        Component name = target.getDisplayName();
                        HudText.draw(graphics, font, name, x1, y1 - 10, argb, true);
                        String health = Mth.ceil(target.getHealth()) + "/" + Mth.ceil(target.getMaxHealth());
                        String distance = Math.round(player.distanceTo(target)) + " m";
                        HudText.draw(graphics, font, Component.translatable("hud.starkarmory.target", health, distance), x1, y2 + 2, argb, true);
                        Component weak = weakness(target);
                        if (weak != null) {
                            HudText.draw(graphics, font, weak, x1, y2 + 12, 0xFFFFD75E, true);
                        }
                    }
                }
            }
        }
    }

    private static void drawBrackets(GuiGraphics graphics, int x1, int y1, int x2, int y2, int argb) {
        int len = Math.max(3, Math.min(8, Math.min(x2 - x1, y2 - y1) / 3));
        graphics.fill(x1, y1, x1 + len, y1 + 1, argb);
        graphics.fill(x1, y1, x1 + 1, y1 + len, argb);
        graphics.fill(x2 - len, y1, x2, y1 + 1, argb);
        graphics.fill(x2 - 1, y1, x2, y1 + len, argb);
        graphics.fill(x1, y2 - 1, x1 + len, y2, argb);
        graphics.fill(x1, y2 - len, x1 + 1, y2, argb);
        graphics.fill(x2 - len, y2 - 1, x2, y2, argb);
        graphics.fill(x2 - 1, y2 - len, x2, y2, argb);
    }

    private static float[] screenBox(LivingEntity entity, float partialTick, int width, int height) {
        Vec3 offset = new Vec3(
            Mth.lerp(partialTick, entity.xo, entity.getX()) - entity.getX(),
            Mth.lerp(partialTick, entity.yo, entity.getY()) - entity.getY(),
            Mth.lerp(partialTick, entity.zo, entity.getZ()) - entity.getZ()
        );
        AABB box = entity.getBoundingBox().move(offset);
        float[] result = new float[]{Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};

        for (int corner = 0; corner < 8; corner++) {
            double x = (corner & 1) == 0 ? box.minX : box.maxX;
            double y = (corner & 2) == 0 ? box.minY : box.maxY;
            double z = (corner & 4) == 0 ? box.minZ : box.maxZ;
            Vector4f v = new Vector4f((float)(x - cameraPosition.x), (float)(y - cameraPosition.y), (float)(z - cameraPosition.z), 1.0F);
            v.mul(VIEW).mul(PROJECTION);
            if (v.w() <= 0.05F) {
                return null;
            }

            float sx = (v.x() / v.w() + 1.0F) * 0.5F * width;
            float sy = (1.0F - v.y() / v.w()) * 0.5F * height;
            result[0] = Math.min(result[0], sx);
            result[1] = Math.min(result[1], sy);
            result[2] = Math.max(result[2], sx);
            result[3] = Math.max(result[3], sy);
        }

        return result;
    }
}
