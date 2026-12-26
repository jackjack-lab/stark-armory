package com.starksolution.gametest;

import static com.starksolution.gametest.TestSuits.check;
import static com.starksolution.gametest.TestSuits.near;

import com.starksolution.block.entity.SuitRack;
import com.starksolution.entity.SuitPieceEntity;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.recall.AssemblyDelivery;
import com.starksolution.recall.Delivery;
import com.starksolution.recall.NanoStowDelivery;
import com.starksolution.recall.DeliveryManager;
import com.starksolution.recall.SpawnPoints;
import com.starksolution.recall.SuitPiece;
import com.starksolution.suit.SuitCapabilities;
import com.starksolution.suit.SuitDefinition;
import java.util.function.IntFunction;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("starkarmory_b")
@PrefixGameTestTemplate(false)
public final class PieceTests {
    private static final SuitPiece[] ALL = SuitPiece.BODY.toArray(new SuitPiece[0]);

    @GameTest(template = "empty")
    public static void partialCapabilities(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        SuitDefinition suit = TestSuits.suit("mark_3");
        TestSuits.wear(player, suit, SuitPiece.LEFT_BOOT);
        SuitCapabilities caps = SuitCapabilities.of(player);
        check(!caps.canFly() && caps.unstableHover(), "one boot only slows the fall");
        TestSuits.wear(player, suit, SuitPiece.LEFT_BOOT, SuitPiece.RIGHT_BOOT);
        caps = SuitCapabilities.of(player);
        check(caps.canFly() && !caps.canBoost(), "two boots fly without boost");
        near(0.35, caps.flightFactor(), "two boots");
        int reserve = caps.energy(player);
        check(reserve > 0, "boots have their own reserve");
        caps.drain(player, 100);
        check(caps.energy(player) == reserve - 100, "flight drains the reserve");
        TestSuits.wear(player, suit, SuitPiece.LEFT_BOOT, SuitPiece.RIGHT_BOOT, SuitPiece.LEFT_LEG, SuitPiece.RIGHT_LEG);
        caps = SuitCapabilities.of(player);
        near(0.6, caps.flightFactor(), "boots and legs");
        check(!caps.canBoost() && caps.jumpBonus() > 0.0, "legs jump higher, still no boost");
        TestSuits.wear(player, suit, SuitPiece.LEFT_BOOT, SuitPiece.RIGHT_BOOT, SuitPiece.LEFT_LEG, SuitPiece.RIGHT_LEG, SuitPiece.CHEST);
        caps = SuitCapabilities.of(player);
        near(0.85, caps.flightFactor(), "boots, legs and chest");
        check(caps.canBoost(), "the chest gives boost");
        TestSuits.wear(player, suit, SuitPiece.LEFT_LEG, SuitPiece.RIGHT_LEG);
        caps = SuitCapabilities.of(player);
        check(!caps.canFly() && caps.runBonus() > 0.0, "legs alone run, no flight");
        TestSuits.wear(player, suit, SuitPiece.CHEST);
        caps = SuitCapabilities.of(player);
        near(0.6, caps.unibeamPower(), "chest unibeam");
        near(0.6, caps.repulsorPower(false), "chest repulsor");
        TestSuits.wear(player, suit, SuitPiece.LEFT_ARM);
        caps = SuitCapabilities.of(player);
        near(0.0, caps.repulsorPower(true), "arm without chest");
        check(caps.punchBonus() > 0.0F && !caps.chest(), "an arm punches harder and is not a reactor");
        TestSuits.wear(player, suit, SuitPiece.CHEST, SuitPiece.LEFT_ARM);
        caps = SuitCapabilities.of(player);
        near(1.0, caps.repulsorPower(true), "armed side");
        near(0.6, caps.repulsorPower(false), "bare side");
        TestSuits.wear(player, suit, ALL);
        caps = SuitCapabilities.of(player);
        check(caps.full() && SuitCapabilities.fullSuit(player) == suit, "eight pieces make the suit");
        near(1.0, caps.flightFactor(), "full suit");
        helper.succeed();
    }

