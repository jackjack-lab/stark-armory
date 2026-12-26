package com.starksolution.acheron.base;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.StairsShape;

/** How a building is closed at the top. Every one of them keeps the rain out of the whole footprint. */
public enum RoofPattern {
    /** Flat, with a parapet, a strip of glass and machines. */
    PARAPET,
    /** Two slopes that meet in a beam, glass in the gables. */
    GABLE,
    /** Steps on all four sides, up to a lantern. */
    STEPPED,
    /** A curve with ribs and light along the top. */
    BARREL;

    /** Over the walls, from y up; open: no ceiling under it, so that the shape shows from inside. */
    public void cover(BaseBuilder b, BasePalette p, int x0, int z0, int x1, int z1, int y, boolean open) {
        if (!open && this != PARAPET) {
            b.box(x0, y, z0, x1, y, z1, p.dark());
            // Lamps in the ceiling, for the room below and for the loft above.
            for (int x = x0 + 2; x < x1; x += 4) {
                for (int z = z0 + 2; z < z1; z += 4) {
                    b.set(x, y, z, p.lamp());
                }
            }

            y++;
        }

        switch (this) {
            case PARAPET -> parapet(b, p, x0, z0, x1, z1, y);
            case GABLE -> gable(b, p, x0, z0, x1, z1, y);
            case STEPPED -> stepped(b, p, x0, z0, x1, z1, y);
            case BARREL -> barrel(b, p, x0, z0, x1, z1, y);
        }

        b.weather(p, x0 - 1, z0 - 1, x1 + 1, z1 + 1, y, y + 9);
    }

