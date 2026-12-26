package com.starksolution.client.ability;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.starksolution.StarkSolution;
import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityTargets;
import com.starksolution.ability.AbilityToggles;
import com.starksolution.ability.impl.NanoDronesAbility;
import com.starksolution.ability.impl.NanoShieldAbility;
import com.starksolution.client.render.Boxes;
import com.starksolution.client.render.Boxes.Skin;
import com.starksolution.client.render.NanoFormation;
import com.starksolution.client.render.NanoFront;
import com.starksolution.client.render.NanoShapesLayer;
import com.starksolution.config.CommonConfig;
import com.starksolution.network.PanelBeamsPacket;
import com.starksolution.suit.Palette;
import com.starksolution.suit.SuitCapabilities;
import com.starksolution.suit.SuitDefinition;
import com.starksolution.suit.SuitPoints;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;

/** What the nanites do around the suit rather than on it, seen in first person too: the blue field, the flying blades, the beams of the emitters. */
public final class NanoFields {
    private static final int GRID = 10;
    private static final float WIDE = 58.0F;
    private static final float HIGH = 62.0F;
    private static final double SHIELD_RADIUS = 1.25;
    private static final Map<Integer, Float> SHIELDS = new HashMap<>();
    private static final Map<Integer, Float> DRONES = new HashMap<>();
    private static final Map<Integer, Volley> VOLLEYS = new HashMap<>();

    private record Volley(PanelBeamsPacket packet, long start) {
    }

    private NanoFields() {
    }

