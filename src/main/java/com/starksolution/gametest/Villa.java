package com.starksolution.gametest;

import com.starksolution.registry.ModBlocks;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/**
 * Development only: the house of the pictures and the films. A headland of rock over the sea, facing west for the sunset,
 * and on it a white villa on three levels: the hall with the suits in lit cases and a terrace with a pool and a pad,
 * a study on top, and the laboratory dug into the cliff, with the dressing platform and a way out over the sea.
 * The sea is towards -x. Heights are counted from the floor of the hall.
 */
final class Villa {
    /** The middle of the hall's west glass, at the height of its floor. */
    static final BlockPos ORIGIN = new BlockPos(16, 88, -368);
    static final String[] GALLERY = {"mark_2", "mark_3", "mark_5", "mark_17", "mark_42", "war_machine_mk2", "iron_patriot"};
    static final int[] CASES = {-13, -10, -7, -4, -1, 2, 5};
    static final String PLATFORM_SUIT = "mark_85";
    private static final int SEA = 63;
    private static final int FLOOR = -1;
    private static final int LAB = -9;
    private static final int ROOF = 6;
    private static final int STUDY_ROOF = 12;
    private final ServerLevel level;
    private final SimplexNoise noise = new SimplexNoise(RandomSource.create(2026L));
    private final List<BlockPos> panes = new ArrayList<>();
    final Map<String, BlockPos> marks = new LinkedHashMap<>();

    private Villa(ServerLevel level) {
        this.level = level;
    }

    static Villa build(ServerLevel level) {
        Villa villa = new Villa(level);
        villa.cliff();
        villa.hall();
        villa.terrace();
        villa.study();
        villa.lab();
        villa.stairs();
        villa.garden();
        villa.connect();
        return villa;
    }

    // ---- placing

    private BlockPos at(int x, int y, int z) {
        return ORIGIN.offset(x, y, z);
    }

    private void put(int x, int y, int z, BlockState state) {
        BlockPos pos = this.at(x, y, z);
        this.level.setBlock(pos, state, 2);
        if (state.getBlock() instanceof net.minecraft.world.level.block.IronBarsBlock) {
            this.panes.add(pos);
        }
    }

    private void put(int x, int y, int z, Block block) {
        this.put(x, y, z, block.defaultBlockState());
    }

