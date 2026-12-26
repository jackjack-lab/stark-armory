package com.starksolution.client.render;

import com.starksolution.StarkSolution;
import com.starksolution.suit.ModSuits;
import com.starksolution.suit.SuitDefinition;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

final class SuitEntityResources {
    private static final Map<String, ResourceLocation> MODELS = new HashMap<>();
    private static final Map<String, ResourceLocation> TEXTURES = new HashMap<>();

    private SuitEntityResources() {
    }

    static ResourceLocation model(@Nullable SuitDefinition suit) {
        SuitDefinition def = suit != null ? suit : ModSuits.MARK_42;
        return MODELS.computeIfAbsent(def.id(), id -> StarkSolution.id("geo/armor/" + id + ".geo.json"));
    }

    static ResourceLocation texture(@Nullable SuitDefinition suit) {
        SuitDefinition def = suit != null ? suit : ModSuits.MARK_42;
        return TEXTURES.computeIfAbsent(def.id(), id -> StarkSolution.id("textures/armor/" + id + ".png"));
    }
}
