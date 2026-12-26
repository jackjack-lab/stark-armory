package com.starksolution.network;

import com.starksolution.client.network.ClientPacketHandler;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record SyncResearchPacket(List<ResourceLocation> unlocked) {
    public static void encode(SyncResearchPacket packet, FriendlyByteBuf buf) {
        buf.writeCollection(packet.unlocked, FriendlyByteBuf::writeResourceLocation);
    }

    public static SyncResearchPacket decode(FriendlyByteBuf buf) {
        return new SyncResearchPacket(buf.readList(FriendlyByteBuf::readResourceLocation));
    }

    public static void handle(SyncResearchPacket packet, Supplier<Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.research(packet.unlocked));
    }
}
