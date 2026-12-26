package com.starksolution.client.recall;

import com.starksolution.client.hud.HudMessages;
import com.starksolution.client.input.SuitKeys;
import com.starksolution.client.protocol.ProtocolScreens;
import com.starksolution.client.protocol.RemoteView;
import com.starksolution.energy.ChestReactor;
import com.starksolution.network.ModNetwork;
import com.starksolution.network.ProtocolPacket;
import com.starksolution.network.RecallActionPacket;
import com.starksolution.suit.NanoReactors;
import com.starksolution.suit.SuitAccess;
import com.starksolution.suit.SuitCapabilities;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

/** The key that leaves a suit, and the one of the nanites; suits are called from the glasses. */
public final class RecallInput {
    private static final int HOLD_TICKS = 5;
    private static final int CLEAN_SLATE_TICKS = 60;
    /** How long the key has been down; negative when it is not, or has already done its work. */
    private static int held = -1;
    private static final int PARTY_HINT_TICKS = 8;
    private static final int PARTY_TICKS = 30;
    /** The same without the sneak key; the least number there is once the party has started, until the key comes up. */
    private static int calling = -1;

    private RecallInput() {
    }

    public static void tick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null) {
            return;
        }

        while (SuitKeys.LEAVE_SUIT.consumeClick()) {
            if (RemoteView.active()) {
                ModNetwork.sendToServer(new RecallActionPacket(RecallActionPacket.Action.STOP_PILOT));
            } else if (SuitCapabilities.wornSuit(player) != null || SuitAccess.drivenMech(player) != null) {
                ModNetwork.sendToServer(new RecallActionPacket(RecallActionPacket.Action.LEAVE));
            }
        }

        while (SuitKeys.RECALL.consumeClick()) {
            if (player.isShiftKeyDown()) {
                held = 0;
            } else if (calling < 0) {
                calling = 0;
            }
        }

        if (calling >= 0) {
            // Let go it calls one suit, held down all of them.
            if (!SuitKeys.RECALL.isDown()) {
                ModNetwork.sendToServer(new RecallActionPacket(RecallActionPacket.Action.NANO));
                calling = -1;
            } else if (++calling == PARTY_HINT_TICKS) {
                HudMessages.add(Component.translatable("hud.starkarmory.house_party_hold"), false);
            } else if (calling >= PARTY_TICKS) {
                ModNetwork.sendToServer(new ProtocolPacket(ProtocolPacket.Protocol.HOUSE_PARTY));
                calling = Integer.MIN_VALUE;
            }
        } else if (calling == Integer.MIN_VALUE && !SuitKeys.RECALL.isDown()) {
            calling = -1;
        }

        if (held < 0) {
            return;
        }

        if (!SuitKeys.RECALL.isDown()) {
            ChestReactor reactor = NanoReactors.reactor(player);
            if (held < HOLD_TICKS && reactor != null && reactor.nano() != null) {
                ModNetwork.sendToServer(new RecallActionPacket(RecallActionPacket.Action.REMOVE_REACTOR));
            }

            held = -1;
        } else if (++held == HOLD_TICKS) {
            HudMessages.add(Component.translatable("hud.starkarmory.clean_slate_hold"), true);
        } else if (held == CLEAN_SLATE_TICKS && mc.screen == null) {
            ProtocolScreens.confirmCleanSlate(null);
        }
    }

    public static void clear() {
        held = -1;
        calling = -1;
    }
}
