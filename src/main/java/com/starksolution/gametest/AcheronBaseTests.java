package com.starksolution.gametest;

import static com.starksolution.gametest.TestSuits.check;

import com.starksolution.acheron.AcheronKind;
import com.starksolution.acheron.AcheronMob;
import com.starksolution.acheron.base.AcheronStructure;
import com.starksolution.acheron.base.BaseBuilder;
import com.starksolution.acheron.base.BaseKind;
import com.starksolution.acheron.base.BaseLook;
import com.starksolution.acheron.base.BasePalette;
import com.starksolution.acheron.base.BasePlan;
import com.starksolution.acheron.base.RoofPattern;
import com.starksolution.acheron.base.WallPattern;
import com.starksolution.block.AcheronDoorBlock;
import com.starksolution.block.AcheronLampBlock;
import com.starksolution.block.AcheronLaserBlock;
import com.starksolution.block.entity.AcheronConsoleBlockEntity;
import com.starksolution.registry.ModBlocks;
import com.starksolution.registry.ModEntities;
import com.starksolution.registry.ModItems;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The new drawings: patterns, rooms, slices, and the blocks that do something. */
@GameTestHolder("starkarmory")
@PrefixGameTestTemplate(false)
public final class AcheronBaseTests {
    private static BaseBuilder builder(ServerLevel level, BlockPos center, BoundingBox clip) {
        return new BaseBuilder(level, center, clip, level.random, BaseKind.OUTPOST);
    }

    private static void at(GameTestHelper helper, int index, java.util.function.Consumer<BlockPos> then) {
        Vec3 center = TestSuits.remote(helper, index);
        helper.startSequence().thenWaitUntil(() -> check(TestSuits.areaTicking(helper, center), "chunks")).thenExecute(() -> then.accept(BlockPos.containing(center))).thenSucceed();
    }

    private static void floor(ServerLevel level, BlockPos at, int radius) {
        BlockPos.betweenClosed(at.offset(-radius, -1, -radius), at.offset(radius, -1, radius)).forEach(pos -> level.setBlock(pos, Blocks.STONE.defaultBlockState(), 2));
    }

    private static void empty(ServerLevel level, BlockPos center) {
        level.getEntitiesOfClass(Entity.class, new AABB(center).inflate(60.0), entity -> !(entity instanceof ServerPlayer)).forEach(Entity::discard);
    }

    private static ServerPlayer hero(GameTestHelper helper, Vec3 at) {
        ServerPlayer player = TestSuits.rider(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(at);
        player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000.0);
        player.setHealth(1000.0F);
        helper.getLevel().getServer().setDifficulty(Difficulty.NORMAL, true);
        return player;
    }