    private void box(int x0, int y0, int z0, int x1, int y1, int z1, Block block) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
            for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) {
                for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
                    this.put(x, y, z, block);
                }
            }
        }
    }

    private static BlockState stairs(Block block, Direction facing, boolean top) {
        return block.defaultBlockState().setValue(StairBlock.FACING, facing).setValue(StairBlock.HALF, top ? Half.TOP : Half.BOTTOM);
    }

    private static BlockState slab(Block block, boolean top) {
        return block.defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM);
    }

    private static BlockState facing(Block block, Direction facing) {
        BlockState state = block.defaultBlockState();
        return state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? state.setValue(BlockStateProperties.HORIZONTAL_FACING, facing) : state;
    }

    /** Never a flat wall: white blocks of a few kinds, mixed by a pattern that does not repeat. */
    private Block white(int x, int y, int z) {
        int pick = Math.floorMod(Mth.murmurHash3Mixer(x * 73856093 ^ y * 19349663 ^ z * 83492791), 20);
        return pick < 9 ? Blocks.SMOOTH_QUARTZ : pick < 12 ? Blocks.QUARTZ_BRICKS : pick < 15 ? Blocks.CALCITE : pick < 18 ? Blocks.POLISHED_DIORITE : Blocks.WHITE_CONCRETE;
    }

    private Block rock(int x, int y, int z) {
        double n = this.noise.getValue((ORIGIN.getX() + x) * 0.11 + y * 0.07, (ORIGIN.getZ() + z) * 0.11 - y * 0.05);
        int pick = Math.floorMod(Mth.murmurHash3Mixer(x * 31 + y * 1013 + z * 7919), 16);
        int height = ORIGIN.getY() + y;
        if (height < SEA + 3) {
            return pick < 6 ? Blocks.TUFF : pick < 11 ? Blocks.ANDESITE : pick < 13 ? Blocks.MOSSY_COBBLESTONE : Blocks.STONE;
        }

        if (n > 0.45) {
            return pick < 10 ? Blocks.CALCITE : Blocks.DIORITE;
        }

        if (n < -0.5) {
            return pick < 8 ? Blocks.TUFF : Blocks.DEEPSLATE;
        }

        return pick < 8 ? Blocks.STONE : pick < 12 ? Blocks.ANDESITE : pick < 14 ? Blocks.COBBLESTONE : Blocks.GRAVEL;
    }

    // ---- the rock

    /** Where the cliff ends towards the sea, along z: straight under the house, ragged further away. */
    private double edge(int z) {
        double ragged = -7.0 + 3.0 * this.noise.getValue(0.0, z * 0.09) + 1.5 * this.noise.getValue(5.0, z * 0.31);
        double straight = Mth.clamp((Math.abs(z) - 16) / 6.0, 0.0, 1.0);
        return Mth.lerp(straight, -5.0, ragged);
    }

    private void cliff() {
        int west = -34;
        int east = 48;
        int north = -36;
        int south = 36;
        int top = -1;
        int[][] ground = new int[east - west + 1][south - north + 1];
        int[][] height = new int[east - west + 1][south - north + 1];
        for (int x = west; x <= east; x++) {
            for (int z = north; z <= south; z++) {
                int wx = ORIGIN.getX() + x;
                int wz = ORIGIN.getZ() + z;
                this.level.getChunk(wx >> 4, wz >> 4);
                ground[x - west][z - north] = this.level.getHeight(Heightmap.Types.OCEAN_FLOOR, wx, wz) - 1 - ORIGIN.getY();
            }
        }

        for (int x = west; x <= east; x++) {
            for (int z = north; z <= south; z++) {
                int natural = ground[x - west][z - north];
                double ends = smooth((Math.abs(z) - 22) / 14.0);
                double inland = smooth((x - 24) / 22.0);
                double rough = 1.2 * this.noise.getValue(x * 0.13, z * 0.13);
                double edge = this.edge(z);
                double h;
                if (x >= edge) {
                    h = top + rough * Math.max(ends, inland) * 2.0;
                } else {
                    double d = edge - x;
                    boolean straight = Math.abs(z) <= 16;
                    h = top - (straight ? d * d * 9.0 + d * 3.0 : d * d * 2.0 + d * 3.5) + 2.5 * this.noise.getValue(x * 0.3, z * 0.3);
                }

                double fade = Math.max(ends, inland);
                h = Mth.lerp(fade, h, natural);
                height[x - west][z - north] = (int)Math.round(Math.max(h, natural));
            }
        }

        // Two rocks standing in the sea.
        int[][] stacks = {{-17, 9, 3, -12}, {-14, -21, 2, -19}};
        for (int[] stack : stacks) {
            for (int x = stack[0] - stack[2] - 1; x <= stack[0] + stack[2] + 1; x++) {
                for (int z = stack[1] - stack[2] - 1; z <= stack[1] + stack[2] + 1; z++) {
                    double r = Math.hypot(x - stack[0], z - stack[1]) + this.noise.getValue(x * 0.5, z * 0.5);
                    if (r <= stack[2] && x >= west && z >= north) {
                        int peak = stack[3] - (int)Math.round(r * 2.0);
                        height[x - west][z - north] = Math.max(height[x - west][z - north], peak);
                    }
                }
            }
        }

        for (int x = west; x <= east; x++) {
            for (int z = north; z <= south; z++) {
                int h = height[x - west][z - north];
                int natural = ground[x - west][z - north];
                boolean steep = false;
                for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    int nx = x + d[0] - west;
                    int nz = z + d[1] - north;
                    if (nx >= 0 && nz >= 0 && nx < height.length && nz < height[0].length && height[nx][nz] < h - 2) {
                        steep = true;
                    }
                }

                boolean dry = ORIGIN.getY() + h >= SEA;
                for (int y = natural + 1; y <= h; y++) {
                    int depth = h - y;
                    BlockState state;
                    if (!steep && dry && depth == 0) {
                        state = Blocks.GRASS_BLOCK.defaultBlockState();
                    } else if (!steep && dry && depth <= 3) {
                        state = Blocks.DIRT.defaultBlockState();
                    } else {
                        state = this.rock(x, y, z).defaultBlockState();
                    }

                    this.put(x, y, z, state);
                }

                // What stood there before goes: trees, grass, sand bars.
                for (int y = h + 1; y <= STUDY_ROOF + 18; y++) {
                    boolean water = ORIGIN.getY() + y < SEA;
                    BlockPos pos = this.at(x, y, z);
                    if (water || !this.level.getBlockState(pos).isAir()) {
                        this.put(x, y, z, water ? Blocks.WATER : Blocks.AIR);
                    }
                }
            }
        }
    }

    private static double smooth(double t) {
        t = Mth.clamp(t, 0.0, 1.0);
        return t * t * (3.0 - 2.0 * t);
    }

    // ---- the hall and its gallery

    private void hall() {
        int x0 = -4;
        int x1 = 11;
        int z0 = -14;
        int z1 = 7;
        // Floor: light stone with a dark border, lights in front of every case.
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean border = x == x0 || x == x1 || z == z0 || z == z1;
                this.put(x, FLOOR, z, border ? Blocks.POLISHED_DEEPSLATE : (x + z) % 2 == 0 ? Blocks.POLISHED_DIORITE : Blocks.SMOOTH_QUARTZ);
                this.put(x, FLOOR - 1, z, Blocks.SMOOTH_STONE);
                for (int y = 0; y < ROOF; y++) {
                    this.put(x, y, z, Blocks.AIR);
                }
            }
        }

        // Roof, wider than the hall: a shade over the glass.
        for (int x = x0 - 2; x <= x1 + 1; x++) {
            for (int z = z0 - 1; z <= z1 + 1; z++) {
                boolean rim = x == x0 - 2 || x == x1 + 1 || z == z0 - 1 || z == z1 + 1;
                boolean light = !rim && Math.floorMod(x, 4) == 1 && Math.floorMod(z, 4) == 2 && x > x0 && x < x1;
                this.put(x, ROOF, z, rim ? Blocks.SMOOTH_QUARTZ : light ? Blocks.SEA_LANTERN : Blocks.SMOOTH_QUARTZ);
                if (rim) {
                    this.put(x, ROOF + 1, z, slab(Blocks.SMOOTH_QUARTZ_SLAB, false));
                    this.put(x, ROOF - 1, z, x == x0 - 2 || x == x1 + 1 ? slab(Blocks.POLISHED_DEEPSLATE_SLAB, true) : Blocks.AIR.defaultBlockState());
                }
            }
        }

        // West: all glass, between thin white posts, with the way out to the terrace in the middle.
        for (int z = z0; z <= z1; z++) {
            for (int y = 0; y < ROOF; y++) {
                boolean post = Math.floorMod(z - z0, 4) == 0 || z == z1;
                boolean door = z >= -1 && z <= 1 && y <= 2;
                this.put(x0, y, z, post ? Blocks.QUARTZ_PILLAR.defaultBlockState() : door ? Blocks.AIR.defaultBlockState() : Blocks.GLASS.defaultBlockState());
            }
        }

        // The other walls: white of many kinds, posts that stand out, a ledge at mid height and slits of glass.
        for (int x = x0 + 1; x <= x1; x++) {
            for (int z : new int[]{z0, z1}) {
                for (int y = 0; y < ROOF; y++) {
                    boolean slit = y >= 1 && y <= 4 && Math.floorMod(x, 5) == 2 && x < x1 - 1;
                    this.put(x, y, z, slit ? Blocks.GLASS.defaultBlockState() : this.white(x, y, z).defaultBlockState());
                }

                int out = z == z0 ? -1 : 1;
                this.put(x, 3, z + out, stairs(Blocks.QUARTZ_STAIRS, z == z0 ? Direction.NORTH : Direction.SOUTH, true));
                if (Math.floorMod(x, 5) == 0) {
                    for (int y = 0; y < ROOF; y++) {
                        this.put(x, y, z + out, Blocks.QUARTZ_PILLAR);
                    }
                }

                this.put(x, 0, z + out, stairs(Blocks.POLISHED_ANDESITE_STAIRS, z == z0 ? Direction.SOUTH : Direction.NORTH, false));
            }
        }

        for (int z = z0; z <= z1; z++) {
            for (int y = 0; y < ROOF; y++) {
                this.put(x1, y, z, this.white(x1, y, z));
                this.put(x1 + 1, y, z, Math.floorMod(z, 3) == 0 ? Blocks.QUARTZ_PILLAR.defaultBlockState() : this.white(x1 + 1, y, z).defaultBlockState());
            }
        }

        // The way in from the garden, on the south side.
        this.box(6, 0, z0, 7, 2, z0, Blocks.AIR);
        this.put(5, 0, z0 - 1, Blocks.AIR);
        this.put(8, 0, z0 - 1, Blocks.AIR);

        // The gallery: cases against the east wall, lit from the floor and the ceiling, posts between them.
        for (int i = 0; i < CASES.length; i++) {
            int z = CASES[i];
            BlockPos lower = this.at(x1 - 1, 0, z);
            BlockState hall = ModBlocks.HALL_OF_ARMOR.get().defaultBlockState().setValue(com.starksolution.block.HallOfArmorBlock.FACING, Direction.WEST);
            this.level.setBlock(lower, hall, 2);
            this.level.setBlock(lower.above(), hall.setValue(com.starksolution.block.HallOfArmorBlock.HALF, DoubleBlockHalf.UPPER), 3);
            VisualCheck.fill(this.level, lower, TestSuits.suit(GALLERY[i]));
            this.put(x1 - 2, FLOOR, z, Blocks.SEA_LANTERN);
            this.put(x1 - 1, ROOF, z, Blocks.SEA_LANTERN);
            // Posts on both sides: every case stands in a niche of its own.
            for (int side = -1; side <= 1; side += 2) {
                this.put(x1 - 1, 0, z + side, Blocks.QUARTZ_PILLAR);
                this.put(x1 - 1, 1, z + side, Blocks.QUARTZ_PILLAR);
                this.put(x1 - 1, 2, z + side, slab(Blocks.SMOOTH_QUARTZ_SLAB, false));
            }
        }

        this.marks.put("GALLERY", this.at(x1 - 3, 0, -4));
        this.marks.put("HALL", this.at(2, 0, -6));
        // A sofa that looks at the sea, a low table, plants and a bar.
        for (int z = -8; z <= -3; z++) {
            this.put(3, 0, z, stairs(Blocks.QUARTZ_STAIRS, Direction.EAST, false));
        }

        this.put(3, 0, -9, stairs(Blocks.QUARTZ_STAIRS, Direction.SOUTH, false));
        this.put(3, 0, -2, stairs(Blocks.QUARTZ_STAIRS, Direction.NORTH, false));
        for (int z = -7; z <= -4; z++) {
            this.put(1, 0, z, slab(Blocks.POLISHED_DEEPSLATE_SLAB, false));
            this.put(2, 0, z, Blocks.LIGHT_GRAY_CARPET);
            this.put(0, 0, z, Blocks.LIGHT_GRAY_CARPET);
        }

        for (int[] pot : new int[][]{{-3, -13}, {-3, 6}, {10, -14 + 1}, {4, 6}}) {
            this.put(pot[0], 0, pot[1], Blocks.POTTED_FLOWERING_AZALEA);
        }

        for (int x = 1; x <= 4; x++) {
            this.put(x, 0, 6, Blocks.POLISHED_DEEPSLATE);
            this.put(x, 1, 6, slab(Blocks.SMOOTH_QUARTZ_SLAB, false));
        }

    }

    /** The stairs from the hall down to the laboratory, behind a glass rail: after the laboratory, which would fill them. */
    private void stairs() {
        for (int k = 0; k <= 6; k++) {
            int z = -1 + k;
            for (int x = 6; x <= 7; x++) {
                this.put(x, FLOOR - 1 - k, z, stairs(Blocks.POLISHED_DEEPSLATE_STAIRS, Direction.NORTH, false));
                for (int y = FLOOR - k; y <= FLOOR; y++) {
                    this.put(x, y, z, Blocks.AIR);
                }
            }
        }

        for (int z = -1; z <= 6; z++) {
            this.put(5, 0, z, Blocks.GLASS_PANE);
            this.put(8, 0, z, Blocks.GLASS_PANE);
        }
    }

    // ---- outside on the sea side

    private void terrace() {
        int x0 = -12;
        int x1 = -5;
        int z0 = -15;
        int z1 = 16;
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean rim = x == x0 || z == z0 || z == z1;
                boolean light = !rim && x == x0 + 1 && Math.floorMod(z, 5) == 0;
                this.put(x, FLOOR, z, light ? Blocks.SEA_LANTERN : (x + z) % 3 == 0 ? Blocks.SMOOTH_STONE : Blocks.POLISHED_DIORITE);
                this.put(x, FLOOR - 1, z, x < x1 - 1 && Math.floorMod(z, 4) == 0 ? Blocks.POLISHED_ANDESITE.defaultBlockState() : slab(Blocks.SMOOTH_STONE_SLAB, true));
                for (int y = 0; y < 5; y++) {
                    this.put(x, y, z, Blocks.AIR);
                }

                if (rim) {
                    this.put(x, 0, z, Blocks.GLASS_PANE);
                }
            }
        }

        // Struts under the terrace, from low on the rock up to its outer edge.
        for (int z = z0 + 1; z < z1; z += 4) {
            for (int k = 0; k < 4; k++) {
                this.put(-6 - k, FLOOR - 5 + k, z, stairs(Blocks.POLISHED_ANDESITE_STAIRS, Direction.EAST, true));
            }
        }

        // The pool, with its sea side made of glass: the water seems to fall into the sea.
        for (int x = x0 + 1; x <= x0 + 5; x++) {
            for (int z = -13; z <= -4; z++) {
                this.put(x, FLOOR, z, Blocks.WATER);
                this.put(x, FLOOR - 1, z, Math.floorMod(x + z, 4) == 0 ? Blocks.SEA_LANTERN : Blocks.PRISMARINE_BRICKS);
            }
        }

        for (int z = -13; z <= -4; z++) {
            this.put(x0, FLOOR, z, Blocks.GLASS);
            this.put(x0, 0, z, Blocks.AIR);
        }

        this.marks.put("POOL", this.at(x0 + 3, 0, -8));
        // The pad: a dark round with a ring of lights, where the suits leave and land.
        int cx = -8;
        int cz = 10;
        for (int x = cx - 5; x <= cx + 5; x++) {
            for (int z = cz - 5; z <= cz + 5; z++) {
                double r = Math.hypot(x - cx, z - cz);
                if (r <= 4.6) {
                    boolean ring = r > 3.4 && r <= 4.3;
                    boolean mark = r < 1.2;
                    this.put(x, FLOOR, z, ring ? (Math.floorMod(x + z, 2) == 0 ? Blocks.SEA_LANTERN : Blocks.POLISHED_DEEPSLATE) : mark ? Blocks.LIGHT_BLUE_GLAZED_TERRACOTTA : Blocks.POLISHED_BLACKSTONE);
                    this.put(x, 0, z, Blocks.AIR);
                    this.put(x, FLOOR - 1, z, Blocks.SMOOTH_STONE);
                }
            }
        }

        this.marks.put("PAD", this.at(cx, 0, cz));
        // Loungers by the pool.
        for (int z = -12; z <= -6; z += 3) {
            this.put(x1, 0, z, stairs(Blocks.SMOOTH_QUARTZ_STAIRS, Direction.EAST, false));
            this.put(x1 - 1, 0, z, slab(Blocks.SMOOTH_QUARTZ_SLAB, false));
        }

        this.marks.put("TERRACE", this.at(-8, 0, 1));
    }

    // ---- the study on top

    private void study() {
        int x0 = 1;
        int x1 = 12;
        int z0 = -10;
        int z1 = 4;
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean wall = x == x1 || z == z0 || z == z1;
                for (int y = ROOF + 1; y < STUDY_ROOF; y++) {
                    if (x == x0) {
                        boolean post = Math.floorMod(z - z0, 3) == 0 || z == z1;
                        this.put(x, y, z, post ? Blocks.QUARTZ_PILLAR : Blocks.GLASS);
                    } else if (wall) {
                        boolean slit = y >= ROOF + 2 && y <= ROOF + 3 && Math.floorMod(x + z, 4) == 0;
                        this.put(x, y, z, slit ? Blocks.GLASS : this.white(x, y, z));
                    } else {
                        this.put(x, y, z, Blocks.AIR);
                    }
                }

                if (!wall && x != x0) {
                    // The ceiling of the hall, with its lights, is the floor here: a carpet on it.
                    this.put(x, ROOF + 1, z, Blocks.LIGHT_GRAY_CARPET);
                }
            }
        }

        for (int x = x0 - 2; x <= x1 + 1; x++) {
            for (int z = z0 - 1; z <= z1 + 1; z++) {
                boolean rim = x == x0 - 2 || x == x1 + 1 || z == z0 - 1 || z == z1 + 1;
                boolean light = !rim && Math.floorMod(x + z, 5) == 0 && x > x0;
                this.put(x, STUDY_ROOF, z, light ? Blocks.SEA_LANTERN : Blocks.SMOOTH_QUARTZ);
                if (rim) {
                    this.put(x, STUDY_ROOF + 1, z, slab(Blocks.SMOOTH_QUARTZ_SLAB, false));
                }
            }
        }

        // A desk with a lamp, shelves, a chair.
        for (int z = -6; z <= -2; z++) {
            this.put(x1 - 2, ROOF + 1, z, slab(Blocks.DARK_OAK_SLAB, true));
        }

        this.put(x1 - 3, ROOF + 1, -4, stairs(Blocks.DARK_OAK_STAIRS, Direction.EAST, false));
        this.put(x1 - 2, ROOF + 2, -6, Blocks.LANTERN);
        for (int z = 0; z <= 3; z++) {
            this.put(x1 - 1, ROOF + 1, z, Blocks.BOOKSHELF);
            this.put(x1 - 1, ROOF + 2, z, Blocks.BOOKSHELF);
        }

        // The roof of the hall in front of it, with a glass rail.
        for (int x = -6; x < x0; x++) {
            for (int z = -15; z <= 8; z++) {
                if (x == -6 || z == -15 || z == 8) {
                    this.put(x, ROOF + 1, z, Blocks.GLASS_PANE);
                }
            }
        }

        this.marks.put("STUDY", this.at(6, ROOF + 1, -3));
    }

    // ---- the laboratory in the rock

    private void lab() {
        int x0 = -5;
        int x1 = 14;
        int z0 = -12;
        int z1 = 10;
        int top = FLOOR - 1;
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean wall = x == x0 || x == x1 || z == z0 || z == z1;
                boolean strip = !wall && Math.floorMod(z, 6) == 0;
                this.put(x, LAB, z, wall ? Blocks.DEEPSLATE_TILES : strip ? Blocks.SEA_LANTERN : (x + z) % 2 == 0 ? Blocks.POLISHED_DEEPSLATE : Blocks.DEEPSLATE_TILES);
                this.put(x, top, z, wall ? Blocks.POLISHED_DEEPSLATE : Math.floorMod(x, 4) == 1 && !wall ? Blocks.SEA_LANTERN : Blocks.SMOOTH_STONE);
                for (int y = LAB + 1; y < top; y++) {
                    if (x == x0) {
                        continue;
                    }

                    if (wall) {
                        int pick = Math.floorMod(Mth.murmurHash3Mixer(x * 7 + y * 131 + z * 1031), 10);
                        boolean light = y == LAB + 4 && Math.floorMod(x + z, 4) == 0;
                        this.put(x, y, z, light ? Blocks.SEA_LANTERN : pick < 4 ? Blocks.POLISHED_DEEPSLATE : pick < 7 ? Blocks.DEEPSLATE_TILES : pick < 9 ? Blocks.POLISHED_ANDESITE : Blocks.SMOOTH_QUARTZ);
                    } else {
                        this.put(x, y, z, Blocks.AIR);
                    }
                }
            }
        }

        // Towards the sea: glass, and in the middle the way out, over a ledge.
        for (int z = z0 + 1; z < z1; z++) {
            for (int y = LAB + 1; y < top; y++) {
                boolean post = Math.floorMod(z, 4) == 0;
                boolean open = z >= -2 && z <= 2 && y <= LAB + 4;
                this.put(x0, y, z, post ? Blocks.POLISHED_DEEPSLATE.defaultBlockState() : open ? Blocks.AIR.defaultBlockState() : Blocks.GLASS.defaultBlockState());
            }
        }

        for (int x = x0 - 3; x < x0; x++) {
            for (int z = -3; z <= 3; z++) {
                this.put(x, LAB, z, z == -3 || z == 3 || x == x0 - 3 ? Blocks.POLISHED_DEEPSLATE : Blocks.POLISHED_ANDESITE);
                for (int y = LAB + 1; y < top; y++) {
                    this.put(x, y, z, Blocks.AIR);
                }

                if (z == -3 || z == 3 || x == x0 - 3) {
                    this.put(x, LAB + 1, z, Blocks.GLASS_PANE);
                }

                this.put(x, LAB - 1, z, stairs(Blocks.POLISHED_ANDESITE_STAIRS, Direction.EAST, true));
            }
        }

        this.put(x0 - 3, LAB + 1, 0, Blocks.AIR);
        this.put(x0 - 3, LAB + 1, -1, Blocks.AIR);
        this.put(x0 - 3, LAB + 1, 1, Blocks.AIR);
        this.marks.put("BAY", this.at(x0 - 2, LAB + 1, 0));
        // The dressing platform in the middle, facing the way out.
        BlockPos middle = this.at(2, LAB, 0);
        ModBlocks.DRESSING_PLATFORM.get().build(this.level, middle, Direction.WEST);
        if (this.level.getBlockEntity(middle) instanceof com.starksolution.block.entity.DressingPlatformBlockEntity platform) {
            platform.energy().set(40000);
            platform.receive(TestSuits.items(TestSuits.suit(PLATFORM_SUIT)));
        }

        this.marks.put("PLATFORM", this.at(2, LAB + 1, 4));
        // Benches along the south wall, the holographic table, the reactor, the assistant, the repair station.
        this.level.setBlock(this.at(11, LAB + 1, z0 + 1), facing(ModBlocks.STARK_WORKBENCH.get(), Direction.NORTH), 3);
        this.level.setBlock(this.at(8, LAB + 1, z0 + 1), facing(ModBlocks.PROTOTYPE_BENCH.get(), Direction.NORTH), 3);
        this.level.setBlock(this.at(5, LAB + 1, z0 + 1), facing(ModBlocks.REPAIR_STATION.get(), Direction.NORTH), 3);
        ModBlocks.HOLO_TABLE.get().build(this.level, this.at(9, LAB + 1, -5), Direction.WEST);
        for (BlockPos pos : new com.starksolution.energy.ReactorShapes.Cuboid(this.at(12, LAB + 1, 7), 2, 2, 2).blocks()) {
            this.level.setBlock(pos, ModBlocks.ARC_REACTOR.get().defaultBlockState(), 3);
        }

        // The first suits, in cases along the wall at the back, each lit from the floor.
        String[] early = {"mark_1", "mark_4", "mark_6"};
        int[] at = {-10, -7, -4};
        for (int i = 0; i < early.length; i++) {
            BlockPos lower = this.at(x1 - 1, LAB + 1, at[i]);
            BlockState hall = ModBlocks.HALL_OF_ARMOR.get().defaultBlockState().setValue(com.starksolution.block.HallOfArmorBlock.FACING, Direction.WEST);
            this.level.setBlock(lower, hall, 2);
            this.level.setBlock(lower.above(), hall.setValue(com.starksolution.block.HallOfArmorBlock.HALF, DoubleBlockHalf.UPPER), 3);
            VisualCheck.fill(this.level, lower, TestSuits.suit(early[i]));
            this.put(x1 - 2, LAB, at[i], Blocks.SEA_LANTERN);
        }

        this.level.setBlock(this.at(x1 - 1, LAB + 1, 2), facing(ModBlocks.ASSISTANT_CORE.get(), Direction.WEST), 3);
        this.put(x1 - 1, LAB + 2, 2, Blocks.SEA_LANTERN);
        // Tools on the walls, a desk with screens.
        for (int x = 1; x <= 4; x++) {
            this.put(x, LAB + 1, z1 - 1, Blocks.POLISHED_DEEPSLATE);
            this.put(x, LAB + 2, z1 - 1, slab(Blocks.SMOOTH_QUARTZ_SLAB, false));
            this.put(x, LAB + 3, z1 - 1, facing(Blocks.LIGHT_BLUE_STAINED_GLASS_PANE, Direction.SOUTH));
        }

        this.marks.put("LAB", this.at(8, LAB + 1, 2));
    }

    // ---- the land behind

    private void garden() {
        // A path from the east to the door, lamps along it, a few trees.
        for (int z = -16; z <= z0Door(); z++) {
            this.put(6, FLOOR, z, Blocks.POLISHED_ANDESITE);
            this.put(7, FLOOR, z, Blocks.POLISHED_ANDESITE);
        }
        for (int x = 6; x <= 40; x++) {
            int z = -17 - Math.max(0, x - 8) / 4;
            for (int w = 0; w <= 1; w++) {
                BlockPos ground = x <= 22 ? this.at(x, FLOOR, z + w) : this.surface(x, z + w);
                this.level.setBlock(ground, (x + w) % 3 == 0 ? Blocks.POLISHED_ANDESITE.defaultBlockState() : Blocks.GRAVEL.defaultBlockState(), 2);
            }

            if (x % 6 == 0 && x > 10) {
                BlockPos side = this.surface(x, z - 1).above();
                this.level.setBlock(side, Blocks.ANDESITE_WALL.defaultBlockState(), 2);
                this.level.setBlock(side.above(), Blocks.LANTERN.defaultBlockState(), 2);
            }
        }

        int[][] trees = {{20, -24}, {26, 14}, {18, 20}, {32, -6}, {14, -26}};
        for (int[] tree : trees) {
            BlockPos ground = this.surface(tree[0], tree[1]);
            for (int y = 1; y <= 4; y++) {
                this.level.setBlock(ground.above(y), Blocks.OAK_LOG.defaultBlockState(), 2);
            }

            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    for (int y = 3; y <= 6; y++) {
                        if (Math.abs(x) + Math.abs(z) + Math.max(0, y - 5) * 2 <= 3 && !(x == 0 && z == 0 && y <= 4)) {
                            this.level.setBlock(ground.offset(x, y, z), (x + z + y) % 4 == 0 ? Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true)
                                : Blocks.AZALEA_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true), 2);
                        }
                    }
                }
            }
        }

        for (int x = 13; x <= 30; x++) {
            for (int z = -10; z <= 12; z++) {
                int pick = Math.floorMod(Mth.murmurHash3Mixer(x * 911 + z * 37), 23);
                BlockPos ground = this.surface(x, z);
                if (this.level.getBlockState(ground).is(Blocks.GRASS_BLOCK) && pick < 4) {
                    this.level.setBlock(ground.above(), (pick == 0 ? Blocks.ALLIUM : pick == 1 ? Blocks.OXEYE_DAISY : pick == 2 ? Blocks.CORNFLOWER : Blocks.GRASS).defaultBlockState(), 2);
                }
            }
        }
    }

    private static int z0Door() {
        return -15;
    }

    private BlockPos surface(int x, int z) {
        BlockPos pos = this.at(x, STUDY_ROOF + 15, z);
        while (pos.getY() > SEA && this.level.getBlockState(pos).isAir()) {
            pos = pos.below();
        }

        return pos;
    }

    /** Glass panes join their neighbours only once everything is in place. */
    private void connect() {
        for (BlockPos pos : this.panes) {
            BlockState state = this.level.getBlockState(pos);
            this.level.setBlock(pos, Block.updateFromNeighbourShapes(state, this.level, pos), 2);
        }
    }

    /** The floors as rows of letters, for tools/DrawFloors.java: # wall, G glass, w water, f furniture, . inside, space outside. */
    String plan() {
        StringBuilder out = new StringBuilder("size -14 -16 16 12\n");
        this.marks.forEach((name, pos) -> out.append("mark ").append(name).append(' ').append(pos.getX() - ORIGIN.getX()).append(' ').append(pos.getY() - ORIGIN.getY())
            .append(' ').append(pos.getZ() - ORIGIN.getZ()).append('\n'));
        for (int y : new int[]{0, LAB + 1, ROOF + 1}) {
            for (int z = -16; z <= 12; z++) {
                out.append("row ").append(y).append(' ').append(z).append(' ');
                for (int x = -14; x <= 16; x++) {
                    BlockPos pos = this.at(x, y, z);
                    BlockState state = this.level.getBlockState(pos);
                    char c;
                    if (state.is(Blocks.GLASS) || state.is(Blocks.GLASS_PANE)) {
                        c = 'G';
                    } else if (!this.level.getFluidState(pos).isEmpty()) {
                        c = 'w';
                    } else if (state.isAir()) {
                        c = this.level.getBlockState(pos.below()).isAir() ? ' ' : this.level.canSeeSky(pos) ? ',' : '.';
                    } else if (state.isCollisionShapeFullBlock(this.level, pos) && !(state.getBlock() instanceof net.minecraft.world.level.block.EntityBlock)) {
                        c = '#';
                    } else {
                        c = 'f';
                    }

                    out.append(c);
                }

                out.append('\n');
            }
        }

        return out.toString();
    }
}
