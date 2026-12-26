package com.starksolution.network;

import com.starksolution.client.network.ClientPacketHandler;
import com.starksolution.protocol.CoreEntry;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record OpenCorePacket(BlockPos core, boolean linked, int cases, List<CoreEntry> entries) {
    public static void encode(OpenCorePacket packet, FriendlyByteBuf buf) {
        buf.writeBlockPos(packet.core);
        buf.writeBoolean(packet.linked);
        buf.writeVarInt(packet.cases);
        buf.writeCollection(packet.entries, (b, entry) -> entry.write(b));
    }

    public static OpenCorePacket decode(FriendlyByteBuf buf) {
        return new OpenCorePacket(buf.readBlockPos(), buf.readBoolean(), buf.readVarInt(), buf.readList(CoreEntry::read));
    }

    public static void handle(OpenCorePacket packet, Supplier<Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.openCore(packet));
    }
}
