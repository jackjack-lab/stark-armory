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
            if (armor instanceof SuitArmorRenderer suit) {
                suit.renderArm(poseStack, event.getMultiBufferSource(), event.getPackedLight(), right);
            }

            NanoWeaponLayer.renderInHand(poseStack, event.getMultiBufferSource(), event.getPackedLight(), player, body, right);
            NanoShapesLayer.renderInHand(poseStack, event.getMultiBufferSource(), event.getPackedLight(), player, body, right);
        }
    }
}
