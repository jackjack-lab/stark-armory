package com.starksolution.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starksolution.item.SuitArmorItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.RenderArmEvent;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** Minecraft draws a bare arm in first person: this puts the suit on it, nanotech front included. */
public final class FirstPersonArm {
    private FirstPersonArm() {
    }

    /** A palm charging lights its own hand and arm, more the fuller the charge. */
    private static int palmLit(AbstractClientPlayer player, boolean right, int light) {
        if (!com.starksolution.config.ClientConfig.SUIT_SHINE.get()) {
            return light;
        }

        float charge = com.starksolution.client.ability.ActionPoses.aiming(player, !right) ? com.starksolution.client.ability.ActionPoses.charge(player, !right, Minecraft.getInstance().getFrameTime()) : 0.0F;
        if (charge <= 0.0F) {
            return light;
        }

        int block = Math.max(net.minecraft.client.renderer.LightTexture.block(light), Math.round(7.0F + 8.0F * charge));
        return net.minecraft.client.renderer.LightTexture.pack(Math.min(15, block), net.minecraft.client.renderer.LightTexture.sky(light));
    }

    public static void render(RenderArmEvent event) {
        AbstractClientPlayer player = event.getPlayer();
        ItemStack stack = player.getItemBySlot(EquipmentSlot.CHEST);
        if (stack.getItem() instanceof SuitArmorItem
            && Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer) {
            boolean right = event.getArm() == HumanoidArm.RIGHT;
            PlayerModel<AbstractClientPlayer> body = renderer.getModel();
            body.attackTime = 0.0F;
            body.crouching = false;
            // True until the player has been drawn once from outside: the suit came out child-sized and off the arm.
            body.young = false;
            body.swimAmount = 0.0F;
            body.setupAnim(player, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
            (right ? body.rightArm : body.leftArm).xRot = 0.0F;
            HumanoidModel<?> armor = IClientItemExtensions.of(stack).getHumanoidArmorModel(player, stack, EquipmentSlot.CHEST, body);
            PoseStack poseStack = event.getPoseStack();
            int light = palmLit(player, right, event.getPackedLight());
            if (armor instanceof SuitArmorRenderer suit) {
                suit.renderArm(poseStack, event.getMultiBufferSource(), light, right);
            }

            NanoWeaponLayer.renderInHand(poseStack, event.getMultiBufferSource(), light, player, body, right);
            NanoShapesLayer.renderInHand(poseStack, event.getMultiBufferSource(), light, player, body, right);
        }
    }
}
