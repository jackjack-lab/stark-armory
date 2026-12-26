package com.starksolution.recall;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class StepOut {
    private StepOut() {
    }

    public static void move(ServerPlayer player) {
        float yaw = player.yBodyRot * (float) (Math.PI / 180.0);
        Vec3 forward = new Vec3(-Mth.sin(yaw), 0.0, Mth.cos(yaw));
        Vec3 left = new Vec3(Mth.cos(yaw), 0.0, Mth.sin(yaw));
        Vec3[] offsets = new Vec3[]{forward.scale(-0.9), left.scale(0.9), left.scale(-0.9), forward.scale(0.9)};

        for (Vec3 offset : offsets) {
            AABB moved = player.getBoundingBox().move(offset);
            if (player.level().noCollision(player, moved)) {
                Vec3 to = player.position().add(offset);
                player.teleportTo(to.x, to.y, to.z);
                return;
            }
        }
    }
}
