package com.starkarmory.client.flight;

import net.minecraft.world.entity.LivingEntity;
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
        PUSHED.push(lean(event.getPoseStack(), player, event.getPartialTick()));
    }

    /** Tilts and rolls the whole body. True when it pushed a pose the caller has to pop. */
    public static boolean lean(PoseStack poseStack, LivingEntity entity, float partialTick) {
        FlightVisuals.Entry entry = FlightVisuals.get(entity);
        float tilt = entry == null ? 0.0F : entry.tilt(partialTick);
        float roll = entry == null ? 0.0F : entry.roll(partialTick);
        float landing = entry == null ? 0.0F : entry.landing(partialTick);
        boolean turned = Math.abs(tilt) > 0.5F || Math.abs(roll) > 0.5F;
        if (!turned && landing <= 0.01F) {
            return false;
        }

        poseStack.pushPose();
        poseStack.translate(0.0F, -0.45F * landing, 0.0F);
        if (turned) {
            float yaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
            poseStack.translate(0.0F, 0.9F, 0.0F);
            poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));
            poseStack.mulPose(Axis.ZP.rotationDegrees(roll));
            poseStack.mulPose(Axis.XP.rotationDegrees(tilt));
            poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
            poseStack.translate(0.0F, -0.9F, 0.0F);
        }

        return true;
    }

    public static void post(Post event) {
        if (Boolean.TRUE.equals(PUSHED.poll())) {
            event.getPoseStack().popPose();
        }
    }
}
