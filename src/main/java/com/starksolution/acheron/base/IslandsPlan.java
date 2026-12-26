package com.starksolution.acheron.base;

import com.starksolution.acheron.AcheronKind;
import com.starksolution.registry.ModBlocks;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * The second drawing of the platform: three islands that burn their way up in the sky. In the middle the command hall and the
 * control tower, around the deck where Flock and the Auditor fight; west the laboratory with its glass floor, east the dock of the drones.
 */
final class IslandsPlan {
    static final int RADIUS = 61;
    static final int LOW = -13;
    static final int HIGH = 31;
    static final int DEPTH = 24;
    private static final int LAB = -46;
    private static final int DOCK = 46;
    private static final double MAIN_RIM = 21.4;
    private static final double RIM = 13.4;
    /** The glass in the floor of the laboratory, and the hole under it. */
    private static final double PANE = 6.2;
    private static final int TOWER_X = 13;
    private static final int TOWER_Z = -9;
    /** Floor of the cabin: one turn of the ramp and one block more. */
    private static final int CABIN = 13;
    private static final int TURN = 24;
    private final BaseBuilder b;
    private final BasePalette p;
    private final WallPattern hall;
    private final WallPattern tower;
    private final WallPattern rooms;
    private final RoofPattern labRoof;
    private final RoofPattern dockRoof;

    private IslandsPlan(BaseBuilder b, BasePlan plan) {
        this.b = b;
        this.p = BasePalette.of(plan.look());
        RandomSource random = RandomSource.create(plan.seed());
        WallPattern[] walls = WallPattern.values();
        int wall = random.nextInt(walls.length);
        this.hall = walls[wall];
        this.rooms = walls[(wall + 1 + random.nextInt(walls.length - 1)) % walls.length];
        this.tower = walls[random.nextInt(walls.length)];
        RoofPattern[] roofs = RoofPattern.values();
        this.labRoof = roofs[random.nextInt(roofs.length)];
        this.dockRoof = roofs[random.nextInt(roofs.length)];
        b.vary(plan.seed(), random.nextBoolean());
        b.dress(this.p);
    }

    static void build(BaseBuilder b, BasePlan plan) {
        IslandsPlan islands = new IslandsPlan(b, plan);
        islands.main();
        islands.small(LAB, true);
        islands.small(DOCK, false);
        islands.bridge(-33, -21);
        islands.bridge(21, 33);
        islands.command();
        islands.tower();
        islands.laboratory();
        islands.dock();
        islands.troops();
    }

    private static BlockState air() {
        return Blocks.AIR.defaultBlockState();
    }

