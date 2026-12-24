package com.starkarmory.gametest;

import com.starkarmory.block.entity.SuitRack;
import top.theillusivec4.curios.api.SlotContext;
import com.starkarmory.recall.SuitPiece;
import com.starkarmory.item.SuitArmorItem;
import com.starkarmory.item.ScanGlassesItem;
import com.starkarmory.protocol.Deploy;
import com.starkarmory.entity.SuitShellEntity;
import com.starkarmory.entity.ShellMode;
import com.starkarmory.gadget.GlassesMenu;
import com.starkarmory.suit.SuitIntegrity;
import static com.starkarmory.gametest.TestSuits.check;

import com.starkarmory.armory.ArmoryEntry;
import com.starkarmory.armory.ArmoryRecord;
import com.starkarmory.armory.ArmoryState;
import com.starkarmory.flight.BoostKey;
import com.starkarmory.gadget.Gadget;
import com.starkarmory.gadget.Glasses;
import com.starkarmory.item.GadgetItem;
import com.starkarmory.vesper.SuitChoice;
import com.starkarmory.vesper.Vesper;
import com.starkarmory.vesper.VesperOrders;
import com.starkarmory.vesper.VesperOrders.Order;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The glasses, their slot and the orders given through them. */
@GameTestHolder("starkarmory")
@PrefixGameTestTemplate(false)
public final class GlassesTests {
    private GlassesTests() {
    }

    private static ItemStack glasses() {
        return new ItemStack(Gadget.SCAN_GLASSES.item());
    }

    /** Up to 1.1 they were worn as a helmet. */
    @GameTest(template = "empty")
    public static void oldGlassesMoveToTheirSlot(GameTestHelper helper) {
        ServerPlayer player = TestSuits.player(helper);
        ItemStack old = glasses();
        GadgetItem.setEnergy(old, 1234);
        player.setItemSlot(EquipmentSlot.HEAD, old);
        TestSuits.tick(player);
        check(player.getItemBySlot(EquipmentSlot.HEAD).isEmpty(), "still a helmet");
        check(GadgetItem.energy(Glasses.worn(player)) == 1234, "not in the slot: " + Glasses.worn(player));
        player.setItemSlot(EquipmentSlot.HEAD, glasses());
        TestSuits.tick(player);
        check(player.getItemBySlot(EquipmentSlot.HEAD).isEmpty() && player.getInventory().countItem(Gadget.SCAN_GLASSES.item()) == 1, "the second pair is lost");
        player.discard();
        helper.succeed();
    }

    /** They stand for the tablet, but only lit; the server decides. */
    @GameTest(template = "empty")
    public static void glassesGiveOrdersOnlyWhenOn(GameTestHelper helper) {
        ServerPlayer player = TestSuits.rider(helper);
        player.setPos(helper.absoluteVec(new Vec3(2.5, 1.0, 2.5)));
        ArmoryRecord record = VesperTests.stored(helper, player, "mark_7", new BlockPos(0, 1, 0));
        List<UUID> suit = List.of(record.id());
        Glasses.toggle(player);
        check(!Glasses.on(player) && VesperOrders.give(player, Order.FOLLOW, suit, null) == 0, "orders without glasses");
        player.setItemSlot(EquipmentSlot.HEAD, glasses());
        TestSuits.tick(player);
        check(!Glasses.on(player) && !Vesper.linked(player), "lit on their own");
        Glasses.toggle(player);
        check(Glasses.on(player) && Vesper.linked(player), "not lit");
        check(VesperOrders.give(player, Order.FOLLOW, suit, null) == 1 && record.state() == ArmoryState.SHELL, "not obeyed: " + record.state());
        GadgetItem.setEnergy(Glasses.worn(player), 0);
        check(!Glasses.on(player) && !Vesper.linked(player), "lit without a charge");
        GadgetItem.setEnergy(Glasses.worn(player), 5000);
        Glasses.toggle(player);
        check(!Glasses.on(player), "do not switch off");
        VesperTests.end(helper, player);
    }

