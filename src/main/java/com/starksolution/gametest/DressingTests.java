package com.starksolution.gametest;

import static com.starksolution.gametest.TestSuits.check;

import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.block.entity.CrudeFrameBlockEntity;
import com.starksolution.block.entity.DressingPlatformBlockEntity;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.dressing.Fitter;
import com.starksolution.entity.SuitShellEntity;
import com.starksolution.recall.SuitPiece;
import com.starksolution.registry.ModBlocks;
import com.starksolution.suit.ModSuits;
import com.starksolution.suit.PlatformSuits;
import com.starksolution.suit.SuitCapabilities;
import com.starksolution.suit.SuitDefinition;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("starkarmory")
@PrefixGameTestTemplate(false)
public final class DressingTests {
    private static DressingPlatformBlockEntity platform(GameTestHelper helper, int x) {
        BlockPos middle = helper.absolutePos(new BlockPos(2 + x, 1, 2));
        ModBlocks.DRESSING_PLATFORM.get().build(helper.getLevel(), middle, Direction.NORTH);
        return (DressingPlatformBlockEntity)helper.getLevel().getBlockEntity(middle);
    }

    private static void load(SuitRack rack, String suit) {
        NonNullList<ItemStack> items = TestSuits.items(TestSuits.suit(suit));
        for (EquipmentSlot slot : SuitRack.SLOTS) {
            rack.set(slot, items.get(SuitRack.index(slot)));
        }
    }

