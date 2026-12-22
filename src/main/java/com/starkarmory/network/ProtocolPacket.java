package com.starkarmory.network;

import com.starkarmory.protocol.CleanSlate;
import com.starkarmory.protocol.HouseParty;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public record ProtocolPacket(ProtocolPacket.Protocol protocol) {
    public static void encode(ProtocolPacket packet, FriendlyByteBuf buf) {
        buf.writeVarInt(packet.protocol.ordinal());
    }

    public static ProtocolPacket decode(FriendlyByteBuf buf) {
        return new ProtocolPacket(ProtocolPacket.Protocol.byId(buf.readVarInt()));
    }

    public static void handle(ProtocolPacket packet, Supplier<Context> context) {
        ServerPlayer player = context.get().getSender();
        if (player != null && player.isAlive()) {
            switch (packet.protocol) {
                case HOUSE_PARTY:
                    HouseParty.start(player);
                    break;
                case CLEAN_SLATE:
                    CleanSlate.start(player);
            }
        }
    }

    public enum Protocol {
        HOUSE_PARTY,
        CLEAN_SLATE;

        private static final ProtocolPacket.Protocol[] VALUES = values();

        static ProtocolPacket.Protocol byId(int id) {
            return id >= 0 && id < VALUES.length ? VALUES[id] : HOUSE_PARTY;
        }
    }
}