    public static void fire(PanelBeamsPacket packet) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            VOLLEYS.put(packet.entityId(), new Volley(packet, level.getGameTime()));
        }
    }

    public static void clear() {
        SHIELDS.clear();
        DRONES.clear();
        VOLLEYS.clear();
    }

    public static void render(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != Stage.AFTER_PARTICLES || mc.level == null) {
            return;
        }

        PoseStack pose = event.getPoseStack();
        Vec3 camera = event.getCamera().getPosition();
        BufferSource buffers = mc.renderBuffers().bufferSource();
        float partial = event.getPartialTick();
        for (Player player : mc.level.players()) {
            ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
            SuitDefinition suit = AbilityToggles.anyOn(chest) && player.distanceToSqr(camera) < 9216.0 ? SuitCapabilities.fullSuit(player) : null;
            NanoShieldAbility shield = null;
            boolean blades = false;
            if (suit != null) {
                for (Ability ability : AbilityToggles.active(chest)) {
                    shield = ability instanceof NanoShieldAbility found ? found : shield;
                    blades |= ability instanceof NanoDronesAbility;
                }
            }

            if (blades) {
                float age = age(DRONES, player);
                drones(mc.level, player, suit.palette(), age, pose, camera, buffers, partial);
            } else {
                DRONES.remove(player.getId());
            }

            if (shield != null) {
                boolean inside = player == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson();
                float open = Math.min(1.0F, age(SHIELDS, player) / CommonConfig.NANO_WEAPON_TICKS.get());
                field(player, shield.cracks(suit, chest, mc.level.getGameTime()), open, inside, pose, camera, buffers, partial);
            } else {
                SHIELDS.remove(player.getId());
            }
        }

        beams(mc.level, pose, camera, buffers, partial);
        buffers.endBatch();
    }

    private static float age(Map<Integer, Float> since, Player player) {
        float now = NanoFormation.now();
        return now - since.computeIfAbsent(player.getId(), id -> now);
    }

    /** A piece of a sphere in front of the body, growing from its middle. */
    private static void field(Player player, int cracks, float open, boolean inside, PoseStack pose, Vec3 camera, BufferSource buffers, float partial) {
        Vec3 center = player.getPosition(partial).add(0.0, player.getBbHeight() * (inside ? 0.9 : 0.55), 0.0).subtract(camera);
        float yaw = player.getViewYRot(partial);
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityTranslucentEmissive(StarkSolution.id("textures/entity/nano_field_" + cracks + ".png")));
        int alpha = inside ? 70 : 205;
        for (int i = 0; i < GRID; i++) {
            for (int j = 0; j < GRID; j++) {
                int[][] corners = {{i, j}, {i, j + 1}, {i + 1, j + 1}, {i + 1, j}};
                for (int[] c : corners) {
                    float u = (float)c[0] / GRID;
                    float v = (float)c[1] / GRID;
                    Vec3 way = Vec3.directionFromRotation((v - 0.5F) * 2.0F * HIGH * open, yaw + (u - 0.5F) * 2.0F * WIDE * open);
                    Vec3 at = center.add(way.scale(SHIELD_RADIUS));
                    buffer.vertex(pose.last().pose(), (float)at.x, (float)at.y, (float)at.z).color(255, 255, 255, alpha).uv(u, v)
                        .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(pose.last().normal(), (float)way.x, (float)way.y, (float)way.z).endVertex();
                }
            }
        }
    }

    private static void drones(ClientLevel level, Player player, Palette palette, float age, PoseStack pose, Vec3 camera, BufferSource buffers, float partial) {
        float share = Math.min(1.0F, age / CommonConfig.NANO_WEAPON_TICKS.get());
        ResourceLocation texture = share < 1.0F
            ? NanoFront.plate(NanoShapesLayer.PLATE, Mth.clamp((int)(share * NanoFront.FORM_STEPS), 0, NanoFront.FORM_STEPS - 1), false)
            : NanoShapesLayer.PLATE;
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
        Skin main = new Skin(0.0F, 0.0F, 0.5F, 0.5F, palette.primary());
        Skin edge = new Skin(0.0F, 0.0F, 0.5F, 0.5F, 0xDCE4EC);
        Skin glow = new Skin(0.5F, 0.5F, 1.0F, 1.0F, palette.glow());
        int light = LevelRenderer.getLightColor(level, BlockPos.containing(player.getEyePosition()));
        float time = player.tickCount + partial;
        Vec3 center = player.getPosition(partial).add(0.0, player.getBbHeight() * 0.55, 0.0).subtract(camera);
        for (int i = 0; i < NanoDronesAbility.BLADES; i++) {
            pose.pushPose();
            pose.translate(center.x, center.y + Math.sin(time * 0.15 + i * 1.7) * 0.25, center.z);
            pose.mulPose(Axis.YP.rotationDegrees(time * 14.0F + 360.0F * i / NanoDronesAbility.BLADES));
            pose.translate(NanoDronesAbility.RADIUS * share, 0.0, 0.0);
            pose.mulPose(Axis.ZP.rotationDegrees(18.0F));
            Boxes.box(pose, buffer, -0.09F, -0.07F, -0.16F, 0.09F, 0.07F, 0.12F, main, light);
            Boxes.box(pose, buffer, -0.05F, -0.03F, -0.2F, 0.05F, 0.03F, -0.16F, glow, LightTexture.FULL_BRIGHT);
            Boxes.box(pose, buffer, -0.075F, -0.018F, 0.12F, 0.075F, 0.018F, 0.42F, edge, light);
            Boxes.box(pose, buffer, -0.035F, -0.012F, 0.42F, 0.035F, 0.012F, 0.6F, edge, light);
            pose.popPose();
        }
    }

    private static void beams(ClientLevel level, PoseStack pose, Vec3 camera, BufferSource buffers, float partial) {
        long now = level.getGameTime();
        VOLLEYS.values().removeIf(volley -> now - volley.start >= volley.packet.ticks());
        for (Volley volley : VOLLEYS.values()) {
            if (!(level.getEntity(volley.packet.entityId()) instanceof LivingEntity shooter)) {
                continue;
            }

            VertexConsumer buffer = buffers.getBuffer(RenderType.lightning());
            float age = now - volley.start + partial;
            float fade = Mth.clamp(Math.min(age * 1.5F, (volley.packet.ticks() - age) / 4.0F), 0.0F, 1.0F);
            float yaw = Mth.rotLerp(partial, shooter.yBodyRotO, shooter.yBodyRot);
            Vec3 feet = shooter.getPosition(partial);
            int[] targets = volley.packet.targets();
            Vec3 focus = null;
            Vec3 end = null;
            if (targets.length <= 1) {
                Vec3 eye = shooter.getEyePosition(partial);
                Vec3 way = targets.length == 1 && level.getEntity(targets[0]) != null
                    ? middle(level, targets[0], partial).subtract(eye).normalize()
                    : shooter.getViewVector(partial);
                focus = eye.add(way.scale(1.6)).add(0.0, 0.45, 0.0);
                end = AbilityTargets.beamEnd(level, shooter, eye, way, volley.packet.range());
            }

            for (int i = 0; i < 6; i++) {
                Vec3 local = NanoShapesLayer.emitter(i, 1.0F);
                Vec3 from = feet.add(0.0, (24.0 - local.y) * SuitPoints.UNIT, 0.0)
                    .add(AbilityTargets.forward(yaw).scale(-local.z * SuitPoints.UNIT))
                    .add(AbilityTargets.right(yaw).scale(-local.x * SuitPoints.UNIT));
                Vec3 to = focus;
                if (to == null) {
                    if (i >= targets.length || level.getEntity(targets[i]) == null) {
                        continue;
                    }

                    to = middle(level, targets[i], partial);
                }

                beam(pose, buffer, camera, from, to, 0.09F, fade);
            }

            if (focus != null) {
                beam(pose, buffer, camera, focus, end, 0.38F, fade);
            }
        }
    }

    private static Vec3 middle(ClientLevel level, int id, float partial) {
        var entity = level.getEntity(id);
        return entity.getPosition(partial).add(0.0, entity.getBbHeight() * 0.55, 0.0);
    }

    private static void beam(PoseStack pose, VertexConsumer buffer, Vec3 camera, Vec3 from, Vec3 to, float width, float fade) {
        BeamEffects.ribbon(pose, buffer, camera, from, to, width * 2.4F, 0.2F, 0.6F, 1.0F, 0.35F * fade);
        BeamEffects.ribbon(pose, buffer, camera, from, to, width, 0.65F, 0.9F, 1.0F, 0.85F * fade);
        BeamEffects.ribbon(pose, buffer, camera, from, to, width * 0.35F, 1.0F, 1.0F, 1.0F, fade);
    }
}
