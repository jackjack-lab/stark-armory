package com.starksolution.energy;

import com.starksolution.config.CommonConfig;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.registry.ModEffects;
import com.starksolution.suit.SuitDefinition;
import com.starksolution.suit.SuitTrait;
import com.starksolution.suit.SuitTraits;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;

public final class PalladiumHandler {
    private static final int EFFECT_DURATION = 400;
    private static final int REFRESH_BELOW = 220;

    private PalladiumHandler() {
    }

    public static void tick(ServerPlayer player, StarkPlayerData data) {
        if (!data.newElementReactor()) {
            SuitDefinition chest = SuitArmorItem.suitIn(player, EquipmentSlot.CHEST);
            boolean filtered = SuitTraits.has(player, SuitTrait.TOXIN_FILTER) && player.tickCount % 2 == 0;
            if (chest != null && chest.palladiumReactor() && !filtered) {
                data.setPalladiumExposure(data.palladiumExposure() + 1);
            }

            int stage = stage(data.palladiumExposure());
            if (stage >= 0 && player.tickCount % 20 == 0) {
                MobEffectInstance current = player.getEffect(ModEffects.PALLADIUM_POISONING.get());
                if (current == null || current.getAmplifier() != stage || current.getDuration() < 220) {
                    player.addEffect(new MobEffectInstance(ModEffects.PALLADIUM_POISONING.get(), 400, stage, false, true, true));
                }
            }
        }
    }

    public static int stage(int exposure) {
        if (exposure >= CommonConfig.PALLADIUM_STAGE2_TICKS.get()) {
            return 1;
        } else {
            return exposure >= CommonConfig.PALLADIUM_STAGE1_TICKS.get() ? 0 : -1;
        }
    }

    public static void cure(ServerPlayer player, StarkPlayerData data) {
        if (!data.newElementReactor()) {
            data.reactor().install(ChestReactor.CLEAN_LEVEL, Integer.MAX_VALUE);
        }

        cleanse(player, data);
    }

    /** With no palladium left in the chest the blood clears. */
    public static void cleanse(ServerPlayer player, StarkPlayerData data) {
        data.setPalladiumExposure(0);
        player.removeEffect(ModEffects.PALLADIUM_POISONING.get());
    }
}
