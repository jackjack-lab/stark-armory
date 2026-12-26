package com.starksolution.dressing;

import com.starksolution.block.entity.DressingPlatformBlockEntity;
import com.starksolution.config.CommonConfig;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

/** Every platform in the world, also where nothing is loaded, so that suits can be sent there from anywhere. */
public final class PlatformBook extends SavedData {
    private static final String NAME = "starkarmory_platforms";
    private final Map<GlobalPos, Entry> entries = new LinkedHashMap<>();

    /** @param free how many more suits it takes */
    private record Entry(@Nullable UUID owner, String name, int free) {
    }

    /** One line of the list to choose from. */
    public record Place(GlobalPos at, String name, int free) {
        public void write(FriendlyByteBuf buf) {
            buf.writeGlobalPos(this.at);
            buf.writeUtf(this.name);
            buf.writeVarInt(this.free);
        }

        public static Place read(FriendlyByteBuf buf) {
            return new Place(buf.readGlobalPos(), buf.readUtf(), buf.readVarInt());
        }
    }

    public static PlatformBook get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(PlatformBook::load, PlatformBook::new, NAME);
    }

    void note(ServerLevel level, DressingPlatformBlockEntity platform) {
        GlobalPos at = GlobalPos.of(level.dimension(), platform.getBlockPos().immutable());
        if (platform.part().goesOn(-1)) {
            this.forget(at);
        } else {
            Entry now = new Entry(platform.owner(), platform.name(), (int)platform.row().stream().filter(DressingPlatformBlockEntity::open).count());
            if (!now.equals(this.entries.put(at, now))) {
                this.setDirty();
            }
        }
    }

    void forget(GlobalPos at) {
        if (this.entries.remove(at) != null) {
            this.setDirty();
        }
    }

    /** The player's own, wherever they are, and any other nearby; the nearest first. */
    public List<Place> placesFor(ServerPlayer player) {
        List<Place> places = new ArrayList<>();
        for (GlobalPos at : List.copyOf(this.entries.keySet())) {
            ServerLevel level = player.server.getLevel(at.dimension());
            boolean loaded = level != null && level.isLoaded(at.pos());
            if (loaded) {
                if (level.getBlockEntity(at.pos()) instanceof DressingPlatformBlockEntity platform) {
                    this.note(level, platform);
                } else {
                    this.forget(at);
                }
            }

            Entry entry = this.entries.get(at);
            if (entry != null && level != null && (player.getUUID().equals(entry.owner) || loaded && level == player.level() && distance(player, at) <= CommonConfig.PLATFORM_CALL_RANGE.get())) {
                places.add(new Place(at, entry.name, entry.free));
            }
        }

        places.sort(Comparator.comparingDouble(place -> distance(player, place.at)));
        return places;
    }

    private static double distance(ServerPlayer player, GlobalPos at) {
        return at.dimension().equals(player.level().dimension()) ? Math.sqrt(at.pos().distToCenterSqr(player.position())) : Double.MAX_VALUE;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        this.entries.forEach((at, entry) -> {
            CompoundTag one = new CompoundTag();
            one.putString("Dimension", at.dimension().location().toString());
            one.putLong("Pos", at.pos().asLong());
            one.putString("Name", entry.name);
            one.putInt("Free", entry.free);
            if (entry.owner != null) {
                one.putUUID("Owner", entry.owner);
            }

            list.add(one);
        });
        tag.put("Platforms", list);
        return tag;
    }

    private static PlatformBook load(CompoundTag tag) {
        PlatformBook book = new PlatformBook();
        for (Tag each : tag.getList("Platforms", Tag.TAG_COMPOUND)) {
            CompoundTag one = (CompoundTag)each;
            ResourceLocation dimension = ResourceLocation.tryParse(one.getString("Dimension"));
            if (dimension != null) {
                book.entries.put(
                    GlobalPos.of(ResourceKey.create(Registries.DIMENSION, dimension), BlockPos.of(one.getLong("Pos"))),
                    new Entry(one.hasUUID("Owner") ? one.getUUID("Owner") : null, one.getString("Name"), one.getInt("Free"))
                );
            }
        }

        return book;
    }
}
