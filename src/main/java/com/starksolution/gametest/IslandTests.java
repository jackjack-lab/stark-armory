package com.starksolution.gametest;

import com.starksolution.StarkSolution;
import com.starksolution.acheron.AcheronBoss;
import com.starksolution.acheron.AcheronKind;
import com.starksolution.acheron.AcheronMob;
import com.starksolution.acheron.base.AcheronStructure;
import com.starksolution.acheron.base.BaseBuilder;
import com.starksolution.acheron.base.BaseKind;
import com.starksolution.acheron.base.BaseLook;
import com.starksolution.acheron.base.BasePlan;
import com.starksolution.acheron.base.Rooms;
import com.starksolution.block.AcheronDoorBlock;
import com.starksolution.block.AcheronEngineBlock;
import com.starksolution.block.AcheronVaultBlock;
import com.starksolution.block.AcheronVaultDoorBlock;
import com.starksolution.block.entity.AcheronConsoleBlockEntity;
import com.starksolution.registry.ModBlocks;
import com.starksolution.registry.ModEntities;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.starksolution.gametest.TestSuits.check;

/** The three islands, the station under the sea, vaults, trophies and what the glasses know. */
@GameTestHolder("starkarmory")
@PrefixGameTestTemplate(false)
public final class IslandTests {
    private static final BoundingBox ISLANDS = new BoundingBox(-62, -14, -26, 62, 32, 26);
    private static final BoundingBox STATION = new BoundingBox(-42, -14, -24, 42, 20, 46);

    private IslandTests() {
    }

    private static void at(GameTestHelper helper, int[] sites, Consumer<List<BlockPos>> then) {
        List<Vec3> centers = new ArrayList<>();
        for (int site : sites) {
            centers.add(TestSuits.remote(helper, site));
        }

        helper.startSequence()
            .thenWaitUntil(() -> centers.forEach(center -> check(TestSuits.areaTicking(helper, center), "chunks")))
            .thenExecute(() -> then.accept(centers.stream().map(BlockPos::containing).toList()))
            .thenSucceed();
    }

