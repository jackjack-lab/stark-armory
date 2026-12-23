package com.starkarmory.client.input;

import com.starkarmory.client.flight.FreeFlight;
import com.mojang.blaze3d.platform.InputConstants.Type;
import com.starkarmory.client.hud.HudState;
import com.starkarmory.item.SuitArmorItem;
import com.starkarmory.network.KeyAction;
import com.starkarmory.network.KeyActionPacket;
import com.starkarmory.network.ModNetwork;
import com.starkarmory.registry.ModSounds;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;

public final class SuitKeys {
    public static final String CATEGORY = "key.categories.starkarmory";
    public static final KeyMapping FACEPLATE = key("faceplate", 86);
    public static final KeyMapping TOGGLE_HUD = key("toggle_hud", 72);
    public static final KeyMapping NIGHT_VISION = key("night_vision", 74);
    public static final KeyMapping REPULSOR = key("repulsor", 82);
    public static final KeyMapping UNIBEAM = key("unibeam", 71);
    public static final KeyMapping MISSILES = key("missiles", 77);
    public static final KeyMapping WHEEL = key("ability_wheel", 90);
    public static final KeyMapping NANO_WHEEL = key("nano_wheel", 88);
    public static final KeyMapping RECALL = key("recall", 66);
    public static final KeyMapping LEAVE_SUIT = key("leave_suit", 78);

    public static final KeyMapping FREE_FLIGHT = key("free_flight", 342);

    private SuitKeys() {
    }

    private static KeyMapping key(String name, int defaultKey) {
        return new KeyMapping("key.starkarmory." + name, KeyConflictContext.IN_GAME, Type.KEYSYM, defaultKey, "key.categories.starkarmory");
    }

    public static void register(RegisterKeyMappingsEvent event) {
        event.register(FACEPLATE);
        event.register(TOGGLE_HUD);
        event.register(NIGHT_VISION);
        event.register(REPULSOR);
        event.register(UNIBEAM);
        event.register(MISSILES);
        event.register(WHEEL);
        event.register(NANO_WHEEL);
        event.register(RECALL);
        event.register(LEAVE_SUIT);
        event.register(FREE_FLIGHT);
    }

    public static void tick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player != null) {
            boolean suitHelmet = player.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof SuitArmorItem;

            while (FREE_FLIGHT.consumeClick()) {
                FreeFlight.toggle(player);
            }

            while (FACEPLATE.consumeClick()) {
                if (suitHelmet) {
                    ModNetwork.sendToServer(new KeyActionPacket(KeyAction.FACEPLATE));
                }
            }

            while (NIGHT_VISION.consumeClick()) {
                if (suitHelmet) {
                    ModNetwork.sendToServer(new KeyActionPacket(KeyAction.NIGHT_VISION));
                }
            }

            while (TOGGLE_HUD.consumeClick()) {
                if (suitHelmet) {
                    HudState.toggleHidden();
                    mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.HUD_BEEP.get(), 1.2F, 0.4F));
                }
            }
        }
    }
}
