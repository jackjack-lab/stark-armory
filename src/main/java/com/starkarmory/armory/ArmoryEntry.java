package com.starkarmory.armory;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public record ArmoryEntry(UUID id, String suitId, ArmoryState state, int energy, ResourceLocation dimension, BlockPos pos, boolean hasHome) {
    public static ArmoryEntry of(ArmoryRecord record) {
        return new ArmoryEntry(
            record.id(), record.suitId(), record.state(), record.energy(), record.dimension().location(), record.pos(), record.home() != null
        );
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeUUID(this.id);
        buf.writeUtf(this.suitId);
        buf.writeVarInt(this.state.ordinal());
        buf.writeVarInt(this.energy);
        buf.writeResourceLocation(this.dimension);
        buf.writeBlockPos(this.pos);
        buf.writeBoolean(this.hasHome);
    }

    public static ArmoryEntry read(FriendlyByteBuf buf) {
        return new ArmoryEntry(
            buf.readUUID(),
            buf.readUtf(),
            ArmoryState.byId(buf.readVarInt()),
            buf.readVarInt(),
            buf.readResourceLocation(),
            buf.readBlockPos(),
            buf.readBoolean()
        );
    }
}
