package com.starksolution.acheron.base;

import com.starksolution.acheron.AcheronKind;
import com.starksolution.block.AcheronDoorBlock;
import com.starksolution.block.AcheronLaserBlock;
import com.starksolution.registry.ModBlocks;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * The second drawing of the outpost. Center (0, 0, 0) at floor level, the keep with its console to the north, the gate
 * and its road to the south. Patterns, roofs, rooms and the side of the hangar come from the seed.
 */
final class OutpostPlan {
    static final int RADIUS = 25;
    static final int LOW = -8;
    static final int HIGH = 24;
    /** Last block of the road, counted from the center. */
    static final int ROAD = 44;
    private static final int WALL = 22;
    private static final int TOWER = 20;
    /** Once around the middle of a tower, half a block up at every step. */
    private static final int[][] SPIRAL = {{-1, -1}, {0, -1}, {1, -1}, {1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}};
    private final BaseBuilder b;
    private final BasePalette p;
    private final boolean vaulted;
    private final WallPattern curtain;
    private final WallPattern keep;
    private final WallPattern cabin;
    private final RoofPattern keepRoof;
    private final RoofPattern hangarRoof;
    private final RoofPattern cabinRoof;
    private final List<Rooms> rooms;

    private OutpostPlan(BaseBuilder b, BasePlan plan) {
        this.b = b;
        this.p = BasePalette.of(plan.look());
        this.vaulted = plan.version() >= 4;
        RandomSource random = RandomSource.create(plan.seed());
        WallPattern[] walls = WallPattern.values();
        RoofPattern[] roofs = RoofPattern.values();
        int wall = random.nextInt(walls.length);
        int roof = random.nextInt(roofs.length);
        this.curtain = walls[wall];
        this.keep = walls[(wall + 1 + random.nextInt(walls.length - 1)) % walls.length];
        this.cabin = walls[random.nextInt(walls.length)];
        this.keepRoof = roofs[roof];
        this.cabinRoof = roofs[(roof + 1 + random.nextInt(roofs.length - 1)) % roofs.length];
        this.hangarRoof = random.nextBoolean() ? RoofPattern.GABLE : RoofPattern.BARREL;
        this.rooms = Rooms.pick(random, 7);
        b.vary(plan.seed(), random.nextBoolean());
        b.dress(this.p);
    }

