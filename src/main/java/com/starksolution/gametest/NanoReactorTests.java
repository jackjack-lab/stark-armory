package com.starksolution.gametest;

import static com.starksolution.gametest.TestSuits.check;

import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.armory.ArmoryState;
import com.starksolution.armory.SuitIds;
import com.starksolution.block.entity.HallOfArmorBlockEntity;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.energy.ChestReactor;
import com.starksolution.entity.SuitShellEntity;
import com.starksolution.item.ChestReactorItem;
import com.starksolution.item.NanoReactorItem;
import com.starksolution.recall.RecallService;
import com.starksolution.registry.ModBlocks;
import com.starksolution.registry.ModItems;
import com.starksolution.suit.NanoReactors;
import com.starksolution.suit.SuitDefinition;
import com.starksolution.suit.SuitIntegrity;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Nanotech suits are reactors: locked on the body, never lost, never doubled. */
@GameTestHolder("starkarmory_b")
@PrefixGameTestTemplate(false)
public final class NanoReactorTests {
    private static ChestReactor reactor(ServerPlayer player) {
        return NanoReactors.reactor(player);
    }

    private static ArmoryRecord record(ServerPlayer player) {
        return ArmorySavedData.get(player.server).get(reactor(player).nanoId());
    }

    private static int pieces(ServerPlayer player) {
        int count = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            count += NanoReactors.isPiece(player.getInventory().getItem(i)) ? 1 : 0;
        }
        return count;
    }

    private static List<ItemStack> reactors(ServerPlayer player) {
        return player.getInventory().items.stream().filter(stack -> stack.getItem() instanceof NanoReactorItem).toList();
    }

    private static void tick(ServerPlayer player) {
        player.tickCount = 200;
        NanoReactors.tick(player);
    }

    private static void inside(ServerPlayer player, String when) {
        check(!NanoReactors.worn(player), when + ": pieces left on the body");
        check(!reactor(player).out(), when + ": the reactor is still empty");
        check(record(player).state() == ArmoryState.STOWED, when + ": the armory says " + record(player).state());
    }

    @GameTest(template = "empty")
    public static void formedSlotsAreLocked(GameTestHelper helper) {
        ServerPlayer player = TestSuits.duelist(helper, "mark_50", 900.0);
        for (boolean creative : new boolean[]{false, true}) {
            player.getAbilities().instabuild = creative;
            for (int slot = 5; slot <= 8; slot++) {
                ItemStack piece = player.inventoryMenu.getSlot(slot).getItem();
                check(!player.inventoryMenu.getSlot(slot).mayPickup(player), "slot " + slot + " gives way, creative " + creative);
                player.inventoryMenu.clicked(slot, 0, ClickType.PICKUP, player);
                player.inventoryMenu.clicked(slot, 0, ClickType.QUICK_MOVE, player);
                player.inventoryMenu.clicked(slot, 3, ClickType.SWAP, player);
                player.inventoryMenu.clicked(slot, 1, ClickType.THROW, player);
                check(player.inventoryMenu.getSlot(slot).getItem() == piece, "slot " + slot + " emptied, creative " + creative);
            }
        }
        player.getAbilities().instabuild = false;
        check(NanoReactors.remove(player).isEmpty(), "the reactor came out of a formed suit");
        ItemStack other = new ItemStack(ModItems.nanoReactor(TestSuits.suit("mark_85")));
        check(!NanoReactors.install(player, other) && other.getCount() == 1, "another reactor went in over a formed suit");
        ItemStack plain = ChestReactorItem.stack(4);
        plain.finishUsingItem(player.level(), player);
        check(reactor(player).nano() == TestSuits.suit("mark_50") && plain.getCount() == 1, "an ordinary reactor went in over a formed suit");
        tick(player);
        check(pieces(player) == 4, "watching over the suit took it apart");
        player.discard();
        helper.succeed();
    }

    /** No energy at all: the suit still goes back in, damaged as it was, and comes out again the same. */
    @GameTest(template = "empty", timeoutTicks = 300)
    public static void compressesWithNoEnergy(GameTestHelper helper) {
        ServerPlayer player = TestSuits.duelist(helper, "mark_85", 950.0);
        SuitIntegrity.set(player.getItemBySlot(EquipmentSlot.LEGS), 321);
        reactor(player).setEnergy(0);
        reactor(player).setPower(ChestReactor.Power.OFF, 0);
        RecallService.callLast(player);
        helper.runAfterDelay(45, () -> {
            inside(player, "with no energy");
            check(SuitIntegrity.get(reactor(player).pieces().get(SuitRack.index(EquipmentSlot.LEGS))) == 321, "damage not kept");
            player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
            for (int i = 0; i < 36; i++) {
                player.getInventory().items.set(i, new ItemStack(Items.DIRT));
            }
            RecallService.callLast(player);
            check(!reactor(player).out() && player.getItemBySlot(EquipmentSlot.CHEST).is(Items.IRON_CHESTPLATE), "formed with no room for the armor");
            player.getInventory().items.set(9, ItemStack.EMPTY);
            RecallService.callLast(player);
            check(reactor(player).out() && player.getInventory().items.get(9).is(Items.IRON_CHESTPLATE), "the armor did not go to the inventory first");
        });
        helper.runAfterDelay(100, () -> {
            check(pieces(player) == 4 && SuitIntegrity.get(player.getItemBySlot(EquipmentSlot.LEGS)) == 321, "did not come back as it was");
            player.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void deathCompresses(GameTestHelper helper) {
        ServerPlayer player = TestSuits.duelist(helper, "bleeding_edge", 1000.0);
        SuitIntegrity.set(player.getItemBySlot(EquipmentSlot.HEAD), 77);
        reactor(player).setEnergy(12345);
        ForgeHooks.onLivingDeath(player, player.damageSources().generic());
        inside(player, "dead");
        check(reactor(player).energy() == 12345 && SuitIntegrity.get(reactor(player).pieces().get(0)) == 77, "energy or damage lost");
        // Half way through forming.
        RecallService.callLast(player);
        helper.runAfterDelay(12, () -> {
            check(NanoReactors.worn(player), "not forming");
            player.setHealth(0.0F);
            ForgeHooks.onLivingDeath(player, player.damageSources().generic());
            inside(player, "dead while forming");
            check(pieces(player) == 0 && reactors(player).isEmpty(), "something was doubled");
            player.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void sentryLeavesTheReactorEmpty(GameTestHelper helper) {
        ServerPlayer player = TestSuits.duelist(helper, "mark_50", 1050.0);
        SuitShellEntity shell = RecallService.stepOut(player);
        check(shell != null && reactor(player).out() && record(player).state() == ArmoryState.SHELL, "the suit did not step out");
        tick(player);
        check(reactor(player).out() && NanoReactors.remove(player).isEmpty(), "not empty while the suit is out");
        shell.flyHome(null);
        inside(player, "back from guard");
        check(shell.isRemoved(), "the shell is still there");
        // Blown up: rebuilt from nothing, but never lost.
        RecallService.callLast(player);
        helper.runAfterDelay(50, () -> {
            SuitShellEntity again = RecallService.stepOut(player);
            check(again != null, "could not step out again");
            again.kill();
            again.die(player.damageSources().generic());
            check(!reactor(player).out(), "destroyed shell did not come back");
            check(SuitIntegrity.isDamaged(reactor(player).pieces().get(0)), "destroyed for nothing");
            player.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void caseShowsTheSuit(GameTestHelper helper) {
        ServerPlayer player = TestSuits.player(helper);
        BlockPos at = new BlockPos(2, 1, 2);
        helper.setBlock(at, ModBlocks.HALL_OF_ARMOR.get());
        HallOfArmorBlockEntity hall = (HallOfArmorBlockEntity)helper.getBlockEntity(at);
        SuitDefinition suit = TestSuits.suit("mark_85");
        ItemStack item = new ItemStack(ModItems.nanoReactor(suit));
        check(NanoReactors.install(player, item), "not installed");
        reactor(player).setUpgrade(ChestReactor.Upgrade.CAPACITY, 2);
        reactor(player).setEnergy(500000);
        UUID id = reactor(player).nanoId();
        player.setShiftKeyDown(true);
        hall.use(player, InteractionHand.MAIN_HAND);
        check(hall.rack().isComplete() && hall.rack().suit() == suit, "the case does not show the suit");
        check(!reactor(player).installed() && reactor(player).upgrade(ChestReactor.Upgrade.CAPACITY) == 0, "the reactor is in two places");
        player.setShiftKeyDown(false);
        hall.use(player, InteractionHand.MAIN_HAND);
        check(hall.rack().isEmpty() && reactors(player).size() == 1 && pieces(player) == 0, "it did not come out as one reactor");
        check(NanoReactors.install(player, reactors(player).get(0)), "not installed again");
        check(id.equals(reactor(player).nanoId()) && reactor(player).upgrade(ChestReactor.Upgrade.CAPACITY) == 2, "not the same reactor");
        check(reactor(player).energy() == 500000, "energy " + reactor(player).energy());
        player.discard();
        helper.succeed();
    }

    /** Sets from before the reactors, whole, in parts and in a chest: one reactor each, with what they had. */
    @GameTest(template = "empty")
    public static void oldPiecesBecomeOneReactor(GameTestHelper helper) {
        ServerPlayer player = TestSuits.player(helper);
        SuitDefinition suit = TestSuits.suit("mark_50");
        ArmorySavedData data = ArmorySavedData.get(player.server);
        UUID id = UUID.randomUUID();
        NonNullList<ItemStack> old = TestSuits.items(suit);
        old.forEach(stack -> SuitIds.stamp(stack, id));
        SuitIntegrity.set(old.get(1), 555);
        data.create(id, player.getUUID(), suit).takeSnapshot(old);
        // The boots stayed in a chest.
        for (int i = 0; i < 3; i++) {
            player.getInventory().items.set(i * 4, old.get(i));
        }
        tick(player);
        check(pieces(player) == 0 && reactors(player).size() == 1, pieces(player) + " pieces and " + reactors(player).size() + " reactors");
        NonNullList<ItemStack> inside = NanoReactors.unpack(reactors(player).get(0));
        check(SuitIntegrity.get(inside.get(1)) == 555 && id.equals(SuitIds.common(inside)), "not the same suit");
        check(SuitIntegrity.isDamaged(inside.get(3)), "boots out of nothing");
        SimpleContainer chest = new SimpleContainer(27);
        chest.setItem(5, old.get(3));
        MinecraftForge.EVENT_BUS.post(new PlayerContainerEvent.Open(player, ChestMenu.threeRows(1, player.getInventory(), chest)));
        check(chest.isEmpty() && reactors(player).size() == 1, "the boots did not join the others");
        check(!SuitIntegrity.isDamaged(NanoReactors.unpack(reactors(player).get(0)).get(3)), "boots still missing");
        // A whole set in the chest, never registered.
        NonNullList<ItemStack> loose = TestSuits.items(TestSuits.suit("mark_85"));
        for (int i = 0; i < 4; i++) {
            chest.setItem(i, loose.get(i));
        }
        MinecraftForge.EVENT_BUS.post(new PlayerContainerEvent.Open(player, ChestMenu.threeRows(1, player.getInventory(), chest)));
        check(chest.countItem(ModItems.nanoReactor(TestSuits.suit("mark_85"))) == 1 && chest.getItem(1).isEmpty(), "the chest was not converted");
        // Stowed the old way: the armory gives it back as a reactor, once.
        UUID stowed = UUID.randomUUID();
        NonNullList<ItemStack> third = TestSuits.items(TestSuits.suit("bleeding_edge"));
        third.forEach(stack -> SuitIds.stamp(stack, stowed));
        data.create(stowed, player.getUUID(), TestSuits.suit("bleeding_edge")).setStowed(player.getUUID(), player.level().dimension(), player.blockPosition(), third);
        tick(player);
        tick(player);
        check(reactors(player).size() == 2, "stowed suit: " + reactors(player).size());
        // A piece that came out of a reactor and got astray.
        player.getInventory().items.set(20, inside.get(0).copy());
        tick(player);
        check(pieces(player) == 0 && reactors(player).size() == 2, "the stray piece is still there");
        player.discard();
        helper.succeed();
    }
}