    /** Terminal velocity, straight down for 90 ticks. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void dockInFreeFall(GameTestHelper helper) {
        chase(helper, "fall", t -> new Vec3(0.0, 340.0 - 3.6 * t, 0.0), 80);
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void dockWhileSprinting(GameTestHelper helper) {
        chase(helper, "sprint", t -> new Vec3(Math.cos(t * 0.03) * 12.0, 200.0, Math.sin(t * 0.03) * 12.0), 50);
    }

    /** 1.8 blocks per tick on a tight turn, harder than elytra flight. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void dockInFastFlight(GameTestHelper helper) {
        chase(helper, "flight", t -> new Vec3(Math.cos(t * 0.12) * 15.0, 200.0, Math.sin(t * 0.12) * 15.0), 60);
    }

    /** The wearer runs inside solid ground: the piece must not stay stuck behind the rock. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void dockThroughTerrain(GameTestHelper helper) {
        chase(helper, "terrain", t -> new Vec3(Math.cos(t * 0.03) * 12.0, 30.0, Math.sin(t * 0.03) * 12.0), 60);
    }

    private static void chase(GameTestHelper helper, String name, IntFunction<Vec3> path, int limit) {
        ServerPlayer player = TestSuits.player(helper);
        Vec3 origin = helper.absoluteVec(Vec3.ZERO);
        player.setPos(origin.add(path.apply(0)));
        TestSuits.keepLoaded(helper, origin);
        SuitPieceEntity[] piece = new SuitPieceEntity[1];
        int[] tick = new int[1];
        helper.onEachTick(() -> {
            // Nothing moves in chunks that are still loading: the clock starts once the whole area ticks.
            if (!TestSuits.areaTicking(helper, origin)) {
                return;
            }

            int t = ++tick[0];
            player.setPos(origin.add(path.apply(t)));
            if (t == 5) {
                Vec3 from = SuitPiece.CHEST.anchor(player).add(24.0, 6.0, 0.0);
                piece[0] = SuitPieceEntity.create(helper.getLevel(), TestSuits.suit("mark_3"), SuitPiece.CHEST, from, new Vec3(-0.5, 0.0, 0.0), 0.0F);
                piece[0].dock(player);
                helper.getLevel().addFreshEntity(piece[0]);
            } else if (t > 5 && piece[0].arrived()) {
                double gap = piece[0].center().distanceTo(SuitPiece.CHEST.anchor(player));
                piece[0].discard();
                player.discard();
                check(gap < 4.0, name + ": locked away from the body, " + gap);
                helper.succeed();
            } else if (t - 5 > limit) {
                helper.fail(name + ": not docked after " + limit + " ticks (" + piece[0].dockAge() + " in flight), distance "
                    + piece[0].center().distanceTo(player.position()));
            }
        });
    }

    /** A whole recall onto a wearer who never stops: eight separate arrivals, one complete suit. */
    @GameTest(template = "empty", timeoutTicks = 500)
    public static void fullRecallWhileMoving(GameTestHelper helper) {
        ServerPlayer player = TestSuits.player(helper);
        Vec3 origin = helper.absoluteVec(new Vec3(0.0, 200.0, 0.0));
        SuitDefinition suit = TestSuits.suit("mark_3");
        NonNullList<ItemStack> items = TestSuits.items(suit);
        player.setPos(origin);
        AssemblyDelivery delivery = new AssemblyDelivery(
            helper.getLevel(), null, player, player.getUUID(), suit, items, AssemblyDelivery.Style.FLY,
            SpawnPoints.scatter(origin.add(20.0, 5.0, 0.0), helper.getLevel().random), false
        );
        DeliveryManager.start(delivery);
        int[] state = {0, 0, 0};
        helper.onEachTick(() -> {
            int t = ++state[0];
            player.setPos(origin.add(Math.sin(t * 0.08) * 14.0, 0.0, Math.cos(t * 0.08) * 14.0 - 14.0));
            int mounted = Integer.bitCount(SuitCapabilities.of(player).mask());
            if (mounted > state[1]) {
                state[1] = mounted;
                state[2]++;
            }

            if (delivery.isDone()) {
                boolean full = SuitCapabilities.fullSuit(player) == suit;
                player.discard();
                check(full, "suit not complete");
                check(state[2] >= 6, "pieces arrived together, only " + state[2] + " steps");
                helper.succeed();
            }
        });
    }

