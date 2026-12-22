package com.starkarmory.protocol;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;

public record JarvisEntry(String suitId, String state, int energy, String dimension, BlockPos pos) {
    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(this.suitId);
        buf.writeUtf(this.state);
        buf.writeVarInt(this.energy);
        buf.writeUtf(this.dimension);
        buf.writeBlockPos(this.pos);
    }

    public static JarvisEntry read(FriendlyByteBuf buf) {
        return new JarvisEntry(buf.readUtf(), buf.readUtf(), buf.readVarInt(), buf.readUtf(), buf.readBlockPos());
    }
}
