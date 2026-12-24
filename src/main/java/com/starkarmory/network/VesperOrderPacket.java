package com.starkarmory.network;

import net.minecraft.core.GlobalPos;
import com.starkarmory.vesper.VesperOrders;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;
import org.jetbrains.annotations.Nullable;

/** What a tablet or a table asks for; the server decides. */
public record VesperOrderPacket(@Nullable VesperOrders.Order order, List<UUID> suits, @Nullable UUID friend, @Nullable GlobalPos platform) {
    public VesperOrderPacket(@Nullable VesperOrders.Order order, List<UUID> suits, @Nullable UUID friend) {
        this(order, suits, friend, null);
    }

    public static void encode(VesperOrderPacket packet, FriendlyByteBuf buf) {
        buf.writeVarInt(packet.order.ordinal());
        buf.writeCollection(packet.suits, FriendlyByteBuf::writeUUID);
        buf.writeNullable(packet.friend, FriendlyByteBuf::writeUUID);
        buf.writeNullable(packet.platform, FriendlyByteBuf::writeGlobalPos);
    }

    public static VesperOrderPacket decode(FriendlyByteBuf buf) {
        return new VesperOrderPacket(VesperOrders.Order.byId(buf.readVarInt()), buf.readList(FriendlyByteBuf::readUUID), buf.readNullable(FriendlyByteBuf::readUUID), buf.readNullable(FriendlyByteBuf::readGlobalPos));
    }

    public static void handle(VesperOrderPacket packet, Supplier<Context> context) {
        ServerPlayer player = context.get().getSender();
        if (player != null && player.isAlive() && !player.isSpectator() && packet.order != null) {
            VesperOrders.give(player, packet.order, packet.suits, packet.friend, packet.platform);
        }
    }
}
