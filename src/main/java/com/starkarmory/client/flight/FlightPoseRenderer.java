package com.starkarmory.client.flight;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.event.RenderPlayerEvent.Post;
import net.minecraftforge.client.event.RenderPlayerEvent.Pre;

public final class FlightPoseRenderer {
    private static final float PIVOT = 0.9F;
    private static final float LANDING_DROP = 0.45F;
    private static final Deque<Boolean> PUSHED = new ArrayDeque<>();

    private FlightPoseRenderer() {
    }

    public static void pre(Pre event) {
        Player player = event.getEntity();
        FlightVisuals.Entry entry = FlightVisuals.get(player);
        float partialTick = event.getPartialTick();
        float tilt = entry == null ? 0.0F : entry.tilt(partialTick);
        float landing = entry == null ? 0.0F : entry.landing(partialTick);
        boolean active = Math.abs(tilt) > 0.5F || landing > 0.01F;
        PUSHED.push(active);
        if (active) {
            PoseStack poseStack = event.getPoseStack();
            poseStack.pushPose();
            poseStack.translate(0.0F, -0.45F * landing, 0.0F);
            if (Math.abs(tilt) > 0.5F) {
                float yaw = Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);
                poseStack.translate(0.0F, 0.9F, 0.0F);
                poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));
                poseStack.mulPose(Axis.XP.rotationDegrees(tilt));
                poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
                poseStack.translate(0.0F, -0.9F, 0.0F);
            }
        }
    }

    public static void post(Post event) {
        if (Boolean.TRUE.equals(PUSHED.poll())) {
            event.getPoseStack().popPose();
        }
    }
}
