package com.starksolution.acheron.base;

import com.starksolution.acheron.AcheronKind;
import com.starksolution.block.AcheronMembraneBlock;
import com.starksolution.registry.ModBlocks;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * The station on the bottom of the sea. Center (0, 0, 0) on the floor of the hall, under a glass dome; south the dock with its
 * membranes, west two halls that the sea has taken, east four dry rooms, north the vault.
 */
final class StationPlan {
    static final int RADIUS = 39;
    static final int LOW = -11;
    static final int HIGH = 18;
    static final int NORTH = -21;
    static final int SOUTH = 43;
    /** Blocks of water it needs over its floor. */
    static final int DEEP = 22;
    private static final int HALL = 13;
    private static final int DECK = 7;
    private final BaseBuilder b;
    private final BasePalette p;
    private final WallPattern hall;
    private final WallPattern wings;
    private final List<Rooms> quarters;

    private StationPlan(BaseBuilder b, BasePlan plan) {
        this.b = b;
        this.p = BasePalette.of(plan.look());
        RandomSource random = RandomSource.create(plan.seed());
        WallPattern[] walls = WallPattern.values();
        int wall = random.nextInt(walls.length);
        this.hall = walls[wall];
        this.wings = walls[(wall + 1 + random.nextInt(walls.length - 1)) % walls.length];
        this.quarters = Rooms.pick(random, 4);
        b.vary(plan.seed(), random.nextBoolean());
        b.dress(this.p);
    }

    static void build(BaseBuilder b, BasePlan plan) {
        StationPlan station = new StationPlan(b, plan);
        station.hall();
        station.dome();
        station.gate();
        station.flooded();
        station.quarters();
        station.vault();
        station.tubes();
        station.outside();
        station.troops();
    }

    private static BlockState air() {
        return Blocks.AIR.defaultBlockState();
    }

    private static BlockState water() {
        return Blocks.WATER.defaultBlockState();
    }

    private static BlockState membrane(Direction.Axis axis) {
        return ModBlocks.ACHERON_MEMBRANE.get().defaultBlockState().setValue(AcheronMembraneBlock.AXIS, axis);
    }

