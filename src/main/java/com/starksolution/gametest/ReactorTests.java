package com.starksolution.gametest;

import com.starksolution.suit.SuitDefinition;
import com.starksolution.suit.NanoReactors;
import net.minecraft.core.NonNullList;
import com.starksolution.energy.ShellPower;
import com.starksolution.entity.SuitShellEntity;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.config.CommonConfig;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.BlockItem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import java.util.Set;
import java.util.Random;
import java.util.Map;
import java.util.List;
import java.util.IdentityHashMap;
import java.util.HashSet;
import java.util.HashMap;
import java.util.Collections;
import java.util.Collection;
import java.util.ArrayList;
import com.starksolution.registry.ModBlocks;
import com.starksolution.energy.ReactorShapes;
import com.starksolution.energy.ReactorGroup;
import com.starksolution.block.entity.ArcReactorBlockEntity;
import com.starksolution.block.ReactorTier;
import com.starksolution.block.ArcReactorBlock;
import static com.starksolution.gametest.TestSuits.check;

import com.starksolution.data.StarkPlayerData;
import com.starksolution.energy.ChestReactor;
import com.starksolution.energy.SuitEnergy;
import com.starksolution.item.ChestReactorItem;
import com.starksolution.item.ReactorUpgradeItem;
import com.starksolution.registry.ModItems;
import com.starksolution.suit.SuitCapabilities;
import com.starksolution.suit.SuitTraits;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The reactor in the chest: shutdown, restart, swaps and the empty one. */
@GameTestHolder("starkarmory")
@PrefixGameTestTemplate(false)
public final class ReactorTests {
    private ReactorTests() {
    }

    private static StarkPlayerData data(ServerPlayer player) {
        return StarkPlayerData.get(player).orElseThrow();
    }

