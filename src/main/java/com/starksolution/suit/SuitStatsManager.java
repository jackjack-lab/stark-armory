package com.starksolution.suit;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.starksolution.StarkSolution;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;

public final class SuitStatsManager extends SimpleJsonResourceReloadListener {
    private static final Gson GSON = new GsonBuilder().create();
    private static volatile Map<String, SuitStats> current = Map.of();

    public SuitStatsManager() {
        super(GSON, "suit_stats");
    }

    public static SuitStats get(SuitDefinition def) {
        return current.getOrDefault(def.id(), def.defaultStats());
    }

    public static Map<String, SuitStats> snapshot() {
        return current;
    }

    public static void replaceAll(Map<String, SuitStats> stats) {
        current = Map.copyOf(stats);
    }

    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<String, SuitStats> loaded = new HashMap<>();

        for (SuitDefinition def : ModSuits.all()) {
            JsonElement json = files.get(def.location());
            if (json != null) {
                try {
                    loaded.put(def.id(), def.defaultStats().merge(GsonHelper.convertToJsonObject(json, "suit_stats")));
                } catch (RuntimeException e) {
                    StarkSolution.LOGGER.error("Invalid suit stats for {}: {}", def.id(), e.getMessage());
                }
            }
        }

        files.keySet()
            .stream()
            .filter(key -> key.getNamespace().equals("starkarmory") && ModSuits.byId(key.getPath()) == null)
            .forEach(key -> StarkSolution.LOGGER.warn("suit_stats file {} matches no suit", key));
        current = Map.copyOf(loaded);
        StarkSolution.LOGGER.info("Loaded stats overrides for {} suits", loaded.size());
    }
}