    private static void fill(ServerLevel level, BlockPos center, BoundingBox box, BlockState state) {
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(box.minX(), box.minY(), box.minZ()), center.offset(box.maxX(), box.maxY(), box.maxZ()))) {
            if (level.getBlockState(pos) != state) {
                level.setBlock(pos, state, 2 | 16);
            }
        }
    }

    private static void clear(ServerLevel level, BlockPos center, BoundingBox box) {
        level.getEntitiesOfClass(Entity.class, new AABB(center).inflate(75.0), entity -> !(entity instanceof ServerPlayer)).forEach(Entity::discard);
        fill(level, center, box, Blocks.AIR.defaultBlockState());
        level.getEntitiesOfClass(Entity.class, new AABB(center).inflate(75.0), entity -> !(entity instanceof ServerPlayer)).forEach(Entity::discard);
    }

    private static List<BlockState> read(ServerLevel level, BlockPos center, BoundingBox box) {
        List<BlockState> states = new ArrayList<>();
        BlockPos.betweenClosed(center.offset(box.minX(), box.minY(), box.minZ()), center.offset(box.maxX(), box.maxY(), box.maxZ())).forEach(pos -> states.add(level.getBlockState(pos)));
        return states;
    }

    /** The same base whole and chunk by chunk: not one block may differ, and nothing may lie out of its box. */
    private static void slices(ServerLevel level, BaseKind kind, BoundingBox box, BlockPos whole, BlockPos sliced, BlockState before) {
        BasePlan plan = BasePlan.fresh(77L, BaseLook.PLAIN);
        fill(level, whole, box, before);
        fill(level, sliced, box, before);
        long start = System.nanoTime();
        BaseBuilder b = new BaseBuilder(level, whole, null, level.random, kind);
        plan.build(b, kind, 0);
        StarkSolution.LOGGER.info("{} built whole in {} ms", kind, (System.nanoTime() - start) / 1000000L);
        start = System.nanoTime();
        int count = 0;
        for (int x = -64; x < 64; x += 16) {
            for (int z = 48; z >= -48; z -= 16) {
                BlockPos low = sliced.offset(x, -20, z);
                plan.build(new BaseBuilder(level, sliced, new BoundingBox(low.getX(), low.getY(), low.getZ(), low.getX() + 15, low.getY() + 80, low.getZ() + 15), level.random, kind), kind, 0);
                count++;
            }
        }

        StarkSolution.LOGGER.info("{} built in {} slices in {} ms", kind, count, (System.nanoTime() - start) / 1000000L);
        List<BlockState> a = read(level, whole, box);
        List<BlockState> c = read(level, sliced, box);
        int wrong = 0;
        for (int i = 0; i < a.size(); i++) {
            wrong += a.get(i) == c.get(i) ? 0 : 1;
        }

        check(wrong == 0, wrong + " blocks differ between the whole and its slices");
        BoundingBox outer = new AcheronStructure.Piece(kind, whole, 0, plan).getBoundingBox();
        BoundingBox reach = b.reach();
        check(reach != null && reach.getXSpan() > 60, "hardly anything was built: " + reach);
        check(
            reach.minX() >= outer.minX() && reach.maxX() <= outer.maxX() && reach.minZ() >= outer.minZ() && reach.maxZ() <= outer.maxZ() && reach.minY() >= outer.minY() && reach.maxY() <= outer.maxY(),
            "it reaches " + reach + " out of " + outer
        );
        clear(level, whole, box);
        clear(level, sliced, box);
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void islandSlicesMakeTheWhole(GameTestHelper helper) {
        BasePlan plan = BasePlan.fresh(77L, BaseLook.PLAIN);
        check(plan.redrawn(BaseKind.PLATFORM), "still the old platform");
        CompoundTag half = new CompoundTag();
        plan.save(half);
        half.putInt("Plan", 3);
        check(!BasePlan.load(half).redrawn(BaseKind.PLATFORM) && BasePlan.load(half).redrawn(BaseKind.FACTORY), "a platform of the 2.8 would change halfway");
        at(helper, new int[]{132, 133}, at -> slices(helper.getLevel(), BaseKind.PLATFORM, ISLANDS, at.get(0), at.get(1), Blocks.AIR.defaultBlockState()));
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void stationSlicesMakeTheWhole(GameTestHelper helper) {
        at(helper, new int[]{134, 135}, at -> slices(helper.getLevel(), BaseKind.STATION, STATION, at.get(0), at.get(1), Blocks.WATER.defaultBlockState()));
    }

    private static boolean free(ServerLevel level, double x, double y, double z) {
        return level.noCollision(new AABB(x - 0.3, y + 0.01, z - 0.3, x + 0.3, y + 1.8, z + 0.3));
    }

    /** Every cell one can get to on foot, a block up at most. */
    private static Set<BlockPos> walk(ServerLevel level, BlockPos start) {
        Set<Long> seen = new HashSet<>();
        Deque<double[]> next = new ArrayDeque<>();
        next.add(new double[]{start.getX() + 0.5, start.getY(), start.getZ() + 0.5});
        Set<BlockPos> reached = new HashSet<>();
        while (!next.isEmpty() && seen.size() < 60000) {
            double[] here = next.poll();
            BlockPos cell = BlockPos.containing(here[0], here[1] + 0.01, here[2]);
            if (!seen.add(BlockPos.asLong(cell.getX(), (int)Math.round(here[1] * 2.0), cell.getZ()))) {
                continue;
            }

            reached.add(cell);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                double x = cell.getX() + 0.5 + side.getStepX();
                double z = cell.getZ() + 0.5 + side.getStepZ();
                for (double up = 1.0; up >= -3.0; up -= 0.5) {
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

    private static boolean armoured(BlockState state) {
        return state.getBlock() instanceof AcheronVaultBlock && state.getValue(AcheronVaultBlock.SEALED);
    }

    /** What can be dug through from the vault without touching its armour: only the vault itself. */
    private static void sealed(ServerLevel level, BlockPos vault, StringBuilder wrong) {
        Set<BlockPos> seen = new HashSet<>();
        Deque<BlockPos> next = new ArrayDeque<>(List.of(vault));
        while (!next.isEmpty() && seen.size() <= 700) {
            BlockPos pos = next.poll();
            if (!armoured(level.getBlockState(pos)) && seen.add(pos)) {
                for (Direction side : Direction.values()) {
                    next.add(pos.relative(side));
                }
            }
        }

        if (seen.size() > 700) {
            wrong.append("one can dig into the vault; ");
        }
    }

    /** Lit rooms that can be walked to, nobody in a wall, a closed vault, a chest of its own in every room. */
    private static void rooms(ServerLevel level, BaseBuilder b, BlockPos center, BoundingBox box, String start, StringBuilder wrong) {
        Map<String, BlockPos> marks = b.marks();
        List<BlockPos> dark = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(box.minX(), box.minY(), box.minZ()), center.offset(box.maxX(), box.maxY(), box.maxZ()))) {
            if (level.getBlockState(pos).isAir() && level.getBlockState(pos.above()).isAir() && level.getBrightness(LightLayer.BLOCK, pos) == 0
                && level.getBlockState(pos.below()).isValidSpawn(level, pos.below(), EntityType.ZOMBIE)) {
                dark.add(pos.subtract(center));
            }
        }

        // Tops of roofs and walls do not count: from there nothing gets in.
        dark.removeIf(pos -> pos.getY() != 1 && level.canSeeSky(center.offset(pos)));
        if (!dark.isEmpty()) {
            wrong.append("pitch dark in ").append(dark.size()).append(" places, ").append(dark.stream().filter(pos -> dark.indexOf(pos) % Math.max(1, dark.size() / 12) == 0).map(BlockPos::toShortString).toList()).append("; ");
        }

        for (AcheronMob mob : level.getEntitiesOfClass(AcheronMob.class, new AABB(center).inflate(70.0))) {
            if (!level.noCollision(mob, mob.getBoundingBox().deflate(0.05))) {
                wrong.append(mob.kind()).append(" in a wall at ").append(mob.blockPosition().subtract(center).toShortString()).append("; ");
            }
        }

        List<net.minecraft.world.entity.item.ItemEntity> loose = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(center).inflate(70.0));
        if (!loose.isEmpty()) {
            wrong.append("fallen off: ").append(loose.stream().limit(8).map(item -> item.getItem() + " " + item.blockPosition().subtract(center).toShortString()).toList()).append("; ");
        }

        sealed(level, marks.get("VAULT"), wrong);
        marks.forEach((name, pos) -> {
            String room = name.replaceAll("\\d", "");
            for (Rooms kind : Rooms.values()) {
                if (kind.name().equals(room) && chests(level, new AABB(pos).inflate(9.0, 2.0, 9.0), kind.loot()) == 0) {
                    wrong.append("no chest in ").append(name).append("; ");
                }
            }
        });
        if (chests(level, new AABB(marks.get("VAULT")).inflate(14.0, 3.0, 4.0), BaseBuilder.VAULT_LOOT) < 2) {
            wrong.append("nothing in the vault; ");
        }

        BlockPos.betweenClosed(center.offset(box.minX(), box.minY(), box.minZ()), center.offset(box.maxX(), box.maxY(), box.maxZ())).forEach(pos -> {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof AcheronDoorBlock || state.getBlock() instanceof AcheronVaultDoorBlock) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16);
            }
        });
        Set<BlockPos> reached = walk(level, marks.get(start));
        marks.forEach((name, pos) -> {
            int light = level.getBrightness(LightLayer.BLOCK, pos);
            if (light < 7) {
                wrong.append(name).append(" is dark, ").append(light).append("; ");
            }

            if (!reached.contains(pos)) {
                wrong.append("no way to ").append(name).append(' ').append(pos.subtract(center).toShortString()).append("; ");
            }
        });
    }

    private static int chests(ServerLevel level, AABB box, ResourceLocation loot) {
        int found = 0;
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
            if (level.getBlockState(pos).getBlock() instanceof ChestBlock && level.getBlockEntity(pos) != null) {
                found += loot.toString().equals(level.getBlockEntity(pos).saveWithoutMetadata().getString("LootTable")) ? 1 : 0;
            }
        }

        return found;
    }

    /** Laboratory, tower and dock from the main deck; engines burning over nothing, a glass floor with nothing under it. */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void everyRoomOfTheIslands(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3[] centers = {TestSuits.remote(helper, 136), TestSuits.remote(helper, 137), TestSuits.remote(helper, 138), TestSuits.remote(helper, 139)};
        BaseBuilder[] builders = new BaseBuilder[centers.length];
        java.util.function.BooleanSupplier lit = TestSuits.lit(helper, centers);
        helper.startSequence().thenWaitUntil(() -> {
            for (Vec3 center : centers) {
                check(TestSuits.areaTicking(helper, center), "chunks");
            }
        }).thenExecute(() -> {
            for (int i = 0; i < centers.length; i++) {
                fill(level, BlockPos.containing(centers[i]), ISLANDS, Blocks.AIR.defaultBlockState());
                builders[i] = new BaseBuilder(level, BlockPos.containing(centers[i]), null, level.random, BaseKind.PLATFORM);
                BasePlan.fresh(i * 991L + 5L, BaseLook.values()[i]).build(builders[i], BaseKind.PLATFORM, 0);
            }
        }).thenIdle(60).thenWaitUntil(() -> check(lit.getAsBoolean(), "the light is still on its way")).thenIdle(5).thenExecute(() -> {
            StringBuilder wrong = new StringBuilder();
            for (int i = 0; i < centers.length; i++) {
                wrong.append(i).append(": ");
                int before = wrong.length();
                BlockPos center = BlockPos.containing(centers[i]);
                check(builders[i].marks().keySet().containsAll(List.of("DECK", "HALL", "VAULT", "TOWER", "CABIN", "DOCK", "HANGAR", "LABORATORY")), "rooms: " + builders[i].marks().keySet());
                AcheronConsoleBlockEntity console = (AcheronConsoleBlockEntity)level.getBlockEntity(center.offset(0, 1, -13));
                long all = level.getEntitiesOfClass(AcheronMob.class, new AABB(center).inflate(70.0), AcheronMob::defends).size();
                if (console == null || console.guards() != all || all < 12) {
                    wrong.append("the console counts ").append(console == null ? "nobody" : console.guards()).append(" of ").append(all).append("; ");
                }

                int engines = 0;
                int glass = 0;
                for (BlockPos pos : BlockPos.betweenClosed(center.offset(-62, -14, -26), center.offset(62, 0, 26))) {
                    BlockState state = level.getBlockState(pos);
                    if (state.is(ModBlocks.ACHERON_ENGINE.get()) && state.getValue(AcheronEngineBlock.LIT) && AcheronEngineBlock.width(level, pos) == 3) {
                        engines++;
                        for (int y = 1; y < 8; y++) {
                            if (!level.getBlockState(pos.below(y)).isAir()) {
                                wrong.append("an engine burns into the base; ");
                            }
                        }
                    }

                    if (pos.getY() == center.getY() && state.is(ModBlocks.ACHERON_GLASS.get())) {
                        boolean open = true;
                        for (int y = 1; y < 14; y++) {
                            open &= level.getBlockState(pos.below(y)).isAir();
                        }

                        glass += open ? 1 : 0;
                    }
                }

                if (engines < 10 || glass < 60) {
                    wrong.append(engines).append(" engines, ").append(glass).append(" panes of glass over nothing; ");
                }

                rooms(level, builders[i], center, ISLANDS, "DECK", wrong);
                wrong.append(wrong.length() == before ? "ok " : "\n");
                clear(level, center, ISLANDS);
            }

            check(!wrong.toString().contains(";"), wrong.toString());
        }).thenSucceed();
    }

    /** Under the sea: dry where it has to be, and it stays so; flooded where it is broken. */
    @GameTest(template = "empty", timeoutTicks = 700)
    public static void theStationKeepsTheSeaOut(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3[] centers = {TestSuits.remote(helper, 140), TestSuits.remote(helper, 141)};
        BaseBuilder[] builders = new BaseBuilder[centers.length];
        java.util.function.BooleanSupplier lit = TestSuits.lit(helper, centers);
        List<Set<BlockPos>> dry = new ArrayList<>();
        helper.startSequence().thenWaitUntil(() -> {
            for (Vec3 center : centers) {
                check(TestSuits.areaTicking(helper, center), "chunks");
            }
        }).thenExecute(() -> {
            for (int i = 0; i < centers.length; i++) {
                BlockPos center = BlockPos.containing(centers[i]);
                fill(level, center, STATION, Blocks.WATER.defaultBlockState());
                fill(level, center, new BoundingBox(-42, -14, -24, 42, -10, 46), Blocks.SANDSTONE.defaultBlockState());
                builders[i] = new BaseBuilder(level, center, null, level.random, BaseKind.STATION);
                BasePlan.fresh(i * 991L + 5L, i == 0 ? BaseLook.PLAIN : BaseLook.SEA).build(builders[i], BaseKind.STATION, 0);
                Set<BlockPos> air = new HashSet<>();
                for (BlockPos pos : BlockPos.betweenClosed(center.offset(-42, -9, -24), center.offset(42, 19, 45))) {
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir()) {
                        air.add(pos.immutable());
                    } else if (state.is(Blocks.WATER) && Math.abs(pos.getX() - center.getX()) < 41 && pos.getY() - center.getY() < 18) {
                        // Every drop looks for a way in.
                        level.scheduleTick(pos, Fluids.WATER, 1 + pos.getY() % 3);
                    }
                }

                dry.add(air);
            }
        }).thenIdle(120).thenWaitUntil(() -> check(lit.getAsBoolean(), "the light is still on its way")).thenIdle(5).thenExecute(() -> {
            StringBuilder wrong = new StringBuilder();
            for (int i = 0; i < centers.length; i++) {
                wrong.append(i).append(": ");
                int before = wrong.length();
                BlockPos center = BlockPos.containing(centers[i]);
                Map<String, BlockPos> marks = builders[i].marks();
                check(marks.keySet().containsAll(List.of("GATE", "HALL", "VAULT", "LABORATORY", "PUMPS")), "rooms: " + marks.keySet());
                List<BlockPos> wet = dry.get(i).stream().filter(pos -> !level.getFluidState(pos).isEmpty()).toList();
                if (dry.get(i).size() < 5000 || !wet.isEmpty()) {
                    wrong.append(wet.size()).append(" of ").append(dry.get(i).size()).append(" dry places are under water, ").append(wet.stream().limit(5).map(pos -> pos.subtract(center).toShortString()).toList()).append("; ");
                }

                marks.forEach((name, pos) -> {
                    boolean water = level.getFluidState(pos).is(FluidTags.WATER);
                    if (water != (name.equals("LABORATORY") || name.equals("PUMPS") || name.equals("OUTSIDE"))) {
                        wrong.append(name).append(water ? " is flooded; " : " is dry; ");
                    }
                });
                AcheronConsoleBlockEntity console = (AcheronConsoleBlockEntity)level.getBlockEntity(center.offset(0, 1, -10));
                long all = level.getEntitiesOfClass(AcheronMob.class, new AABB(center).inflate(70.0), AcheronMob::defends).size();
                if (console == null || console.guards() != all || all < 10) {
                    wrong.append("the console counts ").append(console == null ? "nobody" : console.guards()).append(" of ").append(all).append("; ");
                }

                rooms(level, builders[i], center, STATION, "OUTSIDE", wrong);
                wrong.append(wrong.length() == before ? "ok " : "\n");
                clear(level, center, STATION);
            }

            check(!wrong.toString().contains(";"), wrong.toString());
        }).thenSucceed();
    }

    /** In outposts and factories too the vault is one piece of armour. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void everyVaultIsClosed(GameTestHelper helper) {
        at(helper, new int[]{142, 143}, at -> {
            ServerLevel level = helper.getLevel();
            StringBuilder wrong = new StringBuilder();
            BaseKind[] kinds = {BaseKind.OUTPOST, BaseKind.FACTORY};
            for (int i = 0; i < 2; i++) {
                BaseBuilder b = new BaseBuilder(level, at.get(i), null, level.random, kinds[i]);
                BasePlan.fresh(5L, BaseLook.PLAIN).build(b, kinds[i], 36);
                sealed(level, b.marks().get("VAULT"), wrong);
                if (chests(level, new AABB(b.marks().get("VAULT")).inflate(5.0), BaseBuilder.VAULT_LOOT) < 1) {
                    wrong.append("nothing in the vault of ").append(kinds[i]).append("; ");
                }

                BlockPos other = at.get(i);
                CompoundTag tag = new CompoundTag();
                BasePlan.fresh(5L, BaseLook.PLAIN).save(tag);
                tag.putInt("Plan", 3);
                level.getEntitiesOfClass(Entity.class, new AABB(other).inflate(75.0), entity -> !(entity instanceof ServerPlayer)).forEach(Entity::discard);
                fill(level, other, new BoundingBox(-42, -9, -32, 42, 60, 48), Blocks.AIR.defaultBlockState());
                BasePlan.load(tag).build(new BaseBuilder(level, other, null, level.random, kinds[i]), kinds[i], 36);
                for (BlockPos pos : BlockPos.betweenClosed(other.offset(-42, -9, -32), other.offset(42, 18, 48))) {
                    if (level.getBlockState(pos).getBlock() instanceof AcheronVaultBlock) {
                        wrong.append("a base of the 2.8 gets a vault halfway; ");
                        break;
                    }
                }

                clear(level, other, new BoundingBox(-42, -9, -32, 42, 70, 48));
            }

            check(wrong.isEmpty(), wrong.toString());
        });
    }

    /** Neither fists nor bombs: only when the master of the base falls does the vault open, and then it is a door like others. */
    @GameTest(template = "empty", timeoutTicks = 500)
    public static void theVaultOpensAfterTheBoss(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, 144);
        BlockPos at = BlockPos.containing(center);
        BlockPos door = at.offset(6, 0, 0);
        BlockPos wall = at.offset(8, 0, 0);
        ServerPlayer[] hero = new ServerPlayer[1];
        helper.startSequence().thenWaitUntil(() -> check(TestSuits.areaTicking(helper, center), "chunks")).thenExecute(() -> {
            level.getServer().setDifficulty(Difficulty.NORMAL, true);
            fill(level, at, new BoundingBox(-20, -1, -20, 20, -1, 20), Blocks.STONE.defaultBlockState());
            BaseBuilder b = new BaseBuilder(level, at, null, level.random, BaseKind.STATION);
            b.console(0, 0, -6, 6);
            BlockState shut = ModBlocks.ACHERON_VAULT_DOOR.get().defaultBlockState().setValue(AcheronVaultBlock.SEALED, true);
            level.setBlockAndUpdate(door, shut);
            level.setBlockAndUpdate(door.above(), shut);
            level.setBlockAndUpdate(wall, ModBlocks.ACHERON_VAULT.get().defaultBlockState().setValue(AcheronVaultBlock.SEALED, true));
            hero[0] = TestSuits.rider(helper);
            hero[0].setPos(center.add(4.0, 0.0, 0.0));
            check(level.getBlockState(wall).getDestroyProgress(hero[0], level, wall) == 0.0F, "a fist can dig the vault");
            level.explode(null, door.getX() + 0.5, door.getY() + 2.5, door.getZ() + 0.5, 6.0F, Level.ExplosionInteraction.TNT);
            AcheronDoorBlock.blast(level, Vec3.atCenterOf(door), 3.0);
            check(armoured(level.getBlockState(door)) && armoured(level.getBlockState(wall)), "a bomb opens the vault");
            level.getBlockState(door).use(level, hero[0], net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(door), Direction.WEST, door, false));
            check(!level.getBlockState(door).getValue(AcheronVaultDoorBlock.OPEN), "it opens for anybody");
            AcheronConsoleBlockEntity console = (AcheronConsoleBlockEntity)level.getBlockEntity(at.offset(0, 0, -6));
            AcheronBoss boss = console.wake(hero[0]);
            check(boss != null && boss.kind() == AcheronKind.AUDITOR, "the station wakes " + (boss == null ? "nobody" : boss.kind()));
            boss.hurt(level.damageSources().genericKill(), Float.MAX_VALUE);
        }).thenWaitUntil(() -> {
            BlockState state = level.getBlockState(door);
            check(state.getBlock() instanceof AcheronVaultDoorBlock && !armoured(state) && state.getValue(AcheronVaultDoorBlock.OPEN) && level.getBlockState(door.above()).getValue(AcheronVaultDoorBlock.OPEN), "the vault stays shut");
            check(!armoured(level.getBlockState(wall)), "its walls stay sealed");
        }).thenExecute(() -> {
            level.getBlockState(door).use(level, hero[0], net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(door), Direction.WEST, door, false));
            check(!level.getBlockState(door).getValue(AcheronVaultDoorBlock.OPEN), "afterwards it can not be closed by hand");
            clear(level, at, new BoundingBox(-20, -1, -20, 20, 8, 20));
        }).thenSucceed();
    }

    /** Fire under a lit engine, none under one that redstone keeps off. */
    @GameTest(template = "empty", timeoutTicks = 300)
    public static void enginesBurnWhoeverIsUnderThem(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, 145);
        BlockPos at = BlockPos.containing(center);
        Pig[] pigs = new Pig[2];
        helper.startSequence().thenWaitUntil(() -> check(TestSuits.areaTicking(helper, center), "chunks")).thenExecute(() -> {
            fill(level, at, new BoundingBox(-8, -1, -8, 12, -1, 8), Blocks.STONE.defaultBlockState());
            for (int i = 0; i < 2; i++) {
                BlockPos engine = at.offset(i * 8, 4, 0);
                level.setBlockAndUpdate(engine, ModBlocks.ACHERON_ENGINE.get().defaultBlockState());
                pigs[i] = EntityType.PIG.create(level);
                pigs[i].setNoAi(true);
                pigs[i].moveTo(engine.getX() + 0.5, engine.getY() - 3.0, engine.getZ() + 0.5, 0.0F, 0.0F);
                pigs[i].setNoGravity(true);
                level.addFreshEntity(pigs[i]);
            }

            level.setBlockAndUpdate(at.offset(8, 5, 0), Blocks.REDSTONE_BLOCK.defaultBlockState());
            check(!level.getBlockState(at.offset(8, 4, 0)).getValue(AcheronEngineBlock.LIT), "redstone does not turn it off");
        }).thenIdle(40).thenExecute(() -> {
            check(pigs[0].getHealth() < pigs[0].getMaxHealth(), "no fire under the engine");
            check(pigs[1].getHealth() == pigs[1].getMaxHealth(), "an engine that is off burns");
            clear(level, at, new BoundingBox(-8, -1, -8, 12, 6, 8));
        }).thenSucceed();
    }

    /** It lets people through and gives them their breath back; it holds the water. */
    @GameTest(template = "empty", timeoutTicks = 300)
    public static void theMembraneHoldsTheWater(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, 146);
        BlockPos at = BlockPos.containing(center);
        Pig[] pig = new Pig[1];
        helper.startSequence().thenWaitUntil(() -> check(TestSuits.areaTicking(helper, center), "chunks")).thenExecute(() -> {
            fill(level, at, new BoundingBox(-3, -1, -3, 3, 4, 3), Blocks.STONE.defaultBlockState());
            fill(level, at, new BoundingBox(-2, 0, 0, 2, 1, 0), Blocks.AIR.defaultBlockState());
            for (int y = 0; y < 2; y++) {
                level.setBlockAndUpdate(at.offset(0, y, 0), ModBlocks.ACHERON_MEMBRANE.get().defaultBlockState());
            }

            level.setBlockAndUpdate(at.offset(-1, 1, 0), Blocks.WATER.defaultBlockState());
            level.setBlockAndUpdate(at.offset(-2, 1, 0), Blocks.WATER.defaultBlockState());
            pig[0] = EntityType.PIG.create(level);
            pig[0].setNoAi(true);
            pig[0].moveTo(center.x, center.y, center.z, 0.0F, 0.0F);
            pig[0].setAirSupply(5);
            level.addFreshEntity(pig[0]);
        }).thenIdle(60).thenExecute(() -> {
            check(level.getFluidState(at.offset(-1, 0, 0)).is(FluidTags.WATER), "the water does not even fall");
            check(level.getBlockState(at).is(ModBlocks.ACHERON_MEMBRANE.get()) && level.getBlockState(at.offset(1, 0, 0)).isAir() && level.getBlockState(at.offset(1, 1, 0)).isAir(), "the water comes through");
            check(level.noCollision(new AABB(at)), "nobody can walk through");
            pig[0].setAirSupply(5);
            pig[0].move(net.minecraft.world.entity.MoverType.SELF, new Vec3(0.02, 0.0, 0.0));
            check(pig[0].getAirSupply() == pig[0].getMaxAirSupply(), "it does not give the breath back: " + pig[0].getAirSupply());
            clear(level, at, new BoundingBox(-3, -1, -3, 3, 4, 3));
        }).thenSucceed();
    }

    /** Every kind of room has its own things in its chest, and the vault the best ones. */
    @GameTest(template = "empty")
    public static void everyRoomHasItsOwnChest(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Map<String, Set<String>> found = new TreeMap<>();
        for (Rooms room : Rooms.values()) {
            found.put(room.name(), loot(level, room.loot()));
        }

        found.put("VAULT", loot(level, BaseBuilder.VAULT_LOOT));
        found.put("STATION", loot(level, BaseKind.STATION.loot()));
        found.forEach((name, items) -> check(items.size() >= 4, name + " has only " + items));
        check(new HashSet<>(found.values()).size() == found.size(), "two rooms with the same things: " + found);
        check(found.get("VAULT").contains("starkarmory:new_element") && found.get("VAULT").contains("starkarmory:nanites"), "a poor vault: " + found.get("VAULT"));
        helper.succeed();
    }

    private static Set<String> loot(ServerLevel level, ResourceLocation id) {
        LootTable table = level.getServer().getLootData().getLootTable(id);
        Set<String> items = new TreeSet<>();
        for (int i = 0; i < 300; i++) {
            table.getRandomItems(new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO).create(LootContextParamSets.CHEST), i)
                .forEach(stack -> items.add(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()));
        }

        return items;
    }

    /** A trophy from each master; and everything a base is made of can be made at home. */
    @GameTest(template = "empty")
    public static void trophiesAndBlocksForOnesOwnBase(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        StringBuilder wrong = new StringBuilder();
        for (AcheronKind kind : new AcheronKind[]{AcheronKind.SMELTER, AcheronKind.CASTELLAN, AcheronKind.FLOCK, AcheronKind.AUDITOR}) {
            LivingEntity boss = ModEntities.acheron(kind).create(level);
            boss.setPos(helper.absoluteVec(new Vec3(1.0, 2.0, 1.0)));
            LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.THIS_ENTITY, boss).withParameter(LootContextParams.ORIGIN, boss.position())
                .withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().generic()).create(LootContextParamSets.ENTITY);
            boolean trophy = level.getServer().getLootData().getLootTable(boss.getLootTable()).getRandomItems(params).stream().anyMatch(stack -> stack.is(ModBlocks.trophy(kind).asItem()));
            if (!trophy) {
                wrong.append(kind).append(" leaves no trophy; ");
            }
        }

        Set<net.minecraft.world.item.Item> made = new HashSet<>();
        level.getRecipeManager().getRecipes().forEach(recipe -> made.add(recipe.getResultItem(level.registryAccess()).getItem()));
        for (Block block : BuiltInRegistries.BLOCK) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
            if (id.getNamespace().equals("starkarmory") && id.getPath().startsWith("acheron_") && block != ModBlocks.ACHERON_CONSOLE.get() && !made.contains(block.asItem())) {
                wrong.append("no recipe for ").append(id.getPath()).append("; ");
            }

            if (id.getNamespace().equals("starkarmory") && (id.getPath().startsWith("acheron_") || id.getPath().startsWith("trophy_")) && block != ModBlocks.ACHERON_CONSOLE.get()) {
                List<net.minecraft.world.item.ItemStack> drops = Block.getDrops(block.defaultBlockState(), level, helper.absolutePos(BlockPos.ZERO), null, null, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.NETHERITE_PICKAXE));
                if (drops.isEmpty()) {
                    wrong.append(id.getPath()).append(" is lost when it is taken away; ");
                }
            }
        }

        check(wrong.isEmpty(), wrong.toString());
        helper.succeed();
    }

    /** From behind it hurts more, for those who carry something there; the others have their own weak point. */
    @GameTest(template = "empty")
    public static void theBackIsAWeakPoint(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 2.0, 1.5));
        ServerPlayer player = TestSuits.player(helper);
        StringBuilder wrong = new StringBuilder();
        for (AcheronKind kind : AcheronKind.values()) {
            float[] lost = new float[2];
            for (int side = 0; side < 2; side++) {
                AcheronMob mob = ModEntities.acheron(kind).create(level);
                mob.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
                mob.yBodyRot = 0.0F;
                // It looks south.
                player.setPos(at.add(0.0, 0.0, side == 0 ? 2.0 : -2.0));
                float before = mob.getHealth();
                mob.hurt(level.damageSources().playerAttack(player), 6.0F);
                lost[side] = before - mob.getHealth();
            }

            if (kind.softBack() ? lost[1] < lost[0] * 1.4F || lost[0] <= 0.0F : kind != AcheronKind.CASTELLAN && lost[1] != lost[0]) {
                wrong.append(kind).append(" loses ").append(lost[0]).append(" in front and ").append(lost[1]).append(" behind; ");
            }
        }

        check(AcheronKind.SOLDIER.softBack() && AcheronKind.SHIELD.softBack() && !AcheronKind.TURRET.softBack(), "whose back is it");
        check(wrong.isEmpty(), wrong.toString());
        helper.succeed();
    }

    /** The glasses have something to say of each of them, in both languages. */
    @GameTest(template = "empty")
    public static void everyKindHasItsWeakness(GameTestHelper helper) {
        for (String language : new String[]{"en_us", "it_it"}) {
            try (var in = new java.io.InputStreamReader(IslandTests.class.getResourceAsStream("/assets/starkarmory/lang/" + language + ".json"), java.nio.charset.StandardCharsets.UTF_8)) {
                var words = com.google.gson.JsonParser.parseReader(in).getAsJsonObject();
                for (AcheronKind kind : AcheronKind.values()) {
                    check(words.has("hud.starkarmory.weak." + kind.id()), language + " says nothing of " + kind.id());
                }
            } catch (java.io.IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
        }

        helper.succeed();
    }
}
