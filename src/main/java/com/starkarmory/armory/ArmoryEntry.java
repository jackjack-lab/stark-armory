package com.starkarmory.armory;

import com.mojang.authlib.GameProfile;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.MinecraftServer;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public record ArmoryEntry(UUID id, String suitId, ArmoryState state, int energy, ResourceLocation dimension, BlockPos pos, boolean hasHome, String friend) {
    /** {@link #friend} is the name of whoever has it on loan, or empty. */
    public static ArmoryEntry of(MinecraftServer server, ArmoryRecord record) {
        return new ArmoryEntry(
            record.id(), record.suitId(), record.state(), record.energy(), record.dimension().location(), record.pos(), record.home() != null,
            record.lentTo() == null ? "" : nameOf(server, record.lentTo())
        );
    }

    private static String nameOf(MinecraftServer server, UUID id) {
        ServerPlayer online = server.getPlayerList().getPlayer(id);
        if (online != null) {
            return online.getGameProfile().getName();
        }

        return server.getProfileCache() == null ? "?" : server.getProfileCache().get(id).map(GameProfile::getName).orElse("?");
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeUUID(this.id);
        buf.writeUtf(this.suitId);
        buf.writeVarInt(this.state.ordinal());
        buf.writeVarInt(this.energy);
        buf.writeResourceLocation(this.dimension);
        buf.writeBlockPos(this.pos);
        buf.writeBoolean(this.hasHome);
        buf.writeUtf(this.friend);
    }

    public static ArmoryEntry read(FriendlyByteBuf buf) {
        return new ArmoryEntry(
            buf.readUUID(),
            buf.readUtf(),
            ArmoryState.byId(buf.readVarInt()),
            buf.readVarInt(),
            buf.readResourceLocation(),
            buf.readBlockPos(),
            buf.readBoolean(),
            buf.readUtf()
        );
    }
}