    /** No holes, a foot, an edge, a rhythm, and no two alike. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void wallsFollowAPattern(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        at(helper, 100, center -> {
            check(WallPattern.values().length >= 6, "only " + WallPattern.values().length + " kinds of wall");
            Set<String> drawings = new HashSet<>();
            for (WallPattern pattern : WallPattern.values()) {
                BlockPos corner = center.offset(-15, 0, -12 + pattern.ordinal() * 8);
                BaseBuilder b = builder(level, corner, null);
                b.dress(BasePalette.of(BaseLook.PLAIN));
                pattern.raise(b, BasePalette.of(BaseLook.PLAIN), 0, 0, 30, 0, 0, 7, Direction.SOUTH, true, true);
                Set<Block> blocks = new HashSet<>();
                java.util.Map<Block, Integer> face = new java.util.HashMap<>();
                int out = 0;
                int shaped = 0;
                StringBuilder drawing = new StringBuilder();
                boolean relief = false;
                for (int x = 0; x <= 30; x++) {
                    for (int y = 0; y <= 7; y++) {
                        BlockState state = level.getBlockState(corner.offset(x, y, 0));
                        check(state.isCollisionShapeFullBlock(level, corner), pattern + ": a hole at " + x + " " + y);
                        blocks.add(state.getBlock());
                        face.merge(state.getBlock(), 1, Integer::sum);
                        BlockState near = level.getBlockState(corner.offset(x, y, 1));
                        out += near.isAir() ? 0 : 1;
                        shaped += near.isAir() || near.isCollisionShapeFullBlock(level, corner) ? 0 : 1;
                        drawing.append(state).append(level.getBlockState(corner.offset(x, y, 1)));
                        relief |= !level.getBlockState(corner.offset(x, y, 1)).isAir();
                        if (x > 0 && x + pattern.rhythm() < 30) {
                            BlockState next = level.getBlockState(corner.offset(x + pattern.rhythm(), y, 0));
                            BlockState nextNear = level.getBlockState(corner.offset(x + pattern.rhythm(), y, 1));
                            check(state.is(ModBlocks.ACHERON_GLASS.get()) == next.is(ModBlocks.ACHERON_GLASS.get()) && near.getCollisionShape(level, corner).equals(nextNear.getCollisionShape(level, corner)), pattern + " loses its rhythm at " + x + " " + y);
                        }
                    }
                }

                check(blocks.size() >= 5 && relief, pattern + " is dull: " + blocks);
                check(blocks.contains(ModBlocks.ACHERON_GLASS.get()), pattern + " has no windows");
                // One block for the whole wall is a flat wall: similar ones, mixed, and stairs and slabs standing out of it.
                int most = face.values().stream().mapToInt(Integer::intValue).max().orElse(0);
                check(most < 0.36 * 31 * 8, pattern + " is mostly one block: " + face);
                check(blocks.size() >= 9, pattern + " has too few blocks: " + blocks);
                check(out > 0.28 * 31 * 8 && shaped > 0.2 * 31 * 8, pattern + " is flat: " + out + " stand out, " + shaped + " of them shaped");
                check(drawings.add(drawing.toString()), pattern + " looks like another");
            }
        });
    }

    /** Whatever its shape, a roof covers all it has to and leaks nowhere. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void roofsCoverEverything(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        at(helper, 101, center -> {
            int[][] sizes = {{12, 8}, {6, 14}, {7, 7}};
            Set<String> drawings = new HashSet<>();
            for (RoofPattern pattern : RoofPattern.values()) {
                for (int i = 0; i < sizes.length; i++) {
                    for (boolean open : new boolean[]{true, false}) {
                        BlockPos corner = center.offset(-30 + pattern.ordinal() * 16, open ? 0 : 30, -24 + i * 18);
                        int w = sizes[i][0];
                        int d = sizes[i][1];
                        pattern.cover(builder(level, corner, null), BasePalette.of(BaseLook.SAND), 0, 0, w, d, 0, open);
                        // Air that starts inside must not find a way out.
                        Set<BlockPos> seen = new HashSet<>();
                        Deque<BlockPos> next = new ArrayDeque<>(List.of(corner.offset(w / 2, -1, d / 2)));
                        while (!next.isEmpty()) {
                            BlockPos pos = next.poll();
                            BlockPos from = pos.subtract(corner);
                            if (from.getY() < 0 && (from.getX() < 0 || from.getZ() < 0 || from.getX() > w || from.getZ() > d || from.getY() < -1) || !level.getBlockState(pos).isAir() || !seen.add(pos)) {
                                continue;
                            }

                            check(from.getY() < 14 && seen.size() < 4000, pattern + " " + w + "x" + d + " leaks, open " + open);
                            for (Direction side : Direction.values()) {
                                next.add(pos.relative(side));
                            }
                        }

                        if (i == 0 && open) {
                            StringBuilder drawing = new StringBuilder();
                            BlockPos.betweenClosed(corner, corner.offset(w, 10, d)).forEach(pos -> drawing.append(level.getBlockState(pos)));
                            check(drawings.add(drawing.toString()), pattern + " looks like another");
                        }
                    }
                }
            }
        });
    }

    private static List<BlockState> read(ServerLevel level, BlockPos center) {
        List<BlockState> states = new ArrayList<>();
        BlockPos.betweenClosed(center.offset(-25, -8, -25), center.offset(25, 24, 44)).forEach(pos -> states.add(level.getBlockState(pos)));
        return states;
    }

    /** A world makes a base chunk by chunk: the slices have to fit, and the same seed has to give the same base. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void slicesMakeTheWhole(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3[] centers = {TestSuits.remote(helper, 102), TestSuits.remote(helper, 103), TestSuits.remote(helper, 104)};
        BasePlan plan = BasePlan.fresh(77L, BaseLook.SNOW);
        helper.startSequence().thenWaitUntil(() -> {
            for (Vec3 center : centers) {
                check(TestSuits.areaTicking(helper, center), "chunks");
            }
        }).thenExecute(() -> {
            BlockPos whole = BlockPos.containing(centers[0]);
            BlockPos sliced = BlockPos.containing(centers[1]);
            BlockPos other = BlockPos.containing(centers[2]);
            long start = System.nanoTime();
            BaseBuilder b = builder(level, whole, null);
            plan.build(b, BaseKind.OUTPOST, 0);
            com.starksolution.StarkSolution.LOGGER.info("OUTPOST built whole in {} ms", (System.nanoTime() - start) / 1000000L);
            start = System.nanoTime();
            for (int x = -32; x < 32; x += 16) {
                for (int z = 48; z >= -32; z -= 16) {
                    BlockPos low = sliced.offset(x, -8, z);
                    plan.build(builder(level, sliced, new BoundingBox(low.getX(), low.getY(), low.getZ(), low.getX() + 15, low.getY() + 32, low.getZ() + 15)), BaseKind.OUTPOST, 0);
                }
            }

            com.starksolution.StarkSolution.LOGGER.info("OUTPOST built in 24 slices in {} ms", (System.nanoTime() - start) / 1000000L);
            BasePlan.fresh(78L, BaseLook.SNOW).build(builder(level, other, null), BaseKind.OUTPOST, 0);
            List<BlockState> a = read(level, whole);
            List<BlockState> c = read(level, sliced);
            int wrong = 0;
            for (int i = 0; i < a.size(); i++) {
                wrong += a.get(i) == c.get(i) ? 0 : 1;
            }

            check(wrong == 0, wrong + " blocks differ between the whole and its slices");
            check(!a.equals(read(level, other)), "another seed, the same base");
            BoundingBox reach = b.reach();
            check(reach.minX() >= whole.getX() - 25 && reach.maxX() <= whole.getX() + 25 && reach.minZ() >= whole.getZ() - 25 && reach.maxZ() <= whole.getZ() + 44 && reach.minY() >= whole.getY() - 18 && reach.maxY() <= whole.getY() + 24, "it reaches " + reach + " around " + whole);
            for (Vec3 center : centers) {
                empty(level, BlockPos.containing(center));
            }
        }).thenSucceed();
    }

    /** A base begun by an older version is finished with the old drawing. */
    @GameTest(template = "empty")
    public static void oldBasesKeepTheirDrawing(GameTestHelper helper) {
        AcheronStructure.Piece piece = new AcheronStructure.Piece(BaseKind.OUTPOST, new BlockPos(5, 70, 9), 0, BasePlan.fresh(1234L, BaseLook.MOSS));
        net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext context = net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext.fromLevel(helper.getLevel());
        CompoundTag tag = piece.createTag(context);
        AcheronStructure.Piece again = new AcheronStructure.Piece(context, tag);
        check(again.plan().equals(BasePlan.fresh(1234L, BaseLook.MOSS)), "forgotten: " + again.plan());
        for (String key : new String[]{"Plan", "Seed", "Look"}) {
            tag.remove(key);
        }

        check(new AcheronStructure.Piece(context, tag).plan().equals(BasePlan.OLD), "an old base would change halfway");
        check(!BasePlan.OLD.redrawn(BaseKind.OUTPOST), "the old drawing is gone");
        helper.succeed();
    }

