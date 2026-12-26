package com.starksolution.ability;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.starksolution.StarkSolution;
import com.starksolution.suit.ModSuits;
import com.starksolution.suit.SuitDefinition;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;

/**
 * Numbers of the abilities, suit by suit: data/starkarmory/suit_abilities/mark_7.json. The same ability can hit harder or
 * recharge slower on another suit. Damage, energy and distance as written; cooldown and duration in seconds.
 * The "passive" section holds what the suit does by itself.
 */
public final class AbilityTuning extends SimpleJsonResourceReloadListener {
    public static final String PASSIVE = "passive";
    private static volatile Map<String, Map<String, Float>> current = Map.of();

    public AbilityTuning() {
        super(new Gson(), "suit_abilities");
    }

    public static boolean has(SuitDefinition suit, Ability ability, String key) {
        return sheet(suit).containsKey(ability.id().getPath() + "." + key);
    }

    public static float value(SuitDefinition suit, Ability ability, String key, float otherwise) {
        return sheet(suit).getOrDefault(ability.id().getPath() + "." + key, otherwise);
    }

    public static float passive(SuitDefinition suit, String key, float otherwise) {
        return sheet(suit).getOrDefault(PASSIVE + "." + key, otherwise);
    }

    public static Map<String, Float> sheet(SuitDefinition suit) {
        return current.getOrDefault(suit.id(), Map.of());
    }

    public static Map<String, Map<String, Float>> snapshot() {
        return current;
    }

    public static void replaceAll(Map<String, Map<String, Float>> sheets) {
        current = Map.copyOf(sheets);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<String, Map<String, Float>> loaded = new HashMap<>();
        files.forEach((file, json) -> {
            SuitDefinition suit = file.getNamespace().equals(StarkSolution.MOD_ID) ? ModSuits.byId(file.getPath()) : null;
            if (suit == null) {
                StarkSolution.LOGGER.warn("suit_abilities file {} matches no suit", file);
                return;
            }

            try {
                Map<String, Float> sheet = new LinkedHashMap<>();
                for (Map.Entry<String, JsonElement> section : GsonHelper.convertToJsonObject(json, "suit_abilities").entrySet()) {
                    Ability ability = ModAbilities.get(StarkSolution.id(section.getKey()));
                    if (!section.getKey().equals(PASSIVE) && (ability == null || !ModAbilities.has(suit, ability))) {
                        StarkSolution.LOGGER.warn("suit_abilities {}: the suit has no ability {}", file, section.getKey());
                    }

                    JsonObject values = GsonHelper.convertToJsonObject(section.getValue(), section.getKey());
                    values.entrySet().forEach(e -> sheet.put(section.getKey() + "." + e.getKey(), GsonHelper.convertToFloat(e.getValue(), e.getKey())));
                }

                loaded.put(suit.id(), sheet);
            } catch (RuntimeException e) {
                StarkSolution.LOGGER.error("Invalid suit abilities for {}: {}", file, e.getMessage());
            }
        });
        current = Map.copyOf(loaded);
        StarkSolution.LOGGER.info("Loaded ability values for {} suits", loaded.size());
    }
}
