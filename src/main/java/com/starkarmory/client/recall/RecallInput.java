package com.starkarmory.client.recall;

import com.starkarmory.client.hud.HudMessages;
import com.starkarmory.client.input.SuitKeys;
import com.starkarmory.client.protocol.ProtocolScreens;
import com.starkarmory.client.protocol.RemoteView;
import com.starkarmory.energy.ChestReactor;
import com.starkarmory.network.ModNetwork;
import com.starkarmory.network.RecallActionPacket;
import com.starkarmory.suit.NanoReactors;
import com.starkarmory.suit.SuitAccess;
import com.starkarmory.suit.SuitCapabilities;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

/** The key that leaves a suit, and the one of the nanites; suits are called from the glasses. */
public final class RecallInput {
    private static final int HOLD_TICKS = 5;
    private static final int CLEAN_SLATE_TICKS = 60;
    /** How long the key has been down; negative when it is not, or has already done its work. */
    private static int held = -1;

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
            } else {
                ModNetwork.sendToServer(new RecallActionPacket(RecallActionPacket.Action.NANO));
            }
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
    }
}
