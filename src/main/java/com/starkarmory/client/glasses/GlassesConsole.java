package com.starkarmory.client.glasses;

import com.starkarmory.suit.SuitAccess;
import com.starkarmory.suit.SuitCapabilities;
import com.starkarmory.armory.SuitIds;
import com.starkarmory.client.input.SuitKeys;
import com.starkarmory.gadget.GlassesMenu;
import com.starkarmory.armory.ArmoryEntry;
import com.starkarmory.armory.ArmoryState;
import com.starkarmory.client.armory.ClientArmory;
import com.starkarmory.client.flight.LocalFlightController;
import com.starkarmory.client.hud.HudMessages;
import com.starkarmory.client.protocol.RemoteView;
import com.starkarmory.client.screen.SuitWheelScreen;
import com.starkarmory.gadget.Glasses;
import com.starkarmory.network.KeyAction;
import com.starkarmory.network.KeyActionPacket;
import com.starkarmory.network.ModNetwork;
import com.starkarmory.network.VesperOrderPacket;
import com.starkarmory.registry.ModSounds;
import com.starkarmory.suit.ModSuits;
import com.starkarmory.vesper.SuitChoice;
import com.starkarmory.vesper.VesperOrders.Order;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent.MouseScrollingEvent;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.jetbrains.annotations.Nullable;

/**
 * What the glasses do with the hands: CTRL and the wheel choose a suit, CTRL and Enter put its orders in place of the list, the middle
 * button calls it or, held, opens the wheel with the suits by place.
 */
@EventBusSubscriber(modid = "starkarmory", value = Dist.CLIENT)
public final class GlassesConsole {
    private static final int HOLD_TICKS = 6;
    private static final float UNFOLD = 1.0F / 8.0F;
    private static final float ASK = 1.0F / 6.0F;
    @Nullable
    private static UUID chosen;
    private static int pressed;
    private static float open;
    private static float opened;
    public static final int NAMES = 3;
    private static final GlassesMenu MENU = new GlassesMenu();
    /** Whose orders are shown. */
    @Nullable
    private static UUID asked;
    private static float asking;
    private static float askingBefore;
    /** The first name in sight, on its way to where it should be. */
    private static float first;
    private static float firstBefore;

    private GlassesConsole() {
    }

    public static boolean active() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && !mc.player.isSpectator() && !RemoteView.active() && Glasses.on(mc.player);
    }

    public static void toggle() {
        ModNetwork.sendToServer(new KeyActionPacket(KeyAction.GLASSES));
    }

    /** Those that can still be called. */
    public static List<ArmoryEntry> suits() {
        return ClientArmory.suits().stream().filter(entry -> entry.state() != ArmoryState.DESTROYED && ModSuits.byId(entry.suitId()) != null).toList();
    }

    @Nullable
    public static ArmoryEntry selected() {
        chosen = SuitChoice.next(suits().stream().map(ArmoryEntry::id).toList(), chosen, 0);
        return chosen == null ? null : ClientArmory.find(chosen);
    }

    public static void choose(UUID suit) {
        chosen = suit;
    }

    public static float open(float partialTick) {
        return Mth.lerp(partialTick, opened, open);
    }

    public static GlassesMenu menu() {
        return MENU;
    }

    /** From the list, 0, to the orders, 1. */
    public static float asking(float partialTick) {
        return Mth.lerp(partialTick, askingBefore, asking);
    }

    public static float first(float partialTick) {
        return Mth.lerp(partialTick, firstBefore, first);
    }

    /** Opens the orders of the chosen suit; the second time gives the marked one. */
    public static void confirm() {
        ArmoryEntry suit = selected();
        if (suit == null) {
            order(Order.CALL);
            return;
        }

        asked = suit.id();
        Order order = MENU.confirm();
        if (order != null) {
            order(order);
        }

        beep(MENU.open() ? 1.3F : 1.0F);
    }

    /** The same order a tablet would give; the server checks it the same way. */
    public static void order(Order order) {
        ArmoryEntry suit = selected();
        if (suit == null) {
            HudMessages.add(Component.translatable("hud.starkarmory.no_registered_suits"), false);
        } else {
            ModNetwork.sendToServer(new VesperOrderPacket(order, List.of(suit.id()), null));
        }
    }

    private static void openWheel(Minecraft mc) {
        SuitWheelScreen wheel = SuitWheelScreen.create(SuitIds.wornWhole(mc.player), SuitCapabilities.wornSuit(mc.player), SuitAccess.drivenMech(mc.player) != null);
        if (wheel == null) {
            HudMessages.add(Component.translatable("hud.starkarmory.no_registered_suits"), false);
        } else {
            mc.setScreen(wheel);
        }
    }

    /** Before the game looks at its keys: with the glasses lit the middle button is theirs. */
    @SubscribeEvent
    public static void onTick(ClientTickEvent event) {
        if (event.phase != Phase.START) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        boolean active = active();
        opened = open;
        open = Mth.clamp(open + (active ? UNFOLD : -UNFOLD), 0.0F, 1.0F);
        ArmoryEntry suit = active ? selected() : null;
        if (suit == null || !suit.id().equals(asked)) {
            MENU.close();
        }

        askingBefore = asking;
        asking = Mth.clamp(asking + (MENU.open() ? ASK : -ASK), 0.0F, 1.0F);
        firstBefore = first;
        if (suit != null) {
            List<ArmoryEntry> suits = suits();
            int wanted = SuitChoice.first(suits.indexOf(suit), suits.size(), NAMES);
            first = Math.abs(wanted - first) < 0.02F ? wanted : Mth.lerp(0.5F, first, wanted);
        }

        while (SuitKeys.GLASSES_ORDERS.consumeClick()) {
            if (active && mc.screen == null && !LocalFlightController.boosting()) {
                LocalFlightController.cancelCountdown();
                confirm();
            }
        }

        if (!active || mc.screen != null) {
            pressed = 0;
            return;
        }

        boolean clicked = false;
        while (mc.options.keyPickItem.consumeClick()) {
            clicked = true;
        }

        if (mc.options.keyPickItem.isDown() && (clicked || pressed > 0)) {
            if (++pressed == HOLD_TICKS) {
                openWheel(mc);
            }
        } else {
            if (clicked || pressed > 0 && pressed < HOLD_TICKS) {
                order(Order.CALL);
            }

            pressed = 0;
        }
    }

    @SubscribeEvent
    public static void onScroll(MouseScrollingEvent event) {
        if (Screen.hasControlDown() && active() && event.getScrollDelta() != 0.0) {
            event.setCanceled(true);
            if (!LocalFlightController.boosting()) {
                LocalFlightController.cancelCountdown();
                scroll(event.getScrollDelta() > 0.0 ? -1 : 1);
            }
        }
    }

    public static void scroll(int steps) {
        if (MENU.scroll(steps)) {
            beep(1.6F);
            return;
        }

        UUID before = chosen;
        chosen = SuitChoice.next(suits().stream().map(ArmoryEntry::id).toList(), chosen, steps);
        if (chosen != null && !chosen.equals(before)) {
            beep(1.6F);
        }
    }

    private static void beep(float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.HUD_BEEP.get(), pitch, 0.2F));
    }
}