    private static void parapet(BaseBuilder b, BasePalette p, int x0, int z0, int x1, int z1, int y) {
        boolean along = x1 - x0 >= z1 - z0;
        int middle = along ? (z0 + z1) / 2 : (x0 + x1) / 2;
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                int edge = Math.min(Math.min(x - x0, x1 - x), Math.min(z - z0, z1 - z));
                int run = along ? x - x0 : z - z0;
                boolean light = (along ? z : x) == middle && edge > 1 && run % 4 != 0;
                b.set(x, y, z, light ? p.glass() : edge == 0 ? p.trim() : p.dark());
                if (edge == 0) {
                    boolean corner = (x == x0 || x == x1) && (z == z0 || z == z1);
                    b.set(x, y + 1, z, corner ? p.beam(Direction.Axis.Y) : p.field());
                    b.set(x, y + 2, z, corner ? p.lamp() : (x + z & 1) == 0 ? p.slab(SlabType.BOTTOM) : air());
                }
            }
        }

        // Machines on the two halves, where there is room beside the glass.
        for (int side = 0; side < 2; side++) {
            int x = along ? side == 0 ? x0 + 2 : x1 - 3 : side == 0 ? x0 + 1 : x1 - 2;
            int z = along ? side == 0 ? z0 + 1 : z1 - 2 : side == 0 ? z0 + 2 : z1 - 3;
            if (x1 - x0 > 5 && z1 - z0 > 5) {
                b.box(x, y + 1, z, x + 1, y + 1, z + 1, p.dark());
                b.set(x, y + 2, z, p.grate());
                b.set(x + 1, y + 2, z + 1, p.pipe(Direction.Axis.Y));
                b.set(x + 1, y + 3, z + 1, p.slab(SlabType.BOTTOM));
            }
        }
    }

    private static BlockState air() {
        return net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
    }

    private static void gable(BaseBuilder b, BasePalette p, int x0, int z0, int x1, int z1, int y) {
        boolean along = x1 - x0 >= z1 - z0;
        int c0 = along ? z0 : x0;
        int c1 = along ? z1 : x1;
        int r0 = along ? x0 : z0;
        int r1 = along ? x1 : z1;
        Direction low = along ? Direction.SOUTH : Direction.EAST;
        for (int c = c0 - 1; c <= c1 + 1; c++) {
            int side = Math.min(c - c0, c1 - c);
            boolean ridge = c - c0 == c1 - c;
            boolean first = c - c0 < c1 - c;
            int up = y + side + 1;
            for (int r = r0 - 1; r <= r1 + 1; r++) {
                BlockState state = ridge ? p.beam(along ? Direction.Axis.X : Direction.Axis.Z) : p.roofStairs(first ? low : low.getOpposite());
                b.set(along ? r : c, up, along ? c : r, state);
                if (side == 0 && r >= r0 && r <= r1) {
                    b.set(along ? r : c, y, along ? c : r, p.trim());
                }

                if (side > 0 && (r == r0 || r == r1)) {
                    for (int h = y; h < up; h++) {
                        boolean light = side > 1 && h > y && h < up - 1;
                        b.set(along ? r : c, h, along ? c : r, light ? p.glass() : h == y ? p.trim() : p.field());
                    }
                }
            }
        }
    }

    private static void stepped(BaseBuilder b, BasePalette p, int x0, int z0, int x1, int z1, int y) {
        for (int x = x0 - 1; x <= x1 + 1; x++) {
            for (int z = z0 - 1; z <= z1 + 1; z++) {
                int dx = Math.min(x - x0, x1 - x) + 1;
                int dz = Math.min(z - z0, z1 - z) + 1;
                int inset = Math.min(dx, dz);
                Direction inX = x - x0 < x1 - x ? Direction.EAST : Direction.WEST;
                Direction inZ = z - z0 < z1 - z ? Direction.SOUTH : Direction.NORTH;
                BlockState state;
                if (inset % 2 == 1) {
                    state = p.roof();
                } else if (dx == dz) {
                    boolean right = inX.getClockWise() == inZ;
                    state = p.roofCorner(inX, right ? StairsShape.OUTER_RIGHT : StairsShape.OUTER_LEFT);
                } else {
                    state = p.roofStairs(dx < dz ? inX : inZ);
                }

                b.set(x, y + inset / 2, z, state);
            }
        }

        int peak = Math.min(x1 - x0, z1 - z0) / 2 + 1;
        int cx = (x0 + x1) / 2;
        int cz = (z0 + z1) / 2;
        b.set(cx, y + peak / 2, cz, p.lamp());
        b.set(cx, y + peak / 2 + 1, cz, p.beam(Direction.Axis.Y));
        b.set(cx, y + peak / 2 + 2, cz, net.minecraft.world.level.block.Blocks.LIGHTNING_ROD.defaultBlockState());
    }

    private static void barrel(BaseBuilder b, BasePalette p, int x0, int z0, int x1, int z1, int y) {
        boolean along = x1 - x0 >= z1 - z0;
        int c0 = along ? z0 : x0;
        int c1 = along ? z1 : x1;
        int r0 = along ? x0 : z0;
        int r1 = along ? x1 : z1;
        double middle = (c0 + c1) / 2.0;
        double half = (c1 - c0) / 2.0 + 0.5;
        int rise = Math.min(5, (c1 - c0) / 2);
        for (int c = c0; c <= c1; c++) {
            int up = arch(c, middle, half, rise);
            int outer = c == c0 || c == c1 ? 0 : arch(c < middle ? c - 1 : c + 1, middle, half, rise) + 1;
            for (int r = r0; r <= r1; r++) {
                int run = (r - r0) % 4;
                boolean end = r == r0 || r == r1;
                for (int h = end ? 0 : Math.min(outer, up); h <= up; h++) {
                    BlockState state = run == 0 || end && h == up ? p.trim() : Math.abs(c - middle) < 1.1 && !end ? p.glass() : p.roof();
                    if (end && h < up) {
                        state = h == 0 ? p.trim() : h < up - 1 && Math.abs(c - middle) < half - 3.0 ? p.glass() : p.field();
                    }

                    b.set(along ? r : c, y + h, along ? c : r, state);
                }
            }
        }
    }

    private static int arch(int c, double middle, double half, int rise) {
        double u = (c - middle) / half;
        return (int)Math.round(rise * Math.sqrt(Math.max(0.0, 1.0 - u * u)));
    }
}
