package com.starksolution.armory;

import com.starksolution.block.entity.SuitRack;
import net.minecraft.world.item.ItemStack;
import java.util.List;
import com.mojang.authlib.GameProfile;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.MinecraftServer;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public record ArmoryEntry(UUID id, String suitId, ArmoryState state, int energy, ResourceLocation dimension, BlockPos pos, boolean hasHome, String friend, int integrity,
    SuitPlace place, boolean hidden) {
    /** Percent of one piece, from the head down; -1 when it is missing. */
    public int integrity(int piece) {
        return Integrity.piece(this.integrity, piece);
    }

    /** {@link #friend} is the name of whoever has it on loan, or empty. */
    public static ArmoryEntry of(MinecraftServer server, ArmoryRecord record) {
        return of(server, record, SuitPlace.NOWHERE, false);
    }

    /** @param hidden taken off the list of the glasses by its owner */
    public static ArmoryEntry of(MinecraftServer server, ArmoryRecord record, SuitPlace place, boolean hidden) {
        return new ArmoryEntry(
            record.id(), record.suitId(), record.state(), record.energy(), record.dimension().location(), record.pos(), record.home() != null,
            record.lentTo() == null ? "" : nameOf(server, record.lentTo()), integrity(server, record), place, hidden
        );
    }

    private static int integrity(MinecraftServer server, ArmoryRecord record) {
        ServerPlayer wearer = record.state() == ArmoryState.WORN && record.holder() != null ? server.getPlayerList().getPlayer(record.holder()) : null;
        List<ItemStack> kept = record.copySnapshot();
        return Integrity.of(slot -> wearer == null ? kept.get(SuitRack.index(slot)) : wearer.getItemBySlot(slot));
    }

    static String nameOf(MinecraftServer server, UUID id) {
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
        buf.writeInt(this.integrity);
        this.place.write(buf);
        buf.writeBoolean(this.hidden);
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
            buf.readUtf(),
            buf.readInt(),
            SuitPlace.read(buf),
            buf.readBoolean()
        );
    }
}