    private static void done(GameTestHelper helper, ServerPlayer player) {
        player.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void suitGoesDarkAndRestarts(GameTestHelper helper) {
        ServerPlayer player = TestSuits.duelist(helper, "mark_7", 30.0);
        ChestReactor reactor = data(player).reactor();
        reactor.install(1, 100000);
        TestSuits.tick(player);
        check(SuitCapabilities.fullSuit(player) != null && player.getAbilities().mayfly, "the suit should run");
        check(SuitEnergy.get(player) == reactor.energy(), "the suit does not draw on the reactor");
        check(SuitTraits.sealed(player), "a running suit is watertight");

        reactor.setEnergy(2900);
        TestSuits.tick(player);
        check(reactor.power() == ChestReactor.Power.OFF, "still on at 3%");
        check(SuitCapabilities.fullSuit(player) == null && !SuitCapabilities.of(player).canFly(), "a dark suit still works");
        check(SuitCapabilities.wornSuit(player) != null, "a dark suit is still worn");
        check(!SuitTraits.sealed(player), "a dark suit still gives air");
        float before = player.getHealth();
        TestSuits.use(player, "repulsor");
        for (int i = 0; i < 25; i++) {
            TestSuits.tick(player);
        }

        check(!player.getAbilities().mayfly, "a dark suit still flies");
        check(player.getHealth() == before, "the shutdown hurts");
        reactor.setEnergy(9000);
        TestSuits.tick(player);
        check(reactor.power() == ChestReactor.Power.OFF, "restarted before 10%");
        reactor.setEnergy(10100);
        TestSuits.tick(player);
        check(reactor.power() == ChestReactor.Power.BOOTING, "no start-up sequence");
        for (int i = 0; i < 39; i++) {
            TestSuits.tick(player);
        }

        check(reactor.power() == ChestReactor.Power.BOOTING, "the start-up is too short");
        TestSuits.tick(player);
        check(reactor.power() == ChestReactor.Power.ON && SuitCapabilities.fullSuit(player) != null, "the suit did not restart");
        done(helper, player);
    }

    @GameTest(template = "empty")
    public static void swappingReactorsKeepsTheEnergy(GameTestHelper helper) {
        ServerPlayer player = TestSuits.player(helper);
        ChestReactor reactor = data(player).reactor();
        ItemStack second = ChestReactorItem.stack(2);
        second.getOrCreateTag().putInt("Energy", 1000);
        reactor.install(1, 60000);
        ((ChestReactorItem)second.getItem()).install(player, data(player), second);
        check(reactor.level() == 2 && reactor.energy() == 61000, "energy after the swap: " + reactor.energy());
        check(second.isEmpty(), "the new reactor is still in the hand");
        ItemStack old = player.getInventory().items.stream().filter(s -> s.is(ChestReactorItem.stack(1).getItem())).findFirst().orElse(ItemStack.EMPTY);
        check(!old.isEmpty() && ChestReactorItem.energy(old) == 0, "the old reactor came back with " + ChestReactorItem.energy(old));

        reactor.setEnergy(250000);
        ((ChestReactorItem)old.getItem()).install(player, data(player), old);
        ItemStack back = player.getInventory().items.stream().filter(s -> s.is(ChestReactorItem.stack(2).getItem())).findFirst().orElse(ItemStack.EMPTY);
        check(reactor.energy() + ChestReactorItem.energy(back) == 250000, "energy lost or made: " + reactor.energy() + " + " + ChestReactorItem.energy(back));

        ItemStack late = new ItemStack(ModItems.REACTOR_UPGRADES.get(1).get());
        check(!((ReactorUpgradeItem)late.getItem()).apply(player, reactor, late), "the second upgrade went in before the first");
        ItemStack first = new ItemStack(ModItems.REACTOR_UPGRADES.get(0).get());
        check(((ReactorUpgradeItem)first.getItem()).apply(player, reactor, first) && reactor.capacity() == 125000, "capacity: " + reactor.capacity());
        reactor.setUpgrade(ChestReactor.Upgrade.EFFICIENCY, 2);
        reactor.setEnergy(1000);
        check(reactor.extract(1000, false) == 1000 && reactor.energy() == 200, "efficiency: left " + reactor.energy());
        done(helper, player);
    }

    @GameTest(template = "empty")
    public static void emptyReactorWeighsOnlyOnItsOwner(GameTestHelper helper) {
        ServerPlayer owner = TestSuits.player(helper);
        ServerPlayer other = TestSuits.player(helper);
        ChestReactor reactor = data(owner).reactor();
        reactor.install(1, 0);
        reactor.setEnergy(0);
        for (int i = 0; i < 21; i++) {
            owner.tickCount = i;
            other.tickCount = i;
            reactor.setEnergy(0);
            TestSuits.tick(owner);
            TestSuits.tick(other);
        }

        check(reactor.exhausted() && owner.hasEffect(MobEffects.WEAKNESS) && owner.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "an empty reactor weighs nothing");
        check(!other.hasEffect(MobEffects.WEAKNESS) && !other.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "a body without reactor suffers");
        reactor.setEnergy(5000);
        TestSuits.tick(owner);
        check(!reactor.exhausted(), "the body does not recover");
        check(other.getHealth() == other.getMaxHealth() && owner.getHealth() == owner.getMaxHealth(), "somebody got hurt");
        done(helper, owner);
        other.discard();
    }

    @GameTest(template = "empty")
    public static void onlyTheBestReactorFillsItself(GameTestHelper helper) {
        for (int level = 1; level <= 3; level++) {
            ChestReactor reactor = new ChestReactor();
            reactor.install(level, 0);
            for (int i = 0; i < 20000; i++) {
                reactor.regenerate(false);
            }

            TestSuits.near(0.25, reactor.ratio(), "charge the reactor of level " + level + " makes by itself");
            reactor.setEnergy(reactor.capacity() / 2);
            reactor.regenerate(false);
            check(reactor.energy() == reactor.capacity() / 2, "a reactor above its limit changes by itself");
        }

        for (int cells = 0; cells <= 3; cells += 3) {
            ChestReactor reactor = new ChestReactor();
            reactor.install(4, 0);
            reactor.setUpgrade(ChestReactor.Upgrade.CAPACITY, cells);
            int ticks = 0;
            while (reactor.ratio() < 1.0F && ticks < 20000) {
                reactor.regenerate(false);
                ticks++;
            }

            check(ticks > 3300 && ticks < 4000, "the best reactor is full in " + ticks + " ticks with " + cells + " cells");
        }

        helper.succeed();
    }

    /** What is left after a while of paying a cost every so many ticks. */
    private static int balance(int generators, int cost, int every, boolean boosting) {
        ChestReactor reactor = new ChestReactor();
        reactor.install(4, 700000);
        reactor.setUpgrade(ChestReactor.Upgrade.GENERATION, generators);
        for (int i = 0; i < every * 40; i++) {
            if (i % every == 0) {
                check(reactor.extract(cost, false) == cost, "the reactor ran out");
            }

            reactor.regenerate(boosting);
        }

        return reactor.energy() - 700000;
    }

    @GameTest(template = "empty")
    public static void useSlowsTheBestReactor(GameTestHelper helper) {
        int rest = balance(0, 0, 10, false);
        int hovering = balance(0, 40, 10, false);
        check(hovering > 0 && hovering < rest / 2, "hovering leaves " + hovering + ", resting " + rest);
        for (int generators = 0; generators <= 3; generators++) {
            check(balance(generators, 360, 10, true) < 0, "a boost costs less than what is made with " + generators + " coils");
            check(balance(generators, 9000, 200, false) < 0, "heavy weapons cost less than what is made with " + generators + " coils");
        }

        helper.succeed();
    }

    /** Empty and dark: with the best reactor the suit comes back by itself, no block around. */
    @GameTest(template = "empty")
    public static void bestReactorRestartsTheSuit(GameTestHelper helper) {
        ServerPlayer player = TestSuits.duelist(helper, "mark_7", 38.0);
        ChestReactor reactor = data(player).reactor();
        reactor.install(4, 0);
        TestSuits.tick(player);
        check(reactor.power() == ChestReactor.Power.OFF, "an empty suit runs");
        int ticks = 0;
        while (reactor.power() != ChestReactor.Power.ON && ticks < 900) {
            TestSuits.tick(player);
            ticks++;
        }

        check(reactor.power() == ChestReactor.Power.ON && SuitCapabilities.fullSuit(player) != null, "still dark after " + ticks + " ticks");
        done(helper, player);
    }

    @GameTest(template = "empty")
    public static void nanotechTakesTheBestReactor(GameTestHelper helper) {
        ServerPlayer player = TestSuits.player(helper);
        SuitDefinition suit = TestSuits.suit("mark_50");
        ItemStack best = ChestReactorItem.stack(4);
        check(!NanoReactors.upgrade(player, best) && best.getCount() == 1, "an upgrade with nothing in the chest");
        check(NanoReactors.install(player, new ItemStack(ModItems.nanoReactor(suit))), "no reactor in the chest");
        ChestReactor reactor = data(player).reactor();
        check(reactor.level() == 3, "level of a new one: " + reactor.level());
        check(NanoReactors.upgrade(player, best), "no upgrade");
        check(reactor.level() == 4 && reactor.nano() == suit && best.isEmpty() && reactor.capacity() == 1500000, "level after the upgrade: " + reactor.level());
        check(!NanoReactors.upgrade(player, ChestReactorItem.stack(4)), "a second upgrade");
        ItemStack out = NanoReactors.remove(player);
        check(NanoReactors.install(player, out) && reactor.level() == 4, "the upgrade is lost outside the chest: " + reactor.level());
        done(helper, player);
    }

    private static Map<BlockPos, Integer> cut(Collection<BlockPos> heap) {
        Map<BlockPos, Integer> owner = new HashMap<>();
        for (ReactorShapes.Cuboid shape : ReactorShapes.split(heap)) {
            check(shape.x() <= 5 && shape.y() <= 5 && shape.z() <= 5, "too big: " + shape);
            for (BlockPos pos : shape.blocks()) {
                check(owner.put(pos, shape.hashCode()) == null, "two shapes share " + pos);
            }
        }

        check(owner.keySet().equals(new HashSet<>(heap)), "blocks left out");
        return owner;
    }

    private static List<BlockPos> box(int x, int y, int z) {
        return new ReactorShapes.Cuboid(BlockPos.ZERO, x, y, z).blocks();
    }

    @GameTest(template = "empty")
    public static void shapesDependOnlyOnTheBlocks(GameTestHelper helper) {
        for (int x = 1; x <= 5; x++) {
            for (int y = 1; y <= 5; y++) {
                for (int z = 1; z <= 5; z++) {
                    check(ReactorShapes.split(box(x, y, z)).size() == 1, x + "x" + y + "x" + z + " is not one reactor");
                }
            }
        }

        check(ReactorShapes.split(box(7, 1, 1)).size() == 2, "a row of seven");
        Random random = new Random(7L);
        for (int round = 0; round < 40; round++) {
            List<BlockPos> heap = new ArrayList<>(box(5, 4, 5));
            heap.removeIf(pos -> random.nextInt(4) == 0);
            Map<BlockPos, Integer> first = cut(heap);
            Collections.shuffle(heap, random);
            check(first.equals(cut(heap)), "the order of the blocks matters");
        }

        cut(new ReactorShapes.Cuboid(BlockPos.ZERO, 12, 5, 12).blocks());
        helper.succeed();
    }

    private static ArcReactorBlockEntity reactor(GameTestHelper helper, BlockPos pos) {
        return (ArcReactorBlockEntity)helper.getLevel().getBlockEntity(pos);
    }

    @GameTest(template = "empty")
    public static void reactorsMergeAndSplitWithTheirEnergy(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos base = helper.absolutePos(new BlockPos(1, 1, 1));
        List<BlockPos> cube = new ReactorShapes.Cuboid(base, 2, 2, 2).blocks();
        for (BlockPos pos : cube) {
            level.setBlockAndUpdate(pos, ModBlocks.ARC_REACTOR.get().defaultBlockState());
        }

        ReactorGroup group = reactor(helper, base.offset(1, 1, 1)).group();
        check(group.shape().volume() == 8 && group.master().getBlockPos().equals(base), "the cube is " + group.shape());
        check(group.energy().getMaxEnergyStored() == 8 * 400000 && group.output() == 8 * 80, "capacity or output do not add up");
        check(level.getBlockState(base).getValue(ArcReactorBlock.FORMED), "the blocks do not look merged");
        group.energy().set(1000003);

        // What gets saved adds up to what there is.
        int saved = cube.stream().mapToInt(pos -> reactor(helper, pos).saveWithoutMetadata().getInt("Energy")).sum();
        check(saved == 1000003, "saved: " + saved);

        BlockPos broken = base.offset(1, 1, 1);
        ArcReactorBlockEntity gone = reactor(helper, broken);
        List<ItemStack> drops = Block.getDrops(level.getBlockState(broken), level, broken, gone);
        level.removeBlock(broken, false);
        int carried = drops.get(0).getTagElement("BlockEntityTag").getInt("Energy");
        check(carried == 125000 && gone.stored() == carried, "the broken block carries " + carried);
        Set<ReactorGroup> groups = Collections.newSetFromMap(new IdentityHashMap<>());
        cube.stream().filter(pos -> !pos.equals(broken)).forEach(pos -> groups.add(reactor(helper, pos).group()));
        int left = groups.stream().mapToInt(g -> g.energy().getEnergyStored()).sum();
        check(groups.size() == 4, "seven blocks make " + groups.size() + " reactors");
        check(left + carried == 1000003, "energy lost or made: " + (left + carried));

        // Put back with its energy, it closes the cube again.
        level.setBlockAndUpdate(broken, ModBlocks.ARC_REACTOR.get().defaultBlockState());
        BlockItem.updateCustomBlockEntityTag(level, null, broken, drops.get(0));
        group = reactor(helper, broken).group();
        check(group.shape().volume() == 8 && group.energy().getEnergyStored() == 1000003, "after placing it back: " + group.shape() + " " + group.energy().getEnergyStored());

        // Another level does not mix in; all eight changed together do.
        check(group.upgrade(reactor(helper, base), ReactorTier.ALLOY, 4) == 4, "one block should have been changed");
        check(reactor(helper, base).group().shape().volume() == 1, "different levels merged");
        for (BlockPos pos : cube) {
            if (reactor(helper, pos).tier() == ReactorTier.PALLADIUM) {
                reactor(helper, pos).group().upgrade(reactor(helper, pos), ReactorTier.ALLOY, 1000);
            }
        }

        // The last one changed is the one that looks around, as it would on its next tick.
        group = reactor(helper, broken).group();
        check(group.shape().volume() == 8 && group.energy().getEnergyStored() == 1000003, "after the upgrade: " + group.shape() + " " + group.energy().getEnergyStored());

        ServerPlayer player = TestSuits.player(helper);
        data(player).reactor().install(1, 0);
        player.setPos(base.getX() + 0.5, base.getY() + 2.0, base.getZ() + 0.5);
        player.setOnGround(true);
        group.tick();
        check(data(player).reactor().energy() == 4000, "standing on it charges " + data(player).reactor().energy());
        cube.forEach(pos -> level.removeBlock(pos, false));
        done(helper, player);
    }

    /** What a client nearby believes, fed only with the packets the server would send it. */
    private static void showAll(GameTestHelper helper, Map<BlockPos, ArcReactorBlockEntity> client, Collection<BlockPos> placed) {
        for (BlockPos pos : placed) {
            ArcReactorBlockEntity real = reactor(helper, pos);
            real.group();
            client.computeIfAbsent(pos, at -> new ArcReactorBlockEntity(at, real.getBlockState()))
                .onDataPacket(null, (ClientboundBlockEntityDataPacket)real.getUpdatePacket());
        }
    }

    /** Every block has to be drawn by one shape only, whatever was there before. */
    private static void drawnOnce(Map<BlockPos, ArcReactorBlockEntity> client, Collection<BlockPos> placed, String when) {
        Map<BlockPos, BlockPos> drawn = new HashMap<>();
        for (BlockPos pos : placed) {
            Vec3i size = client.get(pos).shownSize();
            if (size != null) {
                for (BlockPos part : new ReactorShapes.Cuboid(pos, size.getX(), size.getY(), size.getZ()).blocks()) {
                    check(drawn.put(part, pos) == null, when + ": two shapes are drawn over " + part);
                }
            }
        }
    }

    @GameTest(template = "empty")
    public static void clientsDrawOneShapeOnly(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos base = helper.absolutePos(new BlockPos(1, 1, 1));
        Random random = new Random(11L);
        for (int round = 0; round < 12; round++) {
            List<BlockPos> order = new ArrayList<>(new ReactorShapes.Cuboid(base, 2, 2, 2).blocks());
            if (round > 0) {
                Collections.shuffle(order, random);
            }

            Map<BlockPos, ArcReactorBlockEntity> client = new HashMap<>();
            List<BlockPos> placed = new ArrayList<>();
            for (BlockPos pos : order) {
                level.setBlockAndUpdate(pos, ModBlocks.ARC_REACTOR.get().defaultBlockState());
                placed.add(pos);
                reactor(helper, pos).group();
                showAll(helper, client, placed);
                drawnOnce(client, placed, "round " + round + ", block " + placed.size());
            }

            long leads = placed.stream().filter(pos -> client.get(pos).shownSize() != null).count();
            ReactorGroup whole = reactor(helper, base).group();
            check(whole.energy().getMaxEnergyStored() == 8 * ReactorTier.PALLADIUM.capacity() && whole.output() == 8 * ReactorTier.PALLADIUM.output(), "capacity or charging of the cube");
            check(leads == 1 && new Vec3i(2, 2, 2).equals(client.get(base).shownSize()), leads + " blocks draw the cube");
            order.forEach(pos -> level.removeBlock(pos, false));
        }

        helper.succeed();
    }

    /** Worn: the reactor and nothing else. Without one: the battery. On its own: the battery, or for nanotech the reactor again. */
    @GameTest(template = "empty")
    public static void energyComesFromOneSource(GameTestHelper helper) {
        ServerPlayer player = TestSuits.duelist(helper, "mark_7", 40.0);
        ChestReactor reactor = data(player).reactor();
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        reactor.install(1, 50000);
        SuitEnergy.set(chest, 10000);
        check(SuitEnergy.source(player) == SuitEnergy.Source.REACTOR, "worn with a reactor it runs on " + SuitEnergy.source(player));
        SuitCapabilities.of(player).drain(player, 3000);
        SuitEnergy.extract(player, 2000, false);
        check(reactor.energy() == 45000 && SuitEnergy.get(chest) == 10000, "reactor " + reactor.energy() + ", battery " + SuitEnergy.get(chest));
        reactor.setEnergy(0);
        check(SuitCapabilities.of(player).energy(player) == 0 && SuitEnergy.extract(player, 500, false) == 0 && SuitEnergy.get(chest) == 10000, "an empty reactor borrowed from the battery");

        reactor.setEnergy(50000);
        player.tickCount = 20;
        TestSuits.tick(player);
        int gained = SuitEnergy.get(chest) - 10000;
        check(gained > 0 && gained <= CommonConfig.BATTERY_TOP_UP.get(), "the battery won " + gained + " in a second");

        reactor.install(0, 0);
        int battery = SuitEnergy.get(chest);
        TestSuits.tick(player);
        check(SuitEnergy.source(player) == SuitEnergy.Source.BATTERY && SuitCapabilities.fullSuit(player) != null, "no reactor, no suit");
        SuitCapabilities.of(player).drain(player, 1000);
        check(SuitEnergy.get(chest) == battery - 1000, "the battery gave " + (battery - SuitEnergy.get(chest)));
        SuitEnergy.set(chest, 0);
        TestSuits.tick(player);
        check(SuitCapabilities.fullSuit(player) == null, "it runs on nothing");
        done(helper, player);
    }

    @GameTest(template = "empty")
    public static void nanotechHasOneReserve(GameTestHelper helper) {
        ServerPlayer player = TestSuits.duelist(helper, "mark_50", 44.0);
        ChestReactor reactor = data(player).reactor();
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        reactor.setEnergy(300000);
        SuitEnergy.set(chest, 0);
        player.tickCount = 20;
        TestSuits.tick(player);
        check(SuitEnergy.get(chest) == 0, "the reactor fills a second battery");
        NonNullList<ItemStack> pieces = NonNullList.withSize(4, ItemStack.EMPTY);
        for (EquipmentSlot slot : SuitRack.SLOTS) {
            pieces.set(SuitRack.index(slot), player.getItemBySlot(slot).copy());
            player.setItemSlot(slot, ItemStack.EMPTY);
        }

        SuitShellEntity shell = SuitShellEntity.create(helper.getLevel(), TestSuits.suit("mark_50"), pieces, player.position(), 0.0F, reactor.nanoId(), player.getUUID());
        int before = reactor.energy();
        check(ShellPower.get(shell) == before && ShellPower.spend(shell, 1000), "the suit on its own has no energy");
        check(reactor.energy() < before && SuitEnergy.get(shell.items().get(SuitRack.index(EquipmentSlot.CHEST))) == 0, "it did not draw on the reactor");
        done(helper, player);
    }

    private static InteractionResult click(ServerPlayer player, BlockPos pos, Direction side, ItemStack held) {
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos).relative(side, 0.5), side, pos, false);
        return player.gameMode.useItemOn(player, player.level(), held, InteractionHand.MAIN_HAND, hit);
    }

    @GameTest(template = "empty")
    public static void clickingBuildsLayerByLayer(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = TestSuits.rider(helper);
        BlockPos base = helper.absolutePos(new BlockPos(1, 1, 1));
        player.setPos(base.getX() - 2.0, base.getY(), base.getZ() - 2.0);
        for (BlockPos pos : new ReactorShapes.Cuboid(base, 2, 1, 2).blocks()) {
            level.setBlockAndUpdate(pos, ModBlocks.ARC_REACTOR.get().defaultBlockState());
        }

        ReactorGroup floor = reactor(helper, base).group();
        check(floor.shape().volume() == 4, "the first layer is " + floor.shape());
        floor.energy().set(800000);
        List<BlockPos> below = new ArrayList<>(floor.shape().blocks());
        Collections.shuffle(below, new Random(5L));
        for (int i = 0; i < 4; i++) {
            check(click(player, below.get(i), Direction.UP, new ItemStack(ModBlocks.ARC_REACTOR.get())).consumesAction(), "the click placed nothing");
            BlockPos placed = below.get(i).above();
            check(level.getBlockState(placed).is(ModBlocks.ARC_REACTOR.get()), "no block above without sneaking");
            ReactorGroup now = reactor(helper, base).group();
            if (i < 3) {
                check(now.shape().volume() == 4, "the finished layer broke up at block " + (i + 1) + ": " + now.shape());
                check(reactor(helper, placed).group().shape().volume() == 1 && !level.getBlockState(placed).getValue(ArcReactorBlock.FORMED), "a loose block looks merged");
            } else {
                check(now.shape().volume() == 8 && now.energy().getEnergyStored() == 800000, "the cube: " + now.shape() + ", " + now.energy().getEnergyStored());
            }
        }

        check(click(player, base, Direction.NORTH, new ItemStack(Blocks.STONE)).consumesAction() && level.getBlockState(base.north()).is(Blocks.STONE), "another block is not placed");
        level.removeBlock(base.north(), false);
        check(click(player, base, Direction.NORTH, ItemStack.EMPTY).consumesAction(), "the empty hand reads nothing");

        // As after a restart: every block reads back what it saved, and they find each other again.
        List<BlockPos> cube = new ReactorShapes.Cuboid(base, 2, 2, 2).blocks();
        Map<BlockPos, CompoundTag> saved = new HashMap<>();
        cube.forEach(pos -> saved.put(pos, reactor(helper, pos).saveWithFullMetadata()));
        Collections.shuffle(cube, new Random(3L));
        cube.forEach(pos -> level.setBlockEntity(BlockEntity.loadStatic(pos, level.getBlockState(pos), saved.get(pos))));
        ReactorGroup again = reactor(helper, cube.get(0)).group();
        check(again.shape().volume() == 8 && again.energy().getEnergyStored() == 800000, "after the restart: " + again.shape() + ", " + again.energy().getEnergyStored());
        cube.forEach(pos -> level.removeBlock(pos, false));
        done(helper, player);
    }

    @GameTest(template = "empty")
    public static void nanotechNeedsTheThirdLevel(GameTestHelper helper) {
        ServerPlayer player = TestSuits.duelist(helper, "mark_50", 34.0);
        ChestReactor reactor = data(player).reactor();
        reactor.install(2, 250000);
        TestSuits.tick(player);
        check(SuitCapabilities.fullSuit(player) == null, "nanotech runs on the second level");
        reactor.install(3, 600000);
        for (int i = 0; i < 45; i++) {
            TestSuits.tick(player);
        }

        check(SuitCapabilities.fullSuit(player) != null, "nanotech does not run on the third level");

        CompoundTag old = new CompoundTag();
        old.putBoolean("NewElementReactor", true);
        StarkPlayerData loaded = new StarkPlayerData();
        loaded.load(old);
        check(loaded.reactor().level() == 3 && loaded.reactor().energy() == 600000, "a world from before the levels lost its reactor");
        StarkPlayerData again = new StarkPlayerData();
        again.load(loaded.save());
        check(again.reactor().level() == 3 && again.reactor().energy() == 600000, "the reactor is not saved");
        done(helper, player);
    }
}
