package com.starksolution.network;

import com.starksolution.block.entity.HoloTableBlockEntity;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

/** The page a table shows above itself. */
public record TablePagePacket(BlockPos table, int page) {
    public static void encode(TablePagePacket packet, FriendlyByteBuf buf) {
        buf.writeBlockPos(packet.table);
        buf.writeVarInt(packet.page);
    }

    public static TablePagePacket decode(FriendlyByteBuf buf) {
        return new TablePagePacket(buf.readBlockPos(), buf.readVarInt());
    }

    public static void handle(TablePagePacket packet, Supplier<Context> context) {
        ServerPlayer player = context.get().getSender();
        if (player != null
            && !player.isSpectator()
            && player.level().isLoaded(packet.table)
            && player.distanceToSqr(packet.table.getCenter()) < 64.0
            && player.level().getBlockEntity(packet.table) instanceof HoloTableBlockEntity table) {
            table.show(packet.page);
        }
    }
}
