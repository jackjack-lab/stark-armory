package com.starksolution.recall;

import com.starksolution.ability.ActionPose;
import com.starksolution.network.ActionPosePacket;
import com.starksolution.network.ModNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class RecallGesture {
    private static final int TICKS = 50;

    private RecallGesture() {
    }

    public static void point(ServerPlayer player, Vec3 toward) {
        Vec3 dir = toward.subtract(player.getEyePosition());
        if (dir.lengthSqr() < 1.0E-4) {
            dir = player.getLookAngle();
        }

        float yaw = (float)(Mth.atan2(-dir.x, dir.z) * 180.0F / (float)Math.PI);
        float pitch = (float)(-Mth.atan2(dir.y, dir.horizontalDistance()) * 180.0F / (float)Math.PI);
        ModNetwork.sendToTrackingAndSelf(player, new ActionPosePacket(player.getId(), ActionPose.RECALL, 50, false, yaw, Mth.clamp(pitch, -80.0F, 60.0F)));
    }
}