    /** Narrower and narrower below the deck, with a band of copper and dark ribs. */
    private void main() {
        for (int y = 1; y <= 8; y++) {
            double radius = 20.8 - y * y * 0.27;
            this.b.disc(0, -y, 0, radius, y == 2 ? this.p.trim() : y == 1 || y == 5 ? this.p.dark() : y > 5 ? this.p.footing() : this.p.field());
        }

        for (int i = -18; i <= 18; i++) {
            int y = -1 - (int)Math.sqrt((20.8 - Math.abs(i)) / 0.27);
            this.b.set(i, Math.max(y, -9), 0, this.p.beam(Direction.Axis.X));
            this.b.set(0, Math.max(y, -9), i, this.p.beam(Direction.Axis.Z));
        }

        this.b.disc(0, -9, 0, 2.3, this.p.dark());
        this.b.set(0, -10, 0, this.p.lamp());
        this.deck(0, MAIN_RIM, 21);
        for (int x = -12; x <= 12; x++) {
            for (int z = -12; z <= 12; z++) {
                double r = Math.sqrt(x * x + z * z);
                if (r > 11.5 && r < 12.6 || r < 9.0 && (Math.abs(x) <= 1 && Math.abs(z) > 3 || Math.abs(z) <= 1 && Math.abs(x) > 3)) {
                    this.b.set(x, 0, z, this.p.trim());
                }
            }
        }

        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                this.engine(sx * 14, sz * 14, 3.0, 8);
            }
        }

        this.b.mark("DECK", 0, 1, 6);
    }

    /** Tiles with a grid in them, lamps where its lines cross, a rail along the edge open where a bridge arrives. */
    private void deck(int cx, double rim, int reach) {
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                double r = Math.sqrt(x * x + z * z);
                if (r > rim) {
                    continue;
                }

                boolean edge = r > rim - 1.0;
                boolean line = Math.floorMod(x, 6) == 3 || Math.floorMod(z, 6) == 3;
                boolean light = Math.floorMod(x, 6) == 3 && Math.floorMod(z, 6) == 3;
                this.b.set(cx + x, 0, z, edge ? this.p.field() : light ? this.p.lamp() : line ? this.p.plinth() : this.p.floor());
                if (edge && !(Math.abs(z) <= 2 && (cx == 0 || (x > 0) == (cx < 0)))) {
                    this.b.set(cx + x, 1, z, Math.floorMod(x * 3 + z, 7) == 0 ? this.p.lamp() : (x + z & 1) == 0 ? this.p.slab(SlabType.BOTTOM) : this.p.post());
                }
            }
        }
    }

    /** A nacelle that hangs from the island, nine blocks of fire at its end. */
    private void engine(int x, int z, double radius, int deep) {
        for (int y = 1; y <= deep; y++) {
            boolean end = y == deep;
            this.b.disc(x, -y, z, end ? radius - 0.7 : radius, end ? this.p.dark() : y % 3 == 0 ? this.p.trim() : y == deep - 1 ? this.p.footing() : this.p.field());
        }

        for (Direction side : Direction.Plane.HORIZONTAL) {
            int out = (int)Math.ceil(radius);
            this.b.box(x + side.getStepX() * out, 1 - deep, z + side.getStepZ() * out, x + side.getStepX() * out, -2, z + side.getStepZ() * out, this.p.pipe(Direction.Axis.Y));
        }

        this.b.box(x - 1, -deep, z - 1, x + 1, -deep, z + 1, ModBlocks.ACHERON_ENGINE.get().defaultBlockState());
    }

    private void small(int cx, boolean open) {
        for (int y = 1; y <= 4; y++) {
            double radius = RIM - 0.4 - y * y * 0.3;
            for (int x = -13; x <= 13; x++) {
                for (int z = -13; z <= 13; z++) {
                    double r = Math.sqrt(x * x + z * z);
                    if (r <= radius && (!open || r > PANE)) {
                        this.b.set(cx + x, -y, z, y == 2 ? this.p.trim() : y == 1 ? this.p.dark() : y == 4 ? this.p.footing() : this.p.field());
                    }
                }
            }
        }

        this.deck(cx, RIM, 13);
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                this.engine(cx + sx * 8, sz * 8, 2.3, 7);
            }
        }
    }

    /** Five wide between two rails, on ribs. */
    private void bridge(int x0, int x1) {
        for (int x = x0; x <= x1; x++) {
            boolean rib = Math.floorMod(x, 4) == 3;
            for (int z = -2; z <= 2; z++) {
                boolean side = Math.abs(z) == 2;
                this.b.set(x, 0, z, side ? this.p.plinth() : z == 0 && rib ? this.p.lamp() : rib ? this.p.trim() : this.p.floor());
                this.b.set(x, -1, z, side ? this.p.stairs(z < 0 ? Direction.SOUTH : Direction.NORTH, Half.TOP) : rib ? this.p.beam(Direction.Axis.Z) : this.p.dark());
                if (side) {
                    this.b.set(x, 1, z, rib ? this.p.beam(Direction.Axis.Y) : this.p.slab(SlabType.BOTTOM));
                    if (rib) {
                        this.b.set(x, 2, z, Math.floorMod(x, 8) == 3 ? this.p.lamp() : this.p.slab(SlabType.BOTTOM));
                        this.b.set(x, -2, z, this.p.post());
                    }
                }
            }

            this.b.set(x, -2, 0, this.p.pipe(Direction.Axis.X));
        }
    }

    private void raise(WallPattern pattern, int x0, int z0, int x1, int z1, int y0, int y1, boolean windows) {
        pattern.raise(this.b, this.p, x0, z0, x1, z0, y0, y1, Direction.NORTH, windows, true);
        pattern.raise(this.b, this.p, x0, z1, x1, z1, y0, y1, Direction.SOUTH, windows, true);
        pattern.raise(this.b, this.p, x0, z0, x0, z1, y0, y1, Direction.WEST, windows, true);
        pattern.raise(this.b, this.p, x1, z0, x1, z1, y0, y1, Direction.EAST, windows, true);
    }

    /** Open to the deck; at its back, behind the screens, the vault. */
    private void command() {
        this.b.box(-7, 1, -18, 7, 6, -11, air());
        this.raise(this.hall, -8, -19, 8, -10, 1, 6, true);
        this.b.box(-5, 1, -10, 5, 5, -9, air());
        for (int side = -1; side <= 1; side += 2) {
            this.b.box(side * 6, 1, -9, side * 6, 5, -9, this.p.beam(Direction.Axis.Y));
            this.b.set(side * 6, 4, -9, this.p.lamp());
            this.b.set(side * 5, 6, -12, this.p.lamp());
            this.b.set(side * 2, 6, -12, this.p.lamp());
        }

        RoofPattern.PARAPET.cover(this.b, this.p, -8, -19, 8, -10, 7, false);
        this.b.vault(-7, 0, -18, 7, 6, -15);
        this.b.vaultDoor(4, 1, -15, 5, 3, -15, Direction.Axis.X);
        for (int x : new int[]{-5, 0, 5}) {
            this.b.set(x, 5, -17, this.p.lamp());
        }

        this.b.chest(-5, 1, -17, Direction.SOUTH, BaseBuilder.VAULT_LOOT);
        this.b.chest(-2, 1, -17, Direction.SOUTH, BaseBuilder.VAULT_LOOT);
        this.b.chest(1, 1, -17, Direction.SOUTH, BaseBuilder.VAULT_LOOT);
        this.b.mark("VAULT", 4, 1, -16);
        for (int x = -3; x <= 3; x++) {
            this.b.set(x, 1, -14, this.p.dark());
            this.b.set(x, 2, -14, this.b.screen(Direction.SOUTH));
            this.b.set(x, 3, -14, x == 0 ? this.p.lamp() : this.b.screen(Direction.SOUTH));
            this.b.set(x, 4, -14, this.p.trim());
        }

        this.b.console(0, 1, -13, 13);
        this.b.chest(-7, 1, -13, Direction.EAST, Rooms.RADIO.loot());
        this.b.box(-7, 1, -12, -7, 2, -12, this.p.crate());
        this.b.set(7, 1, -13, this.p.crate());
        this.b.mark("HALL", 0, 1, -11);
    }

    /** Half blocks from the door at which the ramp passes over this cell for the first time. */
    private static int step(int dx, int dz) {
        int m = Math.max(Math.abs(dx), Math.abs(dz));
        int along = dz == -m ? dx + m : dx == m ? 3 * m + dz : dz == m ? 5 * m - dx : 7 * m - dz;
        return (int)Math.floor((along / (8.0 * m) - 0.625 + 1.0) % 1.0 * TURN + 1.0E-6);
    }

    /** A ramp around a core up to a cabin that is all glass. */
    private void tower() {
        int x0 = TOWER_X - 4;
        int x1 = TOWER_X + 4;
        int z0 = TOWER_Z - 4;
        int z1 = TOWER_Z + 4;
        this.b.box(x0, 0, z0, x1, 0, z1, this.p.plinth());
        this.b.box(x0 + 1, 1, z0 + 1, x1 - 1, CABIN, z1 - 1, air());
        this.raise(this.tower, x0, z0, x1, z1, 1, CABIN - 1, true);
        this.cabin();
        int last = 2 * CABIN - 1;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                int x = TOWER_X + dx;
                int z = TOWER_Z + dz;
                int m = Math.max(Math.abs(dx), Math.abs(dz));
                if (m <= 1) {
                    for (int y = 1; y <= CABIN; y++) {
                        this.b.set(x, y, z, m == 1 && (dx == 0 || dz == 0) && y % 3 == 0 ? this.p.lamp() : m == 1 && dx != 0 && dz != 0 ? this.p.beam(Direction.Axis.Y) : this.p.dark());
                    }

                    continue;
                }

                int step = step(dx, dz);
                int highest = step + (last - step) / TURN * TURN;
                for (int y = 1; y <= CABIN; y++) {
                    int over = 2 * (y - 1);
                    boolean low = Math.floorMod(over, TURN) == step && over <= last;
                    boolean high = Math.floorMod(over + 1, TURN) == step && over + 1 <= last;
                    // What is too low to walk under is filled.
                    boolean under = step < 6 && over + 1 < step;
                    this.b.set(x, y, z, low ? this.p.slab(SlabType.BOTTOM) : high ? this.p.slab(SlabType.TOP) : under ? this.p.dark() : air());
                }

                if (last - highest > 6) {
                    this.b.set(x, CABIN, z, this.p.floor());
                }
            }
        }

        this.b.box(TOWER_X - 1, 1, z1, TOWER_X + 1, 3, z1 + 1, air());
        this.b.box(TOWER_X - 1, 1, z1, TOWER_X + 1, 3, z1, FactoryPlan.door(Direction.Axis.X));
        this.b.set(TOWER_X, 4, z1 + 1, this.p.lamp());
        this.b.mark("TOWER", TOWER_X, 1, z1 - 1);
        this.b.mark("CABIN", TOWER_X + 4, CABIN + 1, TOWER_Z);
    }

    private void cabin() {
        int x0 = TOWER_X - 6;
        int x1 = TOWER_X + 6;
        int z0 = TOWER_Z - 6;
        int z1 = TOWER_Z + 6;
        for (int i = -5; i <= 5; i++) {
            this.b.set(TOWER_X + i, CABIN - 1, z0 + 1, this.p.stairs(Direction.SOUTH, Half.TOP));
            this.b.set(TOWER_X + i, CABIN - 1, z1 - 1, this.p.stairs(Direction.NORTH, Half.TOP));
            this.b.set(x0 + 1, CABIN - 1, TOWER_Z + i, this.p.stairs(Direction.EAST, Half.TOP));
            this.b.set(x1 - 1, CABIN - 1, TOWER_Z + i, this.p.stairs(Direction.WEST, Half.TOP));
        }

        this.b.box(x0, CABIN, z0, x1, CABIN, z1, this.p.floor());
        this.b.box(x0 + 1, CABIN + 1, z0 + 1, x1 - 1, CABIN + 5, z1 - 1, air());
        for (int i = -6; i <= 6; i++) {
            for (int h = 0; h <= 5; h++) {
                BlockState state = h == 0 ? this.p.plinth() : h == 5 ? this.p.trim() : Math.abs(i) % 3 == 0 ? this.p.beam(Direction.Axis.Y) : this.p.glass();
                this.b.set(TOWER_X + i, CABIN + h, z0, state);
                this.b.set(TOWER_X + i, CABIN + h, z1, state);
                this.b.set(x0, CABIN + h, TOWER_Z + i, state);
                this.b.set(x1, CABIN + h, TOWER_Z + i, state);
            }
        }

        RoofPattern.STEPPED.cover(this.b, this.p, x0, z0, x1, z1, CABIN + 6, false);
        for (int i = -4; i <= 4; i++) {
            this.b.set(TOWER_X + i, CABIN + 1, z0 + 1, this.p.dark());
            this.b.set(TOWER_X + i, CABIN + 2, z0 + 1, Math.abs(i) % 3 == 2 ? this.p.panel() : this.b.screen(Direction.SOUTH));
        }

        this.b.chest(x0 + 1, CABIN + 1, TOWER_Z, Direction.EAST, Rooms.OFFICE.loot());
        this.b.set(x0 + 1, CABIN + 1, TOWER_Z + 2, this.p.crate());
        this.b.set(x1 - 1, CABIN + 1, TOWER_Z + 4, this.p.crate());
    }

    /** Between the benches there is only glass, and under it the clouds. */
    private void laboratory() {
        for (int x = -6; x <= 6; x++) {
            for (int z = -6; z <= 6; z++) {
                if (Math.sqrt(x * x + z * z) <= PANE) {
                    this.b.set(LAB + x, 0, z, x == 0 && z == 0 ? this.p.lamp() : this.p.glass());
                }
            }
        }

        this.b.box(LAB - 7, 1, -7, LAB + 7, 6, 7, air());
        this.raise(this.rooms, LAB - 8, -8, LAB + 8, 8, 1, 6, true);
        this.labRoof.cover(this.b, this.p, LAB - 8, -8, LAB + 8, 8, 7, false);
        this.b.box(LAB + 8, 1, -1, LAB + 9, 3, 1, air());
        this.b.box(LAB + 8, 1, -1, LAB + 8, 3, 1, FactoryPlan.door(Direction.Axis.Z));
        this.b.set(LAB + 9, 4, 0, this.p.lamp());
        Rooms.LABORATORY.furnish(this.b, this.p, LAB - 7, -7, LAB + 7, 7, 1);
        for (int x = LAB - 6; x <= LAB + 6; x += 6) {
            this.b.box(x, 5, 0, x, 6, 0, this.p.cable(Direction.Axis.Y));
        }

        // Tanks with something that glows in them, and what is being tried on.
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                int x = LAB + sx * 4;
                int z = sz * 3;
                this.b.set(x, 1, z, this.p.dark());
                this.b.set(x, 2, z, this.p.glass());
                this.b.set(x, 3, z, this.p.lamp());
                this.b.set(x, 4, z, this.p.glass());
                this.b.box(x, 5, z, x, 6, z, this.p.pipe(Direction.Axis.Y));
            }

            this.b.suit(LAB - 7, 1, sx * 3, Direction.EAST, 2 + sx);
        }
    }

    /** A ring to land on, a hangar with four cradles, a crane over the edge. */
    private void dock() {
        for (int x = -6; x <= 6; x++) {
            for (int z = -3; z <= 9; z++) {
                double r = Math.sqrt(x * x + (z - 3) * (z - 3));
                if (r > 4.6 && r < 5.6 || r < 2.6 && (x == 0 || z == 3)) {
                    this.b.set(DOCK + x, 0, z, (x == 0 || z == 3) && r > 4.0 ? this.p.lamp() : this.p.trim());
                }
            }
        }

        this.b.box(DOCK - 6, 1, -10, DOCK + 6, 5, -6, air());
        this.raise(this.rooms, DOCK - 7, -11, DOCK + 7, -5, 1, 5, true);
        this.b.box(DOCK - 5, 1, -5, DOCK + 5, 4, -4, air());
        this.dockRoof.cover(this.b, this.p, DOCK - 7, -11, DOCK + 7, -5, 6, false);
        for (int x = -6; x <= 6; x += 4) {
            this.b.set(DOCK + x, 5, -8, this.p.lamp());
        }

        for (int x : new int[]{-5, -2, 2, 5}) {
            this.b.set(DOCK + x, 1, -9, this.p.grate());
            this.b.box(DOCK + x, 1, -10, DOCK + x, 3, -10, this.p.pipe(Direction.Axis.Y));
            this.b.set(DOCK + x, 4, -10, this.p.panel());
        }

        this.b.chest(DOCK, 1, -10, Direction.SOUTH, Rooms.WORKSHOP.loot());
        this.b.box(DOCK - 6, 1, -8, DOCK - 6, 2, -7, this.p.crate());
        this.b.box(DOCK + 6, 1, -8, DOCK + 6, 1, -7, this.p.crate());
        this.b.box(DOCK + 10, 1, 4, DOCK + 10, 6, 4, this.p.beam(Direction.Axis.Y));
        this.b.box(DOCK + 6, 7, 4, DOCK + 14, 7, 4, this.p.beam(Direction.Axis.X));
        this.b.set(DOCK + 10, 7, 4, this.p.lamp());
        this.b.box(DOCK + 14, 2, 4, DOCK + 14, 6, 4, this.p.cable(Direction.Axis.Y));
        this.b.box(DOCK + 13, 0, 3, DOCK + 15, 1, 5, this.p.crate());
        this.b.chest(DOCK - 10, 1, 4, Direction.EAST, Rooms.STORAGE.loot());
        this.b.box(DOCK - 10, 1, 5, DOCK - 9, 2, 6, this.p.crate());
        this.b.mark("DOCK", DOCK, 1, 1);
        this.b.mark("HANGAR", DOCK, 1, -7);
    }

    private void troops() {
        this.b.guard(-16, 1, 6, AcheronKind.TURRET);
        this.b.guard(16, 1, 6, AcheronKind.TURRET);
        this.b.guard(0, 1, 18, AcheronKind.TURRET);
        this.b.guard(-5, 1, -5, AcheronKind.RAIDER);
        this.b.guard(5, 1, -5, AcheronKind.RAIDER);
        this.b.guard(0, 1, -7, AcheronKind.CAPTAIN);
        this.b.guard(TOWER_X + 4, CABIN + 1, TOWER_Z + 2, AcheronKind.SNIPER);
        this.b.guard(0, 1, 13, AcheronKind.JAMMER);
        this.b.guard(-9, 1, 9, AcheronKind.SOLDIER, new int[][]{{-11, 1, 10}, {-15, 1, -2}, {-10, 1, -7}, {-3, 1, 3}});
        this.b.guard(9, 1, 9, AcheronKind.SOLDIER, new int[][]{{11, 1, 10}, {15, 1, 0}, {8, 1, -4}, {3, 1, 3}});
        this.b.guard(-4, 1, -12, AcheronKind.TECHNICIAN);
        this.b.guard(LAB + 2, 1, 4, AcheronKind.TECHNICIAN);
        this.b.guard(LAB - 2, 1, 0, AcheronKind.SHIELD);
        this.b.guard(LAB + 11, 1, 0, AcheronKind.SOLDIER);
        this.b.guard(DOCK, 1, 8, AcheronKind.RAIDER);
        this.b.guard(DOCK - 9, 1, -2, AcheronKind.TURRET);
        this.b.guard(DOCK + 4, 1, -7, AcheronKind.TECHNICIAN);
        for (int x : new int[]{-5, -2, 2, 5}) {
            this.b.guard(DOCK + x, 2, -9, AcheronKind.SCOUT);
        }

        this.b.guard(0, 9, 12, AcheronKind.SCOUT);
    }
}
