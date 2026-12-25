package com.starkarmory.acheron.base;

import net.minecraft.nbt.CompoundTag;

/**
 * Which drawing a base follows. It is saved with the base: one that was half built by an older version of the mod
 * is finished with the drawing it was begun with.
 */
public record BasePlan(int version, long seed, BaseLook look) {
    public static final BasePlan OLD = new BasePlan(1, 0L, BaseLook.PLAIN);
    private static final int NEWEST = 2;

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
        return this.version >= 2 && kind == BaseKind.OUTPOST;
    }

    public int radius(BaseKind kind) {
        return this.redrawn(kind) ? OutpostPlan.RADIUS : kind.radius();
    }

    public int low(BaseKind kind) {
        return this.redrawn(kind) ? OutpostPlan.LOW : kind.low();
    }

    public int high(BaseKind kind) {
        return this.redrawn(kind) ? OutpostPlan.HIGH : kind.high();
    }

    public void build(BaseBuilder b, BaseKind kind, int shaft) {
        if (this.redrawn(kind)) {
            OutpostPlan.build(b, this);
        } else {
            AcheronBases.build(b, kind, shaft);
        }
    }
}
