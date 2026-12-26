package com.starksolution.suit;

import com.starksolution.gadget.Glasses;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.network.HudMessagePacket;
import com.starksolution.network.KeyAction;
import com.starksolution.network.ModNetwork;
import com.starksolution.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public final class SuitActions {
    private SuitActions() {
    }

    public static void handle(ServerPlayer player, KeyAction action) {
        switch (action) {
            case FACEPLATE:
                toggleFaceplate(player);
                break;
            case NIGHT_VISION:
                toggleNightVision(player);
                break;
            case GLASSES:
                Glasses.toggle(player);
        }
    }

    private static void toggleFaceplate(ServerPlayer player) {
        ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
        if (helmet.getItem() instanceof SuitArmorItem item) {
            boolean open = !SuitArmorItem.isFaceplateOpen(helmet);
            SuitArmorItem.setFaceplateOpen(helmet, open);
            SuitDefinition suit = item.definition();
            if (suit.deployType() == DeployType.NANO || suit.deployType() == DeployType.EXTREMIS || suit.has(SuitTrait.RETRACTABLE_HELMET)) {
                player.level().playSound(null, player, (open ? ModSounds.NANO_HELMET_OPEN : ModSounds.NANO_HELMET_CLOSE).get(), SoundSource.PLAYERS, 0.8F, 1.0F);
            } else {
                player.level()
                    .playSound(
                        null,
                        player.getX(),
                        player.getEyeY(),
                        player.getZ(),
                        open ? ModSounds.FACEPLATE_OPEN.get() : ModSounds.FACEPLATE_CLOSE.get(),
                        SoundSource.PLAYERS,
                        0.8F,
                        1.0F
                    );
            }
        }
    }

    private static void toggleNightVision(ServerPlayer player) {
        SuitDefinition helmet = SuitArmorItem.suitIn(player, EquipmentSlot.HEAD);
        if (helmet != null) {
            if (!helmet.nightVision()) {
                ModNetwork.sendToPlayer(player, new HudMessagePacket(Component.translatable("hud.starkarmory.night_vision_unavailable"), false));
            } else {
                StarkPlayerData.get(player)
                    .ifPresent(
                        data -> {
                            data.setNightVision(!data.nightVision());
                            ModNetwork.sendToPlayer(
                                player,
                                new HudMessagePacket(
                                    Component.translatable(data.nightVision() ? "hud.starkarmory.night_vision_on" : "hud.starkarmory.night_vision_off"), false
                                )
                            );
                        }
                    );
            }
        }
    }
}
