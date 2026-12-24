package com.starkarmory.network;

import com.starkarmory.vesper.VesperOrders;
import com.starkarmory.recall.RecallFx;
import com.starkarmory.armory.SuitPlace;
import com.starkarmory.suit.NanoReactors;
import com.starkarmory.protocol.RemotePilot;
import com.starkarmory.protocol.SentryOrders;
import com.starkarmory.recall.RecallService;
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
        ServerPlayer player = context.get().getSender();
        if (player != null && player.isAlive()) {
            switch (packet.action) {
                case NANO:
                    if (!RecallService.nano(player)) {
                        RecallFx.say(player, "message.starkarmory.call_from_glasses");
                    }
                    break;
                case SEND_BACK:
                    VesperOrders.sendBack(player, null);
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
                case ORDER_FOLLOW:
                    SentryOrders.give(player, SentryOrders.Order.FOLLOW);
                    break;
                case ORDER_GUARD:
                    SentryOrders.give(player, SentryOrders.Order.GUARD);
                    break;
                case ORDER_RETURN:
                    SentryOrders.give(player, SentryOrders.Order.RETURN);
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
        /** The nanites of the reactor in the chest, out or in. */
        NANO,
        SEND_BACK,
        LEAVE,
        PILOT,
        STOP_PILOT,
        ORDER_FOLLOW,
        ORDER_GUARD,
        ORDER_RETURN,
        /** The nanotech reactor out of the chest and into the inventory. */
        REMOVE_REACTOR,
        /** Off the wheel, and back on it. */
        HIDE,
        SHOW;

        private static final RecallActionPacket.Action[] VALUES = values();

        static RecallActionPacket.Action byId(int id) {
            return id >= 0 && id < VALUES.length ? VALUES[id] : NANO;
        }
    }
}