    private static boolean free(ServerLevel level, double x, double y, double z) {
        return level.noCollision(new AABB(x - 0.3, y + 0.01, z - 0.3, x + 0.3, y + 1.8, z + 0.3));
    }

    /** Every cell one can get to on foot, going up at most this much at each step. */
    private static Set<BlockPos> walk(ServerLevel level, BlockPos start, double step, java.util.function.Predicate<BlockPos> within) {
        Set<Long> seen = new HashSet<>();
        Deque<double[]> next = new ArrayDeque<>();
        next.add(new double[]{start.getX() + 0.5, start.getY(), start.getZ() + 0.5});
        Set<BlockPos> reached = new HashSet<>();
        while (!next.isEmpty() && seen.size() < 60000) {
            double[] here = next.poll();
            BlockPos cell = BlockPos.containing(here[0], here[1] + 0.01, here[2]);
            if (!within.test(cell) || !seen.add(BlockPos.asLong(cell.getX(), (int)Math.round(here[1] * 2.0), cell.getZ()))) {
                continue;
            }

            reached.add(cell);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                double x = cell.getX() + 0.5 + side.getStepX();
                double z = cell.getZ() + 0.5 + side.getStepZ();
                for (double up = step; up >= -3.0; up -= 0.5) {
                    double y = here[1] + up;
                    if (free(level, x, y, z) && !level.noCollision(new AABB(x - 0.3, y - 0.1, z - 0.3, x + 0.3, y - 0.01, z + 0.3))) {
                        next.add(new double[]{x, y, z});
                        break;
                    }
                }
            }
        }

