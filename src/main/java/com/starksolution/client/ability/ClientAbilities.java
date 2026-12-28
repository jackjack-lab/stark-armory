package com.starksolution.client.ability;

import com.starksolution.gadget.Glasses;
import com.starksolution.client.glasses.GlassesConsole;
import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.InputType;
import com.starksolution.ability.ModAbilities;
import com.starksolution.client.hud.HudMessages;
import com.starksolution.client.hud.TargetTracker;
import com.starksolution.client.input.SuitKeys;
import com.starksolution.client.screen.AbilityWheelScreen;
import com.starksolution.network.AbilityInputPacket;
import com.starksolution.network.ModNetwork;
import com.starksolution.registry.ModSounds;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.energy.SuitEnergy;
import com.starksolution.network.RepulsorFirePacket;
import com.starksolution.suit.SuitAccess;
import com.starksolution.suit.SuitDefinition;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import org.jetbrains.annotations.Nullable;

public final class ClientAbilities {
    private static final int WHEEL_HOLD_TICKS = 5;
    private static int nanoTicks = -1;
    private static final Map<String, ResourceLocation> SELECTED = new HashMap<>();
    private static final Map<AbilitySlot, Ability> PRESSED = new EnumMap<>(AbilitySlot.class);
    private static final Set<AbilitySlot> HANDLED = EnumSet.noneOf(AbilitySlot.class);
    @Nullable
    private static Ability charging;
    private static int chargeTicks;
    private static int wheelTicks = -1;
    @Nullable
    private static Ability windUp;
    private static int windUpTicks;

    private ClientAbilities() {
    }

