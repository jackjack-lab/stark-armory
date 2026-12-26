package com.starksolution.client.recall;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.starksolution.ability.ArmAim;
import com.starksolution.client.ability.ActionPoses;
import com.starksolution.client.ability.AimEffects;
import com.starksolution.client.render.NanoFormation;
import com.starksolution.suit.SuitPoints;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.client.event.RenderHandEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class RecallHand {
    private static final float MAX_YAW = 35.0F;
    private static final float MAX_PITCH = 25.0F;

    private RecallHand() {
    }

    public static void render(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player != null) {
            float up = ActionPoses.raised(player, false, event.getPartialTick());
            float upLeft = ActionPoses.raised(player, true, event.getPartialTick());
            if (up > 0.0F || upLeft > 0.0F) {
                event.setCanceled(true);
                if (event.getHand() == InteractionHand.MAIN_HAND) {
                    if (up > 0.0F) {
                        aim(event, player, false, up);
                    }

                    if (upLeft > 0.0F) {
                        aim(event, player, true, upLeft);
                    }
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

    /** The whole arm stretched towards the crosshair. It starts from a clean pose: walking and turning do not sway it. */
    private static void aim(RenderHandEvent event, LocalPlayer player, boolean left, float up) {
        float side = left ? -1.0F : 1.0F;
        float recoil = ActionPoses.recoil(player, left, event.getPartialTick());
        float down = 1.0F - up;
        Vector3f shoulder = new Vector3f(side * 0.43F, -0.43F - 0.5F * down, -0.12F + 0.3F * down + 0.1F * recoil);
        Vector3f sight = new Vector3f(side * -0.17F, 0.17F + 0.12F * recoil - 0.5F * down, -0.9F).normalize();
        Vector3f above = new Vector3f(sight).mul(-sight.y).add(0.0F, 1.0F, 0.0F).normalize();
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.last().pose().identity();
        pose.last().normal().identity();
        pose.translate(shoulder.x, shoulder.y, shoulder.z);
        pose.mulPose(new Quaternionf().setFromNormalized(ArmAim.stretched(sight, above)));
        // Minecraft draws a resting arm a little outwards: undone here, or the palm would miss its light.
        pose.mulPose(Axis.ZP.rotation(side * -0.1F));
        pose.translate(side * 5.0F / 16.0F, -2.0F / 16.0F, 0.0F);
        renderArm(pose, event.getMultiBufferSource(), event.getPackedLight(), player, !left);
        pose.popPose();
        if (ActionPoses.aiming(player, left)) {
            float reach = (float)(22.5 - SuitPoints.of(player).hand().y) / 16.0F;
            AimEffects.inHand(event.getMultiBufferSource(), player, left, sight.mul(reach).add(shoulder), event.getPartialTick());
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
