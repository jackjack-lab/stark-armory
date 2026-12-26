package com.starksolution.client.recall;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;

public final class CameraShake {
    private static final float DURATION = 7.0F;
    private static float strength;
    private static long start;

    private CameraShake() {
    }

    public static void kick(float power) {
        long now = now();
        float left = remaining(now);
        strength = Math.min(1.6F, left + power);
        start = now;
    }

    public static void apply(ComputeCameraAngles event) {
        if (!(strength <= 0.0F)) {
            float t = (float)(now() - start) + (float)event.getPartialTick();
            if (t >= 7.0F) {
                strength = 0.0F;
            } else {
                float fade = 1.0F - t / 7.0F;
                float amount = strength * fade * fade;
                event.setPitch(event.getPitch() + Mth.sin(t * 2.7F) * 1.6F * amount);
                event.setRoll(event.getRoll() + Mth.sin(t * 3.4F + 1.0F) * 1.2F * amount);
            }
        }
    }

    public static void clear() {
        strength = 0.0F;
    }

    private static float remaining(long now) {
        if (strength <= 0.0F) {
            return 0.0F;
        }

        float t = (float)(now - start);
        return t >= 7.0F ? 0.0F : strength * (1.0F - t / 7.0F);
    }

    private static long now() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? 0L : mc.level.getGameTime();
    }
}
