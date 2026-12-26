package com.starkarmory.acheron.base;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

/**
 * Which drawing a base follows. It is saved with the base: one that was half built by an older version of the mod
 * is finished with the drawing it was begun with.
 */
public record BasePlan(int version, long seed, BaseLook look) {
    public static final BasePlan OLD = new BasePlan(1, 0L, BaseLook.PLAIN);
    private static final int NEWEST = 3;

    public static BasePlan fresh(long seed, BaseLook look) {
        return new BasePlan(NEWEST, seed, look);
    }

    public static BasePlan load(CompoundTag tag) {
        if (!tag.contains("Plan")) {
            return OLD;
        }

        int look = tag.getInt("Look");
        return new BasePlan(tag.getInt("Plan"), tag.getLong("Seed"), BaseLook.values()[Math.floorMod(look, BaseLook.values().length)]);
    }

    public void save(CompoundTag tag) {
        tag.putInt("Plan", this.version);
        tag.putLong("Seed", this.seed);
        tag.putInt("Look", this.look.ordinal());
    }

    /** Whether this base has been drawn again. */
    public boolean redrawn(BaseKind kind) {
        return switch (kind) {
            case OUTPOST -> this.version >= 2;
            case FACTORY -> this.version >= 3;
            case PLATFORM -> false;
        };
    }

    /** All that the drawing may touch, counted from its center. */
    public BoundingBox reach(BaseKind kind, int shaft) {
        if (!this.redrawn(kind)) {
            int r = kind.radius();
            return new BoundingBox(-r, kind.low(), -r, r, Math.max(kind.high(), shaft + 6), r);
        }

        return kind == BaseKind.FACTORY
            ? new BoundingBox(-FactoryPlan.RADIUS, FactoryPlan.LOW, FactoryPlan.NORTH, FactoryPlan.RADIUS, shaft + FactoryPlan.CHIMNEY, FactoryPlan.YARD_SOUTH)
            : new BoundingBox(-OutpostPlan.RADIUS, OutpostPlan.LOW, -OutpostPlan.RADIUS, OutpostPlan.RADIUS, OutpostPlan.HIGH, OutpostPlan.ROAD);
    }

    /** The part of the land that is levelled for it, from the floor up; null where the land stays as it is. */
    @Nullable
    public BoundingBox levelled(BaseKind kind, int shaft) {
        if (!this.redrawn(kind)) {
            return null;
        }

        return kind == BaseKind.FACTORY
            ? new BoundingBox(-FactoryPlan.YARD_SIDE, shaft + 1, FactoryPlan.YARD_NORTH, FactoryPlan.YARD_SIDE, shaft + 12, FactoryPlan.YARD_SOUTH)
            : new BoundingBox(-24, 1, -24, 24, 18, 24);
    }

    public void build(BaseBuilder b, BaseKind kind, int shaft) {
        if (this.redrawn(kind) && kind == BaseKind.FACTORY) {
            FactoryPlan.build(b, this, shaft);
        } else if (this.redrawn(kind)) {
            OutpostPlan.build(b, this);
        } else {
            AcheronBases.build(b, kind, shaft);
        }
    }
}
