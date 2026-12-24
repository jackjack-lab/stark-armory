package com.starkarmory.gametest;

import com.starkarmory.recall.DeliveryManager;
import com.starkarmory.suit.PlatformSuits;
import java.util.ArrayList;
import com.starkarmory.armory.SuitIds;
import com.starkarmory.suit.NanoReactors;
import com.starkarmory.suit.DeployType;
import com.starkarmory.suit.ModSuits;
import com.starkarmory.suit.SuitDefinition;
import com.starkarmory.gadget.Gadget;
import com.starkarmory.gadget.Glasses;
import static com.starkarmory.gametest.TestSuits.check;

import com.starkarmory.armory.ArmoryRecord;
import com.starkarmory.armory.ArmorySavedData;
import com.starkarmory.armory.ArmoryState;
import com.starkarmory.armory.HomePlaces;
import com.starkarmory.data.StarkPlayerData;
import com.starkarmory.entity.ShellMode;
import com.starkarmory.protocol.Deploy;
import com.starkarmory.recall.RecallService;
import com.starkarmory.registry.ModBlocks;
import com.starkarmory.registry.ModItems;
import com.starkarmory.vesper.VesperOrders;
import com.starkarmory.vesper.VesperOrders.Order;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Going back: where to is for the player to say whenever there is more than one place. */
@GameTestHolder("starkarmory")
@PrefixGameTestTemplate(false)
public final class HomeTests {
    private HomeTests() {
    }

    private static ServerPlayer owner(GameTestHelper helper, boolean tablet) {
        ServerPlayer player = TestSuits.rider(helper);
        player.setPos(helper.absoluteVec(new Vec3(2.5, 1.0, 2.5)));
        if (tablet) {
            player.getInventory().add(new ItemStack(ModItems.ARMORY_TABLET.get()));
        }

        return player;
    }

    /** An empty case thirty blocks above: a place of its own. */
    static GlobalPos other(GameTestHelper helper, ServerPlayer owner) {
        BlockPos pos = helper.absolutePos(new BlockPos(0, 31, 0));
        helper.getLevel().setBlock(pos, ModBlocks.HALL_OF_ARMOR.get().defaultBlockState(), 3);
        GlobalPos at = GlobalPos.of(helper.getLevel().dimension(), pos);
        ArmorySavedData.get(owner.server).hallOwner(at, owner.getUUID(), false);
        return at;
    }

