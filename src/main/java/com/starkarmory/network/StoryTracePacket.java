package com.starkarmory.network;

import com.starkarmory.story.Story;
import com.starkarmory.vesper.Vesper;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

/** Asks VESPER to look for the next trail. */
public record StoryTracePacket() {
    public static void encode(StoryTracePacket packet, FriendlyByteBuf buf) {
    }

    public static StoryTracePacket decode(FriendlyByteBuf buf) {
        return new StoryTracePacket();
    }

    public static void handle(StoryTracePacket packet, Supplier<Context> context) {
        ServerPlayer player = context.get().getSender();
        if (player != null && Vesper.linked(player)) {
            Story.trace(player);
        }
    }
}
