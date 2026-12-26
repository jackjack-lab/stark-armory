package com.starksolution.acheron.base;

import com.starksolution.acheron.AcheronKind;
import com.starksolution.block.AcheronValveBlock;
import com.starksolution.registry.ModBlocks;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The plans of the three bases. The center is (0, 0, 0) at floor level; north is where the console stands. */
public final class AcheronBases {
    /** Where the ladder shaft of the factory comes down, south of its center. */
    public static final int SHAFT = 24;

    private AcheronBases() {
    }

    /** shaft: blocks from the factory floor to the surface. */
    public static void build(BaseBuilder b, BaseKind kind, int shaft) {
        switch (kind) {
            case OUTPOST -> outpost(b);
            case FACTORY -> factory(b, shaft);
            case PLATFORM -> platform(b);
        }
    }

    private static BlockState plate() {
        return ModBlocks.ACHERON_PLATING.get().defaultBlockState();
    }

    private static BlockState lamp() {
        return ModBlocks.ACHERON_LAMP.get().defaultBlockState();
    }

    private static BlockState tiles() {
        return Blocks.DEEPSLATE_TILES.defaultBlockState();
    }

    private static BlockState copper() {
        return Blocks.WAXED_OXIDIZED_CUT_COPPER.defaultBlockState();
    }

    private static BlockState glass() {
        return Blocks.TINTED_GLASS.defaultBlockState();
    }

    private static BlockState air() {
        return Blocks.AIR.defaultBlockState();
    }