    private static ServerPlayer on(GameTestHelper helper, Vec3 at) {
        ServerPlayer player = TestSuits.player(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(at);
        return player;
    }

    @GameTest(template = "empty")
    public static void firstSuitsGoOnByMachineOnly(GameTestHelper helper) {
        ServerPlayer player = on(helper, helper.absoluteVec(new Vec3(2.5, 1.0, 2.5)));
        Set<String> locked = new TreeSet<>();
        for (SuitDefinition suit : ModSuits.all()) {
            ItemStack boots = TestSuits.items(suit).get(3);
            boolean needs = PlatformSuits.needs(suit);
            // Nanotech suits come out of their reactor and are never put on by hand.
            boolean byHand = !needs && !com.starksolution.suit.NanoReactors.applies(suit);
            check(boots.canEquip(EquipmentSlot.FEET, player) == byHand, suit.id() + ": wrong answer from the armor slot");
            if (needs) {
                locked.add(suit.id());
                player.setItemInHand(InteractionHand.MAIN_HAND, boots);
                boots.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
                check(player.getItemBySlot(EquipmentSlot.FEET).isEmpty(), suit.id() + ": put on with a right click");
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                player.getInventory().setItem(9, boots);
                player.inventoryMenu.quickMoveStack(player, 9);
                check(player.getItemBySlot(EquipmentSlot.FEET).isEmpty(), suit.id() + ": put on with a shift click");
                player.getInventory().clearContent();
                player.setItemSlot(EquipmentSlot.FEET, boots);
                check(!player.inventoryMenu.getSlot(8).mayPickup(player), suit.id() + ": taken off by hand");
                player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
            }
        }

        check(locked.equals(new TreeSet<>(List.of("mark_1", "mark_2", "mark_3", "mark_4", "mark_6", "war_machine_mk1"))), "suits for the platform: " + locked);
        BlockPos dispenser = new BlockPos(1, 1, 2);
        helper.setBlock(dispenser, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.EAST));
        ((DispenserBlockEntity)helper.getLevel().getBlockEntity(helper.absolutePos(dispenser))).setItem(0, TestSuits.items(TestSuits.suit("mark_3")).get(3));
        helper.setBlock(dispenser.below(), Blocks.REDSTONE_BLOCK);
        helper.runAfterDelay(10L, () -> {
            check(player.getItemBySlot(EquipmentSlot.FEET).isEmpty(), "dressed by a dispenser");
            check(!helper.getLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(3.0)).isEmpty(), "the dispenser swallowed the boots");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 260)
    public static void platformDressesAsFastAsItUndresses(GameTestHelper helper) {
        DressingPlatformBlockEntity platform = platform(helper, 0);
        platform.energy().set(DressingPlatformBlockEntity.CAPACITY);
        load(platform.rack(), "mark_3");
        ServerPlayer player = on(helper, platform.floor());
        SuitDefinition suit = TestSuits.suit("mark_3");
        int[] begun = {-1};
        int[] seen = {0};
        helper.onEachTick(() -> {
            if (platform.working() && begun[0] < 0) {
                begun[0] = (int)helper.getTick();
            }

            int on = Fitter.on(player, suit);
            check((on & seen[0]) == seen[0], "a piece came off again");
            seen[0] = on;
            boolean legs = (on & SuitPiece.LEFT_LEG.bit()) != 0;
            boolean chest = (on & SuitPiece.CHEST.bit()) != 0;
            boolean arm = (on & SuitPiece.RIGHT_ARM.bit()) != 0;
            boolean helmet = (on & SuitPiece.HELMET.bit()) != 0;
            check((!legs || (on & SuitPiece.LEFT_BOOT.bit()) != 0) && (!chest || legs) && (!arm || chest) && (!helmet || arm), "wrong order");
        });
        helper.succeedWhen(() -> {
            check(begun[0] >= 0 && !platform.working() && SuitCapabilities.wornSuit(player) == suit, "not dressed yet");
            long took = helper.getTick() - begun[0];
            int undressing = new com.starksolution.dressing.DressingPlan(com.starksolution.dressing.DressingPlan.Mode.UNDRESS, Fitter.on(player, suit), 0, 0.0F).workEnd();
            check(took <= 64, "more than three seconds: " + took);
            check(Math.abs(took - undressing) <= 6, "took " + took + " ticks, taking it off takes " + undressing);
            check(platform.rack().isEmpty() && platform.energy().getEnergyStored() < DressingPlatformBlockEntity.CAPACITY, "pieces left over, or work for free");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 700)
    public static void platformStopsAndGoesOnLater(GameTestHelper helper) {
        DressingPlatformBlockEntity platform = platform(helper, 0);
        platform.energy().set(DressingPlatformBlockEntity.CAPACITY);
        load(platform.rack(), "mark_4");
        ServerPlayer player = on(helper, platform.floor());
        SuitDefinition suit = TestSuits.suit("mark_4");
        int[] kept = {0};
        helper.runAfterDelay(26L, () -> {
            kept[0] = Fitter.on(player, suit);
            check(platform.working() && kept[0] != 0, "nothing on after a second");
            player.hurtTime = 10;
        });
        helper.runAfterDelay(31L, () -> {
            check(!platform.working() && Fitter.on(player, suit) == kept[0], "a hit did not stop the arms");
            player.hurtTime = 0;
        });
        helper.runAfterDelay(76L, () -> {
            check(platform.working(), "the work did not go on after the hit");
            player.setPos(platform.floor().add(6.0, 0.0, 0.0));
        });
        helper.runAfterDelay(81L, () -> {
            kept[0] = Fitter.on(player, suit);
            check(!platform.working() && SuitCapabilities.wornSuit(player) == null, "the arms went on without anybody there");
        });
        helper.runAfterDelay(125L, () -> {
            check(Fitter.on(player, suit) == kept[0], "pieces moved while the player was away");
            player.setPos(platform.floor());
            helper.succeedWhen(() -> check(SuitCapabilities.wornSuit(player) == suit && platform.rack().isEmpty(), "never finished"));
        });
    }

    /** Walked over twice, once to put the suit on and once to take it off, from the moment of stepping on. */
    @GameTest(template = "empty", timeoutTicks = 500, batch = "row")
    public static void aRowDressesAsFastAsItUndresses(GameTestHelper helper) {
        DressingPlatformBlockEntity[] row = new DressingPlatformBlockEntity[5];
        for (int i = 0; i < row.length; i++) {
            BlockPos middle = helper.absolutePos(new BlockPos(2, 70, 2)).offset(3 * i, 0, 0);
            ModBlocks.DRESSING_PLATFORM.get().build(helper.getLevel(), middle, Direction.NORTH);
            row[i] = (DressingPlatformBlockEntity)helper.getLevel().getBlockEntity(middle);
        }

        load(row[2].rack(), "mark_3");
        SuitDefinition suit = TestSuits.suit("mark_3");
        Vec3 before = row[0].floor().add(-3.0, 0.0, 0.0);
        ServerPlayer player = on(helper, before);
        int[] took = {0, 0};
        int[] round = {0};
        helper.onEachTick(() -> {
            if (round[0] > 1) {
                return;
            }

            boolean finished = round[0] == 0 ? SuitCapabilities.wornSuit(player) == suit : Fitter.suitOn(player) == null;
            if (!finished && row[0].above(player)) {
                took[round[0]]++;
            }

            if (player.getX() < row[4].floor().x + 4.0) {
                player.setPos(player.position().add(0.216, 0.0, 0.0));
            } else {
                check(finished, (round[0] == 0 ? "not dressed" : "not undressed") + " at the end of the row");
                round[0]++;
                player.setPos(before);
            }
        });
        helper.succeedWhen(() -> {
            check(round[0] == 2, "still walking");
            check(Math.abs(took[0] - took[1]) <= 3, "putting it on took " + took[0] + " ticks, taking it off " + took[1]);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 260)
    public static void platformTakesTheSuitOff(GameTestHelper helper) {
        DressingPlatformBlockEntity platform = platform(helper, 0);
        platform.energy().set(DressingPlatformBlockEntity.CAPACITY);
        ServerPlayer player = on(helper, platform.floor());
        TestSuits.wear(player, TestSuits.suit("mark_6"), SuitPiece.BODY.toArray(new SuitPiece[0]));
        helper.succeedWhen(() -> {
            check(platform.rack().isComplete() && !platform.working(), "still dressed");
            check(platform.rack().stacks().stream().allMatch(com.starksolution.recall.SuitAssembly::isComplete), "stored in pieces");
            check(Fitter.suitOn(player) == null, "stored and still worn");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200, batch = "row")
    public static void aWalkOverARowUndresses(GameTestHelper helper) {
        DressingPlatformBlockEntity[] row = new DressingPlatformBlockEntity[5];
        for (int i = 0; i < row.length; i++) {
            BlockPos middle = helper.absolutePos(new BlockPos(2, 60, 2)).offset(3 * i, 0, 0);
            ModBlocks.DRESSING_PLATFORM.get().build(helper.getLevel(), middle, Direction.NORTH);
            row[i] = (DressingPlatformBlockEntity)helper.getLevel().getBlockEntity(middle);
        }

        ServerPlayer walker = on(helper, row[0].floor().add(-3.0, 0.0, 0.0));
        ServerPlayer runner = on(helper, row[0].floor().add(-3.0, 0.0, 0.5));
        SuitDefinition suit = TestSuits.suit("mark_3");
        TestSuits.wear(runner, suit, SuitPiece.BODY.toArray(new SuitPiece[0]));
        runner.setSprinting(true);
        helper.onEachTick(() -> {
            if (runner.getX() < row[4].floor().x + 4.0) {
                runner.setPos(runner.position().add(0.28, 0.0, 0.0));
            } else if (walker.getX() < row[4].floor().x + 4.0) {
                if (Fitter.suitOn(runner) != null) {
                    check(SuitCapabilities.wornSuit(runner) == suit, "a runner was undressed");
                    runner.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
                    runner.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
                    runner.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
                    runner.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
                    TestSuits.wear(walker, suit, SuitPiece.BODY.toArray(new SuitPiece[0]));
                }

                walker.setPos(walker.position().add(0.216, 0.0, 0.0));
            } else {
                check(Fitter.suitOn(walker) == null, "still wearing something at the end of the row");
                check(java.util.Arrays.stream(row).filter(p -> p.rack().isComplete()).count() == 1L, "the suit is not whole in one platform");
                helper.succeed();
            }
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aSentSuitLandsUnderThePlatform(GameTestHelper helper) {
        DressingPlatformBlockEntity platform = platform(helper, 0);
        ServerPlayer owner = on(helper, helper.absoluteVec(new Vec3(2.5, 2.0, 5.5)));
        SuitDefinition suit = TestSuits.suit("mark_2");
        ArmorySavedData data = ArmorySavedData.get(helper.getLevel().getServer());
        ArmoryRecord record = data.create(UUID.randomUUID(), owner.getUUID(), suit);
        SuitShellEntity shell = SuitShellEntity.forSuit(
            helper.getLevel(), suit, TestSuits.items(suit), platform.floor().add(0.0, 5.0, 0.0), 0.0F, record.id(), owner.getUUID()
        );
        record.setShell(shell.getUUID(), helper.getLevel().dimension(), shell.blockPosition(), shell.items());
        helper.getLevel().addFreshEntity(shell);
        shell.enter(owner);
        check(!shell.isRemoved() && Fitter.suitOn(owner) == null, "closed around the owner without a platform");
        shell.flyHome(GlobalPos.of(helper.getLevel().dimension(), platform.getBlockPos()));
        helper.succeedWhen(() -> check(platform.rack().isComplete() && shell.isRemoved(), "not on the platform"));
    }

    @GameTest(template = "empty", timeoutTicks = 800)
    public static void theFrameWorksByCrank(GameTestHelper helper) {
        BlockPos at = new BlockPos(2, 1, 2);
        helper.setBlock(at, ModBlocks.CRUDE_FRAME.get());
        CrudeFrameBlockEntity frame = (CrudeFrameBlockEntity)helper.getLevel().getBlockEntity(helper.absolutePos(at));
        ServerPlayer pilot = on(helper, Vec3.atBottomCenterOf(helper.absolutePos(at)).add(0.0, 0.125, 0.0));
        ItemStack wrong = TestSuits.items(TestSuits.suit("mark_3")).get(0);
        pilot.setItemInHand(InteractionHand.MAIN_HAND, wrong);
        frame.use(pilot, InteractionHand.MAIN_HAND);
        check(frame.rack().isEmpty(), "the frame took a Mark III");
        pilot.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        load(frame.rack(), "mark_1");
        long[] dressed = {-1L};
        helper.onEachTick(() -> {
            frame.use(pilot, InteractionHand.MAIN_HAND);
            if (dressed[0] < 0L && SuitCapabilities.wornSuit(pilot) == ModSuits.MARK_1) {
                dressed[0] = helper.getTick();
                check(dressed[0] > 200L, "too quick for a crank: " + dressed[0]);
            } else if (dressed[0] >= 0L && Fitter.suitOn(pilot) == null) {
                check(frame.rack().isComplete(), "the suit did not go back into the frame");
                helper.succeed();
            }
        });
    }

    @GameTest(template = "empty")
    public static void breakingAnyBlockOfThePlatformGivesEverythingBack(GameTestHelper helper) {
        DressingPlatformBlockEntity platform = platform(helper, 0);
        load(platform.rack(), "mark_3");
        BlockPos middle = platform.getBlockPos();
        helper.getLevel().destroyBlock(middle.offset(1, 0, -1), true);
        AABB area = new AABB(middle).inflate(3.0);
        helper.runAfterDelay(3L, () -> {
            check(BlockPos.betweenClosedStream(middle.offset(-1, 0, -1), middle.offset(1, 0, 1)).allMatch(pos -> helper.getLevel().getBlockState(pos).isAir()), "part of it is still there");
            check(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area).size() == 5, "expected four pieces and one platform");
            helper.succeed();
        });
    }
}
