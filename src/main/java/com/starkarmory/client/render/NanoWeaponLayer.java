package com.starkarmory.client.render;

import com.starkarmory.suit.SuitCapabilities;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starkarmory.StarkArmory;
import com.starkarmory.ability.AbilityToggles;
import com.starkarmory.ability.impl.NanoBladesAbility;
import com.starkarmory.ability.impl.NanoShieldAbility;
import com.starkarmory.item.SuitArmorItem;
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
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public class NanoWeaponLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(StarkArmory.id("nano_weapons"), "main");
    private static final ResourceLocation TEXTURE = StarkArmory.id("textures/entity/nano_weapons.png");
    private final ModelPart blade;
    private final ModelPart shield;

    public NanoWeaponLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, EntityModelSet models) {
        super(parent);
        ModelPart root = models.bakeLayer(LAYER);
        this.blade = root.getChild("blade");
        this.shield = root.getChild("shield");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("blade", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5F, 9.0F, -1.5F, 1.0F, 13.0F, 3.0F), PartPose.ZERO);
        root.addOrReplaceChild("shield", CubeListBuilder.create().texOffs(16, 0).addBox(-5.0F, 9.5F, -6.0F, 12.0F, 1.0F, 12.0F), PartPose.ZERO);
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
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.getItem() instanceof SuitArmorItem && AbilityToggles.anyOn(chest) && SuitCapabilities.fullSuit(player) != null) {
            boolean bladeOut = AbilityToggles.anyActive(chest, NanoBladesAbility.class);
            boolean shieldUp = AbilityToggles.anyActive(chest, NanoShieldAbility.class);
            if (bladeOut || shieldUp) {
                VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
                if (bladeOut) {
                    poseStack.pushPose();
                    this.getParentModel().rightArm.translateAndRotate(poseStack);
                    this.blade.render(poseStack, consumer, 15728880, OverlayTexture.NO_OVERLAY);
                    poseStack.popPose();
                }

                if (shieldUp) {
                    poseStack.pushPose();
                    this.getParentModel().leftArm.translateAndRotate(poseStack);
                    this.shield.render(poseStack, consumer, 15728880, OverlayTexture.NO_OVERLAY);
                    poseStack.popPose();
                }
            }
        }
    }
}
