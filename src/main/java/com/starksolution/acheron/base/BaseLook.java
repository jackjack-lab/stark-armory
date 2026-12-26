package com.starksolution.acheron.base;

import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraftforge.common.Tags;

/** What a base is dressed in, after the land around it. */
public enum BaseLook {
    PLAIN,
    SAND,
    SNOW,
    MOSS,
    /** Prismarine and old copper, on the bottom of the sea. */
    SEA;

    public static BaseLook of(Holder<Biome> biome) {
        if (biome.is(BiomeTags.IS_OCEAN)) {
            return SEA;
        }

        if (biome.is(Tags.Biomes.IS_SANDY) || biome.is(BiomeTags.IS_BADLANDS) || biome.is(BiomeTags.IS_SAVANNA)) {
            return SAND;
        }

        if (biome.is(Tags.Biomes.IS_SNOWY) || biome.is(Tags.Biomes.IS_COLD_OVERWORLD) && biome.value().getBaseTemperature() < 0.15F) {
            return SNOW;
        }

        return biome.is(BiomeTags.IS_JUNGLE) || biome.is(Tags.Biomes.IS_SWAMP) || biome.is(Tags.Biomes.IS_LUSH) || biome.is(Tags.Biomes.IS_DENSE_OVERWORLD) ? MOSS : PLAIN;
    }
}
