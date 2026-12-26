package com.starksolution.protocol;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;

public record CoreEntry(String suitId, String state, int energy, String dimension, BlockPos pos) {
    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(this.suitId);
        buf.writeUtf(this.state);
        buf.writeVarInt(this.energy);
        buf.writeUtf(this.dimension);
        buf.writeBlockPos(this.pos);
    }

    public static CoreEntry read(FriendlyByteBuf buf) {
        return new CoreEntry(buf.readUtf(), buf.readUtf(), buf.readVarInt(), buf.readUtf(), buf.readBlockPos());
    }
}
