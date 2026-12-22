package com.starkarmory.armory;

import com.starkarmory.protocol.JarvisTerminal;
import com.starkarmory.registry.ModBlocks;
import com.starkarmory.suit.SuitDefinition;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

public final class ArmorySavedData extends SavedData {
    private static final String NAME = "starkarmory_armory";
    private final Map<UUID, ArmoryRecord> records = new LinkedHashMap<>();
    private final Map<UUID, GlobalPos> jarvis = new HashMap<>();

    public static ArmorySavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(ArmorySavedData::load, ArmorySavedData::new, "starkarmory_armory");
    }

    @Nullable
    public ArmoryRecord get(@Nullable UUID id) {
        return id == null ? null : this.records.get(id);
    }

    public Collection<ArmoryRecord> all() {
        return Collections.unmodifiableCollection(this.records.values());
    }

    public List<ArmoryRecord> owned(UUID owner) {
        List<ArmoryRecord> list = new ArrayList<>();

        for (ArmoryRecord record : this.records.values()) {
            if (record.owner().equals(owner)) {
                list.add(record);
            }
        }

        return list;
    }

    public ArmoryRecord create(UUID id, UUID owner, SuitDefinition suit) {
        ArmoryRecord record = new ArmoryRecord(id, owner, suit.id());
        this.records.put(id, record);
        this.changed(record);
        return record;
    }

    public void linkJarvis(UUID owner, GlobalPos core) {
        if (!core.equals(this.jarvis.put(owner, core))) {
            this.setDirty();
        }
    }

    public boolean jarvisLinked(UUID owner, MinecraftServer server) {
        GlobalPos core = this.jarvis.get(owner);
        if (core == null) {
            return false;
        }

        ServerLevel level = server.getLevel(core.dimension());
        if (level != null && level.isLoaded(core.pos())) {
            boolean linked = level.getBlockState(core.pos()).is(ModBlocks.JARVIS_CORE.get()) && JarvisTerminal.linkedCase(level, core.pos()) != null;
            if (!linked) {
                this.jarvis.remove(owner);
                this.setDirty();
            }

            return linked;
        } else {
            return level != null;
        }
    }

    public void changed(ArmoryRecord record) {
        this.setDirty();
        ArmorySync.markDirty(record.owner());
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();

        for (ArmoryRecord record : this.records.values()) {
            list.add(record.save());
        }

        tag.put("Suits", list);
        ListTag cores = new ListTag();
        this.jarvis.forEach((owner, core) -> GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, core).result().ifPresent(pos -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Owner", owner);
            entry.put("Core", pos);
            cores.add(entry);
        }));
        tag.put("Jarvis", cores);
        return tag;
    }

    private static ArmorySavedData load(CompoundTag tag) {
        ArmorySavedData data = new ArmorySavedData();
        ListTag list = tag.getList("Suits", 10);

        for (int i = 0; i < list.size(); i++) {
            ArmoryRecord record = ArmoryRecord.load(list.getCompound(i));
            if (record != null) {
                data.records.put(record.id(), record);
            }
        }

        ListTag cores = tag.getList("Jarvis", 10);

        for (int i = 0; i < cores.size(); i++) {
            CompoundTag entry = cores.getCompound(i);
            if (entry.hasUUID("Owner")) {
                GlobalPos.CODEC.parse(NbtOps.INSTANCE, entry.get("Core")).result().ifPresent(core -> data.jarvis.put(entry.getUUID("Owner"), core));
            }
        }

        return data;
    }
}
