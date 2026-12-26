package com.starksolution.client.flight;

import com.starksolution.flight.BodyLean;
import net.minecraft.world.entity.LivingEntity;
import com.mojang.blaze3d.vertex.PoseStack;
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
        BodyLean lean = FlightVisuals.lean(entity, partialTick);
        float landing = entry == null ? 0.0F : entry.landing(partialTick);
        boolean turned = lean.attitude() != null || Math.abs(lean.tilt()) > 0.5F || Math.abs(lean.roll()) > 0.5F;
        if (!turned && landing <= 0.01F) {
            return false;
        }

        poseStack.pushPose();
        poseStack.translate(0.0F, -0.45F * landing, 0.0F);
        if (turned) {
            float yaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
            poseStack.translate(0.0F, 0.9F, 0.0F);
            poseStack.mulPose(lean.turned(yaw));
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
