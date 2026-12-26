package com.starksolution.gametest;

import static com.starksolution.gametest.TestSuits.check;

import com.starksolution.ability.AbilityToggles;
import com.starksolution.ability.ModAbilities;
import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.armory.ArmoryState;
import com.starksolution.armory.Depot;
import com.starksolution.armory.Homecoming;
import com.starksolution.armory.Orbit;
import com.starksolution.armory.SuitDeposit;
import com.starksolution.armory.SuitIds;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.entity.DropPodEntity;
import com.starksolution.entity.MechEntity;
import com.starksolution.protocol.Deploy;
import com.starksolution.recall.RecallService;
import com.starksolution.registry.ModItems;
import com.starksolution.suit.SuitDefinition;
import com.starksolution.suit.SuitIntegrity;
import com.starksolution.assistant.AssistantOrders;
import com.starksolution.assistant.AssistantOrders.Order;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The big machines, their place in the sky, and the deposit. */
@GameTestHolder("starkarmory")
@PrefixGameTestTemplate(false)
public final class NoteMechTests {
    private static ServerPlayer owner(GameTestHelper helper) {
        ServerPlayer player = TestSuits.rider(helper);
        player.setPos(helper.absoluteVec(new Vec3(2.5, 1.0, 2.5)));
        player.getInventory().add(new ItemStack(ModItems.ARMORY_TABLET.get()));
        StarkPlayerData.get(player).ifPresent(data -> data.setImplant(true));
        return player;
    }

    private static ArmoryRecord record(ServerPlayer owner, String suit, NonNullList<ItemStack> items) {
        ArmoryRecord record = ArmorySavedData.get(owner.server).create(UUID.randomUUID(), owner.getUUID(), TestSuits.suit(suit));
        items.forEach(stack -> SuitIds.stamp(stack, record.id()));
        record.setLoose(owner.level().dimension(), owner.blockPosition());
        return record;
    }

    private static ArmoryRecord standing(ServerPlayer owner, String suit, Vec3 at) {
        NonNullList<ItemStack> items = TestSuits.items(TestSuits.suit(suit));
        ArmoryRecord record = record(owner, suit, items);
        MechEntity mech = MechEntity.create(owner.serverLevel(), TestSuits.suit(suit), items, at, 0.0F, record.id(), owner.getUUID());
        record.setShell(mech.getUUID(), owner.level().dimension(), mech.blockPosition(), items);
        owner.serverLevel().addFreshEntity(mech);
        return record;
    }

    /** Sent home it climbs into the sky and is no more in the world; called, it comes down in a pod. */
    @GameTest(template = "empty", timeoutTicks = 900, batch = "mechcase")
    public static void mechsWaitInTheSky(GameTestHelper helper) {
        ServerPlayer owner = owner(helper);
        ArmoryRecord record = standing(owner, "mark_44", owner.position().add(5.0, 0.0, 0.0));
        boolean[] seen = new boolean[3];
        check(AssistantOrders.give(owner, Order.HOME, List.of(record.id()), null) == 1, "it does not obey without a hall");
        helper.onEachTick(() -> {
            if (!seen[0] && record.state() == ArmoryState.ORBIT) {
                seen[0] = true;
                check(Deploy.find(owner, record) == null, "still in the world");
                check(ArmorySavedData.get(owner.server).depositOf(owner.getUUID()).isEmpty(), "in the deposit as well");
                RecallService.call(owner, record.id(), null);
            }

            seen[1] |= !owner.serverLevel().getEntitiesOfClass(DropPodEntity.class, owner.getBoundingBox().inflate(200.0)).isEmpty();
        });
        helper.succeedWhen(() -> {
            check(seen[0], "never got to the sky: " + record.state());
            check(seen[1], "no pod");
            check(record.state() == ArmoryState.SHELL && Deploy.find(owner, record) instanceof MechEntity mech && mech.distanceTo(owner) < 20.0F, "not back: " + record.state());
            AssistantTests.end(helper, owner);
        });
    }

    /** The fourth piece completes the machine: it is registered and goes up by itself. */
    @GameTest(template = "empty")
    public static void aFinishedMechGoesUp(GameTestHelper helper) {
        ServerPlayer owner = owner(helper);
        NonNullList<ItemStack> items = TestSuits.items(TestSuits.suit("mark_38"));
        for (int i = 0; i < 3; i++) {
            owner.getInventory().add(items.get(i));
        }

        check(!Orbit.collect(owner), "three pieces are enough");
        owner.getInventory().add(items.get(3));
        check(Orbit.collect(owner), "it stays in the bag");
        List<ArmoryRecord> suits = ArmorySavedData.get(owner.server).owned(owner.getUUID());
        check(suits.size() == 1 && suits.get(0).state() == ArmoryState.ORBIT && suits.get(0).hasSnapshot(), "not in the sky");
        check(owner.getInventory().items.stream().noneMatch(stack -> SuitIds.get(stack) != null), "the pieces are still here");
        AssistantTests.end(helper, owner);
    }

