package com.starksolution.gametest;

import static com.starksolution.gametest.TestSuits.check;

import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.armory.ArmoryState;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.block.entity.DressingPlatformBlockEntity;
import com.starksolution.dressing.ArmMotion;
import com.starksolution.dressing.DressingPlan.Step;
import com.starksolution.dressing.Fitter;
import com.starksolution.recall.SuitPiece;
import com.starksolution.registry.ModBlocks;
import com.starksolution.registry.ModItems;
import com.starksolution.suit.SuitCapabilities;
import com.starksolution.suit.SuitDefinition;
import com.starksolution.assistant.AssistantOrders;
import com.starksolution.assistant.AssistantOrders.Order;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Platforms side by side are one machine: its arms run along the floor, change one suit for another and wait for those sent there. */
@GameTestHolder("starkarmory")
@PrefixGameTestTemplate(false)
public final class PlatformRowTests {
    /** Each test has a height of its own: rows are longer than the space between two tests. */
    private static DressingPlatformBlockEntity[] row(GameTestHelper helper, int height, int size) {
        BlockPos first = helper.absolutePos(new BlockPos(2, height, 2));
        TestSuits.keepLoaded(helper, first.getCenter());
        DressingPlatformBlockEntity[] row = new DressingPlatformBlockEntity[size];
        for (int i = 0; i < size; i++) {
            row[i] = put(helper, first.offset(3 * i, 0, 0));
        }

        return row;
    }

    private static DressingPlatformBlockEntity put(GameTestHelper helper, BlockPos middle) {
        ModBlocks.DRESSING_PLATFORM.get().build(helper.getLevel(), middle, Direction.NORTH);
        DressingPlatformBlockEntity platform = (DressingPlatformBlockEntity)helper.getLevel().getBlockEntity(middle);
        platform.energy().set(DressingPlatformBlockEntity.CAPACITY);
        return platform;
    }

    private static void load(DressingPlatformBlockEntity platform, String suit) {
        NonNullList<ItemStack> items = TestSuits.items(TestSuits.suit(suit));
        for (EquipmentSlot slot : SuitRack.SLOTS) {
            platform.rack().set(slot, items.get(SuitRack.index(slot)));
        }
    }

