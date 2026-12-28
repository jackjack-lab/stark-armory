package com.starksolution.client.glasses;

import java.util.ArrayList;
import java.util.TreeMap;
import java.util.Map;
import com.starksolution.client.protocol.ProtocolScreens;
import com.starksolution.network.RecallActionPacket;
import com.starksolution.suit.SuitDefinition;
import com.starksolution.armory.SuitPlace;
import com.starksolution.gadget.SuitMenu;
import com.starksolution.client.input.SuitKeys;
import com.starksolution.armory.ArmoryEntry;
import com.starksolution.armory.ArmoryState;
import com.starksolution.armory.SuitIds;
import net.minecraft.world.entity.player.Player;
import com.starksolution.client.armory.ClientArmory;
import com.starksolution.client.flight.LocalFlightController;
import com.starksolution.client.hud.HudMessages;
import com.starksolution.client.protocol.RemoteView;
import com.starksolution.gadget.Glasses;
import com.starksolution.network.KeyAction;
import com.starksolution.network.KeyActionPacket;
import com.starksolution.network.ModNetwork;
import com.starksolution.network.AssistantOrderPacket;
import com.starksolution.registry.ModSounds;
import com.starksolution.suit.ModSuits;
import com.starksolution.assistant.SuitChoice;
import com.starksolution.assistant.AssistantOrders.Order;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent.MouseButton;
import net.minecraftforge.client.event.InputEvent.MouseScrollingEvent;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * What the glasses do with the hands: CTRL and the wheel scroll the list, CTRL and Enter, or CTRL and the wheel pressed, open the marked
 * line or do it, the middle button alone calls the marked suit.
 */
@EventBusSubscriber(modid = "starkarmory", value = Dist.CLIENT)
public final class GlassesConsole {
    private static final float UNFOLD = 1.0F / 8.0F;
    private static final float TURN = 1.0F / 5.0F;
    public static final int NAMES = 3;
    private static final SuitMenu MENU = new SuitMenu(GlassesConsole::piloted, GlassesConsole::free);
    /** The same list inside a suit, where the glasses cannot be: open until the key again, or until the suit comes off. */
    private static boolean inSuit;
    private static float open;
    private static float opened;
    /** The list on show, to notice when another takes its place. */
    private static List<Object> shown = List.of();
    private static float turned;
    private static float turnedBefore;
    /** The first line in sight, on its way to where it should be. */
    private static float first;
    private static float firstBefore;
    private static boolean confirming;

    private GlassesConsole() {
    }