    /** A watertight box on legs: patterned walls outside, beams and lamps under its ceiling. */
    private void shell(int x0, int z0, int x1, int z1, int top, WallPattern pattern) {
        this.b.box(x0, -2, z0, x1, -1, z1, this.p.footing());
        this.b.room(x0, 0, z0, x1, top, z1, this.p.dark());
        this.b.box(x0 + 1, 0, z0 + 1, x1 - 1, 0, z1 - 1, this.p.floor());
        for (int x = x0 + 1; x < x1; x++) {
            for (int z = z0 + 1; z < z1; z++) {
                if ((x - x0) % 4 == 0) {
                    this.b.set(x, top, z, (z - z0) % 4 == 2 ? this.p.lamp() : this.p.beam(Direction.Axis.Z));
                }

                if ((x - x0) % 6 == 3 && (z - z0) % 6 == 3) {
                    this.b.set(x, 0, z, this.p.lamp());
                } else if ((x - x0) % 6 == 0 || (z - z0) % 6 == 0) {
                    this.b.set(x, 0, z, this.p.plinth());
                }
            }
        }

        this.b.sea(true);
        pattern.raise(this.b, this.p, x0, z0, x1, z0, 1, top - 1, Direction.NORTH, true, true);
        pattern.raise(this.b, this.p, x0, z1, x1, z1, 1, top - 1, Direction.SOUTH, true, true);
        pattern.raise(this.b, this.p, x0, z0, x0, z1, 1, top - 1, Direction.WEST, true, true);
        pattern.raise(this.b, this.p, x1, z0, x1, z1, 1, top - 1, Direction.EAST, true, true);
        this.b.sea(false);
        for (int x = x0; x <= x1; x += Math.max(1, (x1 - x0) / 4)) {
            for (int z = z0; z <= z1; z += Math.max(1, (z1 - z0) / 4)) {
                this.b.footing(x, -3, z, 8, this.p.beam(Direction.Axis.Y));
            }
        }

        // A lighter edge around the flat roof.
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                int edge = Math.min(Math.min(x - x0, x1 - x), Math.min(z - z0, z1 - z));
                if (edge == 0) {
                    this.b.set(x, top, z, this.p.trim());
                    this.b.set(x, top + 1, z, (x + z) % 5 == 0 ? this.p.lamp() : this.p.slab(SlabType.BOTTOM));
                }
            }
        }
    }

    private void hall() {
        this.shell(-HALL, -HALL, HALL, HALL, DECK, this.hall);
        for (int x = -HALL + 1; x < HALL; x++) {
            for (int z = -HALL + 1; z < HALL; z++) {
                double r = Math.sqrt(x * x + z * z);
                boolean light = Math.abs(x) % 6 == 0 && Math.abs(z) % 6 == 0 && r > 3.0;
                this.b.set(x, 0, z, light ? this.p.lamp() : r > 9.0 && r < 10.2 || r < 1.5 ? this.p.trim() : r < 9.0 && (x == 0 || z == 0) ? this.p.dark() : this.p.floor());
            }
        }

        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                this.b.box(sx * 9, 1, sz * 9, sx * 9, DECK - 1, sz * 9, this.p.beam(Direction.Axis.Y));
                this.b.set(sx * 9, 4, sz * 9, this.p.lamp());
                this.b.box(sx * 12, 1, sz * 12, sx * 12, 1 + this.b.pick(sx, 1, sz, 2), sz * 12, this.p.crate());
            }
        }

        for (int x = -3; x <= 3; x++) {
            this.b.set(x, 1, -11, this.p.dark());
            this.b.set(x, 2, -11, this.b.screen(Direction.SOUTH));
            this.b.set(x, 3, -11, x == 0 ? this.p.lamp() : this.b.screen(Direction.SOUTH));
        }

        this.b.console(0, 1, -10, 10);
        this.b.chest(-6, 1, -12, Direction.SOUTH, BaseKind.STATION.loot());
        this.b.mark("HALL", 0, 1, 4);
    }

    /** Glass between ribs, over the hole in the ceiling of the hall. */
    private void dome() {
        for (int x = -HALL + 1; x < HALL; x++) {
            for (int z = -HALL + 1; z < HALL; z++) {
                double r2 = x * x + z * z;
                for (int h = 0; h <= 9; h++) {
                    boolean in = r2 / (11.0 * 11.0) + h * h / (7.0 * 7.0) < 1.0;
                    boolean out = r2 / (12.4 * 12.4) + h * h / (8.4 * 8.4) < 1.0;
                    if (in) {
                        this.b.set(x, DECK + h, z, air());
                    } else if (h > 0 && out) {
                        boolean rib = x == 0 || z == 0 || Math.abs(x) == Math.abs(z);
                        this.b.set(x, DECK + h, z, h == 1 ? this.p.trim() : rib ? this.p.dark() : h == 4 ? this.p.trim() : this.p.glass());
                    }
                }
            }
        }

        this.b.set(0, DECK + 6, 0, this.p.lamp());
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                this.b.set(sx * 7, DECK + 1, sz * 7, this.p.lamp());
            }
        }
    }

    /** One comes in through two membranes; in the middle a pool for the submersibles. */
    private void gate() {
        this.shell(-8, 20, 8, 34, 6, this.wings);
        this.b.box(-3, -1, 24, 3, 0, 29, this.p.trim());
        this.b.box(-2, -1, 25, 2, 0, 28, water());
        this.b.box(-2, -2, 25, 2, -2, 28, this.p.dark());
        this.b.set(0, -2, 26, this.p.lamp());
        for (int side = -1; side <= 1; side += 2) {
            this.b.box(side * 4, 1, 26, side * 4, 4, 26, this.p.beam(Direction.Axis.Y));
            this.b.box(side * 7, 1, 28, side * 7, 1 + this.b.pick(side, 1, 28, 3), 31, this.p.crate());
            this.b.box(side * 7, 1, 21, side * 7, 4, 22, this.p.pipe(Direction.Axis.Y));
        }

        this.b.box(-4, 5, 26, 4, 5, 26, this.p.beam(Direction.Axis.X));
        this.b.box(0, 2, 26, 0, 4, 26, this.p.cable(Direction.Axis.Y));
        this.b.set(0, 1, 26, this.p.grate());
        this.b.chest(7, 1, 25, Direction.WEST, Rooms.STORAGE.loot());
        this.b.sea(true);
        this.b.box(-3, 1, 35, 3, 5, 36, air());
        this.b.sea(false);
        this.b.box(-2, 1, 34, 2, 4, 34, this.p.beam(Direction.Axis.Y));
        this.b.box(-1, 1, 34, 1, 3, 34, membrane(Direction.Axis.X));
        this.b.box(-3, 1, 32, 3, 5, 32, this.p.dark());
        this.b.box(-7, 1, 32, -4, 5, 32, this.p.glass());
        this.b.box(4, 1, 32, 7, 5, 32, this.p.glass());
        this.b.box(-1, 1, 32, 1, 3, 32, membrane(Direction.Axis.X));
        this.b.mark("GATE", 5, 1, 30);
    }

    /** Something broke the outer wall: the pumps went first, then the laboratory. */
    private void flooded() {
        this.shell(-37, -10, -20, 10, 7, this.wings);
        this.b.box(-36, 1, -9, -21, 6, 9, water());
        this.b.sea(true);
        this.b.box(-29, 1, -9, -29, 6, 9, this.p.field());
        this.b.box(-29, 1, 3, -29, 3, 5, water());
        Rooms.LABORATORY.furnish(this.b, this.p, -28, -9, -21, 9, 1);
        for (int x = -27; x < -21; x += 3) {
            this.b.box(x, 5, 0, x, 6, 0, this.p.cable(Direction.Axis.Y));
        }

        for (int z = -7; z <= 7; z += 7) {
            this.b.box(-34, 1, z, -33, 3, z + 1, this.p.dark());
            this.b.box(-34, 4, z, -34, 6, z, this.p.pipe(Direction.Axis.Y));
            this.b.set(-33, 4, z + 1, this.p.lamp());
        }

        this.b.box(-36, 5, -9, -36, 5, 9, this.p.pipe(Direction.Axis.Z));
        this.b.chest(-30, 1, -8, Direction.WEST, BaseKind.STATION.loot());
        for (int x = -40; x <= -35; x++) {
            for (int y = 1; y <= 6; y++) {
                for (int z = -7; z <= 0; z++) {
                    double far = Math.sqrt((x + 37) * (x + 37) + (y - 3) * (y - 3) + (z + 4) * (z + 4));
                    if (far < 2.4 + 0.3 * this.b.pick(x, y, z, 3)) {
                        this.b.set(x, y, z, air());
                    }
                }
            }
        }

        for (int i = 0; i < 26; i++) {
            int x = -36 + this.b.pick(i, 40, 1, 15);
            int z = -8 + this.b.pick(i, 41, 2, 17);
            if (this.b.wet(x, 1, z)) {
                this.b.set(x, 1, z, (i % 5 == 0 ? Blocks.SEA_PICKLE : Blocks.SEAGRASS).defaultBlockState());
            }
        }

        this.b.sea(false);
        this.b.mark("PUMPS", -31, 1, 4);
    }

    /** Two rooms on each side of a corridor. */
    private void quarters() {
        this.shell(20, -10, 37, 10, 5, this.wings);
        for (int side = -1; side <= 1; side += 2) {
            this.b.box(21, 1, side * 2, 36, 4, side * 2, this.p.field());
            this.b.box(29, 1, Math.min(side * 3, side * 9), 29, 4, Math.max(side * 3, side * 9), this.p.field());
            for (int i = 0; i < 2; i++) {
                int x0 = i == 0 ? 21 : 30;
                int x1 = i == 0 ? 28 : 36;
                int door = x0 + 4;
                this.quarters.get(i + side + 1).furnish(this.b, this.p, x0, Math.min(side * 3, side * 9), x1, Math.max(side * 3, side * 9), 1, new int[]{door, side * 3}, new int[]{door + 1, side * 3});
                this.b.box(door, 1, side * 2, door + 1, 2, side * 2, air());
                this.b.set(door, 3, side * 2, this.p.lamp());
            }
        }

        for (int x = 23; x <= 35; x += 4) {
            this.b.set(x, 5, 0, this.p.lamp());
        }
    }

    private void vault() {
        this.b.box(-9, -2, -19, 9, -1, -14, this.p.footing());
        this.b.vault(-9, 0, -19, 9, 5, -13);
        this.b.vaultDoor(5, 1, -13, 6, 3, -13, Direction.Axis.X);
        for (int x : new int[]{-6, 0, 6}) {
            this.b.set(x, 4, -16, this.p.lamp());
        }

        for (int x : new int[]{-7, -4, -1, 2}) {
            this.b.chest(x, 1, -18, Direction.SOUTH, BaseBuilder.VAULT_LOOT);
        }

        this.b.box(-8, 1, -14, -7, 2, -14, this.p.crate());
        this.b.sea(true);
        for (int x = -10; x <= 10; x += 4) {
            this.b.box(x, 0, -20, x, 5, -20, this.p.beam(Direction.Axis.Y));
            this.b.set(x, 3, -20, this.p.lamp());
        }

        this.b.box(-9, 6, -19, 9, 6, -14, this.p.dark());
        this.b.sea(false);
        this.b.mark("VAULT", 5, 1, -15);
    }

    /** Three wide inside, a rib every three blocks, portholes between them. */
    private void tube(int x0, int z0, int x1, int z1, Direction.Axis along) {
        this.b.room(x0, 0, z0, x1, 5, z1, this.p.dark());
        this.b.box(x0, -1, z0, x1, -1, z1, this.p.footing());
        boolean x = along == Direction.Axis.X;
        for (int i = x ? x0 : z0; i <= (x ? x1 : z1); i++) {
            for (int side = -2; side <= 2; side++) {
                int px = x ? i : side;
                int pz = x ? side : i;
                boolean rib = Math.floorMod(i, 3) == 2;
                this.b.set(px, 0, pz, side == 0 && rib ? this.p.lamp() : this.p.grate());
                this.b.box(px, 1, pz, px, 4, pz, air());
                if (Math.abs(side) == 2) {
                    int wx = x ? i : side + Integer.signum(side);
                    int wz = x ? side + Integer.signum(side) : i;
                    this.b.box(wx, 1, wz, wx, 4, wz, rib ? this.p.beam(Direction.Axis.Y) : this.p.field());
                    if (!rib) {
                        this.b.box(wx, 2, wz, wx, 3, wz, this.p.glass());
                    }
                } else if (side == 0) {
                    this.b.set(px, 5, pz, rib ? this.p.lamp() : this.p.glass());
                }
            }
        }
    }

    private void tubes() {
        this.tube(-19, -3, -14, 3, Direction.Axis.X);
        this.tube(14, -3, 19, 3, Direction.Axis.X);
        this.tube(-3, 14, 3, 19, Direction.Axis.Z);
        for (int side = -1; side <= 1; side += 2) {
            this.b.box(side * HALL, 1, -1, side * HALL, 3, 1, FactoryPlan.door(Direction.Axis.Z));
            this.b.set(side * (HALL - 1), 5, 0, this.p.lamp());
        }

        this.b.box(-1, 1, HALL, 1, 3, HALL, FactoryPlan.door(Direction.Axis.X));
        this.b.box(-1, 1, 20, 1, 3, 20, air());
        this.b.box(20, 1, -1, 20, 3, 1, air());
        // The sea stands behind this one: a second membrane, should the first one break.
        this.b.box(-20, 1, -1, -20, 3, 1, membrane(Direction.Axis.Z));
        this.b.box(-17, 1, -2, -17, 4, 2, this.p.dark());
        this.b.box(-17, 1, -1, -17, 3, 1, membrane(Direction.Axis.Z));
        this.b.box(-28, 1, -1, -21, 3, 1, water());
    }

    /** A paved way to the gate between lit posts, and lights on the bottom of the sea. */
    private void outside() {
        this.b.sea(true);
        for (int z = 35; z <= 42; z++) {
            for (int x = -3; x <= 3; x++) {
                this.b.set(x, 0, z, Math.abs(x) == 3 ? this.p.plinth() : z % 4 == 2 && x == 0 ? this.p.lamp() : this.p.floor());
                this.b.footing(x, -1, z, 8, this.p.footing());
                this.b.box(x, 1, z, x, 4, z, air());
            }

            if (z % 3 == 1) {
                for (int side = -1; side <= 1; side += 2) {
                    this.b.box(side * 3, 1, z, side * 3, 2, z, this.p.post());
                    this.b.set(side * 3, 3, z, this.p.lamp());
                }
            }
        }

        for (int[] at : new int[][]{{-17, 17}, {17, 17}, {-17, -16}, {17, -16}, {-15, 36}, {15, 36}}) {
            this.b.footing(at[0], 0, at[1], 9, this.p.footing());
            this.b.box(at[0], 1, at[1], at[0], 4, at[1], this.p.beam(Direction.Axis.Y));
            this.b.set(at[0], 5, at[1], this.p.lamp());
            this.b.set(at[0], 6, at[1], this.p.slab(SlabType.BOTTOM));
        }

        this.b.sea(false);
        this.b.mark("OUTSIDE", 0, 1, 38);
    }

    private void troops() {
        this.b.guard(-5, 1, 5, AcheronKind.SOLDIER, new int[][]{{-7, 1, 7}, {-7, 1, -6}, {7, 1, -6}, {7, 1, 7}});
        this.b.guard(5, 1, 5, AcheronKind.SOLDIER, new int[][]{{7, 1, -6}, {7, 1, 7}, {-7, 1, 7}, {-7, 1, -6}});
        this.b.guard(0, 1, -7, AcheronKind.CAPTAIN);
        this.b.guard(-3, 1, 9, AcheronKind.SHIELD);
        this.b.guard(3, 1, 9, AcheronKind.SHIELD);
        this.b.guard(0, 1, 0, AcheronKind.JAMMER);
        this.b.guard(-10, 1, -7, AcheronKind.TURRET);
        this.b.guard(10, 1, -7, AcheronKind.TURRET);
        this.b.guard(0, 1, 17, AcheronKind.HOUND);
        this.b.guard(-5, 1, 27, AcheronKind.SOLDIER, new int[][]{{-5, 1, 30}, {-5, 1, 22}});
        this.b.guard(5, 1, 23, AcheronKind.TURRET);
        this.b.guard(24, 1, 0, AcheronKind.SOLDIER, new int[][]{{22, 1, 0}, {35, 1, 0}});
        this.b.guard(33, 1, 0, AcheronKind.TECHNICIAN);
        this.b.guard(-25, 1, 4, AcheronKind.TURRET);
        this.b.guard(-32, 1, 6, AcheronKind.TURRET);
        this.b.guard(4, 1, -3, AcheronKind.TECHNICIAN);
    }
}
