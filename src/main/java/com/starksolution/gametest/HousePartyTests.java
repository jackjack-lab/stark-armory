package com.starksolution.gametest;

import static com.starksolution.gametest.TestSuits.check;

import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.armory.ArmoryState;
import com.starksolution.armory.SuitIds;
import com.starksolution.assistant.AssistantOrders;
import com.starksolution.assistant.AssistantOrders.Order;
import com.starksolution.block.entity.CarouselBlockEntity;
import com.starksolution.block.entity.HallOfArmorBlockEntity;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.carousel.CarouselAssembly;
import com.starksolution.carousel.CarouselShape;
import com.starksolution.config.CommonConfig;
import com.starksolution.entity.SuitShellEntity;
import com.starksolution.gadget.Gadget;
import com.starksolution.gadget.Glasses;
import com.starksolution.protocol.HouseParty;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Suits leave their cases and come back, the Legion all together: every suit is in one place only, before, during and after. */
@GameTestHolder("starkarmory")
@PrefixGameTestTemplate(false)
public final class HousePartyTests {
    private HousePartyTests() {
    }

    private static ServerPlayer owner(GameTestHelper helper) {
        ServerPlayer owner = TestSuits.rider(helper);
        Glasses.wear(owner, new ItemStack(Gadget.SCAN_GLASSES.item()));
        Glasses.toggle(owner);
        return owner;
    }

    private static UUID put(GameTestHelper helper, ServerPlayer owner, HallOfArmorBlockEntity seat, String suit) {
        NonNullList<ItemStack> items = TestSuits.items(TestSuits.suit(suit));
        UUID id = UUID.randomUUID();
        items.forEach(stack -> SuitIds.stamp(stack, id));
        ArmorySavedData.get(helper.getLevel().getServer()).create(id, owner.getUUID(), TestSuits.suit(suit));
        for (EquipmentSlot slot : SuitRack.SLOTS) {
            seat.rack().set(slot, items.get(SuitRack.index(slot)));
        }

        return id;
    }

    /** How many times each suit is somewhere: in a case, as a suit standing or flying, in the deposit. */
    private static Map<UUID, Integer> copies(GameTestHelper helper, ServerPlayer owner, List<HallOfArmorBlockEntity> cases) {
        Map<UUID, Integer> found = new HashMap<>();
        for (HallOfArmorBlockEntity hall : cases) {
            UUID id = SuitIds.any(hall.rack().stacks());
            if (id != null) {
                found.merge(id, 1, Integer::sum);
            }
        }

        AABB around = new AABB(owner.blockPosition()).inflate(200.0);
        for (SuitShellEntity shell : helper.getLevel().getEntitiesOfClass(SuitShellEntity.class, around)) {
            if (shell.isAlive() && shell.recordId() != null) {
                found.merge(shell.recordId(), 1, Integer::sum);
            }
        }

        ArmorySavedData.get(helper.getLevel().getServer()).depositOf(owner.getUUID()).forEach(entry -> {
            if (entry.record() != null) {
                found.merge(entry.record(), 1, Integer::sum);
            }
        });
        return found;
    }

    /** Who stands in which case, and who each suit thinks its home is. */
    private static String where(ArmorySavedData data, List<HallOfArmorBlockEntity> cases, List<UUID> ids) {
        StringBuilder text = new StringBuilder();
        for (HallOfArmorBlockEntity hall : cases) {
            UUID in = SuitIds.any(hall.rack().stacks());
            ArmoryRecord record = in == null ? null : data.get(in);
            text.append(hall.getBlockPos().toShortString()).append('=').append(record == null ? (in == null ? "-" : "?") : record.suitId()).append(' ');
        }

        for (UUID id : ids) {
            ArmoryRecord record = data.get(id);
            text.append("| ").append(record.suitId()).append(' ').append(record.state()).append(" home ").append(record.home() == null ? "none" : record.home().pos().toShortString()).append(' ');
        }

        return text.toString();
    }