    public static boolean active() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && !mc.player.isSpectator() && !RemoteView.active() && Glasses.on(mc.player);
    }

    public static void toggle() {
        ModNetwork.sendToServer(new KeyActionPacket(KeyAction.GLASSES));
    }

    /** A whole suit on, and no glasses that could light up instead. */
    public static boolean suitHas(Player player) {
        return SuitIds.wornWhole(player) != null && (Glasses.worn(player).isEmpty() || Glasses.covered(player));
    }

    /** The key of the glasses: inside a suit it opens the list there. */
    public static void tap(Player player) {
        if (suitHas(player)) {
            inSuit = !inSuit;
            beep(inSuit ? 1.3F : 1.0F);
        } else {
            toggle();
        }
    }

    /** The list is open inside the suit. */
    public static boolean inSuit() {
        Minecraft mc = Minecraft.getInstance();
        return inSuit && mc.player != null && !mc.player.isSpectator() && !RemoteView.active() && suitHas(mc.player);
    }

    /** The list answers the keys: from the glasses or from inside a suit. */
    public static boolean listening() {
        return active() || inSuit();
    }

    /** Sent with the others all at once: not the one worn, nor one put away where it cannot fly from. */
    private static boolean free(UUID suit) {
        ArmoryEntry entry = ClientArmory.find(suit);
        return entry != null && entry.state() != ArmoryState.WORN && entry.state() != ArmoryState.LOOSE && entry.state() != ArmoryState.DESTROYED;
    }

    private static boolean piloted(UUID suit) {
        ArmoryEntry entry = ClientArmory.find(suit);
        return entry != null && ModSuits.byId(entry.suitId()).remotePilot();
    }

    /** By place; then those taken off the list, then the party for whoever has suits for it. */
    private static List<SuitMenu.Group> groups() {
        Map<SuitPlace, List<UUID>> places = new TreeMap<>(SuitPlace.ORDER);
        List<UUID> hidden = new ArrayList<>();
        boolean legion = false;
        for (ArmoryEntry entry : ClientArmory.suits()) {
            SuitDefinition suit = ModSuits.byId(entry.suitId());
            if (suit != null && entry.state() != ArmoryState.DESTROYED) {
                (entry.hidden() ? hidden : places.computeIfAbsent(entry.place(), k -> new ArrayList<>())).add(entry.id());
                legion |= suit.legion();
            }
        }

        List<SuitMenu.Group> groups = new ArrayList<>();
        places.forEach((place, suits) -> groups.add(SuitMenu.Group.of(place, suits)));
        if (!hidden.isEmpty()) {
            groups.add(SuitMenu.Group.hidden(hidden));
        }

        if (legion) {
            groups.add(SuitMenu.Group.party());
        }

        return groups;
    }

    public static SuitMenu menu() {
        return MENU;
    }

    /** The marked suit; none among the places. */
    @Nullable
    public static ArmoryEntry selected() {
        UUID suit = MENU.suit();
        return suit == null ? null : ClientArmory.find(suit);
    }

    public static float open(float partialTick) {
        return Mth.lerp(partialTick, opened, open);
    }

    /** How far the list on show has taken the place of the one before. */
    public static float turned(float partialTick) {
        return Mth.lerp(partialTick, turnedBefore, turned);
    }

    public static float first(float partialTick) {
        return Mth.lerp(partialTick, firstBefore, first);
    }

    /** The server checks each of these the same way as from a tablet. */
    public static void confirm() {
        UUID suit = MENU.suit();
        List<UUID> everyone = MENU.everyone();
        SuitMenu.Level before = MENU.level();
        if (MENU.size() == 0) {
            HudMessages.add(Component.translatable("hud.starkarmory.no_registered_suits"), false);
            return;
        }

        SuitMenu.Action action = MENU.confirm();
        beep(MENU.level().ordinal() > before.ordinal() ? 1.3F : 1.0F);
        if (action == SuitMenu.Action.PARTY) {
            ProtocolScreens.houseParty();
        } else if (action == SuitMenu.Action.CALL_ALL || action == SuitMenu.Action.HOME_ALL) {
            ModNetwork.sendToServer(new AssistantOrderPacket(action == SuitMenu.Action.CALL_ALL ? Order.CALL : Order.HOME, everyone, null));
        } else if (action != null && suit != null) {
            switch (action) {
                case PILOT -> ModNetwork.sendToServer(new RecallActionPacket(RecallActionPacket.Action.PILOT, suit));
                case HIDE -> ModNetwork.sendToServer(new RecallActionPacket(RecallActionPacket.Action.HIDE, suit));
                case SHOW -> ModNetwork.sendToServer(new RecallActionPacket(RecallActionPacket.Action.SHOW, suit));
                default -> ModNetwork.sendToServer(new AssistantOrderPacket(action.order, List.of(suit), null));
            }
        }
    }

    /** Before the game looks at its keys: with a suit under the mark the middle button calls it. */
    @SubscribeEvent
    public static void onTick(ClientTickEvent event) {
        if (event.phase != Phase.START) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !suitHas(mc.player)) {
            inSuit = false;
        }

        boolean active = listening();
        opened = open;
        open = Mth.clamp(open + (active ? UNFOLD : -UNFOLD), 0.0F, 1.0F);
        MENU.refresh(mc.player == null ? List.of() : groups());
        if (!active) {
            MENU.close();
        }

        SuitMenu.Group group = MENU.group();
        List<Object> now = MENU.level() == SuitMenu.Level.PLACES || group == null
            ? List.of(MENU.level())
            : List.of(MENU.level(), group.kind(), group.place() == null ? 0 : group.place().kind(), group.place() == null ? 0 : group.place().number());
        int wanted = SuitChoice.first(MENU.at(), MENU.size(), NAMES);
        if (!now.equals(shown)) {
            shown = now;
            turned = 0.0F;
            first = wanted;
        }

        turnedBefore = turned;
        turned = Math.min(1.0F, turned + TURN);
        firstBefore = first;
        first = Math.abs(wanted - first) < 0.02F ? wanted : Mth.lerp(0.5F, first, wanted);

        boolean enter = false;
        while (SuitKeys.GLASSES_ORDERS.consumeClick()) {
            enter = true;
        }

        // Held down it repeats itself: that would run through all three lists.
        if (enter && !confirming && active && mc.screen == null) {
            press();
        }

        confirming = SuitKeys.GLASSES_ORDERS.isDown();
        if (active && mc.screen == null && MENU.suit() != null) {
            boolean clicked = false;
            while (mc.options.keyPickItem.consumeClick()) {
                clicked = true;
            }

            if (clicked) {
                ModNetwork.sendToServer(new AssistantOrderPacket(Order.CALL, List.of(MENU.suit()), null));
            }
        }
    }

    /** Not while boosting, where the list stands still. */
    private static void press() {
        if (!LocalFlightController.boosting()) {
            LocalFlightController.cancelCountdown();
            confirm();
        }
    }

    /** Taken before the game sees it: with CTRL the button opens, it does not call the suit. */
    @SubscribeEvent
    public static void onButton(MouseButton.Pre event) {
        boolean control = (event.getModifiers() & GLFW.GLFW_MOD_CONTROL) != 0;
        if (control && event.getButton() == GLFW.GLFW_MOUSE_BUTTON_MIDDLE && event.getAction() == GLFW.GLFW_PRESS && Minecraft.getInstance().screen == null && listening()) {
            event.setCanceled(true);
            press();
        }
    }

    @SubscribeEvent
    public static void onScroll(MouseScrollingEvent event) {
        if (Screen.hasControlDown() && listening() && event.getScrollDelta() != 0.0) {
            event.setCanceled(true);
            if (!LocalFlightController.boosting()) {
                LocalFlightController.cancelCountdown();
                scroll(event.getScrollDelta() > 0.0 ? -1 : 1);
            }
        }
    }

    public static void scroll(int steps) {
        int before = MENU.at();
        MENU.scroll(steps);
        if (MENU.at() != before) {
            beep(1.6F);
        }
    }

    private static void beep(float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.HUD_BEEP.get(), pitch, 0.2F));
    }
}