    static void build(BaseBuilder b, BasePlan plan) {
        OutpostPlan outpost = new OutpostPlan(b, plan);
        outpost.ground();
        outpost.curtain();
        outpost.keep();
        outpost.cellar();
        outpost.hangar();
        outpost.pad();
        outpost.cabin(-15, -5, outpost.rooms.get(5));
        outpost.cabin(5, 15, outpost.rooms.get(6));
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                outpost.tower(sx, sz, sx == sz);
            }
        }

        outpost.gate();
        outpost.road();
        outpost.troops();
    }

    private static BlockState air() {
        return Blocks.AIR.defaultBlockState();
    }

    private static BlockState door(Direction.Axis axis) {
        return ModBlocks.ACHERON_DOOR.get().defaultBlockState().setValue(AcheronDoorBlock.AXIS, axis);
    }

    private static BlockState facing(net.minecraft.world.level.block.Block block, Direction side) {
        return block.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, side);
    }

    private void ground() {
        this.b.box(-24, 1, -24, 24, 19, 24, air());
        for (int x = -24; x <= 24; x++) {
            for (int z = -24; z <= 24; z++) {
                boolean inside = Math.max(Math.abs(x), Math.abs(z)) <= WALL;
                boolean way = Math.abs(x) <= 2 && z > -7;
                boolean line = Math.floorMod(x, 8) == 0 || Math.floorMod(z, 8) == 0;
                this.b.set(x, 0, z, inside ? way ? Math.abs(x) == 2 ? this.p.plinth() : this.p.trim() : line ? this.p.plinth() : this.p.floor() : this.p.footing());
                this.b.footing(x, -1, z, 10, this.p.footing());
            }
        }
    }

    /** Walls with a walk behind the battlements. */
    private void curtain() {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int nx = side.getStepX() * WALL;
            int nz = side.getStepZ() * WALL;
            boolean alongX = nx == 0;
            this.curtain.raise(this.b, this.p, alongX ? -17 : nx, alongX ? nz : -17, alongX ? 17 : nx, alongX ? nz : 17, 1, 6, side, false, true);
            for (int i = -16; i <= 16; i++) {
                int x = alongX ? i : nx;
                int z = alongX ? nz : i;
                if ((i & 1) == 0) {
                    this.b.set(x, 7, z, this.p.field());
                    if (i % 8 == 0) {
                        this.b.set(x, 8, z, this.p.lamp());
                    }
                }

                for (int in = 1; in <= 2; in++) {
                    int wx = x - side.getStepX() * in;
                    int wz = z - side.getStepZ() * in;
                    this.b.set(wx, 5, wz, this.p.slab(SlabType.TOP));
                    if (in == 2 && i % 4 == 0 && Math.abs(i) > 2) {
                        this.b.box(wx, 1, wz, wx, 4, wz, this.p.beam(Direction.Axis.Y));
                        if (i % 8 == 0) {
                            this.b.set(wx, 3, wz, this.p.lamp());
                        }
                    }
                }
            }
        }
    }

    /** seven by seven, a spiral stair, two doors to the walk; open at the top for a turret, or a loft with a roof. */
    private void tower(int sx, int sz, boolean open) {
        int cx = sx * TOWER;
        int cz = sz * TOWER;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                boolean corner = Math.abs(dx) == 3 && Math.abs(dz) == 3;
                boolean edge = Math.max(Math.abs(dx), Math.abs(dz)) == 3;
                boolean ring = Math.max(Math.abs(dx), Math.abs(dz)) == 2;
                for (int y = 1; y <= 11; y++) {
                    BlockState state = corner ? this.p.beam(Direction.Axis.Y)
                        : !edge ? y == 11 || y == 5 && ring ? this.p.dark() : air()
                        : y == 1 ? this.p.plinth()
                        : y == 5 || y == 11 ? this.p.trim()
                        : (dx == 0 || dz == 0) && (y == 3 || y == 8 || y == 9) ? this.p.glass()
                        : y % 5 == 4 ? this.p.dark() : this.p.field();
                    this.b.set(cx + dx, y, cz + dz, state);
                }

                if (edge) {
                    this.b.set(cx + dx, 12, cz + dz, corner ? this.p.beam(Direction.Axis.Y) : this.p.field());
                    if (open) {
                        this.b.set(cx + dx, 13, cz + dz, corner ? this.p.lamp() : (dx + dz & 1) == 0 ? this.p.slab(SlabType.BOTTOM) : air());
                    } else if (corner) {
                        this.b.box(cx + dx, 13, cz + dz, cx + dx, 14, cz + dz, this.p.beam(Direction.Axis.Y));
                    }
                }
            }
        }

        // On the two sides that look outside: a sloping foot, sills and lintels. All around, a cornice under the top.
        for (Direction side : Direction.Plane.HORIZONTAL) {
            Direction in = side.getOpposite();
            boolean outside = side.getStepX() == sx || side.getStepZ() == sz;
            for (int i = -3; i <= 3; i++) {
                int x = cx + side.getStepX() * 4 + side.getStepZ() * i;
                int z = cz + side.getStepZ() * 4 + side.getStepX() * i;
                this.b.set(x, 10, z, Math.abs(i) == 3 ? this.p.dark() : this.p.stairs(in, Half.TOP));
                this.b.set(x, 11, z, Math.abs(i) == 3 ? this.p.trim() : this.p.slab(SlabType.TOP));
                if (outside) {
                    this.b.set(x, 1, z, Math.abs(i) == 3 ? this.p.plinth() : this.p.stairs(in, Half.BOTTOM));
                    if (Math.abs(i) == 3) {
                        this.b.box(x, 2, z, x, 9, z, this.p.post());
                    } else if (Math.abs(i) <= 1) {
                        this.b.set(x, 2, z, this.p.slab(SlabType.TOP));
                        this.b.set(x, 4, z, i == 0 ? this.p.slab(SlabType.BOTTOM) : this.p.stairs(i > 0 == (side.getStepZ() + side.getStepX() > 0) ? side.getClockWise().getOpposite() : side.getClockWise(), Half.TOP));
                        this.b.set(x, 7, z, this.p.slab(SlabType.TOP));
                        if (i != 0) {
                            this.b.box(x, 8, z, x, 9, z, this.p.shutter(side));
                        }
                    }
                }
            }
        }

        this.b.box(cx, 1, cz, cx, 11, cz, this.p.beam(Direction.Axis.Y));
        for (int i = 0; i < 4; i++) {
            this.b.set(cx + SPIRAL[i][0], 11, cz + SPIRAL[i][1], air());
        }

        for (int i = 0; i < 22; i++) {
            this.b.set(cx + SPIRAL[i % 8][0], 1 + i / 2, cz + SPIRAL[i % 8][1], this.p.slab(i % 2 == 0 ? SlabType.BOTTOM : SlabType.TOP));
        }

        // From the yard, then from both walks.
        this.b.box(cx - 3 * sx, 1, cz - sz, cx - 3 * sx, 2, cz - sz, air());
        for (int side = 0; side < 2; side++) {
            this.b.box(cx - 3 * sx, 6, cz + sz * side, cx - 3 * sx, 7, cz + sz * side, air());
            this.b.box(cx + sx * side, 6, cz - 3 * sz, cx + sx * side, 7, cz - 3 * sz, air());
        }

        this.b.set(cx + 2, 4, cz + 2, this.p.lamp());
        this.b.set(cx - 2, 10, cz - 2, this.p.lamp());
        // A light halfway along each parapet: from the corners alone it does not reach.
        for (int side = -3; side <= 3; side += 6) {
            this.b.set(cx + side, 13, cz, this.p.lamp());
            this.b.set(cx, 13, cz + side, this.p.lamp());
        }

        if (!open) {
            RoofPattern.STEPPED.cover(this.b, this.p, cx - 3, cz - 3, cx + 3, cz + 3, 15, true);
        }

        this.b.mark("TOWER", cx + 2 * sx, 12, cz + 2 * sz);
        this.b.guard(open ? cx : cx + 2 * sx, 12, open ? cz : cz + 2 * sz, open ? AcheronKind.TURRET : AcheronKind.SNIPER);
    }

    private void walls(WallPattern pattern, int x0, int z0, int x1, int z1, int y1, Direction... relief) {
        List<Direction> out = List.of(relief);
        pattern.raise(this.b, this.p, x0, z0, x1, z0, 1, y1, Direction.NORTH, true, out.contains(Direction.NORTH));
        pattern.raise(this.b, this.p, x0, z1, x1, z1, 1, y1, Direction.SOUTH, true, out.contains(Direction.SOUTH));
        pattern.raise(this.b, this.p, x0, z0, x0, z1, 1, y1, Direction.WEST, true, out.contains(Direction.WEST));
        pattern.raise(this.b, this.p, x1, z0, x1, z1, 1, y1, Direction.EAST, true, out.contains(Direction.EAST));
    }

    /** Two floors around a hall as high as both, with the console at its end. */
    private void keep() {
        this.walls(this.keep, -12, -19, 12, -7, 10, Direction.SOUTH, Direction.WEST, Direction.EAST);
        this.b.box(-11, 0, -18, 11, 0, -8, this.p.floor());
        this.b.box(-1, 0, -15, 1, 0, -8, this.p.trim());
        this.keepRoof.cover(this.b, this.p, -12, -19, 12, -7, 11, false);
        for (int side = -1; side <= 1; side += 2) {
            int x0 = side < 0 ? -11 : 5;
            int x1 = side < 0 ? -5 : 11;
            this.b.box(x0, 5, -18, x1, 5, -8, this.p.dark());
            this.b.box(side * 4, 1, -18, side * 4, 10, -8, this.p.field());
            this.b.box(side * 4, 5, -18, side * 4, 5, -8, this.p.trim());
            this.b.box(x0, 1, -13, x1, 4, -13, this.p.field());
            this.b.box(x0, 6, -13, x1, 10, -13, this.p.field());
            this.b.set(side * 4, 3, -13, this.p.lamp());
            this.b.set(side * 4, 8, -13, this.p.lamp());
            this.b.box(side * 4, 1, -16, side * 4, 2, -16, air());
            this.b.box(side * 4, 1, -10, side * 4, 2, -10, air());
            this.b.box(side * 4, 6, -8, side * 4, 7, -8, air());
            this.b.box(side * 11, 6, -13, side * 11, 7, -13, air());
        }

        // The gallery that joins the two sides upstairs.
        this.b.box(-3, 5, -9, 3, 5, -8, this.p.dark());
        this.b.box(-3, 6, -10, 3, 6, -10, air());
        this.b.box(-3, 5, -10, 3, 5, -10, this.p.stairs(Direction.SOUTH, Half.TOP));
        for (int i = 0; i < 5; i++) {
            this.b.box(-10 + i, 1, -12, -10 + i, i, -12, this.p.dark());
            this.b.set(-10 + i, 1 + i, -12, this.p.stairs(Direction.EAST, Half.BOTTOM));
            if (i > 0) {
                this.b.box(-10 + i, 2 + i, -12, -10 + i, Math.max(5, 2 + i), -12, air());
            }
        }

        this.b.set(-8, 9, -10, this.p.lamp());
        this.b.set(8, 4, -10, this.p.lamp());
        this.b.set(-8, 4, -10, this.p.lamp());
        this.b.set(-10, 4, -9, this.p.lamp());
        this.rooms.get(0).furnish(this.b, this.p, -11, -18, -5, -14, 1, new int[]{-5, -16});
        this.rooms.get(1).furnish(this.b, this.p, 5, -18, 11, -14, 1, new int[]{5, -16});
        this.rooms.get(2).furnish(this.b, this.p, -11, -18, -5, -14, 6, new int[]{-11, -14});
        this.rooms.get(3).furnish(this.b, this.p, 5, -18, 11, -14, 6, new int[]{11, -14});
        this.rooms.get(4).furnish(this.b, this.p, 5, -12, 11, -8, 6, new int[]{5, -8}, new int[]{11, -12});
        this.b.mark("LANDING", -7, 6, -10);
        this.b.mark("GALLERY", 0, 6, -8);
        this.b.mark("HALL", 0, 1, -12);
        this.b.box(0, 9, -13, 0, 10, -13, this.p.cable(Direction.Axis.Y));
        this.b.box(-1, 8, -13, 1, 8, -13, this.p.lamp());
        for (int x = -2; x <= 2; x++) {
            this.b.set(x, 1, -18, this.p.dark());
            this.b.set(x, 2, -18, facing(ModBlocks.ACHERON_SCREEN.get(), Direction.SOUTH));
            this.b.set(x, 3, -18, x == 0 ? this.p.lamp() : facing(ModBlocks.ACHERON_SCREEN.get(), Direction.SOUTH));
        }

        this.b.console(0, 1, -16, 16);
        this.b.chest(-3, 1, -18, Direction.SOUTH);
        this.b.chest(3, 1, -18, Direction.SOUTH);
        this.b.box(-2, 1, -6, 2, 4, -5, air());
        this.b.box(-2, 1, -7, 2, 4, -7, this.p.beam(Direction.Axis.Y));
        this.b.box(-1, 1, -7, 1, 3, -7, door(Direction.Axis.X));
        this.b.set(0, 4, -7, this.p.lamp());
    }

    /** Guard room, cells behind two laser grids, a vault; a duct from outside the walls ends in the vault. */
    private void cellar() {
        this.b.box(-12, -7, -19, 12, -1, -7, this.p.field());
        this.b.box(-11, -6, -18, 11, -6, -8, this.p.floor());
        this.b.box(-11, -5, -18, 11, -2, -8, air());
        for (int i = 0; i < 6; i++) {
            this.b.set(11 - i, -i, -12, this.p.stairs(Direction.EAST, Half.BOTTOM));
            this.b.box(11 - i, -5, -12, 11 - i, -i - 1, -12, this.p.dark());
            if (i > 0) {
                this.b.box(11 - i, 1 - i, -12, 11 - i, Math.min(0, 3 - i), -12, air());
            }
        }

        this.b.box(3, -5, -18, 3, -2, -8, this.p.dark());
        this.b.box(3, -5, -13, 3, -3, -11, door(Direction.Axis.Z));
        this.b.box(-8, -5, -18, -8, -2, -8, this.p.dark());
        this.b.box(-8, -5, -12, -8, -4, -12, door(Direction.Axis.Z));
        BlockState bars = Blocks.IRON_BARS.defaultBlockState().setValue(IronBarsBlock.EAST, true).setValue(IronBarsBlock.WEST, true);
        this.b.box(-7, -5, -14, 2, -2, -14, bars);
        this.b.box(-7, -5, -10, 2, -2, -10, this.p.dark());
        this.b.box(-4, -5, -18, -4, -2, -14, this.p.dark());
        this.b.box(-1, -5, -18, -1, -2, -14, this.p.dark());
        for (int x : new int[]{-6, -3, 1}) {
            this.b.box(x, -5, -14, x, -4, -14, air());
            this.b.set(x, -5, -18, this.p.slab(SlabType.BOTTOM));
            this.b.set(x, -1, -16, this.p.lamp());
        }

        this.b.box(-3, -5, -10, -3, -4, -10, air());
        for (int x = -7; x <= 2; x++) {
            if (Math.abs(x + 3) > 1) {
                this.b.box(x, -5, -8, x, -5 + this.b.pick(x, -5, -8, 3), -8, this.p.crate());
            }
        }

        BlockState laser = ModBlocks.ACHERON_LASER.get().defaultBlockState().setValue(AcheronLaserBlock.AXIS, Direction.Axis.Z);
        this.b.box(0, -5, -13, 0, -2, -11, laser);
        this.b.box(-5, -5, -13, -5, -2, -11, laser);
        this.b.set(4, -4, -15, facing(ModBlocks.ACHERON_SWITCH.get(), Direction.EAST));
        for (int x : new int[]{-10, -7, -2, 2, 7, 10}) {
            this.b.set(x, -1, -11, this.p.lamp());
        }

        for (int[] at : new int[][]{{5, -16}, {9, -16}, {5, -9}, {9, -9}, {-10, -15}, {-6, -8}, {0, -8}}) {
            this.b.set(at[0], -1, at[1], this.p.lamp());
        }

        this.b.box(11, -5, -18, 11, -4, -17, this.p.crate());
        this.b.set(10, -5, -18, Blocks.BARREL.defaultBlockState());
        this.b.set(7, -5, -17, this.p.slab(SlabType.TOP));
        this.b.set(7, -5, -16, this.p.stairs(Direction.SOUTH, Half.BOTTOM));
        this.b.chest(-11, -5, -16, Direction.EAST);
        this.b.box(-11, -5, -18, -9, -4, -18, this.p.panel());
        this.b.box(-11, -5, -8, -9, -4, -8, this.p.panel());
        this.b.box(-25, -6, -13, -13, -3, -11, this.p.dark());
        this.b.box(-24, -5, -12, -12, -4, -12, air());
        this.b.set(-21, -3, -12, this.p.lamp());
        this.b.set(-15, -3, -12, this.p.lamp());
        this.b.box(-12, -5, -12, -12, -4, -12, this.p.grate());
        this.b.box(-25, -5, -12, -25, 0, -12, this.p.dark());
        this.b.box(-24, 1, -12, -24, 3, -12, air());
        for (int y = -5; y < 0; y++) {
            this.b.set(-24, y, -12, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.EAST));
        }

        this.b.set(-24, 0, -12, this.p.grate());
        this.b.mark("GUARDROOM", 8, -5, -15);
        this.b.mark("CELLS", -2, -5, -12);
        if (this.vaulted) {
            // The duct ends in the antechamber; the armour is one step further.
            this.b.vault(-12, -6, -19, -8, -1, -14);
            this.b.vaultDoor(-10, -5, -14, -10, -4, -14, Direction.Axis.X);
            this.b.set(-10, -2, -17, this.p.lamp());
            this.b.chest(-11, -5, -18, Direction.SOUTH, BaseBuilder.VAULT_LOOT);
            this.b.chest(-9, -5, -18, Direction.SOUTH, BaseBuilder.VAULT_LOOT);
            this.b.chest(-11, -5, -9, Direction.EAST, Rooms.ARMOURY.loot());
        }

        this.b.mark("VAULT", -10, -5, this.vaulted ? -16 : -12);
    }

    /** Wide open toward the pad, with a craft still on its frame. */
    private void hangar() {
        this.walls(this.cabin, -18, -4, -7, 9, 6, Direction.EAST);
        this.b.box(-17, 0, -3, -8, 0, 8, this.p.dark());
        this.hangarRoof.cover(this.b, this.p, -18, -4, -7, 9, 7, true);
        this.b.box(-7, 1, -1, -7, 5, 6, this.p.beam(Direction.Axis.Y));
        this.b.box(-7, 1, 0, -5, 5, 5, air());
        this.b.box(-7, 6, -1, -7, 6, 6, this.p.trim());
        this.b.box(-14, 1, 0, -12, 1, 5, this.p.slab(SlabType.TOP));
        for (int z = 0; z <= 5; z++) {
            boolean rib = z % 2 == 0;
            for (int side = -1; side <= 1; side += 2) {
                this.b.set(-13 + side, 2, z, rib ? this.p.beam(Direction.Axis.Y) : z < 3 ? this.p.field() : air());
                this.b.set(-13 + side, 3, z, rib ? this.p.stairs(side < 0 ? Direction.EAST : Direction.WEST, Half.BOTTOM) : air());
            }

            this.b.set(-13, 3, z, rib ? this.p.beam(Direction.Axis.X) : air());
        }

        net.minecraft.world.level.block.Block[] tools = {Blocks.SMITHING_TABLE, Blocks.BLAST_FURNACE, Blocks.CRAFTING_TABLE, Blocks.GRINDSTONE};
        for (int z = -2; z <= 7; z++) {
            this.b.set(-17, 1, z, z % 3 == 0 ? this.p.crate() : tools[Math.floorMod(z, 4)].defaultBlockState());
            if (z % 3 == 0) {
                this.b.set(-17, 2, z, this.p.crate());
            }
        }

        for (int x = -15; x <= -9; x += 3) {
            this.b.box(x, 1, 8, x + 1, 1 + this.b.pick(x, 1, 8, 2), 8, this.p.crate());
            this.b.set(x, 0, -2, this.p.lamp());
            this.b.set(x, 0, 7, this.p.lamp());
        }

        this.b.mark("HANGAR", -9, 1, 2);
    }

    private void pad() {
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                double r = Math.sqrt(dx * dx + dz * dz);
                if (r < 6.4) {
                    boolean mark = r > 4.5 && r < 5.5;
                    this.b.set(13 + dx, 0, 3 + dz, mark ? this.p.trim() : Math.abs(dx) == Math.abs(dz) && r > 5.5 || r > 5.9 && dx * dz == 0 ? this.p.lamp() : this.p.dark());
                }
            }
        }

        this.shuttle(13, 3);
        this.b.mark("PAD", 8, 1, 3);
        this.b.box(16, 1, -5, 16, 11, -5, this.p.beam(Direction.Axis.Y));
        this.b.box(15, 9, -5, 17, 9, -5, this.p.beam(Direction.Axis.X));
        this.b.box(16, 7, -6, 16, 7, -4, this.p.beam(Direction.Axis.Z));
        this.b.set(16, 12, -5, this.p.lamp());
        this.b.box(16, 13, -5, 16, 15, -5, Blocks.LIGHTNING_ROD.defaultBlockState());
    }

    /** Nine blocks long, its nose to the south. */
    private void shuttle(int x, int z) {
        for (int side = -1; side <= 1; side += 2) {
            this.b.set(x + side, 1, z - 3, this.p.beam(Direction.Axis.Y));
            this.b.set(x + side, 1, z + 2, this.p.beam(Direction.Axis.Y));
            this.b.box(x + side * 2, 2, z - 3, x + side * 2, 2, z, this.p.roofSlab(SlabType.TOP));
            this.b.box(x + side * 3, 2, z - 3, x + side * 3, 2, z - 1, this.p.roofSlab(SlabType.TOP));
            this.b.box(x + side * 2, 3, z - 4, x + side * 2, 3, z - 2, this.p.beam(Direction.Axis.Z));
            this.b.set(x + side * 2, 3, z - 5, this.p.lamp());
        }

        this.b.box(x - 1, 2, z - 4, x + 1, 2, z + 3, this.p.dark());
        this.b.box(x - 1, 3, z - 4, x + 1, 3, z + 1, this.p.field());
        this.b.box(x - 1, 3, z + 2, x + 1, 3, z + 3, this.p.glass());
        this.b.box(x - 1, 2, z + 4, x + 1, 2, z + 4, this.p.stairs(Direction.NORTH, Half.BOTTOM));
        this.b.box(x - 1, 4, z - 3, x + 1, 4, z + 1, this.p.roofSlab(SlabType.BOTTOM));
        this.b.box(x, 4, z - 4, x, 5, z - 4, this.p.trim());
        this.b.set(x, 6, z - 4, this.p.stairs(Direction.NORTH, Half.BOTTOM));
    }

    private void cabin(int x0, int x1, Rooms room) {
        this.walls(this.cabin, x0, 12, x1, 18, 4, Direction.NORTH);
        this.b.box(x0 + 1, 0, 13, x1 - 1, 0, 17, this.p.floor());
        this.cabinRoof.cover(this.b, this.p, x0, 12, x1, 18, 5, false);
        int middle = (x0 + x1) / 2;
        this.b.box(middle - 1, 1, 10, middle + 1, 3, 11, air());
        this.b.box(middle - 1, 1, 12, middle + 1, 3, 12, this.p.beam(Direction.Axis.Y));
        this.b.box(middle, 1, 12, middle, 2, 12, air());
        this.b.set(middle, 3, 12, this.p.lamp());
        room.furnish(this.b, this.p, x0 + 1, 13, x1 - 1, 17, 1, new int[]{middle, 13});
    }

    private void gate() {
        this.b.box(-3, 1, 23, 3, 6, 24, air());
        for (int side = -1; side <= 1; side += 2) {
            this.b.box(side * 3, 1, 22, side * 3, 7, 23, this.p.beam(Direction.Axis.Y));
            this.b.set(side * 3, 8, 22, this.p.lamp());
            this.b.set(side * 3, 5, 23, this.p.lamp());
        }

        this.b.box(-2, 5, 22, 2, 6, 23, this.p.trim());
        this.b.box(-2, 7, 23, 2, 7, 23, this.p.slab(SlabType.BOTTOM));
        this.b.box(-2, 1, 22, 2, 4, 22, door(Direction.Axis.X));
        for (int side = -1; side <= 1; side += 2) {
            this.b.set(side * 3, 4, 21, this.p.lamp());
        }

        this.b.mark("GATE", 0, 1, 20);
        for (int side = -1; side <= 1; side += 2) {
            for (int z = -5; z <= 10; z += 15) {
                this.b.box(side * 6, 1, z, side * 6, 2, z, this.p.beam(Direction.Axis.Y));
                this.b.set(side * 6, 3, z, this.p.lamp());
            }
        }
    }

    /** Follows the land, over water too. */
    private void road() {
        for (int z = 25; z <= ROAD; z++) {
            for (int x = -3; x <= 3; x++) {
                Integer land = this.b.land(x, z);
                if (land == null || land < -14 || land > 14) {
                    continue;
                }

                boolean edge = Math.abs(x) == 3;
                if (!edge) {
                    this.b.set(x, land - 1, z, Math.abs(x) == 2 ? this.p.plinth() : this.b.pick(x, 0, z, 6) == 0 ? this.p.footing() : this.p.trim());
                    this.b.box(x, land, z, x, land + 3, z, air());
                } else if (z % 7 == 3) {
                    this.b.box(x, land, z, x, land + 1, z, this.p.beam(Direction.Axis.Y));
                    this.b.set(x, land + 2, z, this.p.lamp());
                }
            }
        }
    }

    private void troops() {
        this.b.guard(-3, 1, 17, AcheronKind.SHIELD);
        this.b.guard(3, 1, 17, AcheronKind.SHIELD);
        this.b.guard(0, 1, 12, AcheronKind.CAPTAIN);
        this.b.guard(-4, 1, 9, AcheronKind.HOUND);
        this.b.guard(4, 1, 9, AcheronKind.HOUND);
        this.b.guard(9, 1, -2, AcheronKind.MORTAR);
        this.b.guard(-4, 1, -4, AcheronKind.SOLDIER, new int[][]{{-4, 1, -4}, {4, 1, -4}, {4, 1, 16}, {-4, 1, 16}});
        this.b.guard(4, 1, 14, AcheronKind.SOLDIER, new int[][]{{4, 1, 16}, {-4, 1, 16}, {-4, 1, -4}, {4, 1, -4}});
        this.b.guard(-20, 6, 0, AcheronKind.SOLDIER, new int[][]{{-20, 6, -14}, {-20, 6, 14}});
        this.b.guard(20, 6, 0, AcheronKind.SOLDIER, new int[][]{{20, 6, 14}, {20, 6, -14}});
        this.b.guard(8, -5, -9, AcheronKind.SOLDIER);
        this.b.guard(-10, 1, 2, AcheronKind.TECHNICIAN);
        this.b.guard(2, 1, -12, AcheronKind.TECHNICIAN);
        this.b.guard(-5, 13, 0, AcheronKind.SCOUT);
        this.b.guard(5, 13, 6, AcheronKind.SCOUT);
    }
}
