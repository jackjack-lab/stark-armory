package com.starkarmory.gametest;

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
import com.starkarmory.registry.ModBlocks;
import com.starkarmory.energy.ReactorShapes;
import com.starkarmory.energy.ReactorGroup;
import com.starkarmory.block.entity.ArcReactorBlockEntity;
import com.starkarmory.block.ReactorTier;
import com.starkarmory.block.ArcReactorBlock;
import static com.starkarmory.gametest.TestSuits.check;

import com.starkarmory.data.StarkPlayerData;
import com.starkarmory.energy.ChestReactor;
import com.starkarmory.energy.SuitEnergy;
import com.starkarmory.item.ChestReactorItem;
import com.starkarmory.item.ReactorUpgradeItem;
import com.starkarmory.registry.ModItems;
import com.starkarmory.suit.SuitCapabilities;
import com.starkarmory.suit.SuitTraits;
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
        check(groups.size() == 3, "seven blocks make " + groups.size() + " reactors");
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