    private static void party(GameTestHelper helper, ServerPlayer owner, List<HallOfArmorBlockEntity> cases, List<UUID> ids) {
        HouseParty.start(owner);
        ArmorySavedData data = ArmorySavedData.get(helper.getLevel().getServer());
        for (UUID id : ids) {
            check(data.get(id).state() == ArmoryState.SHELL, "did not take off: " + data.get(id).state());
        }

        Map<UUID, Integer> out = copies(helper, owner, cases);
        for (UUID id : ids) {
            check(out.getOrDefault(id, 0) == 1, "taking off made " + out.getOrDefault(id, 0) + " of " + data.get(id).suitId());
        }

        helper.runAfterDelay(60L, () -> {
            check(AssistantOrders.give(owner, Order.HOME, ids, null) == ids.size(), "not all of them obeyed");
            helper.succeedWhen(() -> {
                Map<UUID, Integer> back = copies(helper, owner, cases);
                for (UUID id : ids) {
                    check(back.getOrDefault(id, 0) == 1, "coming home made " + back.getOrDefault(id, 0) + " of " + data.get(id).suitId() + ": " + where(data, cases, ids));
                }

                for (UUID id : ids) {
                    check(data.get(id).state() == ArmoryState.HALL, data.get(id).suitId() + " is " + data.get(id).state() + ": " + where(data, cases, ids));
                }

                check(data.depositOf(owner.getUUID()).isEmpty(), "went to the deposit: " + data.depositOf(owner.getUUID()).size());
                AssistantTests.end(helper, owner);
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 1600)
    public static void fromACarouselAndBackOnce(GameTestHelper helper) {
        BlockPos middle = helper.absolutePos(new BlockPos(2, 1, 2));
        // Inside the place of the test, so that the tests around never touch it.
        helper.runAfterDelay(20L, () -> {
            CarouselAssembly.build(helper.getLevel(), new CarouselShape(middle.offset(-2, 0, -2), 5, 5, 4, Direction.NORTH), null);
            CarouselBlockEntity carousel = CarouselAssembly.at(helper.getLevel(), middle);
            check(carousel != null && carousel.seats() >= CommonConfig.LEGION_MIN_FOR_HOUSE_PARTY.get(), "no carousel big enough");
            ServerPlayer owner = owner(helper);
            owner.setPos(carousel.feet(0, 1.0F).add(0.0, 0.0, -4.0));
            List<HallOfArmorBlockEntity> cases = new ArrayList<>();
            List<UUID> ids = new ArrayList<>();
            for (int i = 0; i < carousel.seats(); i++) {
                cases.add(carousel.seat(i));
            }

            for (int i = 0; i < CommonConfig.LEGION_MIN_FOR_HOUSE_PARTY.get(); i++) {
                ids.add(put(helper, owner, carousel.seat(i), "mark_" + (8 + i)));
            }

            party(helper, owner, cases, ids);
        });
    }

    /** As it was played: an own carousel filled by hand, a suit on, all from the chat. The suit on stays on. */
    @GameTest(template = "empty", timeoutTicks = 2400)
    public static void fromTheChatTheWornSuitStays(GameTestHelper helper) {
        ChatTests.Listener owner = ChatTests.listener(helper, "party_chat");
        BlockPos middle = helper.absolutePos(new BlockPos(2, 1, 2));
        // Inside the place of the test, so that the tests around never touch it.
        helper.runAfterDelay(20L, () -> {
            CarouselAssembly.build(helper.getLevel(), new CarouselShape(middle.offset(-2, 0, -2), 5, 5, 4, Direction.NORTH), owner.getUUID());
            CarouselBlockEntity carousel = CarouselAssembly.at(helper.getLevel(), middle);
            owner.setPos(carousel.feet(0, 1.0F).add(0.0, 0.0, -4.0));
            ArmorySavedData data = ArmorySavedData.get(helper.getLevel().getServer());
            List<HallOfArmorBlockEntity> cases = new ArrayList<>();
            for (int i = 0; i < carousel.seats(); i++) {
                cases.add(carousel.seat(i));
            }

            List<UUID> ids = new ArrayList<>();
            for (String suit : List.of("mark_19", "mark_24", "mark_35", "mark_36", "mark_39", "mark_41")) {
                NonNullList<ItemStack> items = TestSuits.items(TestSuits.suit(suit));
                UUID id = UUID.randomUUID();
                items.forEach(stack -> SuitIds.stamp(stack, id));
                data.create(id, owner.getUUID(), TestSuits.suit(suit));
                for (ItemStack stack : items) {
                    owner.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
                    carousel.use(owner, net.minecraft.world.InteractionHand.MAIN_HAND);
                }

                check(data.get(id).state() == ArmoryState.HALL, suit + " is not on the carousel: " + data.get(id).state());
                ids.add(id);
            }

            ArmoryRecord worn = data.create(UUID.randomUUID(), owner.getUUID(), TestSuits.suit("mark_47"));
            NonNullList<ItemStack> on = TestSuits.items(TestSuits.suit("mark_47"));
            for (EquipmentSlot slot : SuitRack.SLOTS) {
                ItemStack stack = on.get(SuitRack.index(slot));
                SuitIds.stamp(stack, worn.id());
                owner.setItemSlot(slot, stack);
            }

            worn.setWorn(owner.getUUID(), owner.level().dimension(), owner.blockPosition());
            // Taken from a case once: it has a place to go back to.
            BlockPos spare = helper.absolutePos(new BlockPos(2, 6, 2));
            helper.getLevel().setBlock(spare, com.starksolution.registry.ModBlocks.HALL_OF_ARMOR.get().defaultBlockState(), 3);
            data.hallOwner(net.minecraft.core.GlobalPos.of(owner.level().dimension(), spare), owner.getUUID(), false);
            worn.setHome(net.minecraft.core.GlobalPos.of(owner.level().dimension(), spare));
            ChatTests.write(owner, "jarvis house party");
            for (UUID id : ids) {
                check(data.get(id).state() == ArmoryState.SHELL, data.get(id).suitId() + " did not take off: " + data.get(id).state());
            }

            Map<UUID, Integer> out = copies(helper, owner, cases);
            for (UUID id : ids) {
                check(out.getOrDefault(id, 0) == 1, "taking off made " + out.getOrDefault(id, 0) + " of " + data.get(id).suitId());
            }

            helper.runAfterDelay(60L, () -> {
                ChatTests.write(owner, "jarvis send them all home");
                // Two places to go back to, the carousel and a case: the pilot picks the carousel.
                AssistantOrders.give(owner, Order.HOME, ids, null, net.minecraft.core.GlobalPos.of(owner.level().dimension(), carousel.seatBlocks().get(0)));
                check(worn.state() == ArmoryState.WORN && worn.id().equals(SuitIds.wornWhole(owner)), "the suit on went home too: " + worn.state());
                helper.succeedWhen(() -> {
                    Map<UUID, Integer> back = copies(helper, owner, cases);
                    for (UUID id : ids) {
                        check(back.getOrDefault(id, 0) == 1, "coming home made " + back.getOrDefault(id, 0) + " of " + data.get(id).suitId() + ": " + where(data, cases, ids));
                    }

                    for (UUID id : ids) {
                        check(data.get(id).state() == ArmoryState.HALL, data.get(id).suitId() + " is " + data.get(id).state() + ": " + where(data, cases, ids));
                    }

                    check(data.depositOf(owner.getUUID()).isEmpty(), "went to the deposit: " + data.depositOf(owner.getUUID()).size());
                    AssistantTests.end(helper, owner);
                });
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 1600)
    public static void fromCasesAndBackOnce(GameTestHelper helper) {
        ServerPlayer owner = owner(helper);
        owner.setPos(helper.absoluteVec(new Vec3(2.5, 1.0, 6.5)));
        List<HallOfArmorBlockEntity> cases = new ArrayList<>();
        List<UUID> ids = new ArrayList<>();
        for (int i = 0; i < CommonConfig.LEGION_MIN_FOR_HOUSE_PARTY.get(); i++) {
            ArmoryRecord record = AssistantTests.stored(helper, owner, "mark_" + (8 + i), new BlockPos(i % 3 * 2, 1, i / 3 * 2));
            ids.add(record.id());
            cases.add((HallOfArmorBlockEntity)helper.getLevel().getBlockEntity(record.pos()));
        }

        party(helper, owner, cases, ids);
    }

    /** Out of its case, in front of the owner. */
    private static SuitShellEntity out(GameTestHelper helper, ServerPlayer owner, ArmoryRecord record) {
        check(AssistantOrders.give(owner, Order.FOLLOW, List.of(record.id()), null) == 1, "it does not come out");
        SuitShellEntity shell = com.starksolution.protocol.Deploy.find(owner, record);
        check(shell != null && record.state() == ArmoryState.SHELL, "no suit out: " + record.state());
        return shell;
    }

    private static NonNullList<ItemStack> copyOf(ArmoryRecord record) {
        return record.copySnapshot();
    }

    /** While it was out, a copy of it turned up at home: the one out there is the old one and goes, there are never two. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void aCopyAtHomeLeavesOneSuit(GameTestHelper helper) {
        ServerPlayer owner = owner(helper);
        owner.setPos(helper.absoluteVec(new Vec3(2.5, 1.0, 4.5)));
        helper.runAfterDelay(20L, () -> {
            ArmoryRecord record = AssistantTests.stored(helper, owner, "mark_19", new BlockPos(0, 1, 0));
            HallOfArmorBlockEntity home = (HallOfArmorBlockEntity)helper.getLevel().getBlockEntity(record.pos());
            SuitShellEntity shell = out(helper, owner, record);
            NonNullList<ItemStack> copy = copyOf(record);
            for (EquipmentSlot slot : SuitRack.SLOTS) {
                home.rack().set(slot, copy.get(SuitRack.index(slot)));
            }

            ArmorySavedData data = ArmorySavedData.get(owner.server);
            helper.succeedWhen(() -> {
                check(!shell.isAlive(), "two of it: one at home, one out");
                check(copies(helper, owner, List.of(home)).getOrDefault(record.id(), 0) == 1 && data.depositOf(owner.getUUID()).isEmpty(), "not one");
                AssistantTests.end(helper, owner);
            });
        });
    }

    /** The same, with the record still on the one out there: coming home it takes the place of the copy, not a place in the deposit. */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void comingHomeOverItsCopy(GameTestHelper helper) {
        ServerPlayer owner = owner(helper);
        owner.setPos(helper.absoluteVec(new Vec3(2.5, 1.0, 4.5)));
        helper.runAfterDelay(20L, () -> {
            ArmoryRecord record = AssistantTests.stored(helper, owner, "mark_35", new BlockPos(0, 1, 0));
            ArmoryRecord other = AssistantTests.stored(helper, owner, "mark_36", new BlockPos(4, 1, 0));
            HallOfArmorBlockEntity home = (HallOfArmorBlockEntity)helper.getLevel().getBlockEntity(record.pos());
            HallOfArmorBlockEntity spare = (HallOfArmorBlockEntity)helper.getLevel().getBlockEntity(other.pos());
            SuitShellEntity shell = out(helper, owner, record);
            SuitShellEntity second = out(helper, owner, other);
            NonNullList<ItemStack> copy = copyOf(record);
            for (EquipmentSlot slot : SuitRack.SLOTS) {
                home.rack().set(slot, copy.get(SuitRack.index(slot)));
            }

            record.setShell(shell.getUUID(), helper.getLevel().dimension(), shell.blockPosition(), shell.items());
            ArmorySavedData data = ArmorySavedData.get(owner.server);
            check(AssistantOrders.give(owner, Order.HOME, List.of(record.id(), other.id()), null) == 2, "not obeyed");
            helper.succeedWhen(() -> {
                Map<UUID, Integer> found = copies(helper, owner, List.of(home, spare));
                check(found.getOrDefault(record.id(), 0) == 1 && found.getOrDefault(other.id(), 0) == 1, "not one each: " + where(data, List.of(home, spare), List.of(record.id(), other.id())));
                check(record.state() == ArmoryState.HALL && other.state() == ArmoryState.HALL && data.depositOf(owner.getUUID()).isEmpty(), "not home: " + where(data, List.of(home, spare), List.of(record.id(), other.id())));
                check(!second.isAlive(), "still out");
                AssistantTests.end(helper, owner);
            });
        });
    }

    /** One suit, one place in the deposit, however many times it is sent there. */
    @GameTest(template = "empty")
    public static void theDepositHoldsASuitOnce(GameTestHelper helper) {
        ServerPlayer owner = owner(helper);
        ArmorySavedData data = ArmorySavedData.get(owner.server);
        ArmoryRecord record = data.create(UUID.randomUUID(), owner.getUUID(), TestSuits.suit("mark_39"));
        NonNullList<ItemStack> items = TestSuits.items(TestSuits.suit("mark_39"));
        items.forEach(stack -> SuitIds.stamp(stack, record.id()));
        data.deposit(owner.getUUID(), record.id(), items);
        data.deposit(owner.getUUID(), record.id(), items);
        check(data.depositOf(owner.getUUID()).size() == 1, "twice in the deposit");
        AssistantTests.end(helper, owner);
        helper.succeed();
    }

    /** A world saved with two copies of a suit in the deposit opens with one: the less worn. */
    @GameTest(template = "empty")
    public static void twinsInASavedDepositBecomeOne(GameTestHelper helper) {
        UUID owner = UUID.randomUUID();
        UUID suit = UUID.randomUUID();
        NonNullList<ItemStack> worn = TestSuits.items(TestSuits.suit("mark_24"));
        NonNullList<ItemStack> whole = TestSuits.items(TestSuits.suit("mark_24"));
        worn.forEach(stack -> com.starksolution.suit.SuitIntegrity.set(stack, com.starksolution.suit.SuitIntegrity.max(stack) / 3));
        net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
        list.add(new com.starksolution.armory.SuitDeposit(UUID.randomUUID(), owner, suit, worn, 0L).save());
        list.add(new com.starksolution.armory.SuitDeposit(UUID.randomUUID(), owner, suit, whole, 0L).save());
        // Loose pieces of the same suit are not a copy of it.
        list.add(new com.starksolution.armory.SuitDeposit(UUID.randomUUID(), owner, suit, List.of(whole.get(0).copy(), ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY), 0L).save());
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        tag.put("Deposit", list);
        ArmorySavedData data = ArmorySavedData.load(tag);
        List<com.starksolution.armory.SuitDeposit> kept = data.depositOf(owner);
        check(kept.size() == 2, "kept " + kept.size());
        check(kept.stream().anyMatch(entry -> entry.pieces().stream().allMatch(stack -> com.starksolution.suit.SuitIntegrity.stored(stack) == com.starksolution.suit.SuitIntegrity.max(stack))), "the worn copy was kept");
        helper.succeed();
    }

    /** A suit that never had a case goes home to a free one, and the others in the same order go too. */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void withoutAHomeItFindsOne(GameTestHelper helper) {
        ServerPlayer owner = owner(helper);
        owner.setPos(helper.absoluteVec(new Vec3(2.5, 1.0, 4.5)));
        helper.runAfterDelay(20L, () -> {
            ArmoryRecord homeless = AssistantTests.stored(helper, owner, "mark_36", new BlockPos(0, 1, 0));
            ArmoryRecord other = AssistantTests.stored(helper, owner, "mark_41", new BlockPos(4, 1, 0));
            out(helper, owner, homeless);
            out(helper, owner, other);
            homeless.forgetHome();
            check(AssistantOrders.give(owner, Order.HOME, List.of(homeless.id(), other.id()), null) == 2, "not obeyed");
            helper.succeedWhen(() -> {
                check(homeless.state() == ArmoryState.HALL && other.state() == ArmoryState.HALL, "not home: " + homeless.state() + " " + other.state());
                AssistantTests.end(helper, owner);
            });
        });
    }

    /** Far from its case a suit sent home does not fly all the way: out of sight, and then it stands in its case. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void farFromHomeItGoesOutOfSight(GameTestHelper helper) {
        ServerPlayer owner = owner(helper);
        ArmoryRecord record = AssistantTests.stored(helper, owner, "mark_24", new BlockPos(0, 1, 0));
        HallOfArmorBlockEntity home = (HallOfArmorBlockEntity)helper.getLevel().getBlockEntity(record.pos());
        Vec3 far = TestSuits.remote(helper, 160);
        owner.setPos(far);
        // Its chunks load at the next tick.
        helper.runAfterDelay(20L, () -> {
            SuitShellEntity shell = out(helper, owner, record);
            check(shell.distanceToSqr(Vec3.atCenterOf(record.home().pos())) > 200.0 * 200.0, "it came out too near");
            check(AssistantOrders.give(owner, Order.HOME, List.of(record.id()), null) == 1, "not obeyed");
            helper.runAfterDelay(140L, () -> {
                check(!shell.isAlive() && record.state() == ArmoryState.HALL && record.id().equals(SuitIds.common(home.rack().stacks())), "still on its way: " + record.state());
                check(copies(helper, owner, List.of(home)).getOrDefault(record.id(), 0) == 1, "not one");
                AssistantTests.end(helper, owner);
                helper.succeed();
            });
        });
    }

    /** All of them home: the one on the pilot stays on. */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void allHomeLeavesTheOneOn(GameTestHelper helper) {
        ServerPlayer owner = owner(helper);
        owner.setPos(helper.absoluteVec(new Vec3(2.5, 1.0, 4.5)));
        helper.runAfterDelay(20L, () -> {
            ArmoryRecord other = AssistantTests.stored(helper, owner, "mark_19", new BlockPos(0, 1, 0));
            ArmoryRecord worn = AssistantTests.stored(helper, owner, "mark_47", new BlockPos(4, 1, 0));
            HallOfArmorBlockEntity seat = (HallOfArmorBlockEntity)helper.getLevel().getBlockEntity(worn.pos());
            NonNullList<ItemStack> on = copyOf(worn);
            seat.rack().takeAll();
            for (EquipmentSlot slot : SuitRack.SLOTS) {
                owner.setItemSlot(slot, on.get(SuitRack.index(slot)));
            }

            worn.setWorn(owner.getUUID(), owner.level().dimension(), owner.blockPosition());
            worn.setHome(net.minecraft.core.GlobalPos.of(owner.level().dimension(), seat.getBlockPos()));
            out(helper, owner, other);
            check(AssistantOrders.give(owner, Order.HOME, List.of(worn.id(), other.id()), null) >= 1, "not obeyed");
            check(worn.state() == ArmoryState.WORN && worn.id().equals(SuitIds.wornWhole(owner)), "the suit on went home too: " + worn.state());
            helper.succeedWhen(() -> {
                check(other.state() == ArmoryState.HALL, "the other did not go: " + other.state());
                check(worn.state() == ArmoryState.WORN, "the suit on went home too: " + worn.state());
                AssistantTests.end(helper, owner);
            });
        });
    }

    /** Other mods tell a flying suit from a monster by its owner: it says who it belongs to. */
    @GameTest(template = "empty")
    public static void aFlyingSuitSaysWhoOwnsIt(GameTestHelper helper) {
        java.util.UUID owner = java.util.UUID.randomUUID();
        net.minecraft.core.NonNullList<net.minecraft.world.item.ItemStack> pieces = net.minecraft.core.NonNullList.withSize(4, net.minecraft.world.item.ItemStack.EMPTY);
        com.starksolution.entity.SuitShellEntity shell = com.starksolution.entity.SuitShellEntity.create(
            helper.getLevel(), TestSuits.suit("mark_42"), pieces, helper.absoluteVec(new net.minecraft.world.phys.Vec3(2, 2, 2)), 0.0F, null, owner
        );
        Object any = shell;
        com.starksolution.gametest.TestSuits.check(any instanceof net.minecraft.world.entity.OwnableEntity ownable && owner.equals(ownable.getOwnerUUID()), "the flying suit does not say who owns it");
        helper.succeed();
    }
}