    private static ServerPlayer on(GameTestHelper helper, Vec3 at) {
        ServerPlayer player = TestSuits.player(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(at);
        return player;
    }

    /** Up and down the row, turning at the ends. */
    private static void pace(ServerPlayer player, DressingPlatformBlockEntity[] row, double speed) {
        boolean back = player.getYRot() == 90.0F;
        double x = player.getX() + (back ? -speed : speed);
        if (x > row[row.length - 1].floor().x + 0.8 || x < row[0].floor().x - 0.8) {
            back = !back;
        }

        player.setYRot(back ? 90.0F : -90.0F);
        player.yBodyRot = player.getYRot();
        player.setPos(player.getX() + (back ? -speed : speed), player.getY(), player.getZ());
    }

    @GameTest(template = "empty")
    public static void platformsInLineAreOneMachine(GameTestHelper helper) {
        DressingPlatformBlockEntity[] row = row(helper, 70, 7);
        for (int i = 0; i < 7; i++) {
            check(row[i].row().size() == (i < 5 ? 5 : 2), "platform " + i + " in a row of " + row[i].row().size());
        }

        check(row[3].row().get(0) == row[0] && row[3].leader() == row[0] && row[6].leader() == row[5], "wrong first platform");
        check(row[2].stored() == 5 * DressingPlatformBlockEntity.CAPACITY, "the energy is not shared: " + row[2].stored());
        DressingPlatformBlockEntity aside = put(helper, row[1].getBlockPos().south(3));
        check(aside.row().size() == 1 && row[1].row().size() == 5, "joined from the side");
        row[4].rename("Officina");
        check(row[0].name().equals("Officina") && row[5].name().isEmpty(), "the name is not that of the row");
        CompoundTag saved = row[2].saveWithoutMetadata();
        helper.getLevel().destroyBlock(row[2].getBlockPos().offset(1, 0, 1), false);
        check(row[0].row().size() == 2 && row[4].row().size() == 2 && row[4].leader() == row[3], "not cut in two");
        check(row[4].name().equals("Officina"), "the name was lost with one platform");
        DressingPlatformBlockEntity again = put(helper, row[2].getBlockPos());
        again.load(saved);
        check(again.name().equals("Officina") && row[0].row().size() == 5, "not whole again");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 420)
    public static void armsFollowAWalkingPilot(GameTestHelper helper) {
        DressingPlatformBlockEntity[] row = row(helper, 80, 5);
        load(row[4], "mark_3");
        SuitDefinition suit = TestSuits.suit("mark_3");
        ServerPlayer walker = on(helper, row[0].floor());
        int[] begun = {-1};
        helper.onEachTick(() -> {
            if (SuitCapabilities.wornSuit(walker) == suit && !row[0].working()) {
                check(helper.getTick() - begun[0] < 180, "slower than standing still");
                check(row[4].rack().isEmpty(), "worn and stored");
                helper.succeed();
                return;
            }

            // As quick as one walks with half a suit on; only a sprint is a sprint.
            pace(walker, row, 0.27);
            if (row[0].working()) {
                begun[0] = begun[0] < 0 ? (int)helper.getTick() : begun[0];
                row[0].body(1.0F);
                for (Step step : row[0].plan().steps()) {
                    ArmMotion arm = ArmMotion.of(row[0], step, 1.0F);
                    if (arm != null) {
                        double along = arm.base().x - row[0].floor().x;
                        check(along > -1.5 && along < 13.5, "an arm left its rails: " + along);
                        check(Math.abs(arm.base().x - walker.getX()) < 2.3, "an arm stayed behind: " + (arm.base().x - walker.getX()));
                    }
                }
            } else {
                check(begun[0] < 0 || helper.getTick() - begun[0] < 3, "let go of a walking pilot");
            }
        });
    }

    /** Never still for a moment, on one platform: dressed, then undressed after coming back, and nobody but the pilot moves the pilot. */
    @GameTest(template = "empty", timeoutTicks = 700)
    public static void nobodyHasToStandStill(GameTestHelper helper) {
        DressingPlatformBlockEntity[] row = row(helper, 120, 1);
        load(row[0], "mark_3");
        SuitDefinition suit = TestSuits.suit("mark_3");
        ServerPlayer pilot = on(helper, row[0].floor());
        Vec3[] put = {pilot.position()};
        long[] dressed = {-1L};
        helper.onEachTick(() -> {
            check(pilot.position().distanceTo(put[0]) < 1.0E-6, "the platform moved the pilot");
            if (dressed[0] < 0L && SuitCapabilities.wornSuit(pilot) == suit && !row[0].working()) {
                dressed[0] = helper.getTick();
            } else if (dressed[0] >= 0L && Fitter.suitOn(pilot) == null && !row[0].working()) {
                check(row[0].rack().isComplete(), "the suit is not back under the floor");
                helper.succeed();
                return;
            }

            // Off the platform for a second, then on again.
            boolean away = dressed[0] >= 0L && helper.getTick() - dressed[0] < 20L;
            double turn = helper.getTick() * 0.15;
            put[0] = row[0].floor().add(Math.cos(turn), 0.0, Math.sin(turn) + (away ? 6.0 : 0.0));
            pilot.setPos(put[0]);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 700)
    public static void armsSlowDownForARunner(GameTestHelper helper) {
        DressingPlatformBlockEntity[] row = row(helper, 90, 5);
        load(row[2], "mark_3");
        ServerPlayer runner = on(helper, row[0].floor());
        int[] begun = {-1};
        helper.onEachTick(() -> {
            if (begun[0] < 0) {
                begun[0] = row[0].working() ? (int)helper.getTick() : -1;
                return;
            }

            if (SuitCapabilities.wornSuit(runner) == TestSuits.suit("mark_3") && !row[0].working()) {
                long took = helper.getTick() - begun[0];
                check(took > 60, "as quick as for somebody standing: " + took);
                helper.succeed();
            } else {
                check(row[0].working(), "let go of a runner");
                runner.setSprinting(true);
                pace(runner, row, 0.28);
            }
        });
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public static void armsGoOnWhenThePilotComesBack(GameTestHelper helper) {
        DressingPlatformBlockEntity[] row = row(helper, 100, 3);
        load(row[0], "mark_4");
        SuitDefinition suit = TestSuits.suit("mark_4");
        ServerPlayer pilot = on(helper, row[1].floor());
        int[] kept = {0};
        helper.runAfterDelay(24L, () -> {
            check(row[0].working(), "not at work");
            pilot.setPos(row[1].floor().add(0.0, 0.0, 4.0));
        });
        helper.runAfterDelay(32L, () -> {
            kept[0] = Fitter.on(pilot, suit);
            check(!row[0].working() && kept[0] != 0, "the arms did not go back");
        });
        helper.runAfterDelay(90L, () -> {
            check(Fitter.on(pilot, suit) == kept[0], "pieces moved with nobody there");
            pilot.setPos(row[2].floor());
        });
        helper.onEachTick(() -> {
            if (helper.getTick() <= 91L) {
                return;
            }

            if (SuitCapabilities.wornSuit(pilot) == suit && !row[0].working()) {
                check(helper.getTick() < 122, "began again from the first piece: " + helper.getTick());
                helper.succeed();
            } else {
                pace(pilot, row, 0.2);
            }
        });
    }

    @GameTest(template = "empty", timeoutTicks = 420)
    public static void oneSuitForAnotherPieceByPiece(GameTestHelper helper) {
        DressingPlatformBlockEntity[] row = row(helper, 110, 1);
        load(row[0], "mark_4");
        SuitDefinition before = TestSuits.suit("mark_6");
        SuitDefinition after = TestSuits.suit("mark_4");
        ServerPlayer pilot = on(helper, row[0].floor());
        TestSuits.wear(pilot, before, SuitPiece.BODY.toArray(new SuitPiece[0]));
        check(row[0].wish(pilot, row[0].getBlockPos()), "refused");
        boolean[] mixed = {false};
        int[] last = {0, 0};
        helper.onEachTick(() -> {
            int old = Fitter.on(pilot, before);
            int fresh = Fitter.on(pilot, after);
            check(Integer.bitCount(fresh ^ last[1]) <= 2 && Integer.bitCount(old ^ last[0]) <= (last[0] == 0 ? SuitPiece.BODY.size() : 2), "too many pieces at once");
            check((old & fresh) == 0, "two pieces in one place");
            mixed[0] |= old != 0 && fresh != 0;
            last[0] = old;
            last[1] = fresh;
        });
        helper.succeedWhen(() -> {
            check(SuitCapabilities.wornSuit(pilot) == after && !row[0].working(), "not changed yet");
            check(mixed[0], "undressed first, dressed afterwards");
            check(row[0].rack().isComplete() && row[0].rack().suit() == before, "the old suit is not under the floor");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public static void suitsAreSentToTheChosenPlatform(GameTestHelper helper) {
        ServerPlayer owner = TestSuits.rider(helper);
        owner.setPos(helper.absoluteVec(new Vec3(2.5, 1.0, 2.5)));
        owner.getInventory().add(new ItemStack(ModItems.ARMORY_TABLET.get()));
        TestSuits.keepLoaded(helper, owner.position());
        DressingPlatformBlockEntity near = put(helper, helper.absolutePos(new BlockPos(2, 6, 2)));
        DressingPlatformBlockEntity far = put(helper, helper.absolutePos(new BlockPos(2, 12, 2)));
        GlobalPos there = GlobalPos.of(helper.getLevel().dimension(), far.getBlockPos());
        ArmoryRecord first = AssistantTests.stored(helper, owner, "mark_1", new BlockPos(0, 1, 0));
        ArmoryRecord nano = AssistantTests.stored(helper, owner, "mark_50", new BlockPos(4, 1, 0));
        ArmoryRecord sent = AssistantTests.stored(helper, owner, "mark_7", new BlockPos(0, 1, 4));
        check(AssistantOrders.give(owner, Order.PLATFORM, List.of(first.id()), null, there) == 0 && first.state() == ArmoryState.HALL, "the Mark I flew");
        check(AssistantOrders.give(owner, Order.PLATFORM, List.of(nano.id()), null, there) == 0, "nanites on a platform");
        check(AssistantOrders.give(owner, Order.PLATFORM, List.of(sent.id()), null, there) == 1, "not sent");
        boolean[] landed = {false};
        helper.succeedWhen(() -> {
            if (!landed[0]) {
                check(far.rack().isComplete() && sent.state() == ArmoryState.PLATFORM, "not ready: " + sent.state());
                check(near.rack().isEmpty(), "on the wrong platform");
                landed[0] = true;
                check(AssistantOrders.give(owner, Order.HOME, List.of(sent.id()), null) == 1, "cannot leave the platform again");
            }

            check(sent.state() == ArmoryState.HALL && far.rack().isEmpty(), "not back in its case");
            AssistantTests.end(helper, owner);
        });
    }
}
