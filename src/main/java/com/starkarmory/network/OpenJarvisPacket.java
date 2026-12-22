package com.starkarmory.network;

import com.starkarmory.client.network.ClientPacketHandler;
import com.starkarmory.protocol.JarvisEntry;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record OpenJarvisPacket(BlockPos core, boolean linked, int cases, List<JarvisEntry> entries) {
    public static void encode(OpenJarvisPacket packet, FriendlyByteBuf buf) {
        buf.writeBlockPos(packet.core);
        buf.writeBoolean(packet.linked);
        buf.writeVarInt(packet.cases);
        buf.writeCollection(packet.entries, (b, entry) -> entry.write(b));
    }

    public static OpenJarvisPacket decode(FriendlyByteBuf buf) {
        return new OpenJarvisPacket(buf.readBlockPos(), buf.readBoolean(), buf.readVarInt(), buf.readList(JarvisEntry::read));
    }

    public static void handle(OpenJarvisPacket packet, Supplier<Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.openJarvis(packet));
    }
}
