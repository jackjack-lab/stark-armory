package com.starksolution.client.input;

import net.minecraftforge.client.loading.ClientModLoader;
import net.minecraftforge.client.settings.KeyModifier;
import net.minecraftforge.client.settings.IKeyConflictContext;
import com.starksolution.client.flight.FreeFlight;
import com.mojang.blaze3d.platform.InputConstants.Type;
import com.starksolution.client.glasses.GlassesConsole;
import com.starksolution.client.hud.HudState;
import com.starksolution.config.ClientConfig;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.network.KeyAction;
import com.starksolution.network.KeyActionPacket;
import com.starksolution.network.ModNetwork;
import com.starksolution.registry.ModSounds;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.common.ForgeConfigSpec.BooleanValue;

public final class SuitKeys {
    public static final String CATEGORY = "key.categories.starkarmory";
    private static final int OLD_UNIBEAM = 71;
    public static final KeyMapping FACEPLATE = key("faceplate", 86);
    public static final KeyMapping TOGGLE_HUD = key("toggle_hud", 72);
    public static final KeyMapping NIGHT_VISION = key("night_vision", 74);
    public static final KeyMapping REPULSOR = key("repulsor", 82);
    public static final KeyMapping UNIBEAM = key("unibeam", 67);
    public static final KeyMapping MISSILES = key("missiles", 77);
    public static final KeyMapping WHEEL = key("ability_wheel", 90);
    /** One key for the nanites, held, and for the glasses, tapped: not a conflict between the two, only with the rest. */
    private static final IKeyConflictContext SHARED = new IKeyConflictContext() {
        @Override
        public boolean isActive() {
            return KeyConflictContext.IN_GAME.isActive();
        }

        @Override
        public boolean conflicts(IKeyConflictContext other) {
            return other == KeyConflictContext.IN_GAME || other == KeyConflictContext.UNIVERSAL;
        }
    };
    public static final KeyMapping NANO_WHEEL = new KeyMapping("key.starkarmory.nano_wheel", SHARED, Type.KEYSYM, 88, CATEGORY);
    public static final KeyMapping GLASSES = new KeyMapping("key.starkarmory.glasses", SHARED, Type.KEYSYM, 88, CATEGORY);
    /** With CTRL, like the wheel that scrolls the list. */
    public static final KeyMapping GLASSES_ORDERS = new KeyMapping("key.starkarmory.glasses_orders", KeyConflictContext.IN_GAME, KeyModifier.CONTROL, Type.KEYSYM, 257, CATEGORY);
    /** On and off: with the glasses what they say of the block, with a visor the frames around the enemies. Never both at once. */
    public static final KeyMapping DETAILS = key("details", 73);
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
        event.register(GLASSES);
        event.register(GLASSES_ORDERS);
        event.register(DETAILS);
        event.register(RECALL);
        event.register(LEAVE_SUIT);
        event.register(FREE_FLIGHT);
    }

    /** G opens the slots of Curios. Whoever still has the unibeam there, from the versions before 1.8, gets it moved: once, and never again if they put it back. */
    public static void leaveCurios(Minecraft mc) {
        // The keys in options.txt are read, and can be written, only once every mod has loaded: before that this one looks untouched.
        if (ClientModLoader.isLoading() || mc.getOverlay() != null || ClientConfig.UNIBEAM_MOVED.get()) {
            return;
        }

        if (UNIBEAM.getKey().getValue() == OLD_UNIBEAM && UNIBEAM.getKey().getType() == Type.KEYSYM && UNIBEAM.getKeyModifier() == KeyModifier.NONE) {
            UNIBEAM.setToDefault();
            KeyMapping.resetMapping();
            mc.options.save();
        }

        ClientConfig.UNIBEAM_MOVED.set(true);
        ClientConfig.UNIBEAM_MOVED.save();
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

            while (DETAILS.consumeClick()) {
                BooleanValue shown = HudState.visorActive(mc) ? ClientConfig.RADAR : GlassesConsole.active() ? ClientConfig.BLOCK_NOTE : null;
                if (shown != null) {
                    shown.set(!shown.get());
                    shown.save();
                    mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.HUD_BEEP.get(), shown.get() ? 1.3F : 1.0F, 0.2F));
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
