package com.starksolution.acheron.base;

import com.starksolution.acheron.AcheronKind;
import com.starksolution.block.AcheronDoorBlock;
import com.starksolution.block.AcheronLaserBlock;
import com.starksolution.block.AcheronValveBlock;
import com.starksolution.registry.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * The second drawing of the factory. Center (0, 0, 0) on the floor of the great hall, whose vats, pillars and console
 * stay where the Smelter expects them. South a wide ramp goes up to a yard with chimneys; west the assembly line, east
 * stores and laboratory, north the control room at the height of the lower walk, with the vault under it.
 */
final class FactoryPlan {
    /** Middle of the ramp and of the building over it. */
    static final int RAMP = 33;
    static final int RADIUS = 40;
    static final int LOW = -3;
    static final int NORTH = -30;
    static final int YARD_NORTH = 14;
    static final int YARD_SOUTH = 46;
    static final int YARD_SIDE = 17;
    /** Above the yard, up to the top of the chimneys. */
    static final int CHIMNEY = 27;
    private static final int HALL = 18;
    private static final int TOP = 16;
    private static final int LOW_WALK = 5;
    private static final int HIGH_WALK = 10;
    /** Half blocks the ramp climbs in one turn. */
    private static final int TURN = 32;
    private final BaseBuilder b;
    private final BasePalette p;
    private final int up;
    private final WallPattern hall;
    private final WallPattern rooms;
    private final WallPattern house;
    private final RoofPattern roof;
    private final List<Rooms> quarters;
    private final boolean vaulted;

    private FactoryPlan(BaseBuilder b, BasePlan plan, int shaft) {
        this.b = b;
        this.p = BasePalette.of(plan.look());
        this.up = shaft;
        this.vaulted = plan.version() >= 4;
        RandomSource random = RandomSource.create(plan.seed());
        WallPattern[] walls = WallPattern.values();
        int wall = random.nextInt(walls.length);
        this.hall = walls[wall];
        this.rooms = walls[(wall + 1 + random.nextInt(walls.length - 1)) % walls.length];
        this.house = walls[random.nextInt(walls.length)];
        this.roof = RoofPattern.values()[random.nextInt(RoofPattern.values().length)];
        List<Rooms> choice = new ArrayList<>(List.of(Rooms.DORMITORY, Rooms.ARMOURY, Rooms.RADIO, Rooms.OFFICE, Rooms.MESS));
        this.quarters = List.of(choice.remove(random.nextInt(choice.size())), choice.remove(random.nextInt(choice.size())));
        b.vary(plan.seed(), random.nextBoolean());
        b.dress(this.p);
    }

    static void build(BaseBuilder b, BasePlan plan, int shaft) {
        FactoryPlan factory = new FactoryPlan(b, plan, shaft);
        factory.assembly();
        factory.east();
        factory.north();
        factory.south();
        factory.hall();
        factory.walks();
        factory.doors();
        factory.yard();
        factory.ramp();
        factory.house();
        factory.troops();
    }

    private static BlockState air() {
        return Blocks.AIR.defaultBlockState();
    }

    static BlockState door(Direction.Axis axis) {
        return ModBlocks.ACHERON_DOOR.get().defaultBlockState().setValue(AcheronDoorBlock.AXIS, axis);
    }

