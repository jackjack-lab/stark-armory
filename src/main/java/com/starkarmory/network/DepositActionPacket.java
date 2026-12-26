package com.starkarmory.network;

import com.starkarmory.armory.SuitDeposit;
import com.starkarmory.protocol.DepositTerminal;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;
import org.jetbrains.annotations.Nullable;

/** Without a suit it only asks for the list. */
public record DepositActionPacket(@Nullable UUID entry, boolean toCase) {
    public static void encode(DepositActionPacket packet, FriendlyByteBuf buf) {
        buf.writeNullable(packet.entry, FriendlyByteBuf::writeUUID);
        buf.writeBoolean(packet.toCase);
    }

    public static DepositActionPacket decode(FriendlyByteBuf buf) {
        return new DepositActionPacket(buf.readNullable(FriendlyByteBuf::readUUID), buf.readBoolean());
    }

    public static void handle(DepositActionPacket packet, Supplier<Context> context) {
        ServerPlayer player = context.get().getSender();
        if (player != null && player.isAlive()) {
            if (SuitDeposit.MINERALS.equals(packet.entry)) {
                DepositTerminal.load(player);
            } else if (packet.entry != null) {
                DepositTerminal.claim(player, packet.entry, packet.toCase);
            }

            DepositTerminal.open(player);
        }
    }
}