        return reached;
    }

    private static final int DEEP = 36;

    private static BaseBuilder factory(ServerLevel level, BlockPos center, BoundingBox clip) {
        return new BaseBuilder(level, center, clip, level.random, BaseKind.FACTORY);
    }

    private static List<BlockState> readFactory(ServerLevel level, BlockPos center) {
        List<BlockState> states = new ArrayList<>();
        BlockPos.betweenClosed(center.offset(-40, -3, -32), center.offset(40, 17, 40)).forEach(pos -> states.add(level.getBlockState(pos)));
        BlockPos.betweenClosed(center.offset(-20, 18, 12), center.offset(20, DEEP + 28, 47)).forEach(pos -> states.add(level.getBlockState(pos)));
        return states;
    }

    /** The factory too is made chunk by chunk. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void factorySlicesMakeTheWhole(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3[] centers = {TestSuits.remote(helper, 113), TestSuits.remote(helper, 114)};
        helper.startSequence().thenWaitUntil(() -> {
            for (Vec3 center : centers) {
                check(TestSuits.areaTicking(helper, center), "chunks");
            }
        }).thenExecute(() -> {
            BasePlan plan = BasePlan.fresh(77L, BaseLook.SNOW);
            check(plan.redrawn(BaseKind.FACTORY), "still the old drawing");
            check(!BasePlan.OLD.redrawn(BaseKind.FACTORY), "the old drawing is gone");
            CompoundTag half = new CompoundTag();
            plan.save(half);
            half.putInt("Plan", 2);
            check(!BasePlan.load(half).redrawn(BaseKind.FACTORY) && BasePlan.load(half).redrawn(BaseKind.OUTPOST), "a factory of the 2.6 would change halfway");
            BlockPos whole = BlockPos.containing(centers[0]);
            BlockPos sliced = BlockPos.containing(centers[1]);
            long start = System.nanoTime();
            BaseBuilder b = factory(level, whole, null);
            plan.build(b, BaseKind.FACTORY, DEEP);
            com.starksolution.StarkSolution.LOGGER.info("FACTORY built whole in {} ms", (System.nanoTime() - start) / 1000000L);
            start = System.nanoTime();
            for (int x = -48; x < 48; x += 16) {
                for (int z = 48; z >= -48; z -= 16) {
                    BlockPos low = sliced.offset(x, -10, z);
                    plan.build(factory(level, sliced, new BoundingBox(low.getX(), low.getY(), low.getZ(), low.getX() + 15, low.getY() + 110, low.getZ() + 15)), BaseKind.FACTORY, DEEP);
                }
            }

            com.starksolution.StarkSolution.LOGGER.info("FACTORY built in 42 slices in {} ms", (System.nanoTime() - start) / 1000000L);
            List<BlockState> a = readFactory(level, whole);
            List<BlockState> c = readFactory(level, sliced);
            int wrong = 0;
            for (int i = 0; i < a.size(); i++) {
                wrong += a.get(i) == c.get(i) ? 0 : 1;
            }

            check(wrong == 0, wrong + " blocks differ between the whole and its slices");
            AcheronStructure.Piece piece = new AcheronStructure.Piece(BaseKind.FACTORY, whole, DEEP, plan);
            BoundingBox box = piece.getBoundingBox();
            BoundingBox reach = b.reach();
            check(reach.minX() >= box.minX() && reach.maxX() <= box.maxX() && reach.minZ() >= box.minZ() && reach.maxZ() <= box.maxZ() && reach.maxY() <= box.maxY(), "it reaches " + reach + " out of " + box);
            for (Vec3 center : centers) {
                empty(level, BlockPos.containing(center));
            }
        }).thenSucceed();
    }

    /** From the yard down the ramp without a jump, then to every room and both walks; chimneys to be seen from afar, suits half made. */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void everyRoomOfTheFactory(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3[] centers = {TestSuits.remote(helper, 115), TestSuits.remote(helper, 116), TestSuits.remote(helper, 117), TestSuits.remote(helper, 118)};
        int[] deep = {DEEP, 28, 41, 55};
        BaseBuilder[] builders = new BaseBuilder[centers.length];
        helper.startSequence().thenWaitUntil(() -> {
            for (Vec3 center : centers) {
                check(TestSuits.areaTicking(helper, center), "chunks");
            }
        }).thenExecute(() -> {
            for (int i = 0; i < centers.length; i++) {
                builders[i] = factory(level, BlockPos.containing(centers[i]), null);
                BasePlan.fresh(i * 991L + 5L, BaseLook.values()[i]).build(builders[i], BaseKind.FACTORY, deep[i]);
            }
        }).thenIdle(60).thenExecute(() -> {
            StringBuilder wrong = new StringBuilder();
            for (int i = 0; i < centers.length; i++) {
                int plan = i;
                BlockPos center = BlockPos.containing(centers[i]);
                var marks = builders[i].marks();
                check(marks.keySet().containsAll(List.of("YARD", "RAMP", "HALL", "LOW_WALK", "HIGH_WALK", "ASSEMBLY", "STORAGE", "LABORATORY", "CONTROL", "VAULT")), "rooms: " + marks.keySet());
                List<BlockPos> dark = new ArrayList<>();
                for (BlockPos pos : BlockPos.betweenClosed(center.offset(-40, 1, -32), center.offset(40, deep[i] + 12, 46))) {
                    if (level.getBlockState(pos).isAir() && level.getBlockState(pos.above()).isAir() && level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, pos) == 0 && !level.canSeeSky(pos)
                        && level.getBlockState(pos.below()).isValidSpawn(level, pos.below(), net.minecraft.world.entity.EntityType.ZOMBIE) && (pos.getY() - center.getY() < 17 || Math.abs(pos.getX() - center.getX()) < 6)) {
                        dark.add(pos.subtract(center));
                    }
                }

                if (!dark.isEmpty()) {
                    wrong.append(plan).append(": pitch dark in ").append(dark.size()).append(" places, ").append(dark.stream().filter(pos -> dark.indexOf(pos) % Math.max(1, dark.size() / 12) == 0).map(pos -> pos.getX() + "/" + pos.getY() + "/" + pos.getZ()).toList()).append("; ");
                }

                for (AcheronMob mob : level.getEntitiesOfClass(AcheronMob.class, new AABB(center).inflate(64.0))) {
                    if (!level.noCollision(mob, mob.getBoundingBox().deflate(0.05))) {
                        wrong.append(i).append(": ").append(mob.kind()).append(" in a wall at ").append(mob.blockPosition().subtract(center)).append("; ");
                    }
                }

                BlockPos.betweenClosed(center.offset(-40, 0, -32), center.offset(40, 16, 46)).forEach(pos -> {
                    if (level.getBlockState(pos).getBlock() instanceof AcheronDoorBlock || level.getBlockState(pos).getBlock() instanceof com.starksolution.block.AcheronVaultDoorBlock) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                    }
                });
                Set<BlockPos> ramp = walk(level, marks.get("YARD"), 0.5, pos -> Math.abs(pos.getX() - center.getX()) < 18 && pos.getZ() - center.getZ() > 12);
                if (!ramp.contains(marks.get("RAMP"))) {
                    wrong.append(plan).append(": the ramp stops at ").append(ramp.stream().mapToInt(pos -> pos.getY() - center.getY()).min().orElse(0)).append("; ");
                }

                Set<BlockPos> reached = walk(level, marks.get("RAMP"), 1.0, pos -> pos.getY() - center.getY() < 20);
                marks.forEach((name, pos) -> {
                    int light = settledLight(level, pos);
                    if (light < 7) {
                        wrong.append(plan).append(": ").append(name).append(" is dark, ").append(light).append("; ");
                    }

                    if (!name.equals("YARD") && !reached.contains(pos)) {
                        wrong.append(plan).append(": no way to ").append(name).append(' ').append(pos.subtract(center)).append("; ");
                    }
                });
                List<net.minecraft.world.entity.decoration.ArmorStand> suits = level.getEntitiesOfClass(net.minecraft.world.entity.decoration.ArmorStand.class, new AABB(center).inflate(45.0));
                Set<Long> stages = new HashSet<>();
                suits.forEach(suit -> stages.add(java.util.stream.StreamSupport.stream(suit.getArmorSlots().spliterator(), false).filter(stack -> !stack.isEmpty()).count()));
                if (suits.size() < 8 || stages.size() < 4) {
                    wrong.append(plan).append(": suits ").append(suits.size()).append(" at stages ").append(stages).append("; ");
                }

                int fires = 0;
                for (BlockPos pos : BlockPos.betweenClosed(center.offset(-20, deep[i] + 15, 12), center.offset(20, deep[i] + 28, 47))) {
                    fires += level.getBlockState(pos).is(Blocks.CAMPFIRE) && level.getBlockState(pos).getValue(net.minecraft.world.level.block.CampfireBlock.SIGNAL_FIRE) ? 1 : 0;
                }

                if (fires < 2) {
                    wrong.append(plan).append(": smoke from ").append(fires).append(" chimneys; ");
                }

                AcheronConsoleBlockEntity console = (AcheronConsoleBlockEntity)level.getBlockEntity(center.offset(0, 2, -15));
                if (console == null || console.guards() != 13) {
                    wrong.append(i).append(": guards ").append(console == null ? "no console" : console.guards()).append("; ");
                }

                empty(level, center);
            }

            check(wrong.isEmpty(), wrong.toString());
        }).thenSucceed();
    }

    /** From the gate one can walk to every room, up to the towers and down to the vault, and nobody stands in a wall. */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void everyRoomCanBeReached(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3[] centers = {TestSuits.remote(helper, 105), TestSuits.remote(helper, 106), TestSuits.remote(helper, 107), TestSuits.remote(helper, 108)};
        BaseBuilder[] builders = new BaseBuilder[centers.length];
        helper.startSequence().thenWaitUntil(() -> {
            for (Vec3 center : centers) {
                check(TestSuits.areaTicking(helper, center), "chunks");
            }
        }).thenExecute(() -> {
            for (int i = 0; i < centers.length; i++) {
                builders[i] = builder(level, BlockPos.containing(centers[i]), null);
                BasePlan.fresh(i * 991L + 5L, BaseLook.values()[i]).build(builders[i], BaseKind.OUTPOST, 0);
            }
        }).thenIdle(40).thenExecute(() -> {
            StringBuilder wrong = new StringBuilder();
            for (int i = 0; i < centers.length; i++) {
                int plan = i;
                builders[i].marks().forEach((name, pos) -> {
                    int light = settledLight(level, pos);
                    if (light < 7) {
                        wrong.append(plan).append(": ").append(name).append(" is dark, ").append(light).append("; ");
                    }
                });
                // Where it is pitch dark, monsters that have nothing to do with the base would appear.
                BlockPos center = BlockPos.containing(centers[i]);
                List<BlockPos> dark = new ArrayList<>();
                for (BlockPos pos : BlockPos.betweenClosed(center.offset(-22, -7, -22), center.offset(22, 14, 22))) {
                    if (level.getBlockState(pos).isAir() && level.getBlockState(pos.above()).isAir() && level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, pos) == 0 && !level.canSeeSky(pos)
                        && level.getBlockState(pos.below()).isValidSpawn(level, pos.below(), net.minecraft.world.entity.EntityType.ZOMBIE)) {
                        dark.add(pos.subtract(center));
                    }
                }

                if (!dark.isEmpty()) {
                    wrong.append(plan).append(": pitch dark in ").append(dark.size()).append(" places, ").append(dark.stream().filter(pos -> dark.indexOf(pos) % Math.max(1, dark.size() / 16) == 0).map(pos -> pos.getX() + "/" + pos.getY() + "/" + pos.getZ()).toList()).append("; ");
                }
            }

            for (int i = 0; i < centers.length; i++) {
                BlockPos center = BlockPos.containing(centers[i]);
                for (AcheronMob mob : level.getEntitiesOfClass(AcheronMob.class, new AABB(center).inflate(40.0))) {
                    if (!level.noCollision(mob, mob.getBoundingBox().deflate(0.05))) {
                        wrong.append(i).append(": ").append(mob.kind()).append(" in a wall at ").append(mob.blockPosition().subtract(center)).append("; ");
                    }
                }

                BlockPos.betweenClosed(center.offset(-25, -8, -25), center.offset(25, 24, 25)).forEach(pos -> {
                    if (level.getBlockState(pos).getBlock() instanceof AcheronDoorBlock || level.getBlockState(pos).getBlock() instanceof com.starksolution.block.AcheronVaultDoorBlock) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                    }
                });
                Set<BlockPos> reached = walk(level, center.offset(0, 1, 20), 1.0, pos -> true);

                int plan = i;
                builders[i].marks().forEach((name, pos) -> {
                    if (!reached.contains(pos)) {
                        wrong.append(plan).append(": no way to ").append(name).append(' ').append(pos.subtract(center)).append("; ");
                    }
                });
                check(builders[i].marks().keySet().containsAll(List.of("DORMITORY", "ARMOURY", "RADIO", "VAULT", "HANGAR")), "rooms: " + builders[i].marks().keySet());
                AcheronConsoleBlockEntity console = (AcheronConsoleBlockEntity)level.getBlockEntity(center.offset(0, 1, -16));
                if (console == null || console.guards() != 15) {
                    wrong.append(i).append(": guards ").append(console == null ? "no console" : console.guards());
                }

                empty(level, center);
            }

            check(wrong.isEmpty(), wrong.toString());
        }).thenSucceed();
    }

    private static void doorway(ServerLevel level, BlockPos at) {
        BlockPos.betweenClosed(at.offset(-6, 0, 0), at.offset(6, 3, 0)).forEach(pos -> level.setBlock(pos, Blocks.STONE.defaultBlockState(), 2));
        BlockPos.betweenClosed(at.offset(-1, 0, 0), at.offset(1, 2, 0)).forEach(pos -> level.setBlock(pos, ModBlocks.ACHERON_DOOR.get().defaultBlockState(), 2));
    }

    private static boolean open(ServerLevel level, BlockPos at) {
        return BlockPos.betweenClosedStream(at.offset(-1, 0, 0), at.offset(1, 2, 0)).allMatch(pos -> level.getBlockState(pos).getValue(AcheronDoorBlock.OPEN));
    }

    private static boolean gone(ServerLevel level, BlockPos at) {
        return BlockPos.betweenClosedStream(at.offset(-1, 0, 0), at.offset(1, 2, 0)).allMatch(pos -> level.getBlockState(pos).isAir());
    }

    private static void press(ServerPlayer player, ServerLevel level, BlockPos at) {
        level.getBlockState(at).use(level, player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.SOUTH, at, false));
    }

    /** Without a badge it stays shut; with one the whole door opens and closes again; three blows of a suit end it. */
    @GameTest(template = "empty", timeoutTicks = 500)
    public static void armouredDoors(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, 109);
        BlockPos at = BlockPos.containing(center);
        ServerPlayer[] player = new ServerPlayer[2];
        helper.startSequence().thenWaitUntil(() -> check(TestSuits.areaTicking(helper, center), "chunks")).thenExecute(() -> {
            floor(level, at, 10);
            doorway(level, at);
            player[0] = hero(helper, center.add(0.0, 0.0, 4.0));
            press(player[0], level, at);
            check(!open(level, at), "open to everybody");
            player[0].getInventory().add(new ItemStack(ModItems.ACHERON_BADGE.get()));
            press(player[0], level, at);
            check(open(level, at), "the badge does not work");
        }).thenIdle(115).thenExecute(() -> {
            check(!level.getBlockState(at).getValue(AcheronDoorBlock.OPEN), "it stays open");
            level.getBlockState(at).attack(level, at, player[0]);
            level.getBlockState(at).attack(level, at, player[0]);
            level.getBlockState(at).attack(level, at, player[0]);
            check(!open(level, at), "bare hands broke it");
            player[1] = TestSuits.duelist(helper, "mark_7", 0.0);
            for (int i = 0; i < 3; i++) {
                check(!open(level, at), "too soft: " + i);
                level.getBlockState(at).attack(level, at, player[1]);
            }

            check(gone(level, at), "three blows did nothing");
        }).thenIdle(115).thenExecute(() -> {
            doorway(level, at);
            AcheronDoorBlock.blast(level, Vec3.atCenterOf(at).add(0.0, 0.0, 0.6), 0.8);
            check(gone(level, at), "an explosion did nothing");
            player[0].discard();
            player[1].discard();
        }).thenSucceed();
    }

    /** Whoever lives here goes through its own doors. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void guardsOpenTheirDoors(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, 110);
        BlockPos at = BlockPos.containing(center);
        AcheronMob[] mob = new AcheronMob[1];
        ServerPlayer[] player = new ServerPlayer[1];
        helper.startSequence().thenWaitUntil(() -> check(TestSuits.areaTicking(helper, center), "chunks")).thenExecute(() -> {
            floor(level, at, 6);
            BlockPos.betweenClosed(at.offset(-6, 0, -6), at.offset(6, 3, 6)).forEach(pos -> {
                if (Math.max(Math.abs(pos.getX() - at.getX()), Math.abs(pos.getZ() - at.getZ())) == 6) {
                    level.setBlock(pos, Blocks.STONE.defaultBlockState(), 2);
                }
            });
            doorway(level, at);
            mob[0] = ModEntities.acheron(AcheronKind.HOUND).create(level);
            mob[0].setPos(center.add(0.0, 0.0, -4.0));
            level.addFreshEntity(mob[0]);
            player[0] = hero(helper, center.add(3.0, 0.0, 4.0));
            mob[0].alarm(player[0]);
        }).thenWaitUntil(() -> check(mob[0].getZ() > center.z + 1.0, "still behind it at " + (mob[0].getZ() - center.z))).thenExecute(() -> {
            empty(level, at);
            player[0].discard();
        }).thenSucceed();
    }

    /** The grid burns and tells; its owners do not feel it; the panel turns it off. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void lasersBurnAndTell(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, 111);
        BlockPos at = BlockPos.containing(center);
        AcheronMob[] mob = new AcheronMob[1];
        ServerPlayer[] player = new ServerPlayer[1];
        helper.startSequence().thenWaitUntil(() -> check(TestSuits.areaTicking(helper, center), "chunks")).thenExecute(() -> {
            floor(level, at, 20);
            level.setBlock(at, ModBlocks.ACHERON_LASER.get().defaultBlockState(), 2);
            level.setBlock(at.offset(0, 0, 6), ModBlocks.ACHERON_SWITCH.get().defaultBlockState(), 2);
            BlockPos.betweenClosed(at.offset(-8, 0, -9), at.offset(8, 4, -9)).forEach(pos -> level.setBlock(pos, Blocks.STONE.defaultBlockState(), 2));
            mob[0] = ModEntities.acheron(AcheronKind.SOLDIER).create(level);
            mob[0].setPos(center.add(0.0, 0.0, -14.0));
            level.addFreshEntity(mob[0]);
            player[0] = hero(helper, center.add(0.0, 0.0, 2.0));
        }).thenIdle(65).thenExecute(() -> {
            BlockState laser = level.getBlockState(at);
            laser.entityInside(level, at, player[0]);
            check(player[0].getHealth() == 1000.0F, "burnt from two blocks away");
            player[0].setPos(Vec3.atBottomCenterOf(at));
            laser.entityInside(level, at, player[0]);
            check(player[0].getHealth() < 1000.0F, "harmless");
            check(mob[0].alerted(), "nobody was told");
            float health = mob[0].getHealth();
            mob[0].setPos(Vec3.atBottomCenterOf(at));
            laser.entityInside(level, at, mob[0]);
            check(mob[0].getHealth() == health, "it burns its owners");
            press(player[0], level, at.offset(0, 0, 6));
            check(!level.getBlockState(at).getValue(AcheronLaserBlock.LIT), "still on");
            press(player[0], level, at.offset(0, 0, 6));
            check(level.getBlockState(at).getValue(AcheronLaserBlock.LIT), "off for good");
            empty(level, at);
            player[0].discard();
        }).thenSucceed();
    }

    /** One look at the lamps tells whether they know. */
    @GameTest(template = "empty", timeoutTicks = 300)
    public static void lampsTurnRed(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, 112);
        BlockPos at = BlockPos.containing(center);
        AcheronMob[] mob = new AcheronMob[1];
        ServerPlayer[] player = new ServerPlayer[1];
        helper.startSequence().thenWaitUntil(() -> check(TestSuits.areaTicking(helper, center), "chunks")).thenExecute(() -> {
            floor(level, at, 8);
            level.setBlock(at, ModBlocks.ACHERON_CONSOLE.get().defaultBlockState(), 3);
            level.setBlock(at.offset(20, 5, 18), ModBlocks.ACHERON_LAMP.get().defaultBlockState(), 2);
            mob[0] = ModEntities.acheron(AcheronKind.TURRET).create(level);
            mob[0].setPos(center.add(3.0, 0.0, 0.0));
            level.addFreshEntity(mob[0]);
        }).thenIdle(30).thenExecute(() -> {
            check(!level.getBlockState(at.offset(20, 5, 18)).getValue(AcheronLampBlock.ALARM), "red for nothing");
            player[0] = hero(helper, center.add(0.0, 0.0, 5.0));
            mob[0].alarm(player[0]);
        }).thenWaitUntil(() -> check(level.getBlockState(at.offset(20, 5, 18)).getValue(AcheronLampBlock.ALARM), "violet during an alarm")).thenExecute(() -> {
            mob[0].discard();
            player[0].discard();
        }).thenWaitUntil(() -> check(!level.getBlockState(at.offset(20, 5, 18)).getValue(AcheronLampBlock.ALARM), "red for ever")).thenSucceed();
    }

    /** The captain carries the key. */
    @GameTest(template = "empty")
    public static void theCaptainHasTheBadge(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AcheronMob captain = ModEntities.acheron(AcheronKind.CAPTAIN).create(level);
        captain.setPos(helper.absoluteVec(new Vec3(1.5, 2.0, 1.5)));
        net.minecraft.world.level.storage.loot.LootParams params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
            .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.THIS_ENTITY, captain)
            .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, captain.position())
            .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.DAMAGE_SOURCE, level.damageSources().generic())
            .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.ENTITY);
        check(level.getServer().getLootData().getLootTable(captain.getLootTable()).getRandomItems(params).stream().anyMatch(stack -> stack.is(ModItems.ACHERON_BADGE.get())), "no badge");
        helper.succeed();
    }

    /** La luce si calcola su un altro thread: se il server e' in ritardo i tick passano prima che sia pronta, quindi si aspetta tempo vero. */
    private static int settledLight(ServerLevel level, BlockPos pos) {
        for (int i = 0; i < 100 && level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, pos) < 7; i++) {
            level.getChunkSource().getLightEngine().tryScheduleUpdate();
            try {
                Thread.sleep(50L);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        return level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, pos);
    }
}
