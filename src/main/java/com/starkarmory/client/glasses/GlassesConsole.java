package com.starkarmory.client.glasses;

import com.starkarmory.armory.ArmoryEntry;
import com.starkarmory.armory.ArmoryState;
import com.starkarmory.client.armory.ClientArmory;
import com.starkarmory.client.flight.LocalFlightController;
import com.starkarmory.client.hud.HudMessages;
import com.starkarmory.client.protocol.RemoteView;
import com.starkarmory.client.screen.SuitOrdersScreen;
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

/** What the glasses do with the mouse: CTRL and the wheel choose a suit, the middle button calls it or, held, opens the orders. */
@EventBusSubscriber(modid = "starkarmory", value = Dist.CLIENT)
public final class GlassesConsole {
    private static final int HOLD_TICKS = 6;
    private static final float UNFOLD = 1.0F / 8.0F;
    @Nullable
    private static UUID chosen;
    private static int pressed;
    private static float open;
    private static float opened;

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

    /** The same order a tablet would give; the server checks it the same way. */
    public static void order(Order order) {
        ArmoryEntry suit = selected();
        if (suit == null) {
            HudMessages.add(Component.translatable("hud.starkarmory.no_registered_suits"), false);
        } else {
            ModNetwork.sendToServer(new VesperOrderPacket(order, List.of(suit.id()), null));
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
                if (selected() == null) {
                    order(Order.CALL);
                } else {
                    mc.setScreen(new SuitOrdersScreen());
                }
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
        UUID before = chosen;
        chosen = SuitChoice.next(suits().stream().map(ArmoryEntry::id).toList(), chosen, steps);
        if (chosen != null && !chosen.equals(before)) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.HUD_BEEP.get(), 1.6F, 0.2F));
        }
    }
}
