package com.starksolution.datagen;

import com.starksolution.suit.ModSuits;
import com.starksolution.suit.SuitDefinition;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.data.PackOutput.PathProvider;
import net.minecraft.data.PackOutput.Target;

public final class SuitStatsProvider implements DataProvider {
    private final PathProvider paths;

    public SuitStatsProvider(PackOutput output) {
        this.paths = output.createPathProvider(Target.DATA_PACK, "suit_stats");
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> writes = new ArrayList<>();

        for (SuitDefinition suit : ModSuits.all()) {
            writes.add(DataProvider.saveStable(cache, suit.defaultStats().toJson(), this.paths.json(suit.location())));
        }

        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "Stark Solution suit stats";
    }
}