    public static void tick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player != null) {
            SuitDefinition suit = SuitAccess.active(player);
            slot(mc, suit, AbilitySlot.REPULSOR, SuitKeys.REPULSOR);
            slot(mc, suit, AbilitySlot.UNIBEAM, SuitKeys.UNIBEAM);
            slot(mc, suit, AbilitySlot.MISSILES, SuitKeys.MISSILES);
            wheel(mc, suit);
            nanoWheel(mc, suit);
            if (charging != null && (suit == null || !SuitAccess.allows(player, charging) || charging.obstacle(player) != null)) {
                PRESSED.remove(charging.slot());
                windUp = null;
                charging = null;
            }

            if (charging != null) {
                chargeTicks++;
            }

            // The flight is computed here: it has to know that the hands are not pushing.
            Ability aimed = aiming() ? charging : null;
            StarkPlayerData.get(player).map(StarkPlayerData::abilities).ifPresent(state -> {
                if (aimed == null) {
                    state.stopCharging();
                } else if (state.charging() != aimed) {
                    state.startCharging(aimed, player.level().getGameTime());
                }
            });

            if (windUp != null && --windUpTicks <= 0) {
                release(windUp);
                windUp = null;
            }
        }
    }

    private static void slot(Minecraft mc, @Nullable SuitDefinition suit, AbilitySlot slot, KeyMapping key) {
        boolean clicked = false;

        while (key.consumeClick()) {
            clicked = true;
        }

        boolean down = key.isDown();
        if ((clicked || down) && !HANDLED.contains(slot)) {
            Ability ability = suit == null ? null : ModAbilities.forSlot(suit, slot);
            boolean aimed = ability != null && ability.aimed();
            if (!aimed) {
                HANDLED.add(slot);
                press(mc, suit, slot);
            } else if (down && AbilityCooldowns.ticksLeft(ability) <= 0 && SuitAccess.allows(mc.player, ability)) {
                // Between two shots the key simply waits, so holding it never goes to waste.
                HANDLED.add(slot);
                Component obstacle = ability.obstacle(mc.player);
                if (obstacle != null) {
                    HudMessages.add(obstacle, true);
                    deny(mc);
                } else if (mc.player.getAbilities().instabuild || SuitEnergy.get(mc.player) >= ability.energyCost(suit, 0.0F)) {
                    press(mc, suit, slot);
                } else {
                    deny(mc);
                }
            }
        }

        if (!down) {
            HANDLED.remove(slot);
            Ability pressed = PRESSED.remove(slot);
            if (pressed != null) {
                release(pressed);
            }
        }
    }

    /** Before vanilla reads the mouse: with the hands in aim every click is a shot. */
    public static void takeClicks(Minecraft mc) {
        if (mc.player != null && aiming()) {
            boolean clicked = false;

            while (mc.options.keyAttack.consumeClick()) {
                clicked = true;
            }

            while (mc.options.keyUse.consumeClick()) {
                clicked = true;
            }

            if (clicked && AbilityCooldowns.ticksLeft(charging) <= 0) {
                ModNetwork.sendToServer(new RepulsorFirePacket());
            }
        }
    }

    public static boolean aiming() {
        return charging != null && charging.aimed();
    }

    public static void blockVanillaClicks(InteractionKeyMappingTriggered event) {
        if (aiming()) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }

    private static void press(Minecraft mc, @Nullable SuitDefinition suit, AbilitySlot slot) {
        if (suit != null) {
            Ability ability = ModAbilities.forSlot(suit, slot);
            if (ability == null) {
                HudMessages.add(Component.translatable("hud.starkarmory.ability.none"), false);
            } else if (AbilityCooldowns.ticksLeft(ability) > 0) {
                deny(mc);
            } else if (ability.obstacle(mc.player) != null) {
                HudMessages.add(ability.obstacle(mc.player), true);
                deny(mc);
            } else {
                int[] targets = slot == AbilitySlot.MISSILES ? lockedIds() : AbilityContext.NO_TARGETS;
                ModNetwork.sendToServer(new AbilityInputPacket(ability.id(), true, targets));
                PRESSED.put(slot, ability);
                if (ability.input() == InputType.CHARGE) {
                    charging = ability;
                    chargeTicks = 0;
                }
            }
        }
    }

    private static void release(Ability ability) {
        if (ability.input() == InputType.CHARGE) {
            ModNetwork.sendToServer(new AbilityInputPacket(ability.id(), false, AbilityContext.NO_TARGETS));
        }

        if (charging == ability) {
            charging = null;
        }
    }

    private static void wheel(Minecraft mc, @Nullable SuitDefinition suit) {
        boolean clicked = false;

        while (SuitKeys.WHEEL.consumeClick()) {
            clicked = true;
        }

        boolean down = SuitKeys.WHEEL.isDown();
        if (wheelTicks < 0) {
            if (!clicked && !down) {
                return;
            }

            wheelTicks = 0;
        }

        if (!down) {
            if (wheelTicks < 5) {
                useSelected(mc, suit);
            }

            wheelTicks = -1;
        } else {
            if (++wheelTicks == 5) {
                openWheel(mc, suit);
            }
        }
    }

    private static void openWheel(Minecraft mc, @Nullable SuitDefinition suit) {
        if (suit != null && mc.screen == null) {
            List<Ability> options = ModAbilities.secondaries(suit);
            if (options.isEmpty()) {
                HudMessages.add(Component.translatable("hud.starkarmory.ability.no_secondary"), false);
            } else {
                mc.setScreen(new AbilityWheelScreen(suit, options, selected(suit, options)));
            }
        }
    }

    /**
     * The nanites have their own wheel: letting go of a shape builds it at once. On the same key as the glasses, a tap is for the glasses
     * and only a longer press opens the wheel.
     */
    private static void nanoWheel(Minecraft mc, @Nullable SuitDefinition suit) {
        boolean clicked = clicked(SuitKeys.NANO_WHEEL);
        boolean glasses = clicked(SuitKeys.GLASSES);
        // The glasses, or inside a whole suit the same list of suits.
        boolean worn = !Glasses.worn(mc.player).isEmpty() || GlassesConsole.suitHas(mc.player);
        boolean nano = suit != null && !ModAbilities.nanoForms(suit).isEmpty();
        if (worn && nano && SuitKeys.NANO_WHEEL.getKey().equals(SuitKeys.GLASSES.getKey())) {
            if (clicked && nanoTicks < 0) {
                nanoTicks = 0;
            }

            if (nanoTicks >= 0 && !SuitKeys.NANO_WHEEL.isDown()) {
                if (nanoTicks < WHEEL_HOLD_TICKS) {
                    GlassesConsole.tap(mc.player);
                }

                nanoTicks = -1;
            } else if (nanoTicks >= 0 && ++nanoTicks == WHEEL_HOLD_TICKS) {
                openNanoWheel(mc, suit);
            }

            return;
        }

        nanoTicks = -1;
        if (glasses && worn) {
            GlassesConsole.tap(mc.player);
        }

        if (clicked && suit != null && mc.screen == null && !(glasses && worn && !nano)) {
            openNanoWheel(mc, suit);
        }
    }

    private static boolean clicked(KeyMapping key) {
        boolean clicked = false;

        while (key.consumeClick()) {
            clicked = true;
        }

        return clicked;
    }

    private static void openNanoWheel(Minecraft mc, SuitDefinition suit) {
        List<Ability> forms = ModAbilities.nanoForms(suit);
        if (forms.isEmpty()) {
            HudMessages.add(Component.translatable("hud.starkarmory.no_nano_forms"), false);
        } else if (mc.screen == null) {
            mc.setScreen(new AbilityWheelScreen(suit, forms, null, SuitKeys.NANO_WHEEL));
        }
    }

    private static void useSelected(Minecraft mc, @Nullable SuitDefinition suit) {
        if (suit != null) {
            use(mc, suit, selected(suit));
        }
    }

    public static void use(Minecraft mc, SuitDefinition suit, @Nullable Ability ability) {
        if (suit != null) {
            if (ability == null) {
                HudMessages.add(Component.translatable("hud.starkarmory.ability.no_secondary"), false);
            } else if (AbilityCooldowns.ticksLeft(ability) > 0) {
                deny(mc);
            } else if (ability.obstacle(mc.player) != null) {
                HudMessages.add(ability.obstacle(mc.player), true);
                deny(mc);
            } else if (windUp == null) {
                ModNetwork.sendToServer(new AbilityInputPacket(ability.id(), true, lockedIds()));
                if (ability.input() == InputType.CHARGE) {
                    windUp = ability;
                    windUpTicks = ability.maxChargeTicks();
                    charging = ability;
                    chargeTicks = 0;
                }
            }
        }
    }

    @Nullable
    public static Ability selected(SuitDefinition suit) {
        List<Ability> options = ModAbilities.secondaries(suit);
        return options.isEmpty() ? null : selected(suit, options);
    }

    private static Ability selected(SuitDefinition suit, List<Ability> options) {
        ResourceLocation id = SELECTED.get(suit.id());

        for (Ability ability : options) {
            if (ability.id().equals(id)) {
                return ability;
            }
        }

        return options.get(0);
    }

    public static void select(SuitDefinition suit, Ability ability) {
        SELECTED.put(suit.id(), ability.id());
        HudMessages.add(Component.translatable("hud.starkarmory.ability.selected", ability.displayName()), false);
    }

    @Nullable
    public static Ability charging() {
        return charging;
    }

    public static float chargeProgress() {
        return charging == null ? 0.0F : Math.min(1.0F, (float)chargeTicks / charging.maxChargeTicks());
    }

    public static void clear() {
        PRESSED.clear();
        HANDLED.clear();
        charging = null;
        wheelTicks = -1;
        windUp = null;
    }

    private static int[] lockedIds() {
        return TargetTracker.targets().stream().mapToInt(Entity::getId).toArray();
    }

    private static void deny(Minecraft mc) {
        mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.HUD_BEEP.get(), 0.6F, 0.5F));
    }
}
