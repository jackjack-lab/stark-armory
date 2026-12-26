package com.starksolution.armory;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

/** Where every single piece of armor is. The version tells the real piece from a copy left behind in a chunk nobody loaded. */
public final class PieceBook extends SavedData {
    private static final String NAME = "starkarmory_pieces";
    private final Map<UUID, Piece> pieces = new LinkedHashMap<>();

    public static PieceBook get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(PieceBook::load, PieceBook::new, NAME);
    }

    @Nullable
    public Piece get(@Nullable UUID id) {
        return id == null ? null : this.pieces.get(id);
    }

    public Collection<Piece> all() {
        return this.pieces.values();
    }

    Piece add(UUID id, int version) {
        Piece piece = new Piece(id);
        piece.version = version;
        this.pieces.put(id, piece);
        this.setDirty();
        return piece;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        this.pieces.values().forEach(piece -> list.add(piece.save()));
        tag.put("Pieces", list);
        return tag;
    }

    public static PieceBook load(CompoundTag tag) {
        PieceBook book = new PieceBook();
        for (Tag each : tag.getList("Pieces", 10)) {
            Piece piece = Piece.load((CompoundTag)each);
            book.pieces.put(piece.id, piece);
        }
        return book;
    }

    public enum Where {
        /** Carried or worn by {@link Piece#holder}. */
        HELD,
        /** On the ground, or lost from there. */
        GROUND,
        /** On its way home. */
        FLYING,
        /** Put away by hand in a container, or in somebody else's case. */
        CHEST,
        /** In a case of the owner or in the deposit. */
        SAFE;

        private static final Where[] VALUES = values();
    }

    public static final class Piece {
        final UUID id;
        int version;
        /** Of a suit nobody registered: whoever had the piece first. */
        @Nullable
        UUID owner;
        Where where = Where.HELD;
        @Nullable
        UUID holder;
        ResourceKey<Level> dimension = Level.OVERWORLD;
        BlockPos pos = BlockPos.ZERO;
        ItemStack copy = ItemStack.EMPTY;
        /** Overworld time at which it fell. */
        long since;
        /** The item on the ground, while its chunk is loaded. */
        @Nullable
        UUID entity;

        Piece(UUID id) {
            this.id = id;
        }

        public UUID id() {
            return this.id;
        }

        public int version() {
            return this.version;
        }

        public Where where() {
            return this.where;
        }

        public BlockPos pos() {
            return this.pos;
        }

        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putUUID("Id", this.id);
            tag.putInt("Version", this.version);
            tag.putInt("Where", this.where.ordinal());
            tag.putString("Dimension", this.dimension.location().toString());
            tag.putLong("Pos", this.pos.asLong());
            tag.putLong("Since", this.since);
            tag.put("Copy", this.copy.save(new CompoundTag()));
            if (this.owner != null) {
                tag.putUUID("Owner", this.owner);
            }

            if (this.holder != null) {
                tag.putUUID("Holder", this.holder);
            }

            return tag;
        }

        static Piece load(CompoundTag tag) {
            Piece piece = new Piece(tag.getUUID("Id"));
            piece.version = tag.getInt("Version");
            piece.where = Where.VALUES[Math.floorMod(tag.getInt("Where"), Where.VALUES.length)];
            ResourceLocation dimension = ResourceLocation.tryParse(tag.getString("Dimension"));
            piece.dimension = dimension == null ? Level.OVERWORLD : ResourceKey.create(Registries.DIMENSION, dimension);
            piece.pos = BlockPos.of(tag.getLong("Pos"));
            piece.since = tag.getLong("Since");
            piece.copy = ItemStack.of(tag.getCompound("Copy"));
            piece.owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
            piece.holder = tag.hasUUID("Holder") ? tag.getUUID("Holder") : null;
            return piece;
        }
    }
}
