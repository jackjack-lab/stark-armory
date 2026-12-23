package com.starkarmory.network;

import com.starkarmory.client.story.ClientStory;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

/** Chapters closed, -1 when the server has no story, and where the trail leads. */
public record SyncStoryPacket(int closed, @Nullable BlockPos trail) {
    public static void encode(SyncStoryPacket packet, FriendlyByteBuf buf) {
        buf.writeByte(packet.closed);
        buf.writeNullable(packet.trail, FriendlyByteBuf::writeBlockPos);
    }

    public static SyncStoryPacket decode(FriendlyByteBuf buf) {
        return new SyncStoryPacket(buf.readByte(), buf.readNullable(FriendlyByteBuf::readBlockPos));
    }

    public static void handle(SyncStoryPacket packet, Supplier<Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientStory.set(packet.closed, packet.trail));
    }
}