    private static boolean at(ArmoryRecord record, GlobalPos at) {
        return record.state() == ArmoryState.HALL && record.at(at.dimension(), at.pos());
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void aSuitGoesBackWhereItIsTold(GameTestHelper helper) {
        ServerPlayer owner = owner(helper, true);
        ArmoryRecord record = VesperTests.stored(helper, owner, "mark_7", new BlockPos(0, 1, 0));
        GlobalPos home = record.home();
        GlobalPos other = other(helper, owner);
        List<HomePlaces.Place> places = HomePlaces.of(owner, List.of(record));
        check(places.size() == 2 && places.get(0).own() && !places.get(1).own() && places.get(1).free() == 1, "places: " + places);
        VesperOrders.give(owner, Order.FOLLOW, List.of(record.id()), null);
        check(VesperOrders.give(owner, Order.HOME, List.of(record.id()), null) == 0, "did not ask where");
        check(Deploy.find(owner, record).mode() == ShellMode.LEGION && home.equals(record.home()), "left before the answer");
        check(VesperOrders.give(owner, Order.HOME, List.of(record.id()), null, other) == 1, "does not go to the other one");
        check(Deploy.find(owner, record).mode() == ShellMode.RETURNING && other.equals(record.home()), "goes to " + record.home());
        helper.succeedWhen(() -> {
            check(at(record, other), "not there yet: " + record.state() + " " + record.pos());
            VesperTests.end(helper, owner);
        });
    }

    /** From one to the other without anybody in between; a case somebody is flying to is taken. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void aSuitMovesFromOneHallToAnother(GameTestHelper helper) {
        ServerPlayer owner = owner(helper, true);
        ArmoryRecord first = VesperTests.stored(helper, owner, "mark_7", new BlockPos(0, 1, 0));
        ArmoryRecord second = VesperTests.stored(helper, owner, "mark_42", new BlockPos(4, 1, 0));
        GlobalPos other = other(helper, owner);
        check(VesperOrders.give(owner, Order.HOME, List.of(first.id()), null, first.home()) == 0 && first.state() == ArmoryState.HALL, "left to come back");
        check(VesperOrders.give(owner, Order.HOME, List.of(first.id()), null, other) == 1 && first.state() == ArmoryState.SHELL, "does not leave: " + first.state());
        GlobalPos home = second.home();
        check(VesperOrders.give(owner, Order.HOME, List.of(second.id()), null, other) == 0, "two suits for one case");
        check(second.state() == ArmoryState.HALL && home.equals(second.home()), "forgot its own case");
        helper.succeedWhen(() -> {
            check(at(first, other), "not there yet: " + first.state());
            check(VesperOrders.give(owner, Order.OWN_HOME, List.of(second.id()), null) == 0, "not in its own case");
            VesperTests.end(helper, owner);
        });
    }

    /** Asked without a tablet, for instance in the chat: the answer counts, once, and only for those suits. */
    @GameTest(template = "empty")
    public static void theAnswerNeedsNoTablet(GameTestHelper helper) {
        ServerPlayer owner = owner(helper, false);
        ArmoryRecord first = VesperTests.stored(helper, owner, "mark_7", new BlockPos(0, 1, 0));
        ArmoryRecord second = VesperTests.stored(helper, owner, "mark_42", new BlockPos(4, 1, 0));
        GlobalPos other = other(helper, owner);
        check(VesperOrders.give(owner, Order.HOME, List.of(first.id()), null, other) == 0, "an answer nobody asked for");
        check(VesperOrders.homeward(owner, List.of(first.id())) == 0 && first.state() == ArmoryState.HALL, "did not ask");
        check(VesperOrders.give(owner, Order.HOME, List.of(second.id()), null, other) == 0, "an answer for another suit");
        VesperOrders.homeward(owner, List.of(first.id()));
        check(VesperOrders.give(owner, Order.HOME, List.of(first.id()), null, other) == 1 && first.state() == ArmoryState.SHELL, "the answer does not count");
        VesperTests.end(helper, owner);
    }

    /** What the key does now: nothing for a suit that would have to come from somewhere. */
    @GameTest(template = "empty")
    public static void theKeyCallsNoSuit(GameTestHelper helper) {
        ServerPlayer owner = owner(helper, true);
        ArmoryRecord record = VesperTests.stored(helper, owner, "mark_7", new BlockPos(0, 1, 0));
        StarkPlayerData.get(owner).ifPresent(data -> {
            data.setImplant(true);
            data.setLastSuit(record.id());
        });
        check(!RecallService.nano(owner) && record.state() == ArmoryState.HALL, "the key called a suit: " + record.state());
        check(VesperOrders.give(owner, Order.CALL, List.of(record.id()), null) == 1 && record.state() != ArmoryState.HALL, "the glasses do not");
        VesperTests.end(helper, owner);
    }

    /** Called with the glasses and without implants: whatever flies in pieces still does, from its case or from where it stands. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void suitsInPiecesComeInPiecesToTheGlasses(GameTestHelper helper) {
        ServerPlayer owner = owner(helper, false);
        Glasses.wear(owner, new ItemStack(Gadget.SCAN_GLASSES.item()));
        Glasses.toggle(owner);
        check(Glasses.on(owner), "the glasses are off");
        List<SuitDefinition> suits = ModSuits.all().stream()
            .filter(suit -> (suit.deployType() == DeployType.PIECES || suit.modular()) && !suit.mech() && !NanoReactors.applies(suit) && !PlatformSuits.needs(suit))
            .toList();
        check(suits.size() >= 8 && suits.stream().anyMatch(suit -> suit.id().equals("mark_42")), "only " + suits.size());
        List<String> whole = new ArrayList<>();
        for (SuitDefinition suit : suits) {
            for (boolean standing : new boolean[]{false, true}) {
                ArmoryRecord record = VesperTests.stored(helper, owner, suit.id(), new BlockPos(0, 1, 0));
                if (standing) {
                    Deploy.near(owner, record, 0).stand();
                    check(Deploy.find(owner, record) != null, suit.id() + " does not stand");
                }

                VesperOrders.give(owner, Order.CALL, List.of(record.id()), null);
                if (Deploy.find(owner, record) != null || !DeliveryManager.isBusy(record.id())) {
                    whole.add(suit.id() + (standing ? " standing" : " in its case"));
                }
            }
        }

        check(whole.isEmpty(), "in one piece: " + whole);
        VesperTests.end(helper, owner);
    }

    /** All the way: the pieces end up on the player. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void thePiecesDressWhoeverHasNoImplants(GameTestHelper helper) {
        ServerPlayer owner = owner(helper, false);
        Glasses.wear(owner, new ItemStack(Gadget.SCAN_GLASSES.item()));
        Glasses.toggle(owner);
        ArmoryRecord record = VesperTests.stored(helper, owner, "mark_42", new BlockPos(0, 1, 0));
        VesperOrders.give(owner, Order.CALL, List.of(record.id()), null);
        helper.succeedWhen(() -> {
            check(record.id().equals(SuitIds.wornWhole(owner)), "not worn: " + record.state());
            VesperTests.end(helper, owner);
        });
    }

    /** What grew back into the body is still brought out by the key, as it is taken in by it. */
    @GameTest(template = "empty")
    public static void theKeyBringsExtremisOut(GameTestHelper helper) {
        ServerPlayer owner = owner(helper, false);
        ArmoryRecord record = VesperTests.stored(helper, owner, "extremis", new BlockPos(0, 1, 0));
        record.setStowed(owner.getUUID(), owner.level().dimension(), owner.blockPosition(), TestSuits.items(record.suit()));
        StarkPlayerData.get(owner).ifPresent(data -> {
            data.setImplant(true);
            data.setLastSuit(record.id());
        });
        check(RecallService.nano(owner) && DeliveryManager.isBusy(record.id()), "stays in: " + record.state());
        VesperTests.end(helper, owner);
    }
}
