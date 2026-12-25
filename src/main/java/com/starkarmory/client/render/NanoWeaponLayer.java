package com.starkarmory.client.render;

import com.starkarmory.ability.ModAbilities;
import com.mojang.blaze3d.vertex.PoseStack;
import com.starkarmory.StarkArmory;
import com.starkarmory.ability.AbilityToggles;
import com.starkarmory.ability.ActionPose;
import com.starkarmory.ability.impl.NanoBladesAbility;
import com.starkarmory.ability.impl.NanoShieldAbility;
import com.starkarmory.client.ability.ActionPoses;
import com.starkarmory.config.CommonConfig;
import com.starkarmory.item.SuitArmorItem;
import com.starkarmory.suit.Palette;
import com.starkarmory.suit.SuitCapabilities;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Blade, shield and cannon, growing out of the hand and flowing back into it. */
public class NanoWeaponLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(StarkArmory.id("nano_weapons"), "main");
    private static final ResourceLocation TEXTURE = StarkArmory.id("textures/entity/nano_weapons.png");
    private static final int BLADE = 0;
    private static final int SHIELD = 1;
    private static final int CANNON = 2;
    private static final int HAMMER = 3;
    private static final float RETRACT_TICKS = 5.0F;
    private static final float FORGET_AFTER = 40.0F;
    private static final Map<Integer, Track> TRACKS = new HashMap<>();
    @Nullable
    private static ModelPart[] parts;

    public NanoWeaponLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, EntityModelSet models) {
        super(parent);
        ModelPart root = models.bakeLayer(LAYER);
        parts = new ModelPart[]{root.getChild("blade"), root.getChild("shield"), root.getChild("cannon"), root.getChild("hammer")};
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("blade", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5F, 9.0F, -1.5F, 1.0F, 13.0F, 3.0F), PartPose.ZERO);
        root.addOrReplaceChild("shield", CubeListBuilder.create().texOffs(16, 0).addBox(-5.0F, 9.5F, -6.0F, 12.0F, 1.0F, 12.0F), PartPose.ZERO);
        root.addOrReplaceChild(
            "cannon",
            CubeListBuilder.create()
                .texOffs(0, 17)
                .addBox(-4.0F, 7.0F, -3.0F, 6.0F, 9.0F, 6.0F)
                .texOffs(24, 17)
                .addBox(-3.0F, 16.0F, -2.0F, 4.0F, 3.0F, 4.0F),
            PartPose.ZERO
        );
        root.addOrReplaceChild("hammer", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5F, 9.0F, -1.5F, 1.0F, 13.0F, 3.0F), PartPose.ZERO)
            .addOrReplaceChild(
                "head", CubeListBuilder.create().texOffs(0, 17).addBox(-3.0F, -4.5F, -3.0F, 6.0F, 9.0F, 6.0F),
                PartPose.offsetAndRotation(-1.0F, 22.0F, 0.0F, Mth.HALF_PI, 0.0F, 0.0F)
            );
        return LayerDefinition.create(mesh, 64, 32);
    }

    public void render(
        PoseStack poseStack,
        MultiBufferSource buffers,
        int light,
        AbstractClientPlayer player,
        float limbSwing,
        float limbSwingAmount,
        float partialTick,
        float ageInTicks,
        float netHeadYaw,
        float headPitch
    ) {
        Track track = track(player);
        if (track != null) {
            draw(poseStack, buffers, light, track, BLADE, this.getParentModel().rightArm);
            draw(poseStack, buffers, light, track, SHIELD, this.getParentModel().leftArm);
            draw(poseStack, buffers, light, track, CANNON, this.getParentModel().rightArm);
            draw(poseStack, buffers, light, track, HAMMER, this.getParentModel().rightArm);
        }
    }

    public static void renderInHand(
        PoseStack poseStack, MultiBufferSource buffers, int light, AbstractClientPlayer player, PlayerModel<AbstractClientPlayer> body, boolean right
    ) {
        Track track = track(player);
        if (track != null && right) {
            draw(poseStack, buffers, light, track, BLADE, body.rightArm);
            draw(poseStack, buffers, light, track, CANNON, body.rightArm);
            draw(poseStack, buffers, light, track, HAMMER, body.rightArm);
        } else if (track != null) {
            draw(poseStack, buffers, light, track, SHIELD, body.leftArm);
        }
    }

    @Nullable
    private static Track track(AbstractClientPlayer player) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!(chest.getItem() instanceof SuitArmorItem)) {
            TRACKS.remove(player.getId());
            return null;
        }

        float now = NanoFormation.now();
        boolean ready = SuitCapabilities.fullSuit(player) != null;
        boolean toggled = ready && AbilityToggles.anyOn(chest);
        boolean[] wanted = {
            toggled && AbilityToggles.anyActive(chest, NanoBladesAbility.class),
            toggled && AbilityToggles.anyActive(chest, NanoShieldAbility.class),
            ready && ActionPoses.pose(player) == ActionPose.CANNON,
            ready && ActionPoses.pose(player) == ActionPose.HAMMER
        };
        Track track = TRACKS.get(player.getId());
        if (track == null || now - track.seen > FORGET_AFTER) {
            if (!wanted[BLADE] && !wanted[SHIELD] && !wanted[CANNON] && !wanted[HAMMER]) {
                return null;
            }

            track = new Track();
            TRACKS.put(player.getId(), track);
        }

        for (int i = 0; i < wanted.length; i++) {
            if (track.out[i] != wanted[i]) {
                track.out[i] = wanted[i];
                track.since[i] = now;
            }
        }

        track.bow = AbilityToggles.isOn(chest, ModAbilities.NANO_BLADES.get()) || track.bow && !wanted[BLADE];
        track.palette = ((SuitArmorItem)chest.getItem()).definition().palette();
        track.projector = AbilityToggles.isOn(chest, ModAbilities.NANO_SHIELD.get()) || track.projector && !wanted[SHIELD];
        track.seen = now;
        return track;
    }

    private static void draw(PoseStack poseStack, MultiBufferSource buffers, int light, Track track, int weapon, ModelPart arm) {
        float now = NanoFormation.now();
        float age = now - track.since[weapon];
        if (weapon == BLADE && track.bow) {
            float open = track.out[BLADE] ? age / CommonConfig.NANO_WEAPON_TICKS.get() : 1.0F - age / RETRACT_TICKS;
            if (open > 0.0F) {
                poseStack.pushPose();
                arm.translateAndRotate(poseStack);
                NanoBlade.draw(poseStack, buffers, light, track.palette, Math.min(1.0F, open), now);
                poseStack.popPose();
            }

            return;
        }

        ResourceLocation texture = TEXTURE;
        if (track.out[weapon]) {
            float share = age / CommonConfig.NANO_WEAPON_TICKS.get();
            if (share < 1.0F) {
                texture = NanoFront.weapon(TEXTURE, Mth.clamp((int)(share * NanoFront.FORM_STEPS), 0, NanoFront.FORM_STEPS - 1), false);
            }
        } else {
            float share = age / RETRACT_TICKS;
            if (share >= 1.0F) {
                return;
            }

            texture = NanoFront.weapon(TEXTURE, Mth.clamp((int)(share * NanoFront.MELT_STEPS), 0, NanoFront.MELT_STEPS - 1), true);
        }

        if (parts != null) {
            poseStack.pushPose();
            arm.translateAndRotate(poseStack);
            if (weapon == SHIELD && track.projector) {
                poseStack.translate(0.04F, 0.34F, 0.0F);
                poseStack.scale(0.45F, 0.45F, 0.45F);
            }

            parts[weapon].render(poseStack, buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), 15728880, OverlayTexture.NO_OVERLAY);
            float share = track.out[weapon] ? age / CommonConfig.NANO_WEAPON_TICKS.get() : 1.0F - age / RETRACT_TICKS;
            if (share < 1.0F) {
                poseStack.scale(1.0F / 16.0F, 1.0F / 16.0F, 1.0F / 16.0F);
                switch (weapon) {
                    case SHIELD -> NanoCubes.disc(poseStack, buffers, light, 1.0F, 10.0F, 7.5F, share, now, 11);
                    case CANNON -> NanoCubes.column(poseStack, buffers, light, -1.0F, 3.0F, 7.0F, 19.0F, share, now, 13);
                    case HAMMER -> NanoCubes.column(poseStack, buffers, light, -1.0F, 2.0F, 9.0F, 25.0F, share, now, 17);
                    default -> { }
                }
            }

            poseStack.popPose();
        }
    }

    private static final class Track {
        final boolean[] out = new boolean[4];
        /** The blue field needs a small projector, not a plate. */
        boolean projector;
        /** The nanotech suits grow the bow with the blue edge; the others keep their steel blade. */
        boolean bow;
        Palette palette;
        final float[] since = {-1000.0F, -1000.0F, -1000.0F, -1000.0F};
        float seen;
    }
}