    private static void outpost(BaseBuilder b) {
        b.box(-12, 1, -12, 12, 12, 12, air());
        for (int x = -12; x <= 12; x++) {
            for (int z = -12; z <= 12; z++) {
                boolean path = Math.abs(x) <= 1 || Math.abs(z + 1) <= 1 && Math.abs(x) > 5;
                b.set(x, 0, z, path ? copper() : tiles());
                b.footing(x, -1, z, 7, tiles());
                if (Math.max(Math.abs(x), Math.abs(z)) == 12) {
                    boolean gate = Math.abs(x) <= 1;
                    b.box(x, gate ? 4 : 1, z, x, 4, z, (x + z) % 6 == 0 ? copper() : plate());
                    if ((x + z) % 2 == 0) {
                        b.set(x, 5, z, plate());
                    }
                }
            }
        }

        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                int x = sx * 10;
                int z = sz * 10;
                b.box(x - 1, 1, z - 1, x + 1, 7, z + 1, plate());
                b.box(x, 3, z - 1, x, 5, z + 1, lamp());
                b.box(x - 2, 8, z - 2, x + 2, 8, z + 2, copper());
                b.set(x + 2 * sx, 9, z + 2 * sz, lamp());
                b.guard(x, 9, z, sx == sz ? AcheronKind.TURRET : AcheronKind.SNIPER);
            }
        }

        b.room(-5, 0, -8, 5, 5, 1, plate());
        b.box(-4, 0, -7, 4, 0, 0, tiles());
        b.box(-1, 1, 1, 1, 3, 1, air());
        for (int side = -1; side <= 1; side += 2) {
            b.box(side * 5, 2, -6, side * 5, 3, -1, glass());
            b.set(side * 3, 5, -4, lamp());
            b.set(side * 2, 4, 1, lamp());
            b.chest(side * 4, 1, -7, Direction.SOUTH);
        }

        b.box(-2, 1, -7, 2, 1, -7, copper());
        b.console(0, 1, -6, 8);
        for (int y = 6; y <= 15; y++) {
            b.set(0, y, -5, y > 12 ? Blocks.LIGHTNING_ROD.defaultBlockState() : y % 4 == 1 ? lamp() : copper());
        }

        b.box(-2, 11, -5, 2, 11, -5, copper());
        b.guard(-3, 1, 5, AcheronKind.SHIELD);
        b.guard(3, 1, 5, AcheronKind.SHIELD);
        b.guard(0, 1, 4, AcheronKind.CAPTAIN);
        b.guard(-8, 1, 5, AcheronKind.HOUND);
        b.guard(8, 1, 5, AcheronKind.HOUND);
        // Around the bunker, one behind the other.
        b.guard(-8, 1, -2, AcheronKind.SOLDIER, new int[][]{{-7, 1, -10}, {7, 1, -10}, {7, 1, 7}, {-7, 1, 7}});
        b.guard(8, 1, -2, AcheronKind.SOLDIER, new int[][]{{7, 1, 7}, {-7, 1, 7}, {-7, 1, -10}, {7, 1, -10}});
        b.guard(0, 1, -3, AcheronKind.TECHNICIAN);
        b.guard(-6, 9, 4, AcheronKind.SCOUT);
        b.guard(6, 9, 4, AcheronKind.SCOUT);
    }

    private static void factory(BaseBuilder b, int shaft) {
        b.room(-18, -1, -18, 18, 13, 18, plate());
        b.box(-17, 0, -17, 17, 0, 17, tiles());
        // Metal runs under glass from the vats to the middle.
        b.box(-18, -2, -18, 18, -2, 18, plate());
        for (int i = 3; i <= 9; i++) {
            for (int sx = -1; sx <= 1; sx += 2) {
                for (int sz = -1; sz <= 1; sz += 2) {
                    b.set(sx * i, -1, sz * i, Blocks.LAVA.defaultBlockState());
                    b.set(sx * i, 0, sz * i, Blocks.ORANGE_STAINED_GLASS.defaultBlockState());
                }
            }
        }

        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                int x = sx * 13;
                int z = sz * 13;
                b.box(x - 2, 0, z - 2, x + 2, 0, z + 2, plate());
                for (int y = 1; y <= 5; y++) {
                    b.disc(x, y, z, 2.9, y == 3 ? copper() : plate());
                }

                b.disc(x, 5, z, 1.5, Blocks.LAVA.defaultBlockState());
                b.box(x, 9, z, x, 12, z, copper());
                b.set(x, 8, z, Blocks.IRON_BLOCK.defaultBlockState());
            }
        }

        // Four pillars, each with its valve toward the middle.
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int x = side.getStepX() * 11;
            int z = side.getStepZ() * 11;
            b.box(x - (z == 0 ? 0 : 1), 1, z - (x == 0 ? 0 : 1), x + (z == 0 ? 0 : 1), 12, z + (x == 0 ? 0 : 1), plate());
            b.set(x, 2, z, ModBlocks.ACHERON_VALVE.get().defaultBlockState().setValue(AcheronValveBlock.FACING, side.getOpposite()));
            b.set(x, 4, z, lamp());
            b.set(x, 9, z, lamp());
        }

        for (int i = -16; i <= 16; i += 4) {
            b.box(i, 12, -17, i, 12, 17, copper());
            b.set(i, 13, -8, lamp());
            b.set(i, 13, 8, lamp());
        }

        b.box(-3, 1, -17, 3, 1, -14, tiles());
        b.box(-3, 1, -13, 3, 1, -13, Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState());
        b.console(0, 2, -15, 15);
        b.chest(-3, 2, -16, Direction.SOUTH);
        b.chest(3, 2, -16, Direction.SOUTH);
        b.chest(-16, 1, 0, Direction.EAST);

        // The way in: a corridor, then a ladder up to a hut.
        b.room(-2, -1, 17, 2, 5, SHAFT + 2, plate());
        b.box(-1, 0, 18, 1, 0, SHAFT + 1, copper());
        b.box(-1, 1, 17, 1, 4, 18, air());
        b.set(0, 5, 20, lamp());
        for (int y = 5; y <= shaft; y++) {
            b.room(-2, y - 1, SHAFT - 2, 2, y + 1, SHAFT + 2, y % 8 == 0 ? lamp() : plate());
        }

        b.box(-1, 1, SHAFT - 1, 1, shaft, SHAFT + 1, air());
        b.room(-3, shaft, SHAFT - 3, 3, shaft + 5, SHAFT + 3, plate());
        b.box(-1, shaft, SHAFT - 1, 1, shaft, SHAFT + 1, air());
        b.box(0, shaft + 1, SHAFT + 3, 0, shaft + 2, SHAFT + 3, air());
        b.set(0, shaft + 5, SHAFT, lamp());
        for (int x = -3; x <= 3; x++) {
            for (int z = SHAFT - 3; z <= SHAFT + 3; z++) {
                b.footing(x, shaft - 1, z, 5, tiles());
            }
        }

        b.box(-1, 1, SHAFT - 1, 1, shaft, SHAFT + 1, air());
        for (int y = 1; y <= shaft; y++) {
            b.set(0, y, SHAFT + 2, plate());
            b.set(0, y, SHAFT + 1, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH));
        }

        b.guard(-6, 1, 4, AcheronKind.SOLDIER, new int[][]{{-7, 1, 7}, {-7, 1, -7}, {7, 1, -7}, {7, 1, 7}});
        b.guard(6, 1, 4, AcheronKind.SOLDIER, new int[][]{{7, 1, -7}, {7, 1, 7}, {-7, 1, 7}, {-7, 1, -7}});
        b.guard(-5, 1, -6, AcheronKind.MORTAR);
        b.guard(5, 1, -6, AcheronKind.MORTAR);
        b.guard(-2, 1, 14, AcheronKind.SHIELD);
        b.guard(2, 1, 14, AcheronKind.SHIELD);
        b.guard(0, 1, -8, AcheronKind.CAPTAIN);
        b.guard(0, 1, 0, AcheronKind.JAMMER);
        b.guard(-8, 1, 0, AcheronKind.TECHNICIAN);
        b.guard(8, 1, 0, AcheronKind.TECHNICIAN);
        b.guard(-5, 1, -15, AcheronKind.TURRET);
        b.guard(5, 1, -15, AcheronKind.TURRET);
        b.guard(0, 8, 5, AcheronKind.SCOUT);
        b.guard(0, 8, -5, AcheronKind.SCOUT);
    }

    private static void platform(BaseBuilder b) {
        for (int y = 1; y <= 6; y++) {
            b.disc(0, -y, 0, 20.5 - y * y * 0.45, y == 2 ? copper() : plate());
        }

        for (int x = -21; x <= 21; x++) {
            for (int z = -21; z <= 21; z++) {
                double r = Math.sqrt(x * x + z * z);
                if (r <= 21.4) {
                    boolean mark = r > 11.5 && r < 12.6 || r < 9.0 && (Math.abs(x) <= 1 && Math.abs(z) > 3 || Math.abs(z) <= 1 && Math.abs(x) > 3);
                    b.set(x, 0, z, r > 20.4 ? plate() : mark ? copper() : tiles());
                    if (r > 20.4 && Math.floorMod(x * 3 + z, 7) == 0) {
                        b.set(x, 1, z, lamp());
                    }
                }
            }
        }

        // Four engines that keep it up.
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                for (int y = 1; y <= 7; y++) {
                    b.disc(sx * 14, -y, sz * 14, y == 7 ? 2.0 : 3.0, y == 7 ? lamp() : y == 4 ? copper() : plate());
                }
            }
        }

        b.room(-9, 0, -18, 9, 7, -10, plate());
        b.box(-8, 0, -17, 8, 0, -11, tiles());
        b.box(-6, 1, -10, 6, 5, -10, air());
        b.box(-7, 7, -16, 7, 7, -12, glass());
        b.box(-7, 7, -14, 7, 7, -14, plate());
        for (int side = -1; side <= 1; side += 2) {
            b.box(side * 9, 3, -16, side * 9, 4, -12, glass());
            b.set(side * 7, 6, -10, lamp());
            b.box(side * 8, 5, -17, side * 8, 5, -11, copper());
            b.chest(side * 7, 1, -16, Direction.SOUTH);
        }

        b.chest(0, 1, -16, Direction.SOUTH);
        b.box(-2, 1, -14, 2, 1, -14, copper());
        b.console(0, 1, -13, 13);
        b.box(12, 1, -9, 14, 11, -7, plate());
        b.box(11, 12, -10, 15, 12, -6, copper());
        b.box(11, 13, -10, 15, 14, -6, glass());
        b.box(12, 13, -9, 14, 14, -7, air());
        b.box(11, 15, -10, 15, 15, -6, copper());
        b.set(13, 16, -8, lamp());
        b.guard(-16, 1, 6, AcheronKind.TURRET);
        b.guard(16, 1, 6, AcheronKind.TURRET);
        b.guard(0, 1, 18, AcheronKind.TURRET);
        b.guard(-5, 1, -5, AcheronKind.RAIDER);
        b.guard(5, 1, -5, AcheronKind.RAIDER);
        b.guard(0, 1, 8, AcheronKind.RAIDER);
        b.guard(0, 1, -7, AcheronKind.CAPTAIN);
        b.guard(-13, 1, -10, AcheronKind.SNIPER);
        b.guard(0, 1, 13, AcheronKind.JAMMER);
        b.guard(-9, 1, 9, AcheronKind.SOLDIER, new int[][]{{-11, 1, 10}, {-15, 1, -2}, {-10, 1, -7}, {-3, 1, 3}});
        b.guard(9, 1, 9, AcheronKind.SOLDIER, new int[][]{{11, 1, 10}, {15, 1, 0}, {10, 1, -7}, {3, 1, 3}});
        b.guard(-4, 1, -12, AcheronKind.TECHNICIAN);
        b.guard(-12, 8, 0, AcheronKind.SCOUT);
        b.guard(12, 8, 4, AcheronKind.SCOUT);
        b.guard(0, 9, 12, AcheronKind.SCOUT);
    }
}
