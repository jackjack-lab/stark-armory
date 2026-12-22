package com.starkarmory.suit;

import com.starkarmory.data.StarkPlayerData;
import com.starkarmory.energy.SuitEnergy;
import com.starkarmory.item.SuitArmorItem;
import com.starkarmory.network.HudMessagePacket;
import com.starkarmory.network.ModNetwork;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public final class SuitStatus {
    private static final float[] WARNING_LEVELS = new float[]{0.2F, 0.1F, 0.05F};
    private static final int NIGHT_VISION_DURATION = 300;
    private static final int NIGHT_VISION_REFRESH = 220;

    private SuitStatus() {
    }

    public static void tick(ServerPlayer player, StarkPlayerData data) {
        SuitDamage.ejectDamaged(player);
        SuitDefinition suit = SuitCapabilities.fullSuit(player);
        ItemStack reactor = SuitEnergy.reactor(player);
        if (suit != null && SuitEnergy.get(reactor) <= 0 && player.tickCount % 20 == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1, false, false, true));
        }

        updateNightVision(player, data);
        updateEnergyWarnings(player, data, suit, reactor);
    }

    private static void updateNightVision(ServerPlayer player, StarkPlayerData data) {
        ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
        SuitDefinition suit = SuitArmorItem.suitIn(player, EquipmentSlot.HEAD);
        boolean active = SuitCapabilities.of(player).helmet() && data.nightVision() && suit != null && suit.nightVision() && !SuitArmorItem.isFaceplateOpen(helmet);
        if (active) {
            MobEffectInstance current = player.getEffect(MobEffects.NIGHT_VISION);
            if (current == null || current.getDuration() < 220) {
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0, false, false, false));
            }

            data.setNightVisionApplied(true);
        } else if (data.nightVisionApplied()) {
            MobEffectInstance current = player.getEffect(MobEffects.NIGHT_VISION);
            if (current != null && current.getDuration() <= 300) {
                player.removeEffect(MobEffects.NIGHT_VISION);
            }

            data.setNightVisionApplied(false);
        }
    }

    private static void updateEnergyWarnings(ServerPlayer player, StarkPlayerData data, SuitDefinition suit, ItemStack reactor) {
        if (suit == null) {
            data.setEnergyWarningBand(0);
        } else {
            float ratio = SuitEnergy.ratio(reactor);
            int band = ratio <= 0.0F ? WARNING_LEVELS.length + 1 : 0;

            for (int i = 0; i < WARNING_LEVELS.length && band == 0; i++) {
                if (ratio <= WARNING_LEVELS[WARNING_LEVELS.length - 1 - i]) {
                    band = WARNING_LEVELS.length - i;
                }
            }

            if (band > data.energyWarningBand()) {
                Component message = band > WARNING_LEVELS.length
                    ? Component.translatable("hud.starkarmory.energy_depleted")
                    : Component.translatable("hud.starkarmory.energy_low", Math.round(ratio * 100.0F));
                ModNetwork.sendToPlayer(player, new HudMessagePacket(message, true));
            }

            data.setEnergyWarningBand(band);
        }
    }
}