    @GameTest(template = "empty")
    public static void theListKnowsHowWholeEachPieceIs(GameTestHelper helper) {
        ServerPlayer player = TestSuits.rider(helper);
        player.setPos(helper.absoluteVec(new Vec3(2.5, 1.0, 2.5)));
        ArmoryRecord record = VesperTests.stored(helper, player, "mark_7", new BlockPos(0, 1, 0));
        NonNullList<ItemStack> pieces = record.copySnapshot();
        SuitIntegrity.set(pieces.get(1), SuitIntegrity.max(pieces.get(1)) / 2);
        pieces.set(3, ItemStack.EMPTY);
        record.takeSnapshot(pieces);
        ArmoryEntry entry = ArmoryEntry.of(player.server, record);
        check(entry.integrity(0) == 100 && Math.abs(entry.integrity(1) - 50) <= 1 && entry.integrity(2) == 100 && entry.integrity(3) == -1,
            entry.integrity(0) + " " + entry.integrity(1) + " " + entry.integrity(2) + " " + entry.integrity(3));
        VesperTests.end(helper, player);
    }

    /** CTRL is the boost and the list: once the wheel moves, the key counts for the list until it is let go. */
    @GameTest(template = "empty")
    public static void theWheelCancelsTheCountdown(GameTestHelper helper) {
        BoostKey key = new BoostKey();
        check(key.held(true), "the key does nothing");
        key.cancel();
        check(!key.held(true) && !key.held(true), "the countdown goes on");
        check(!key.held(false) && key.held(true), "it never comes back");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theChoiceGoesRound(GameTestHelper helper) {
        List<UUID> suits = List.of(new UUID(0, 1), new UUID(0, 2), new UUID(0, 3));
        check(SuitChoice.next(suits, null, 0).equals(suits.get(0)) && SuitChoice.next(suits, new UUID(9, 9), 0).equals(suits.get(0)), "no first choice");
        check(SuitChoice.next(suits, suits.get(1), 0).equals(suits.get(1)), "the choice does not stay");
        check(SuitChoice.next(suits, suits.get(2), 1).equals(suits.get(0)) && SuitChoice.next(suits, suits.get(0), -1).equals(suits.get(2)), "does not go round");
        check(SuitChoice.next(List.of(), suits.get(0), 1) == null, "chose nothing");
        helper.succeed();
    }

    /** Three whole names: at the ends of the list there is nothing more on one side. */
    @GameTest(template = "empty")
    public static void theListShowsThatItGoesOn(GameTestHelper helper) {
        int[] expected = {0, 0, 1, 2, 3, 3};
        for (int at = 0; at < 6; at++) {
            check(SuitChoice.first(at, 6, 3) == expected[at], "at " + at + " starts from " + SuitChoice.first(at, 6, 3));
        }

        check(SuitChoice.first(1, 2, 3) == 0 && SuitChoice.first(0, 1, 3) == 0, "a short list moves");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theOrdersTakeThePlaceOfTheList(GameTestHelper helper) {
        GlassesMenu menu = new GlassesMenu();
        check(!menu.open() && !menu.scroll(1), "open on its own");
        check(menu.confirm() == null && menu.open() && menu.at() == 0, "does not open on the first order");
        check(menu.scroll(1) && GlassesMenu.ORDERS.get(menu.at()) == Order.STAY, "does not scroll");
        check(menu.confirm() == Order.STAY && !menu.open(), "wrong order, or still open");
        menu.confirm();
        check(menu.at() == 0 && menu.scroll(-1) && menu.at() == GlassesMenu.LINES - 1, "remembers the last one, or does not go round");
        check(menu.confirm() == null && !menu.open(), "the way back gave an order");
        menu.confirm();
        menu.close();
        check(!menu.open(), "does not close");
        helper.succeed();
    }

    /** From following to standing still, wherever it is; a suit in its case is not sent out for that. */
    @GameTest(template = "empty")
    public static void aSuitStaysWhereItIs(GameTestHelper helper) {
        ServerPlayer player = TestSuits.rider(helper);
        player.setPos(helper.absoluteVec(new Vec3(2.5, 1.0, 2.5)));
        player.setItemSlot(EquipmentSlot.HEAD, glasses());
        TestSuits.tick(player);
        Glasses.toggle(player);
        ArmoryRecord record = VesperTests.stored(helper, player, "mark_7", new BlockPos(0, 1, 0));
        List<UUID> suit = List.of(record.id());
        check(VesperOrders.give(player, Order.STAY, suit, null) == 0 && record.state() == ArmoryState.HALL, "left its case to stay");
        VesperOrders.give(player, Order.FOLLOW, suit, null);
        SuitShellEntity shell = Deploy.find(player, record);
        check(shell.mode() == ShellMode.LEGION, "does not follow");
        Vec3 at = shell.position();
        check(VesperOrders.give(player, Order.STAY, suit, null) == 1 && shell.mode() == ShellMode.STANDING, "does not stay: " + shell.mode());
        helper.runAfterDelay(30L, () -> {
            check(shell.isAlive() && shell.mode() == ShellMode.STANDING && Math.hypot(shell.getX() - at.x, shell.getZ() - at.z) < 0.5, "went on: " + shell.mode());
            VesperTests.end(helper, player);
        });
    }

    private static void tickGlasses(ServerPlayer player) {
        ItemStack pair = Glasses.worn(player);
        ((ScanGlassesItem)pair.getItem()).curioTick(new SlotContext(Glasses.SLOT, player, 0, false, true), pair);
    }

    /** With a suit on they go out and stay out, also with the faceplate up, until it comes off. */
    @GameTest(template = "empty")
    public static void aSuitPutsTheGlassesOut(GameTestHelper helper) {
        ServerPlayer player = TestSuits.rider(helper);
        Glasses.wear(player, glasses());
        Glasses.toggle(player);
        check(Glasses.on(player), "not lit");
        TestSuits.wear(player, TestSuits.suit("mark_42"), SuitPiece.BODY.toArray(new SuitPiece[0]));
        check(!Glasses.on(player), "lit under a suit");
        tickGlasses(player);
        check(!Glasses.lit(Glasses.worn(player)), "do not go out");
        SuitArmorItem.setFaceplateOpen(player.getItemBySlot(EquipmentSlot.HEAD), true);
        Glasses.toggle(player);
        check(!Glasses.lit(Glasses.worn(player)), "lit with the faceplate up");
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        Glasses.toggle(player);
        check(!Glasses.lit(Glasses.worn(player)), "lit with the rest of the suit on");
        for (EquipmentSlot slot : SuitRack.SLOTS) {
            player.setItemSlot(slot, ItemStack.EMPTY);
        }

        Glasses.toggle(player);
        check(Glasses.on(player), "do not come back without the suit");
        VesperTests.end(helper, player);
    }

    /** Nanites that uncover the head uncover the glasses. */
    @GameTest(template = "empty")
    public static void aNanotechHelmetOutOfTheWayIsEnough(GameTestHelper helper) {
        for (String suit : List.of("mark_50", "extremis")) {
            ServerPlayer player = TestSuits.rider(helper);
            Glasses.wear(player, glasses());
            TestSuits.wear(player, TestSuits.suit(suit), SuitPiece.BODY.toArray(new SuitPiece[0]));
            SuitArmorItem.setFaceplateOpen(player.getItemBySlot(EquipmentSlot.HEAD), false);
            Glasses.toggle(player);
            check(!Glasses.lit(Glasses.worn(player)), suit + ": lit under the helmet");
            SuitArmorItem.setFaceplateOpen(player.getItemBySlot(EquipmentSlot.HEAD), true);
            Glasses.toggle(player);
            check(Glasses.on(player), suit + ": not lit without the helmet");
            SuitArmorItem.setFaceplateOpen(player.getItemBySlot(EquipmentSlot.HEAD), false);
            check(!Glasses.on(player), suit + ": lit when the helmet closes");
            player.discard();
        }

        helper.succeed();
    }
}
