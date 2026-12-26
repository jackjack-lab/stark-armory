package com.starksolution.research;

import com.starksolution.config.CommonConfig;
import com.starksolution.suit.SuitDefinition;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class ResearchProject {
    private final ResourceLocation id;
    @Nullable
    private final SuitDefinition suit;
    private final Supplier<ItemStack> icon;
    private final List<ResourceLocation> requires;
    private final boolean blueprintOnly;
    private final boolean crude;
    private final int baseTicks;
    private final Supplier<List<MaterialCost>> cost;
    private final List<Fabrication> fabrications;

    public ResearchProject(
        ResourceLocation id,
        @Nullable SuitDefinition suit,
        Supplier<ItemStack> icon,
        List<ResourceLocation> requires,
        boolean blueprintOnly,
        boolean crude,
        int baseTicks,
        Supplier<List<MaterialCost>> cost,
        List<Fabrication> fabrications
    ) {
        this.id = id;
        this.suit = suit;
        this.icon = icon;
        this.requires = List.copyOf(requires);
        this.blueprintOnly = blueprintOnly;
        this.crude = crude;
        this.baseTicks = baseTicks;
        this.cost = cost;
        this.fabrications = List.copyOf(fabrications);
    }

    public ResourceLocation id() {
        return this.id;
    }

    @Nullable
    public SuitDefinition suit() {
        return this.suit;
    }

    public ItemStack icon() {
        return this.icon.get();
    }

    public List<ResourceLocation> requires() {
        return this.requires;
    }

    public boolean blueprintOnly() {
        return this.blueprintOnly;
    }

    public boolean crude() {
        return this.crude;
    }

    public List<MaterialCost> cost() {
        return this.cost.get();
    }

    public List<Fabrication> fabrications() {
        return this.fabrications;
    }

    public int ticks() {
        return Math.max(20, (int)Math.round(this.baseTicks * CommonConfig.RESEARCH_TIME_MULTIPLIER.get()));
    }

    public Component name() {
        return this.suit != null
            ? Component.translatable(this.suit.translationKey())
            : Component.translatable("research." + this.id.getNamespace() + "." + this.id.getPath());
    }

    @Override
    public String toString() {
        return "Research[" + this.id + "]";
    }
}