    private static BlockState facing(Block block, Direction side) {
        return block.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, side);
    }

    /** A room dug in the rock: patterned walls that stand out toward the inside, beams and lamps above, lamps in the floor. */
    private void chamber(int x0, int z0, int x1, int z1, int y, int top, WallPattern pattern, boolean relief) {
        this.b.room(x0, y, z0, x1, top, z1, this.p.dark());
        this.b.box(x0 + 1, y, z0 + 1, x1 - 1, y, z1 - 1, this.p.floor());
        this.walls(pattern, x0, z0, x1, z1, y + 1, top - 1, relief, false);
        for (int x = x0 + 1; x < x1; x++) {
            for (int z = z0 + 1; z < z1; z++) {
                boolean rib = (x - x0) % 4 == 0;
                boolean light = (z - z0) % 4 == 2;
                if (rib) {
                    this.b.set(x, top, z, light ? this.p.lamp() : this.p.beam(Direction.Axis.Z));
                }

                if ((x - x0) % 6 == 3 && (z - z0) % 6 == 3) {
                    this.b.set(x, y, z, this.p.lamp());
                } else if ((x - x0) % 6 == 0 || (z - z0) % 6 == 0) {
                    this.b.set(x, y, z, this.p.plinth());
                }
            }
        }
    }

    private void walls(WallPattern pattern, int x0, int z0, int x1, int z1, int y0, int y1, boolean relief, boolean windows) {
        pattern.raise(this.b, this.p, x0, z0, x1, z0, y0, y1, Direction.SOUTH, windows, relief);
        pattern.raise(this.b, this.p, x0, z1, x1, z1, y0, y1, Direction.NORTH, windows, relief);
        pattern.raise(this.b, this.p, x0, z0, x0, z1, y0, y1, Direction.EAST, windows, relief);
        pattern.raise(this.b, this.p, x1, z0, x1, z1, y0, y1, Direction.WEST, windows, relief);
    }

    private void hall() {
        this.b.box(-HALL, -2, -HALL, HALL, -1, HALL, this.p.footing());
        for (int x = -HALL; x <= HALL; x++) {
            for (int z = -HALL; z <= HALL; z++) {
                int far = Math.max(Math.abs(x), Math.abs(z));
                boolean dark = far == 9 || far < 9 && (x == 0 || z == 0) || Math.abs(x) % 6 == 3 && far > 9 || Math.abs(z) % 6 == 3 && far > 9;
                this.b.set(x, 0, z, dark ? this.p.dark() : far < 9 ? this.p.plinth() : this.p.floor());
            }
        }

        this.b.box(-HALL + 1, 1, -HALL + 1, HALL - 1, TOP - 1, HALL - 1, air());
        this.walls(this.hall, -HALL, -HALL, HALL, HALL, 1, 4, true, false);
        this.walls(this.hall, -HALL, -HALL, HALL, HALL, 6, 9, false, false);
        this.walls(this.hall, -HALL, -HALL, HALL, HALL, 11, 15, false, false);
        for (int y = 5; y <= 10; y += 5) {
            this.ring(HALL, y, this.p.trim());
        }

        // Metal runs under glass from the vats to the middle.
        for (int i = 3; i <= 9; i++) {
            for (int sx = -1; sx <= 1; sx += 2) {
                for (int sz = -1; sz <= 1; sz += 2) {
                    this.b.set(sx * i, -1, sz * i, Blocks.LAVA.defaultBlockState());
                    this.b.set(sx * i, 0, sz * i, Blocks.ORANGE_STAINED_GLASS.defaultBlockState());
                    this.b.set(sx * (i + 1), 0, sz * i, this.p.trim());
                    this.b.set(sx * i, 0, sz * (i + 1), this.p.trim());
                }
            }
        }

        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                int x = sx * 13;
                int z = sz * 13;
                this.b.box(x - 2, 0, z - 2, x + 2, 0, z + 2, this.p.plinth());
                for (int y = 1; y <= 5; y++) {
                    this.b.disc(x, y, z, 2.9, y == 1 ? this.p.plinth() : y == 3 ? this.p.trim() : this.p.dark());
                }

                this.b.disc(x, 5, z, 1.5, Blocks.LAVA.defaultBlockState());
                this.b.box(x, 9, z, x, TOP - 1, z, this.p.pipe(Direction.Axis.Y));
                this.b.box(x - 1, 8, z, x + 1, 8, z, this.p.beam(Direction.Axis.X));
                this.b.set(x, 7, z, Blocks.IRON_BLOCK.defaultBlockState());
            }
        }

        // Four pillars, each with its valve toward the middle.
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int x = side.getStepX() * 11;
            int z = side.getStepZ() * 11;
            for (int i = -1; i <= 1; i++) {
                this.b.box(x + (x == 0 ? i : 0), 1, z + (z == 0 ? i : 0), x + (x == 0 ? i : 0), TOP - 1, z + (z == 0 ? i : 0), i == 0 ? this.p.dark() : this.p.beam(Direction.Axis.Y));
            }

            this.b.set(x, 2, z, ModBlocks.ACHERON_VALVE.get().defaultBlockState().setValue(AcheronValveBlock.FACING, side.getOpposite()));
            this.b.set(x, 4, z, this.p.lamp());
            this.b.set(x, 8, z, this.p.lamp());
            this.b.set(x, 13, z, this.p.lamp());
        }

        this.b.box(-HALL, TOP, -HALL, HALL, TOP, HALL, this.p.dark());
        for (int i = -16; i <= 16; i += 4) {
            this.b.box(i, TOP - 1, -HALL + 1, i, TOP - 1, HALL - 1, this.p.beam(Direction.Axis.Z));
            for (int z = -14; z <= 14; z += 7) {
                this.b.set(i, TOP, z, this.p.lamp());
                this.b.set(i, TOP - 1, z, this.p.lamp());
            }
        }

        for (int x : new int[]{-8, 8}) {
            for (int z : new int[]{-12, -4, 4, 12}) {
                this.b.set(x, 0, z, this.p.lamp());
                this.b.set(z, 0, x, this.p.lamp());
            }
        }

        this.b.box(-3, 1, -17, 3, 1, -14, this.p.plinth());
        this.b.box(-3, 1, -13, 3, 1, -13, this.p.slab(SlabType.BOTTOM));
        this.b.console(0, 2, -15, 15);
        this.b.chest(-3, 2, -16, Direction.SOUTH);
        this.b.chest(3, 2, -16, Direction.SOUTH);
        this.b.mark("HALL", 4, 1, 9);
    }

    private void ring(int r, int y, BlockState state) {
        this.b.box(-r, y, -r, r, y, -r, state);
        this.b.box(-r, y, r, r, y, r, state);
        this.b.box(-r, y, -r, -r, y, r, state);
        this.b.box(r, y, -r, r, y, r, state);
    }

    /** Two rounds along the walls, stairs between them, and two bridges high above the metal. */
    private void walks() {
        for (int y = LOW_WALK; y <= HIGH_WALK; y += HIGH_WALK - LOW_WALK) {
            for (int r = HALL - 2; r < HALL; r++) {
                this.ring(r, y, this.p.slab(SlabType.TOP));
            }

            for (int i = -12; i <= 12; i += 8) {
                for (int side = -1; side <= 1; side += 2) {
                    this.b.set(side * (HALL - 2), y, i, this.p.lamp());
                    this.b.set(i, y, side * (HALL - 2), this.p.lamp());
                }
            }
        }

        for (int side = -1; side <= 1; side += 2) {
            this.b.box(side * 6, HIGH_WALK, -HALL + 3, side * 6, HIGH_WALK, HALL - 3, this.p.slab(SlabType.TOP));
            this.b.box(side * 7, HIGH_WALK, -HALL + 3, side * 7, HIGH_WALK, HALL - 3, this.p.grate());
            for (int z = -8; z <= 8; z += 8) {
                this.b.box(side * 8, HIGH_WALK, z, side * 8, TOP - 1, z, this.p.beam(Direction.Axis.Y));
                this.b.set(side * 8, HIGH_WALK, z, this.p.lamp());
            }
        }

        this.climb(-HALL + 2, 1);
        this.climb(HALL - 2, LOW_WALK + 1);
        this.b.mark("LOW_WALK", -17, LOW_WALK + 1, 6);
        this.b.mark("HIGH_WALK", 6, HIGH_WALK + 1, 0);
    }

    /** Five steps north, from this height to the walk above. */
    private void climb(int x, int y) {
        for (int i = 0; i < 5; i++) {
            int z = -4 - i;
            if (i > 0) {
                this.b.box(x, y, z, x, y + i - 1, z, this.p.dark());
            }

            this.b.set(x, y + i, z, this.p.stairs(Direction.NORTH, net.minecraft.world.level.block.state.properties.Half.BOTTOM));
            this.b.box(x, y + i + 1, z, x, y + i + 3, z, air());
        }

        this.b.box(x, y + 4, -3, x, y + 4, -3, air());
    }

    /** The ways out of the hall; whatever stands out of the walls makes room. */
    private void doors() {
        this.b.box(-HALL, 1, -1, -HALL + 1, 3, 1, air());
        this.b.box(-HALL, 1, -1, -HALL, 3, 1, door(Direction.Axis.Z));
        this.b.box(-HALL - 1, 1, -1, -HALL - 1, 3, 1, air());
        this.b.box(HALL - 1, 1, -1, HALL + 1, 3, 1, air());
        this.b.box(HALL, 1, -1, HALL, 3, 1, door(Direction.Axis.Z));
        this.b.box(-1, 1, HALL - 1, 1, 3, HALL + 1, air());
        this.b.box(-1, 1, HALL, 1, 3, HALL, door(Direction.Axis.X));
        this.b.box(5, 1, -HALL - 1, 7, 3, -HALL + 1, air());
        this.b.box(5, 1, -HALL, 7, 3, -HALL, door(Direction.Axis.X));
        for (int side = -1; side <= 1; side += 2) {
            this.b.box(side * 6, 6, -HALL - 1, side * 6, 8, -HALL, air());
            this.b.box(side * (HALL - 1), 0, 0, side * (HALL - 1), 0, 0, this.p.lamp());
        }

        this.b.box(-4, 7, -HALL, 4, 8, -HALL, this.p.glass());
        this.b.box(-4, 7, -HALL - 1, 4, 8, -HALL - 1, air());
        // From the walk one sees the line at work.
        for (int z = -14; z <= 14; z += 4) {
            this.b.box(-HALL, 7, z, -HALL, 8, z + 1, this.p.glass());
            this.b.box(-HALL - 1, 7, z, -HALL - 1, 8, z + 1, air());
        }
    }

    /** Two belts under their gantries; at each station the suit has one piece more. */
    private void assembly() {
        int x0 = -39;
        int x1 = -HALL;
        this.chamber(x0, -15, x1, 15, 0, 10, this.rooms, true);
        for (int belt = 0; belt < 2; belt++) {
            int x = belt == 0 ? -33 : -25;
            for (int z = -11; z <= 11; z++) {
                this.b.set(x - 1, 1, z, this.p.slab(SlabType.BOTTOM));
                this.b.set(x + 1, 1, z, this.p.slab(SlabType.BOTTOM));
                this.b.set(x, 1, z, z % 2 == 0 ? this.p.dark() : this.p.field());
            }

            for (int end = -12; end <= 12; end += 24) {
                this.b.box(x - 1, 1, end, x + 1, 2, end, this.p.dark());
                this.b.set(x, 2, end, this.p.lamp());
            }

            for (int i = 0; i < 5; i++) {
                int z = (belt == 0 ? 1 : -1) * (-10 + 5 * i);
                this.b.suit(x, 2, z, belt == 0 ? Direction.EAST : Direction.WEST, i);
                if (i < 4) {
                    int at = z + (belt == 0 ? 2 : -2);
                    this.b.box(x - 2, 1, at, x - 2, 6, at, this.p.beam(Direction.Axis.Y));
                    this.b.box(x + 2, 1, at, x + 2, 6, at, this.p.beam(Direction.Axis.Y));
                    this.b.box(x - 2, 7, at, x + 2, 7, at, this.p.beam(Direction.Axis.X));
                    this.b.set(x, 7, at, this.p.lamp());
                    // The arm: down from the beam, its tip toward the piece.
                    this.b.box(x, 5, at, x, 6, at, this.p.pipe(Direction.Axis.Y));
                    this.b.set(x, 4, at, Blocks.IRON_BLOCK.defaultBlockState());
                    this.b.set(x, 3, at, Blocks.LIGHTNING_ROD.defaultBlockState().setValue(net.minecraft.world.level.block.LightningRodBlock.FACING, Direction.DOWN));
                }
            }
        }

        Block[] tools = {Blocks.SMITHING_TABLE, Blocks.ANVIL, Blocks.BLAST_FURNACE, Blocks.GRINDSTONE, Blocks.CRAFTING_TABLE};
        for (int x = -36; x <= -21; x += 3) {
            this.b.set(x, 1, -13, tools[Math.floorMod(x / 3, tools.length)].defaultBlockState());
            this.b.box(x, 1, 13, x + 1, 1 + this.b.pick(x, 1, 13, 2), 13, this.p.crate());
        }

        this.b.room(Rooms.WORKSHOP, -37, 1, 0, Direction.EAST);
        this.b.mark("ASSEMBLY", -29, 1, 0);
    }

    /** A corridor, stores to the south of it and the laboratory to the north. */
    private void east() {
        this.chamber(HALL, 2, 39, 16, 0, 6, this.rooms, true);
        this.chamber(HALL, -16, 39, -2, 0, 6, this.hall, true);
        this.chamber(HALL, -2, 39, 2, 0, 5, this.rooms, false);
        this.b.box(26, 1, 2, 27, 2, 3, air());
        this.b.box(26, 1, -3, 27, 2, -2, air());
        this.b.box(36, 1, -1, 38, 2, 1, this.p.crate());
        // Stores: rows of crates one can walk between.
        for (int z = 7; z <= 13; z += 3) {
            for (int x = 21; x <= 36; x++) {
                if (x % 6 != 2) {
                    int high = 1 + this.b.pick(x / 2, 3, z, 3);
                    this.b.box(x, 1, z, x, high, z, this.b.pick(x, 5, z, 5) == 0 ? Blocks.BARREL.defaultBlockState() : this.p.crate());
                }
            }
        }

        this.b.room(Rooms.STORAGE, 37, 1, 9, Direction.WEST);
        this.b.room(Rooms.STORAGE, 37, 1, 12, Direction.WEST);
        this.b.mark("STORAGE", 27, 1, 5);
        // Laboratory: glass columns with something in them, benches, screens.
        for (int x = 22; x <= 34; x += 6) {
            this.b.box(x - 1, 1, -13, x + 1, 1, -11, this.p.plinth());
            this.b.box(x - 1, 2, -13, x + 1, 4, -11, this.p.glass());
            this.b.box(x - 1, 5, -13, x + 1, 5, -11, this.p.trim());
            if (x == 28) {
                this.b.box(x, 2, -12, x, 4, -12, air());
                this.b.suit(x, 2, -12, Direction.SOUTH, 4);
            } else {
                this.b.box(x, 2, -12, x, 4, -12, Blocks.WATER.defaultBlockState());
            }

            this.b.set(x, 1, -12, this.p.lamp());
        }

        for (int x = 21; x <= 35; x++) {
            if (x % 7 != 4) {
                this.b.set(x, 1, -7, x % 3 == 0 ? this.p.dark() : this.p.slab(SlabType.TOP));
                if (x % 3 == 0) {
                    this.b.set(x, 2, -7, x % 2 == 0 ? Blocks.BREWING_STAND.defaultBlockState() : facing(ModBlocks.ACHERON_SCREEN.get(), Direction.SOUTH));
                }
            }
        }

        this.b.room(Rooms.LABORATORY, 37, 1, -9, Direction.WEST);
        this.b.mark("LABORATORY", 27, 1, -5);
    }

    /** The control room looks down on the hall; the vault is under its feet, behind a grid. */
    private void north() {
        this.chamber(-9, -29, 9, -HALL, 0, 5, this.rooms, false);
        this.chamber(-9, -29, 9, -HALL, 5, 11, this.hall, true);
        for (int side = -1; side <= 1; side += 2) {
            if (!this.vaulted) {
                this.b.box(side * 3, 1, -28, side * 3, 4, -23, this.p.dark());
                this.b.box(side * 3, 1, -25, side * 3, 2, -25, air());
            }

            this.b.chest(side * 8, 1, -27, side < 0 ? Direction.EAST : Direction.WEST);
            if (!this.vaulted) {
                this.b.chest(side * 2, 1, -28, Direction.SOUTH);
            }

            this.b.box(side * 7, 1, -28, side * 5, 1 + this.b.pick(side, 1, -28, 2), -28, this.p.crate());
            this.b.box(Math.min(side * 5, side * 7), 1, -28, Math.max(side * 5, side * 7), 1, -28, this.p.crate());
        }

        this.b.box(-8, 1, -21, 8, 3, -21, ModBlocks.ACHERON_LASER.get().defaultBlockState().setValue(AcheronLaserBlock.AXIS, Direction.Axis.X));
        this.b.box(-8, 4, -21, 8, 4, -21, this.p.dark());
        if (this.vaulted) {
            this.b.vault(-3, 0, -29, 3, 5, -23);
            this.b.vaultDoor(0, 1, -23, 1, 3, -23, Direction.Axis.X);
            this.b.set(-1, 4, -26, this.p.lamp());
            this.b.set(1, 4, -26, this.p.lamp());
            this.b.chest(-2, 1, -28, Direction.SOUTH, BaseBuilder.VAULT_LOOT);
            this.b.chest(0, 1, -28, Direction.SOUTH, BaseBuilder.VAULT_LOOT);
            this.b.chest(2, 1, -28, Direction.SOUTH, BaseBuilder.VAULT_LOOT);
        }

        this.b.mark("VAULT", 0, 1, -25);
        for (int x = -5; x <= 5; x++) {
            this.b.set(x, 6, -28, this.p.dark());
            this.b.set(x, 7, -28, facing(ModBlocks.ACHERON_SCREEN.get(), Direction.SOUTH));
            this.b.set(x, 8, -28, x % 3 == 0 ? this.p.lamp() : facing(ModBlocks.ACHERON_SCREEN.get(), Direction.SOUTH));
            this.b.set(x, 9, -28, this.p.trim());
            if (Math.abs(x) <= 4) {
                this.b.set(x, 6, -20, x % 2 == 0 ? this.p.dark() : this.p.slab(SlabType.TOP));
            }
        }

        this.b.set(0, 6, -26, this.p.stairs(Direction.SOUTH, net.minecraft.world.level.block.state.properties.Half.BOTTOM));
        this.b.box(-1, 6, -24, 1, 6, -23, this.p.panel());
        this.b.set(8, 7, -24, facing(ModBlocks.ACHERON_SWITCH.get(), Direction.WEST));
        this.b.room(Rooms.RADIO, -8, 6, -26, Direction.EAST);
        this.b.mark("CONTROL", 4, 6, -23);
    }

    /** Between the ramp and the hall, with the quarters on both sides. */
    private void south() {
        for (int side = 0; side < 2; side++) {
            int x0 = side == 0 ? -HALL : 2;
            int x1 = side == 0 ? -2 : HALL;
            this.chamber(x0, HALL, x1, 27, 0, 5, this.rooms, false);
            this.quarters.get(side).furnish(this.b, this.p, x0 + 1, HALL + 1, x1 - 1, 26, 1);
        }

        this.chamber(-2, HALL, 2, 28, 0, 5, this.hall, false);
        for (int side = -1; side <= 1; side += 2) {
            this.b.box(side * 2, 1, 22, side * 2, 2, 23, air());
        }
    }

    private void yard() {
        int y = this.up;
        this.b.box(-YARD_SIDE, y + 1, YARD_NORTH, YARD_SIDE, y + 11, YARD_SOUTH, air());
        for (int x = -YARD_SIDE; x <= YARD_SIDE; x++) {
            for (int z = YARD_NORTH; z <= YARD_SOUTH; z++) {
                boolean way = Math.abs(x) <= 2 && z > RAMP;
                boolean line = Math.floorMod(x, 8) == 0 || Math.floorMod(z, 8) == 0;
                this.b.set(x, y, z, way ? Math.abs(x) == 2 ? this.p.plinth() : this.p.trim() : line ? this.p.plinth() : this.p.floor());
                if (Math.max(Math.abs(x), Math.abs(z - RAMP)) > 6) {
                    this.b.footing(x, y - 1, z, 10, this.p.footing());
                }
            }
        }

        // A low wall with lamps on it, open to the south.
        this.house.raise(this.b, this.p, -YARD_SIDE, YARD_NORTH, YARD_SIDE, YARD_NORTH, y + 1, y + 3, Direction.NORTH, false, false);
        this.house.raise(this.b, this.p, -YARD_SIDE, YARD_NORTH, -YARD_SIDE, YARD_SOUTH, y + 1, y + 3, Direction.WEST, false, false);
        this.house.raise(this.b, this.p, YARD_SIDE, YARD_NORTH, YARD_SIDE, YARD_SOUTH, y + 1, y + 3, Direction.EAST, false, false);
        this.house.raise(this.b, this.p, -YARD_SIDE, YARD_SOUTH, -4, YARD_SOUTH, y + 1, y + 3, Direction.SOUTH, false, false);
        this.house.raise(this.b, this.p, 4, YARD_SOUTH, YARD_SIDE, YARD_SOUTH, y + 1, y + 3, Direction.SOUTH, false, false);
        for (int i = 0; i <= 32; i++) {
            for (int side = -1; side <= 1; side += 2) {
                this.b.set(side * YARD_SIDE, y + 4, YARD_NORTH + i, i % 8 == 0 ? this.p.lamp() : this.p.slab(SlabType.BOTTOM));
            }

            this.b.set(i - 16, y + 4, YARD_NORTH, i % 8 == 0 ? this.p.lamp() : this.p.slab(SlabType.BOTTOM));
        }

        for (int side = -1; side <= 1; side += 2) {
            this.b.box(side * 4, y + 1, YARD_SOUTH, side * 4, y + 5, YARD_SOUTH, this.p.beam(Direction.Axis.Y));
            this.b.set(side * 4, y + 6, YARD_SOUTH, this.p.lamp());
            this.tank(side * 12, y + 1, 34);
            for (int z = 40; z <= 43; z++) {
                this.b.box(side * 13, y + 1, z, side * 13 + 1, y + 1 + this.b.pick(side, z, 7, 3), z, this.p.crate());
            }
        }

        this.b.box(-3, y + 6, YARD_SOUTH, 3, y + 6, YARD_SOUTH, this.p.beam(Direction.Axis.X));
        this.chimney(-10, 20, CHIMNEY - 1);
        this.chimney(0, 19, CHIMNEY - 6);
        this.chimney(10, 20, CHIMNEY - 3);
        // From the chimneys to the house.
        for (int x : new int[]{-3, 3}) {
            this.b.box(x, y + 2, 22, x, y + 2, 26, this.p.pipe(Direction.Axis.Z));
        }

        this.b.box(-7, y + 3, 20, 7, y + 3, 20, this.p.pipe(Direction.Axis.X));
        this.chimneyFoot(0, 19);
        this.b.mark("YARD", 0, y + 1, 43);
    }

    private void chimneyFoot(int x, int z) {
        this.b.disc(x, this.up + 3, z, 2.9, this.p.trim());
    }

    /** Narrower as it goes up, a fire inside its mouth: the smoke shows from far away. */
    private void chimney(int x, int z, int high) {
        int y = this.up;
        this.b.box(x - 3, y + 1, z - 3, x + 3, y + 1, z + 3, this.p.plinth());
        for (int h = 2; h <= high; h++) {
            double radius = h < 5 ? 2.9 : h < high * 2 / 3 ? 2.3 : 1.5;
            boolean band = h % 6 == 4 || h == high;
            this.b.disc(x, y + h, z, radius, band ? this.p.trim() : h % 6 == 1 ? this.p.dark() : h < 6 ? this.p.plinth() : this.p.footing());
            if (h % 6 == 4 && h > 5) {
                this.b.set(x, y + h, z + (radius > 2.0 ? 2 : 1), this.p.lamp());
            }
        }

        this.b.set(x, y + high - 2, z, Blocks.HAY_BLOCK.defaultBlockState());
        this.b.set(x, y + high - 1, z, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.SIGNAL_FIRE, true));
        this.b.set(x, y + high, z, air());
    }

    private void tank(int x, int y, int z) {
        for (int i = -3; i <= 3; i++) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dy = 0; dy <= 4; dy++) {
                    int far = dx * dx + (dy - 2) * (dy - 2);
                    if (far <= 5) {
                        this.b.set(x + dx, y + dy, z + i, Math.abs(i) == 3 ? this.p.dark() : i == 0 ? this.p.trim() : this.p.field());
                    }
                }
            }
        }

        this.b.set(x, y + 5, z, this.p.lamp());
        this.b.box(x - 2, y, z - 2, x + 2, y, z - 2, this.p.beam(Direction.Axis.X));
        this.b.box(x - 2, y, z + 2, x + 2, y, z + 2, this.p.beam(Direction.Axis.X));
    }

    /** Half blocks from the bottom at which the ramp passes over this cell for the first time. */
    private static int step(int dx, int dz) {
        int m = Math.max(Math.abs(dx), Math.abs(dz));
        int along = dz == -m ? dx + m : dx == m ? 3 * m + dz : dz == m ? 5 * m - dx : 7 * m - dz;
        double part = along / (8.0 * m) - 6.0 / TURN;
        return (int)Math.floor((part + 1.0) % 1.0 * TURN + 1.0E-6);
    }

    /** Three blocks wide around a core, half a block up at every step: no ladder, no jump. */
    private void ramp() {
        int last = 2 * this.up - 1;
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                int m = Math.max(Math.abs(dx), Math.abs(dz));
                int x = dx;
                int z = RAMP + dz;
                boolean corner = Math.abs(dx) == m && Math.abs(dz) == m;
                boolean middle = dx == 0 || dz == 0;
                this.b.set(x, -1, z, this.p.footing());
                this.b.set(x, 0, z, m == 6 ? this.p.plinth() : m == 4 && (dx + dz) % 4 == 0 ? this.p.lamp() : this.p.floor());
                if (m == 6 || m <= 2) {
                    for (int y = 1; y <= this.up; y++) {
                        BlockState state = m < 2 ? this.p.footing()
                            : corner ? this.p.beam(Direction.Axis.Y)
                            : y % 8 == 0 ? this.p.trim()
                            : middle && (m == 2 ? y % 5 == 3 : y % 8 == 4) ? this.p.lamp()
                            : m == 6 && y % 8 == 7 || m == 2 && y % 5 == 0 ? this.p.dark() : m == 6 ? this.p.field() : this.p.plinth();
                        this.b.set(x, y, z, state);
                    }

                    continue;
                }

                int step = step(dx, dz);
                int highest = step + (last - step) / TURN * TURN;
                for (int y = 1; y <= this.up; y++) {
                    int over = 2 * (y - 1);
                    boolean low = Math.floorMod(over, TURN) == step && over <= last;
                    boolean high = Math.floorMod(over + 1, TURN) == step && over + 1 <= last;
                    // What is too low to walk under is filled.
                    boolean under = step < 6 && over + 1 < step;
                    this.b.set(x, y, z, low ? this.p.slab(SlabType.BOTTOM) : high ? this.p.slab(SlabType.TOP) : under ? this.p.dark() : air());
                }

                if (last - highest > 6) {
                    this.b.set(x, this.up, z, this.p.floor());
                }
            }
        }

        this.b.box(-1, 1, RAMP - 6, 1, 3, RAMP - 5, air());
        this.b.mark("RAMP", 0, 1, RAMP - 5);
    }

    private void house() {
        int y = this.up;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int nx = side.getStepX() * 6;
            int nz = side.getStepZ() * 6;
            this.house.raise(this.b, this.p, nx == 0 ? -6 : nx, RAMP + (nx == 0 ? nz : -6), nx == 0 ? 6 : nx, RAMP + (nx == 0 ? nz : 6), y + 1, y + 6, side, true, true);
        }

        this.roof.cover(this.b, this.p, -6, RAMP - 6, 6, RAMP + 6, y + 7, false);
        this.b.box(-2, y + 1, RAMP + 6, 2, y + 4, RAMP + 8, air());
        for (int side = -1; side <= 1; side += 2) {
            this.b.box(side * 2, y + 1, RAMP + 6, side * 2, y + 4, RAMP + 7, this.p.beam(Direction.Axis.Y));
            this.b.set(side * 2, y + 3, RAMP + 7, this.p.lamp());
        }

        this.b.box(-1, y + 4, RAMP + 6, 1, y + 4, RAMP + 7, this.p.trim());
        this.b.box(0, y + 1, RAMP, 0, y + 6, RAMP, this.p.beam(Direction.Axis.Y));
        this.b.set(0, y + 3, RAMP, this.p.lamp());
        this.b.set(0, y + 6, RAMP, this.p.lamp());
    }

    private void troops() {
        this.b.guard(-6, 1, 4, AcheronKind.SOLDIER, new int[][]{{-7, 1, 7}, {-7, 1, -7}, {7, 1, -7}, {7, 1, 7}});
        this.b.guard(6, 1, 4, AcheronKind.SOLDIER, new int[][]{{7, 1, -7}, {7, 1, 7}, {-7, 1, 7}, {-7, 1, -7}});
        this.b.guard(-5, 1, -6, AcheronKind.MORTAR);
        this.b.guard(5, 1, -6, AcheronKind.MORTAR);
        this.b.guard(-2, 1, 14, AcheronKind.SHIELD);
        this.b.guard(2, 1, 14, AcheronKind.SHIELD);
        this.b.guard(0, 1, 0, AcheronKind.JAMMER);
        this.b.guard(-5, 1, -15, AcheronKind.TURRET);
        this.b.guard(5, 1, -14, AcheronKind.TURRET);
        this.b.guard(-17, LOW_WALK + 1, 12, AcheronKind.SNIPER);
        this.b.guard(17, LOW_WALK + 1, 12, AcheronKind.SNIPER);
        this.b.guard(3, 6, -25, AcheronKind.CAPTAIN);
        this.b.guard(-29, 1, -6, AcheronKind.TECHNICIAN);
        this.b.guard(-29, 1, 6, AcheronKind.TECHNICIAN);
        this.b.guard(28, 1, 5, AcheronKind.SOLDIER, new int[][]{{21, 1, 5}, {35, 1, 5}});
        this.b.guard(30, 1, -5, AcheronKind.TECHNICIAN);
        int y = this.up + 1;
        this.b.guard(-7, y, 42, AcheronKind.SOLDIER, new int[][]{{-8, y, 44}, {8, y, 44}});
        this.b.guard(7, y, 42, AcheronKind.HOUND);
        this.b.guard(-6, y, 24, AcheronKind.SOLDIER);
        this.b.guard(0, y + 12, 44, AcheronKind.SCOUT);
    }
}
