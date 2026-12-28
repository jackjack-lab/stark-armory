package com.starksolution.gametest;

import com.starksolution.armory.SuitPlace;
import com.starksolution.block.entity.SuitRack;
import top.theillusivec4.curios.api.SlotContext;
import com.starksolution.recall.SuitPiece;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.item.ScanGlassesItem;
import com.starksolution.protocol.Deploy;
import com.starksolution.entity.SuitShellEntity;
import com.starksolution.entity.ShellMode;
import com.starksolution.gadget.SuitMenu;
import com.starksolution.suit.SuitIntegrity;
import static com.starksolution.gametest.TestSuits.check;

import com.starksolution.armory.ArmoryEntry;
import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmoryState;
import com.starksolution.flight.BoostKey;
import com.starksolution.gadget.Gadget;
import com.starksolution.gadget.Glasses;
import com.starksolution.item.GadgetItem;
import com.starksolution.assistant.SuitChoice;
import com.starksolution.assistant.Assistant;
import com.starksolution.assistant.AssistantOrders;
import com.starksolution.assistant.AssistantOrders.Order;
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
        ArmoryRecord record = AssistantTests.stored(helper, player, "mark_7", new BlockPos(0, 1, 0));
        List<UUID> suit = List.of(record.id());
        Glasses.toggle(player);
        check(!Glasses.on(player) && AssistantOrders.give(player, Order.FOLLOW, suit, null) == 0, "orders without glasses");
        player.setItemSlot(EquipmentSlot.HEAD, glasses());
        TestSuits.tick(player);
        check(!Glasses.on(player) && !Assistant.linked(player), "lit on their own");
        Glasses.toggle(player);
        check(Glasses.on(player) && Assistant.linked(player), "not lit");
        check(AssistantOrders.give(player, Order.FOLLOW, suit, null) == 1 && record.state() == ArmoryState.SHELL, "not obeyed: " + record.state());
        GadgetItem.setEnergy(Glasses.worn(player), 0);
        check(!Glasses.on(player) && !Assistant.linked(player), "lit without a charge");
        GadgetItem.setEnergy(Glasses.worn(player), 5000);
        Glasses.toggle(player);
        check(!Glasses.on(player), "do not switch off");
        AssistantTests.end(helper, player);
    }

    @GameTest(template = "empty")
    public static void theListKnowsHowWholeEachPieceIs(GameTestHelper helper) {
        ServerPlayer player = TestSuits.rider(helper);
        player.setPos(helper.absoluteVec(new Vec3(2.5, 1.0, 2.5)));
        ArmoryRecord record = AssistantTests.stored(helper, player, "mark_7", new BlockPos(0, 1, 0));
        NonNullList<ItemStack> pieces = record.copySnapshot();
        SuitIntegrity.set(pieces.get(1), SuitIntegrity.max(pieces.get(1)) / 2);
        pieces.set(3, ItemStack.EMPTY);
        record.takeSnapshot(pieces);
        ArmoryEntry entry = ArmoryEntry.of(player.server, record);
        check(entry.integrity(0) == 100 && Math.abs(entry.integrity(1) - 50) <= 1 && entry.integrity(2) == 100 && entry.integrity(3) == -1,
            entry.integrity(0) + " " + entry.integrity(1) + " " + entry.integrity(2) + " " + entry.integrity(3));
        AssistantTests.end(helper, player);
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

    private static final UUID ONE = new UUID(0, 1);
    private static final UUID TWO = new UUID(0, 2);
    private static final UUID THREE = new UUID(0, 3);
    private static final SuitPlace GARAGE = new SuitPlace(SuitPlace.Kind.CAROUSEL, 1, "Garage");
    private static final SuitPlace HALL = new SuitPlace(SuitPlace.Kind.HALL, 1);

    private static SuitMenu menu(SuitMenu.Group... groups) {
        SuitMenu menu = new SuitMenu(TWO::equals);
        menu.refresh(List.of(groups));
        return menu;
    }

    /** Where, which one, what: each list opens the next, and ends with the way back. */
    @GameTest(template = "empty")
    public static void placesThenSuitsThenActions(GameTestHelper helper) {
        SuitMenu menu = menu(SuitMenu.Group.of(GARAGE, List.of(ONE, TWO)), SuitMenu.Group.of(HALL, List.of(THREE)));
        check(menu.level() == SuitMenu.Level.PLACES && menu.size() == 2 && menu.suit() == null, "does not start from the places");
        menu.scroll(1);
        check(HALL.equals(menu.group().place()), "does not scroll the places");
        menu.scroll(1);
        check(GARAGE.equals(menu.group().place()), "does not go round");
        check(menu.confirm() == null && menu.level() == SuitMenu.Level.SUITS && menu.size() == 3 && ONE.equals(menu.suit()), "no suits of the place");
        menu.scroll(-1);
        check(menu.suit() == null, "the last line is not the way back");
        check(menu.confirm() == null && menu.level() == SuitMenu.Level.PLACES && GARAGE.equals(menu.group().place()), "does not go back to the places");
        menu.confirm();
        menu.scroll(1);
        check(menu.confirm() == null && menu.level() == SuitMenu.Level.ACTIONS && TWO.equals(menu.suit()) && menu.at() == 0, "no actions for the suit");
        menu.scroll(-1);
        check(menu.confirm() == null && menu.level() == SuitMenu.Level.SUITS && TWO.equals(menu.suit()), "does not go back to the suits");
        menu.confirm();
        check(menu.confirm() == SuitMenu.Action.CALL && menu.level() == SuitMenu.Level.SUITS, "the first action is not the call, or it stays open");
        menu.confirm();
        menu.close();
        check(menu.level() == SuitMenu.Level.PLACES, "does not close");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void everySuitHasTheActionsItCanDo(GameTestHelper helper) {
        SuitMenu menu = menu(SuitMenu.Group.of(GARAGE, List.of(ONE, TWO)), SuitMenu.Group.hidden(List.of(THREE)));
        menu.confirm();
        menu.confirm();
        check(!menu.actions().contains(SuitMenu.Action.PILOT) && menu.actions().contains(SuitMenu.Action.HIDE) && !menu.actions().contains(SuitMenu.Action.SHOW), "first: " + menu.actions());
        menu.scroll(-1);
        menu.confirm();
        menu.scroll(1);
        menu.confirm();
        check(menu.actions().contains(SuitMenu.Action.PILOT), "second: " + menu.actions());
        menu.close();
        menu.scroll(1);
        menu.confirm();
        menu.confirm();
        check(menu.actions().contains(SuitMenu.Action.SHOW) && !menu.actions().contains(SuitMenu.Action.HIDE), "taken off: " + menu.actions());
        check(menu.actions().indexOf(SuitMenu.Action.BACK) == menu.actions().size() - 1, "the way back is not the last");
        helper.succeed();
    }

    /** Elsewhere ends with two lines for all of them at once: call them here, or send them home. The one worn stays out of it. */
    @GameTest(template = "empty")
    public static void elsewhereCallsOrSendsHomeAllAtOnce(GameTestHelper helper) {
        SuitMenu menu = new SuitMenu(TWO::equals, suit -> !ONE.equals(suit));
        menu.refresh(List.of(SuitMenu.Group.of(GARAGE, List.of(THREE)), SuitMenu.Group.of(SuitPlace.NOWHERE, List.of(ONE, TWO))));
        menu.confirm();
        check(menu.size() == 2, "a carousel has lines for all: " + menu.size());
        menu.scroll(-1);
        menu.confirm();
        menu.scroll(1);
        menu.confirm();
        check(menu.size() == 5 && ONE.equals(menu.suit()), "elsewhere has no lines for all: " + menu.size());
        menu.scroll(2);
        check(menu.suit() == null && menu.marked() == SuitMenu.Action.CALL_ALL && menu.everyone().equals(List.of(TWO)), "not all of them: " + menu.everyone());
        check(menu.confirm() == SuitMenu.Action.CALL_ALL && menu.level() == SuitMenu.Level.PLACES, "does not call them all, or stays open");
        menu.confirm();
        menu.scroll(3);
        // The list is read again every tick: the mark stays where it was.
        menu.refresh(List.of(SuitMenu.Group.of(GARAGE, List.of(THREE)), SuitMenu.Group.of(SuitPlace.NOWHERE, List.of(ONE, TWO))));
        check(menu.marked() == SuitMenu.Action.HOME_ALL, "the mark moved to " + menu.marked());
        check(menu.confirm() == SuitMenu.Action.HOME_ALL, "does not send them all home");
        menu.confirm();
        menu.scroll(-1);
        check(menu.marked() == SuitMenu.Action.BACK && menu.confirm() == null && menu.level() == SuitMenu.Level.PLACES, "the way back is not the last");
        menu.refresh(List.of(SuitMenu.Group.of(SuitPlace.NOWHERE, List.of(ONE))));
        menu.confirm();
        check(menu.size() == 2, "lines for all with only the worn one: " + menu.size());
        helper.succeed();
    }

    /** With a whole suit on, its assistant takes the orders of the menu, like the glasses. */
    @GameTest(template = "empty")
    public static void aWornSuitGivesOrders(GameTestHelper helper) {
        ServerPlayer player = TestSuits.rider(helper);
        player.setPos(helper.absoluteVec(new Vec3(2.5, 1.0, 2.5)));
        ArmoryRecord other = AssistantTests.stored(helper, player, "mark_7", new BlockPos(0, 1, 0));
        check(!Assistant.linked(player), "linked with nothing on");
        ArmoryRecord worn = com.starksolution.armory.ArmorySavedData.get(player.server).create(UUID.randomUUID(), player.getUUID(), TestSuits.suit("mark_42"));
        NonNullList<ItemStack> items = TestSuits.items(TestSuits.suit("mark_42"));
        for (EquipmentSlot slot : SuitRack.SLOTS) {
            ItemStack stack = items.get(SuitRack.index(slot));
            com.starksolution.armory.SuitIds.stamp(stack, worn.id());
            player.setItemSlot(slot, stack);
        }

        worn.setWorn(player.getUUID(), player.level().dimension(), player.blockPosition());
        check(worn.id().equals(com.starksolution.armory.SuitIds.wornWhole(player)), "the suit is not whole");
        check(Assistant.linked(player), "the suit does not link");
        check(AssistantOrders.give(player, Order.FOLLOW, List.of(other.id()), null) == 1, "not obeyed");
        AssistantTests.end(helper, player);
    }

    /** The last of the places is none: it asks once more, and then starts. */
    @GameTest(template = "empty")
    public static void theHousePartyIsInTheMenu(GameTestHelper helper) {
        SuitMenu menu = menu(SuitMenu.Group.of(GARAGE, List.of(ONE)), SuitMenu.Group.party());
        menu.scroll(-1);
        check(menu.confirm() == null && menu.level() == SuitMenu.Level.SUITS && menu.size() == 2 && menu.suit() == null, "started at once, or does not open");
        menu.refresh(List.of(SuitMenu.Group.of(HALL, List.of(TWO)), SuitMenu.Group.of(GARAGE, List.of(ONE)), SuitMenu.Group.party()));
        menu.scroll(1);
        check(menu.confirm() == null && menu.level() == SuitMenu.Level.PLACES, "the way back started it");
        menu.confirm();
        check(menu.at() == 0 && menu.confirm() == SuitMenu.Action.PARTY && menu.level() == SuitMenu.Level.PLACES, "does not start");
        helper.succeed();
    }

    /** Suits come and go while one looks at them. */
    @GameTest(template = "empty")
    public static void theMenuFollowsTheSuits(GameTestHelper helper) {
        SuitMenu menu = menu(SuitMenu.Group.of(GARAGE, List.of(ONE, TWO)), SuitMenu.Group.of(HALL, List.of(THREE)));
        menu.scroll(1);
        menu.refresh(List.of(SuitMenu.Group.of(HALL, List.of(THREE))));
        check(menu.at() == 0 && HALL.equals(menu.group().place()), "the mark moved to another place");
        SuitPlace named = new SuitPlace(SuitPlace.Kind.HALL, 1, "Museo");
        menu.confirm();
        menu.refresh(List.of(SuitMenu.Group.of(GARAGE, List.of(ONE)), SuitMenu.Group.of(named, List.of(TWO, THREE))));
        check(menu.level() == SuitMenu.Level.SUITS && THREE.equals(menu.suit()) && named.equals(menu.group().place()), "lost the suit");
        menu.confirm();
        menu.refresh(List.of(SuitMenu.Group.of(GARAGE, List.of(ONE, THREE)), SuitMenu.Group.of(named, List.of(TWO))));
        check(menu.level() == SuitMenu.Level.SUITS && TWO.equals(menu.suit()), "actions for a suit that left: " + menu.level());
        menu.refresh(List.of(SuitMenu.Group.of(GARAGE, List.of(ONE, TWO, THREE))));
        check(menu.level() == SuitMenu.Level.PLACES && GARAGE.equals(menu.group().place()), "in a place without suits");
        menu.refresh(List.of());
        check(menu.group() == null && menu.confirm() == null && menu.level() == SuitMenu.Level.PLACES, "opened nothing");
        menu.scroll(1);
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
        ArmoryRecord record = AssistantTests.stored(helper, player, "mark_7", new BlockPos(0, 1, 0));
        List<UUID> suit = List.of(record.id());
        check(AssistantOrders.give(player, Order.STAY, suit, null) == 0 && record.state() == ArmoryState.HALL, "left its case to stay");
        AssistantOrders.give(player, Order.FOLLOW, suit, null);
        SuitShellEntity shell = Deploy.find(player, record);
        check(shell.mode() == ShellMode.LEGION, "does not follow");
        check(AssistantOrders.give(player, Order.STAY, suit, null) == 1 && shell.mode() == ShellMode.STANDING, "does not stay: " + shell.mode());
        // It still steps out from behind the glass first.
        Vec3[] out = new Vec3[1];
        helper.runAfterDelay(45L, () -> out[0] = shell.position());
        helper.runAfterDelay(75L, () -> {
            Vec3 at = out[0];
            check(!shell.inDoor(), "stands in the way of the glass");
            check(shell.isAlive() && shell.mode() == ShellMode.STANDING && Math.hypot(shell.getX() - at.x, shell.getZ() - at.z) < 0.5, "went on: " + shell.mode());
            AssistantTests.end(helper, player);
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
        AssistantTests.end(helper, player);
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
