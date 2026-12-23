package com.starkarmory.gametest;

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
