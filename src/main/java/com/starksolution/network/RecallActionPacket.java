package com.starksolution.network;

import com.starksolution.recall.RecallFx;
import com.starksolution.armory.SuitPlace;
import com.starksolution.suit.NanoReactors;
import com.starksolution.protocol.RemotePilot;
import com.starksolution.recall.RecallService;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;
import org.jetbrains.annotations.Nullable;

public record RecallActionPacket(RecallActionPacket.Action action, @Nullable UUID suit) {
    public RecallActionPacket(RecallActionPacket.Action action) {
        this(action, null);
    }

    public static void encode(RecallActionPacket packet, FriendlyByteBuf buf) {
        buf.writeVarInt(packet.action.ordinal());
        buf.writeNullable(packet.suit, FriendlyByteBuf::writeUUID);
    }

    public static RecallActionPacket decode(FriendlyByteBuf buf) {
        return new RecallActionPacket(RecallActionPacket.Action.byId(buf.readVarInt()), buf.readNullable(FriendlyByteBuf::readUUID));
    }

    public static void handle(RecallActionPacket packet, Supplier<Context> context) {
        apply(context.get().getSender(), packet);
    }

    public static void apply(@Nullable ServerPlayer player, RecallActionPacket packet) {
        if (packet.action == Action.STOP_PILOT ? player != null : ModNetwork.acts(player)) {
            switch (packet.action) {
                case NANO:
                    RecallService.callKey(player);
                    break;
                case LEAVE:
                    RecallService.leaveStanding(player);
                    break;
                case PILOT:
                    if (packet.suit != null) {
                        RemotePilot.start(player, packet.suit);
                    }
                    break;
                case STOP_PILOT:
                    RemotePilot.stop(player, true);
                    break;
                case REMOVE_REACTOR:
                    NanoReactors.removeToInventory(player);
                    break;
                case HIDE:
                case SHOW:
                    if (packet.suit != null) {
                        SuitPlace.hide(player, packet.suit, packet.action == Action.HIDE);
                    }
            }
        }
    }

    public enum Action {
        /** The nanites of the reactor in the chest, out or in; without any, the suit used last. */
        NANO,
        LEAVE,
        PILOT,
        STOP_PILOT,
        /** The nanotech reactor out of the chest and into the inventory. */
        REMOVE_REACTOR,
        /** Off the list of the glasses, and back on it. */
        HIDE,
        SHOW;

        private static final RecallActionPacket.Action[] VALUES = values();

        static RecallActionPacket.Action byId(int id) {
            return id >= 0 && id < VALUES.length ? VALUES[id] : NANO;
        }
    }
}
