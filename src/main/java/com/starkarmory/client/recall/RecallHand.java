package com.starkarmory.client.recall;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.starkarmory.client.ability.ActionPoses;
import com.starkarmory.client.render.NanoFormation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.client.event.RenderHandEvent;

public final class RecallHand {
    private static final float MAX_YAW = 35.0F;
    private static final float MAX_PITCH = 25.0F;

    private RecallHand() {
    }

    public static void render(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player != null) {
            if (ActionPoses.aiming(player)) {
                event.setCanceled(true);
                if (event.getHand() == InteractionHand.MAIN_HAND) {
                    boolean right = !ActionPoses.leftHand(player);
                    float side = right ? 1.0F : -1.0F;
                    float recoil = ActionPoses.recoil(player, event.getPartialTick());
                    float shake = 0.004F * ActionPoses.charge(player, event.getPartialTick());
                    float time = player.tickCount + event.getPartialTick();
                    PoseStack pose = event.getPoseStack();
                    pose.pushPose();
                    pose.translate(Mth.sin(time * 2.7F) * shake, Mth.cos(time * 3.1F) * shake + 0.04F * recoil, 0.16F * recoil);
                    pose.mulPose(Axis.XP.rotationDegrees(8.0F + 9.0F * recoil));
                    armTransform(pose, side);
                    renderArm(pose, event.getMultiBufferSource(), event.getPackedLight(), player, right);
                    pose.popPose();
                }

                return;
            }

            float raised = NanoFormation.armsRaised(player);
            if (raised > 0.0F) {
                event.setCanceled(true);
                if (event.getHand() == InteractionHand.MAIN_HAND) {
                    for (int side = -1; side <= 1; side += 2) {
                        PoseStack pose = event.getPoseStack();
                        pose.pushPose();
                        pose.translate(side * 0.08F, -0.9F * (1.0F - raised), 0.0F);
                        armTransform(pose, side);
                        renderArm(pose, event.getMultiBufferSource(), event.getPackedLight(), player, side > 0);
                        pose.popPose();
                    }
                }

                return;
            }

            float[] aim = ActionPoses.recallAim(player, player.getYRot());
            if (aim != null) {
                event.setCanceled(true);
                if (event.getHand() == InteractionHand.MAIN_HAND) {
                    float yaw = Mth.clamp(aim[0], -35.0F, 35.0F);
                    float pitch = Mth.clamp(aim[1] - player.getXRot(), -25.0F, 25.0F);
                    boolean right = aim[0] >= -20.0F;
                    float side = right ? 1.0F : -1.0F;
                    PoseStack pose = event.getPoseStack();
                    pose.pushPose();
                    pose.mulPose(Axis.YP.rotationDegrees(-yaw));
                    pose.mulPose(Axis.XP.rotationDegrees(-pitch + 8.0F));
                    armTransform(pose, side);
                    renderArm(pose, event.getMultiBufferSource(), event.getPackedLight(), player, right);
                    pose.popPose();
                }
            }
        }
    }

    private static void armTransform(PoseStack pose, float side) {
        pose.translate(side * 0.5F, -0.35F, -0.85F);
        pose.mulPose(Axis.YP.rotationDegrees(side * 45.0F));
        pose.translate(side * -1.0F, 3.6F, 3.5F);
        pose.mulPose(Axis.ZP.rotationDegrees(side * 120.0F));
        pose.mulPose(Axis.XP.rotationDegrees(200.0F));
        pose.mulPose(Axis.YP.rotationDegrees(side * -135.0F));
        pose.translate(side * 5.6F, 0.0F, 0.0F);
    }

    private static void renderArm(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, boolean right) {
        if (Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer) {
            if (right) {
                renderer.renderRightHand(pose, buffers, light, player);
            } else {
                renderer.renderLeftHand(pose, buffers, light, player);
            }
        }
    }
}
