package com.starksolution.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.starksolution.StarkSolution;
import com.starksolution.ability.ActionPose;
import com.starksolution.ability.AbilityToggles;
import com.starksolution.ability.impl.NanoConductorAbility;
import com.starksolution.client.ability.ActionPoses;
import com.starksolution.client.flight.FlightVisuals;
import com.starksolution.client.render.Boxes.Skin;
import com.starksolution.config.CommonConfig;
import com.starksolution.flight.FlightModifiers;
import com.starksolution.suit.Palette;
import com.starksolution.suit.SuitCapabilities;
import com.starksolution.suit.SuitDefinition;
import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Rocket, back emitters, lightning fins, rams and clamp: plates in the colours of the suit, built and melted by the nanite front. */
public final class NanoShapesLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public static final ResourceLocation PLATE = StarkSolution.id("textures/entity/nano_plate.png");
    private static final Skin SHELL = new Skin(0.0F, 0.0F, 0.5F, 0.5F);
    private static final Skin INNER = new Skin(0.5F, 0.0F, 1.0F, 0.5F);
    private static final Skin LIGHT = new Skin(0.5F, 0.5F, 1.0F, 1.0F);
    private static final float RETRACT_TICKS = 6.0F;
    private static final float FORGET_AFTER = 40.0F;
    private static final Map<Integer, Track> TRACKS = new HashMap<>();

    private enum Shape {
        ROCKET,
        PANELS,
        FINS,
        RAMS,
        CLAMP
    }

    public NanoShapesLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(
        PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing, float limbAmount, float partialTick, float age, float yaw, float pitch
    ) {
        Track track = track(player);
        if (track != null && !player.isInvisible()) {
            PlayerModel<AbstractClientPlayer> model = this.getParentModel();
            for (Shape shape : Shape.values()) {
                draw(pose, buffers, light, track, shape, model, false);
                if (shape == Shape.RAMS) {
                    draw(pose, buffers, light, track, shape, model, true);
                }
            }
        }
    }

    public static void renderInHand(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, PlayerModel<AbstractClientPlayer> model, boolean right) {
        Track track = track(player);
        if (track != null) {
            draw(pose, buffers, light, track, Shape.RAMS, model, right);
            if (!right) {
                draw(pose, buffers, light, track, Shape.CLAMP, model, false);
            }
        }
    }

    @Nullable
    private static Track track(AbstractClientPlayer player) {
        SuitDefinition suit = SuitCapabilities.fullSuit(player);
        Track track = TRACKS.get(player.getId());
        if (suit == null || !suit.nanotech()) {
            TRACKS.remove(player.getId());
            return null;
        }

        float now = NanoFormation.now();
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        FlightVisuals.Entry flight = FlightVisuals.get(player);
        ActionPose action = ActionPoses.pose(player);
        boolean[] wanted = {
            flight != null && flight.state().thrusting() && FlightModifiers.megaThruster(player),
            action == ActionPose.PANELS,
            AbilityToggles.anyActive(chest, NanoConductorAbility.class),
            action == ActionPose.RAM,
            action == ActionPose.CLAMP
        };
        if (track == null || now - track.seen > FORGET_AFTER) {
            track = new Track(suit.palette());
            TRACKS.put(player.getId(), track);
        }

        for (int i = 0; i < wanted.length; i++) {
            if (track.out[i] != wanted[i]) {
                track.out[i] = wanted[i];
                track.since[i] = now;
            }
        }

        track.palette = suit.palette();
        track.seen = now;
        return track;
    }

    private static void draw(PoseStack pose, MultiBufferSource buffers, int light, Track track, Shape shape, PlayerModel<?> model, boolean right) {
        int i = shape.ordinal();
        float age = NanoFormation.now() - track.since[i];
        ResourceLocation texture = PLATE;
        float open = 1.0F;
        if (track.out[i]) {
            float share = age / CommonConfig.NANO_WEAPON_TICKS.get();
            if (share < 1.0F) {
                texture = NanoFront.plate(PLATE, Mth.clamp((int)(share * NanoFront.FORM_STEPS), 0, NanoFront.FORM_STEPS - 1), false);
                open = 1.0F - (1.0F - share) * (1.0F - share);
            }
        } else {
            float share = age / RETRACT_TICKS;
            if (share >= 1.0F) {
                return;
            }

            texture = NanoFront.plate(PLATE, Mth.clamp((int)(share * NanoFront.MELT_STEPS), 0, NanoFront.MELT_STEPS - 1), true);
            open = 1.0F - share;
        }

        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
        Skin main = SHELL.tint(track.palette.primary());
        Skin trim = SHELL.tint(track.palette.secondary());
        Skin glow = LIGHT.tint(track.palette.glow());
        pose.pushPose();
        switch (shape) {
            case ROCKET -> {
                between(pose, model.rightLeg, model.leftLeg);
                pose.scale(1.0F / 16.0F, 1.0F / 16.0F, 1.0F / 16.0F);
                rocket(pose, buffer, light, main, trim, glow, open);
            }
            case PANELS -> {
                model.body.translateAndRotate(pose);
                pose.scale(1.0F / 16.0F, 1.0F / 16.0F, 1.0F / 16.0F);
                panels(pose, buffer, light, main, trim, glow, open);
            }
            case FINS -> {
                model.body.translateAndRotate(pose);
                pose.scale(1.0F / 16.0F, 1.0F / 16.0F, 1.0F / 16.0F);
                for (int side = -1; side <= 1; side += 2) {
                    for (int k = 0; k < 3; k++) {
                        Vec3 root = new Vec3(side * (2.2 + 1.7 * k), 0.6, 1.6);
                        Vec3 tip = root.add(new Vec3(side * (0.5 + 0.5 * k), -5.2 + 1.1 * k, 1.4).scale(open));
                        Boxes.bar(pose, buffer, root, tip, 0.42F, trim, light);
                        Boxes.cube(pose, buffer, tip, 0.5F, glow, LightTexture.FULL_BRIGHT);
                    }
                }
            }
            case RAMS -> {
                (right ? model.rightArm : model.leftArm).translateAndRotate(pose);
                pose.scale(1.0F / 16.0F, 1.0F / 16.0F, 1.0F / 16.0F);
                pose.translate(right ? -1.0F : 1.0F, 0.0F, 0.0F);
                float s = 0.7F + 0.3F * open;
                Boxes.box(pose, buffer, -2.9F, 4.5F, -2.9F, 2.9F, 8.5F, 2.9F, trim, light);
                Boxes.box(pose, buffer, -4.0F * s, 8.5F, -4.0F * s, 4.0F * s, 8.5F + 6.0F * open, 4.0F * s, main, light);
                Boxes.box(pose, buffer, -3.2F * s, 8.5F + 6.0F * open, -3.2F * s, 3.2F * s, 8.5F + 7.6F * open, 3.2F * s, trim, light);
                for (int side = -1; side <= 1; side += 2) {
                    Boxes.box(pose, buffer, side * 4.05F * s - 0.2F, 10.0F, -2.4F, side * 4.05F * s + 0.2F, 10.0F + 3.0F * open, 2.4F, glow, LightTexture.FULL_BRIGHT);
                }
            }
            case CLAMP -> {
                model.leftArm.translateAndRotate(pose);
                pose.scale(1.0F / 16.0F, 1.0F / 16.0F, 1.0F / 16.0F);
                pose.translate(1.0F, 0.0F, 0.0F);
                // Grows open, then snaps shut around its catch.
                float shut = track.out[i] ? Mth.clamp((age - CommonConfig.NANO_WEAPON_TICKS.get()) / 3.0F, 0.0F, 1.0F) : 0.0F;
                Boxes.box(pose, buffer, -2.8F, 6.0F, -2.8F, 2.8F, 10.5F, 2.8F, main, light);
                Boxes.box(pose, buffer, -1.4F, 10.5F, -1.4F, 1.4F, 11.1F, 1.4F, glow, LightTexture.FULL_BRIGHT);
                for (int side = -1; side <= 1; side += 2) {
                    Vec3 elbow = new Vec3(side * Mth.lerp(shut, 7.5F, 6.0F) * open, 10.0 + 5.5 * open, 0.0);
                    Vec3 tip = new Vec3(side * Mth.lerp(shut, 6.0F, 1.6F) * open, 10.0 + 13.0 * open, 0.0);
                    Boxes.bar(pose, buffer, new Vec3(side * 2.2, 9.5, 0.0), elbow, 1.25F, trim, light);
                    Boxes.bar(pose, buffer, elbow, tip, 0.95F, main, light);
                    Boxes.cube(pose, buffer, elbow, 1.4F, INNER, light);
                }
            }
        }

        pose.popPose();
    }

    /** Feet and shins in one shell that ends in a single bell. */
    private static void rocket(PoseStack pose, VertexConsumer buffer, int light, Skin main, Skin trim, Skin glow, float open) {
        Boxes.box(pose, buffer, -4.3F, 4.5F, -2.5F, 4.3F, 9.0F, 2.7F, main, light);
        Boxes.box(pose, buffer, -3.5F, 9.0F, -2.9F, 3.5F, 9.0F + 2.2F * open, 3.1F, trim, light);
        float neck = 9.0F + 2.2F * open;
        Boxes.box(pose, buffer, -2.2F, neck, -2.2F, 2.2F, neck + 1.2F * open, 2.2F, INNER, light);
        float bell = neck + 1.2F * open;
        Boxes.box(pose, buffer, -2.9F, bell, -2.9F, 2.9F, bell + 1.4F * open, 2.9F, main, light);
        Boxes.box(pose, buffer, -3.7F, bell + 1.4F * open, -3.7F, 3.7F, bell + 3.2F * open, 3.7F, trim, light);
        Boxes.box(pose, buffer, -2.8F, bell + 3.2F * open, -2.8F, 2.8F, bell + 3.3F * open, 2.8F, glow, LightTexture.FULL_BRIGHT);
        for (int side = -1; side <= 1; side += 2) {
            Boxes.bar(pose, buffer, new Vec3(side * 4.0, 6.0, 0.6), new Vec3(side * (4.0 + 3.0 * open), 6.0 + 5.5 * open, 1.6), 0.55F, trim, light);
        }
    }

    /** Where an emitter is on the body, in model units: three a side, fanned out behind the shoulders. */
    public static Vec3 emitter(int index, float open) {
        int side = index % 2 == 0 ? -1 : 1;
        int row = index / 2;
        Vec3 root = new Vec3(side * 1.6, 2.0 + 2.0 * row, 2.4);
        Vec3 out = new Vec3(side * (6.0 + 2.2 * (row == 1 ? 1.4 : 0.6)), -4.5 + 5.2 * row, 5.0);
        return root.add(out.subtract(root).scale(open));
    }

    private static void panels(PoseStack pose, VertexConsumer buffer, int light, Skin main, Skin trim, Skin glow, float open) {
        for (int i = 0; i < 6; i++) {
            Vec3 at = emitter(i, open);
            Boxes.bar(pose, buffer, emitter(i, 0.0F), at, 0.5F, INNER, light);
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(Axis.ZP.rotationDegrees((i % 2 == 0 ? -1 : 1) * (35.0F - 35.0F * (i / 2))));
            float s = 0.5F + 0.5F * open;
            Boxes.box(pose, buffer, -2.1F * s, -2.1F * s, -0.5F, 2.1F * s, 2.1F * s, 0.7F, main, light);
            Boxes.box(pose, buffer, -1.6F * s, -1.6F * s, -0.9F, 1.6F * s, 1.6F * s, -0.5F, trim, light);
            Boxes.box(pose, buffer, -1.0F * s, -1.0F * s, -1.1F, 1.0F * s, 1.0F * s, -0.9F, glow, LightTexture.FULL_BRIGHT);
            pose.popPose();
        }
    }

    private static void between(PoseStack pose, ModelPart a, ModelPart b) {
        pose.translate((a.x + b.x) / 32.0F, (a.y + b.y) / 32.0F, (a.z + b.z) / 32.0F);
        pose.mulPose(Axis.ZP.rotation((a.zRot + b.zRot) / 2.0F));
        pose.mulPose(Axis.YP.rotation((a.yRot + b.yRot) / 2.0F));
        pose.mulPose(Axis.XP.rotation((a.xRot + b.xRot) / 2.0F));
    }

    private static final class Track {
        final boolean[] out = new boolean[Shape.values().length];
        final float[] since = new float[Shape.values().length];
        Palette palette;
        float seen;

        Track(Palette palette) {
            this.palette = palette;
            java.util.Arrays.fill(this.since, -1000.0F);
        }
    }
}