    /** Nanotech in free fall: chest first, helmet last, about 1.6 seconds; then everything flows back into the housing. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void nanoSuitWhileFalling(GameTestHelper helper) {
        ServerPlayer player = TestSuits.player(helper);
        Vec3 origin = helper.absoluteVec(new Vec3(0.0, 200.0, 0.0));
        SuitDefinition suit = TestSuits.suit("mark_50");
        NonNullList<ItemStack> items = TestSuits.items(suit);
        player.setPos(origin);
        AssemblyDelivery delivery = new AssemblyDelivery(
            helper.getLevel(), null, player, player.getUUID(), suit, items, AssemblyDelivery.Style.NANO, java.util.Map.of(), false
        );
        DeliveryManager.start(delivery);
        int[] tick = {0, 0, 0, 0};
        Delivery[] stow = new Delivery[1];
        helper.onEachTick(() -> {
            int t = ++tick[0];
            player.setPos(origin.subtract(0.0, t, 0.0));
            SuitCapabilities caps = SuitCapabilities.of(player);
            if (tick[1] == 0 && caps.chest()) {
                tick[1] = t;
                check(!caps.arm(true) && !caps.helmet(), "the front did not start from the reactor");
            }

            if (tick[2] == 0 && caps.helmet()) {
                tick[2] = t;
                check(caps.mask() == SuitPiece.bodyMask(), "the helmet was not the last");
            }

            if (delivery.isDone() && stow[0] == null) {
                check(tick[1] > 0 && tick[2] - tick[1] >= 15, "too fast: " + tick[1] + ", " + tick[2]);
                check(t >= 30 && t <= 38, "dressing took " + t + " ticks");
                check(SuitCapabilities.fullSuit(player) == suit, "suit not complete");
                tick[3] = t;
                NonNullList<ItemStack> worn = NonNullList.withSize(4, ItemStack.EMPTY);
                for (net.minecraft.world.entity.EquipmentSlot slot : com.starksolution.block.entity.SuitRack.SLOTS) {
                    worn.set(com.starksolution.block.entity.SuitRack.index(slot), player.getItemBySlot(slot));
                }

                stow[0] = new NanoStowDelivery(helper.getLevel(), java.util.UUID.randomUUID(), player, worn);
                DeliveryManager.start(stow[0]);
            } else if (stow[0] != null && stow[0].isDone()) {
                check(t - tick[3] <= 26, "undressing took " + (t - tick[3]) + " ticks");
                check(SuitCapabilities.of(player).mask() == 0, "pieces left on the body");
                player.discard();
                helper.succeed();
            }
        });
    }

    /** Dying halfway leaves every item exactly once: worn or on the ground. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void deathKeepsEveryPieceOnce(GameTestHelper helper) {
        ServerPlayer player = TestSuits.player(helper);
        Vec3 at = helper.absoluteVec(new Vec3(2.5, 1.0, 2.5));
        player.setPos(at);
        SuitDefinition suit = TestSuits.suit("mark_4");
        AssemblyDelivery delivery = new AssemblyDelivery(
            helper.getLevel(), null, player, player.getUUID(), suit, TestSuits.items(suit), AssemblyDelivery.Style.FLY,
            SpawnPoints.scatter(at.add(0.0, 12.0, 0.0), helper.getLevel().random), false
        );
        DeliveryManager.start(delivery);
        helper.runAfterDelay(45, () -> {
            player.setHealth(0.0F);
            DeliveryManager.entityGone(player);
            int count = 0;

            for (EquipmentSlot slot : SuitRack.SLOTS) {
                if (player.getItemBySlot(slot).getItem() instanceof SuitArmorItem) {
                    count++;
                }
            }

            for (ItemEntity item : helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(at, at).inflate(4.0))) {
                if (item.getItem().getItem() instanceof SuitArmorItem armor && armor.definition() == suit) {
                    count += item.getItem().getCount();
                    item.discard();
                }
            }

            player.discard();
            check(delivery.isDone(), "delivery still running");
            check(count == 4, "expected 4 suit items, found " + count);
            helper.succeed();
        });
    }
}
