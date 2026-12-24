package com.starkarmory.gametest;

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
}