    /** Whoever climbs in stands on the ground: the thrusters of last time are off, and landing turns them off. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void theThrustersDoNotStayOn(GameTestHelper helper) {
        ServerPlayer player = AbilityTests.pilot(helper, 119);
        MechEntity mech = AbilityTests.mech(helper, player, "mark_44");
        helper.runAfterDelay(5, () -> TestSuits.use(player, "mech_flight"));
        helper.runAfterDelay(12, () -> {
            check(mech.flying(), "not flying");
            player.stopRiding();
        });
        helper.runAfterDelay(16, () -> {
            check(!AbilityToggles.isOn(mech.reactor(), ModAbilities.MECH_FLIGHT.get()), "the thrusters wait for the next pilot");
            mech.enter(player);
        });
        helper.runAfterDelay(20, () -> {
            check(!mech.flying() && !mech.isNoGravity(), "hangs in the air");
            mech.discard();
            player.discard();
            helper.succeed();
        });
    }

    /** The spare arm brings what it takes to mend the rest too. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aSpareArmMendsTheMachine(GameTestHelper helper) {
        ServerPlayer player = AbilityTests.pilot(helper, 120);
        MechEntity mech = AbilityTests.mech(helper, player, "mark_44");
        mech.setHealth(mech.getMaxHealth() * 0.3F);
        float before = mech.getHealth();
        mech.replaceArm(0);
        check(mech.getHealth() > before + mech.getMaxHealth() * 0.15F, "still at " + mech.getHealth() + " of " + mech.getMaxHealth());
        mech.discard();
        player.discard();
        helper.succeed();
    }

    /** One stroke opens three by three. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void mechsDigThreeByThree(GameTestHelper helper) {
        ServerPlayer player = AbilityTests.pilot(helper, 121);
        MechEntity mech = AbilityTests.mech(helper, player, "mark_38");
        helper.runAfterDelay(5, () -> {
            ServerLevel level = helper.getLevel();
            player.setYRot(0.0F);
            player.setXRot(0.0F);
            BlockPos wall = BlockPos.containing(player.getEyePosition().add(0.0, 0.0, 2.5));
            BlockPos.betweenClosed(wall.offset(-2, -2, 0), wall.offset(2, 2, 0)).forEach(pos -> level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState()));
            player.gameMode.destroyBlock(wall);
            long open = BlockPos.betweenClosedStream(wall.offset(-2, -2, 0), wall.offset(2, 2, 0)).filter(level::isEmptyBlock).count();
            BlockPos.betweenClosed(wall.offset(-2, -2, 0), wall.offset(2, 2, 0)).forEach(pos -> level.removeBlock(pos, false));
            check(open == 9, "blocks gone: " + open);
            mech.discard();
            player.discard();
            helper.succeed();
        });
    }

    private static void damage(NonNullList<ItemStack> items, float left) {
        items.forEach(stack -> SuitIntegrity.set(stack, Math.round(SuitIntegrity.max(stack) * left)));
    }

    /** In the deposit a suit takes its time, the more the worse it is, and can then be called like any other. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void theDepositTakesItsTime(GameTestHelper helper) {
        ServerPlayer owner = owner(helper);
        ArmorySavedData data = ArmorySavedData.get(owner.server);
        ArmoryRecord[] suits = new ArmoryRecord[2];
        for (int i = 0; i < 2; i++) {
            NonNullList<ItemStack> items = TestSuits.items(TestSuits.suit("mark_7"));
            damage(items, i == 0 ? 1.0F : 0.1F);
            suits[i] = record(owner, "mark_7", items);
            Homecoming.suit(owner.server, suits[i], items);
        }

        List<SuitDeposit> entries = data.depositOf(owner.getUUID());
        check(entries.size() == 2, "in the deposit: " + entries.size());
        int whole = Depot.waiting(owner.server, entries.get(0));
        int broken = Depot.waiting(owner.server, entries.get(1));
        check(whole >= 5 * 1200 - 20 && broken <= 10 * 1200 && broken > whole + 1200, "ticks: whole " + whole + ", broken " + broken);
        RecallService.call(owner, suits[0].id(), null);
        check(suits[0].state() == ArmoryState.DEPOSIT, "left at once");
        data.depositReady(entries.get(0).id(), 0L);
        RecallService.call(owner, suits[0].id(), null);
        check(suits[0].state() == ArmoryState.SHELL && data.depositOf(owner.getUUID()).size() == 1, "ready, and does not come: " + suits[0].state());
        AssistantTests.end(helper, owner);
    }

    /** Minerals loaded from the table mend what is in there, and are used up. */
    @GameTest(template = "empty")
    public static void mineralsMendTheDeposit(GameTestHelper helper) {
        ServerPlayer owner = owner(helper);
        NonNullList<ItemStack> items = TestSuits.items(TestSuits.suit("mark_7"));
        damage(items, 0.5F);
        ArmoryRecord record = record(owner, "mark_7", items);
        Homecoming.suit(owner.server, record, items);
        check(Depot.load(owner) == 0, "loaded nothing");
        owner.getInventory().add(new ItemStack(Items.IRON_INGOT, 64));
        int loaded = Depot.load(owner);
        int left = owner.getInventory().countItem(Items.IRON_INGOT);
        check(loaded > 0 && loaded + left == 64 && left > 0, "loaded " + loaded + ", left " + left);
        for (int i = 0; i < 900; i++) {
            Depot.tick(owner.server);
        }

        float ratio = SuitIntegrity.ratio(ArmorySavedData.get(owner.server).depositOf(owner.getUUID()).get(0).pieces().get(1));
        check(ratio > 0.999F, "mended to " + ratio);
        check(Depot.minerals(owner.server, owner.getUUID()) < 100, "minerals left: " + Depot.minerals(owner.server, owner.getUUID()));
        AssistantTests.end(helper, owner);
    }
}
