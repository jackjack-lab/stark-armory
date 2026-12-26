package com.starksolution.research;

import com.starksolution.suit.ModSuits;
import com.starksolution.StarkSolution;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

public final class ResearchData extends SavedData {
    private static final String NAME = "starkarmory_research";
    private final Map<UUID, Set<ResourceLocation>> unlocked = new HashMap<>();

    public static ResearchData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(ResearchData::load, ResearchData::new, "starkarmory_research");
    }

    public Set<ResourceLocation> of(UUID player) {
        return Collections.unmodifiableSet(this.unlocked.getOrDefault(player, Set.of()));
    }

    public boolean has(UUID player, ResourceLocation project) {
        Set<ResourceLocation> set = this.unlocked.get(player);
        return set != null && set.contains(project);
    }

    public boolean unlock(UUID player, ResourceLocation project) {
        boolean added = this.unlocked.computeIfAbsent(player, k -> new LinkedHashSet<>()).add(project);
        if (added) {
            this.setDirty();
        }

        return added;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        CompoundTag players = new CompoundTag();
        this.unlocked.forEach((player, projects) -> {
            ListTag list = new ListTag();
            projects.forEach(p -> list.add(StringTag.valueOf(p.toString())));
            players.put(player.toString(), list);
        });
        tag.put("Players", players);
        return tag;
    }

    private static ResearchData load(CompoundTag tag) {
        ResearchData data = new ResearchData();
        CompoundTag players = tag.getCompound("Players");

        for (String key : players.getAllKeys()) {
            UUID player;
            try {
                player = UUID.fromString(key);
            } catch (IllegalArgumentException e) {
                StarkSolution.LOGGER.warn("Skipping research of invalid player id {}", key);
                continue;
            }

            Set<ResourceLocation> projects = new LinkedHashSet<>();

            for (Tag entry : players.getList(key, 8)) {
                ResourceLocation id = ResourceLocation.tryParse(entry.getAsString());
                if (id != null) {
                    projects.add(id.getNamespace().equals(StarkSolution.MOD_ID) ? StarkSolution.id(ModSuits.current(id.getPath())) : id);
                }
            }

            data.unlocked.put(player, projects);
        }

        return data;
    }
}
