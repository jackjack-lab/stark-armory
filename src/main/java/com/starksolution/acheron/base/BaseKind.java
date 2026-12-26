package com.starksolution.acheron.base;

import com.mojang.serialization.Codec;
import com.starksolution.StarkSolution;
import java.util.Locale;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.levelgen.structure.Structure;

/** The places the Consortium has built, with the reach of each around its center. */
public enum BaseKind implements StringRepresentable {
    OUTPOST(13, -8, 18),
    FACTORY(27, -3, 15),
    PLATFORM(23, -9, 16),
    STATION(42, -12, 18);

    public static final Codec<BaseKind> CODEC = StringRepresentable.fromEnum(BaseKind::values);
    private final int radius;
    private final int low;
    private final int high;

    BaseKind(int radius, int low, int high) {
        this.radius = radius;
        this.low = low;
        this.high = high;
    }

    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String getSerializedName() {
        return this.id();
    }

    public int radius() {
        return this.radius;
    }

    public int low() {
        return this.low;
    }

    public int high() {
        return this.high;
    }

    /** Blocks from the console to the farthest guard or lamp of the largest plan. */
    public int guarded() {
        return this == PLATFORM ? 62 : 44;
    }

    public TagKey<Structure> tag() {
        return TagKey.create(Registries.STRUCTURE, StarkSolution.id("acheron_" + this.id()));
    }

    public ResourceLocation loot() {
        return StarkSolution.id("chests/acheron_" + this.id());
    }
}
