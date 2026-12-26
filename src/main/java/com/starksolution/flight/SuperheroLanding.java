package com.starksolution.flight;

import com.starksolution.progress.Milestone;
import com.starksolution.ability.Shockwave;
import com.starksolution.config.CommonConfig;
import com.starksolution.data.StarkPlayerData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;

public final class SuperheroLanding {
    private static final int POSE_TICKS = 24;

    private SuperheroLanding() {
    }

    public static void trigger(ServerPlayer player, StarkPlayerData data, double impact) {
        Milestone.LANDING.reached(player);
        if (data.landingTicks() <= 0) {
            float strength = (float)Mth.clamp(impact, 0.5, 3.0);
            double radius = 2.5 + strength * 1.5;
            float damage = (3.0F + strength * 5.0F) * CommonConfig.LANDING_DAMAGE_MULTIPLIER.get().floatValue();
            Shockwave.blast(player.serverLevel(), player, player, player.position(), radius, damage, strength);
            Shockwave.effects(player.serverLevel(), player, player.position(), radius, 1.2F, 0.3F * strength);
            data.setLandingTicks(24);
        }
    }
}
