package com.starksolution.client.render;

import com.starksolution.client.flight.SuitWater;
import com.starksolution.client.fx.Fx;
import com.starksolution.config.ClientConfig;
import com.starksolution.energy.SuitEnergy;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/** How the lights and the plates of a suit look right now: brighter in the dark, blinking with an empty reactor, wet out of the water. */
public final class SuitShine {
    /** Below this share of its charge the reactor blinks. */
    private static final float LOW = 0.1F;
    private static final float STRONGEST = 0.7F;

    private SuitShine() {
    }

    /** Extra glow, from 0 in full light to almost as much again in the dark. */
    public static float night(@Nullable Entity entity, int light) {
        if (entity == null || !ClientConfig.SUIT_SHINE.get()) {
            return 0.0F;
        }

        float sky = Math.max(0, LightTexture.sky(light) - entity.level().getSkyDarken()) / 15.0F;
        float lit = Math.max(LightTexture.block(light) / 15.0F, sky);
        return Mth.clamp((0.75F - lit) / 0.75F, 0.0F, 1.0F) * STRONGEST;
    }

    /** With almost no charge left the lights go off for a moment, again and again. */
    public static boolean blinkedOff(@Nullable Entity entity) {
        if (!(entity instanceof LivingEntity living) || !ClientConfig.SUIT_SHINE.get() || !SuitEnergy.hasChestReactor(living)) {
            return false;
        }

        float ratio = SuitEnergy.ratio(living);
        return ratio > 0.0F && ratio < LOW && living.tickCount % 20 < 4;
    }

    /** Plates still wet: only with shaders, the only ones that show it. */
    public static boolean wet(@Nullable Entity entity) {
        return entity instanceof LivingEntity living && ClientConfig.SUIT_SHINE.get() && SuitWater.wetness(living) > 0.25F && Fx.shaders();
    }
}
