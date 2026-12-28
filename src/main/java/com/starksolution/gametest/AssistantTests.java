package com.starksolution.gametest;

import static com.starksolution.gametest.TestSuits.check;

import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.armory.ArmoryState;
import com.starksolution.armory.SuitDeposit;
import com.starksolution.armory.SuitIds;
import com.starksolution.block.HoloTableBlock;
import com.starksolution.block.entity.HallOfArmorBlockEntity;
import com.starksolution.block.entity.HoloTableBlockEntity;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.entity.ShellMode;
import com.starksolution.entity.SuitShellEntity;
import com.starksolution.protocol.Deploy;
import com.starksolution.recall.Lending;
import com.starksolution.recall.SuitOffers;
import com.starksolution.registry.ModBlocks;
import com.starksolution.registry.ModItems;
import com.starksolution.assistant.Assistant;
import com.starksolution.assistant.AssistantOrders;
import com.starksolution.assistant.AssistantOrders.Order;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("starkarmory_b")
@PrefixGameTestTemplate(false)
public final class AssistantTests {
    private static ServerPlayer owner(GameTestHelper helper) {
        ServerPlayer player = TestSuits.rider(helper);
        player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 1.0, 2.5)));
        player.getInventory().add(new ItemStack(ModItems.ARMORY_TABLET.get()));
        return player;
    }

    /** A registered suit in a case of its own. */
    static ArmoryRecord stored(GameTestHelper helper, ServerPlayer owner, String suit, BlockPos spot) {
        BlockPos pos = helper.absolutePos(spot);
        helper.getLevel().setBlock(pos, ModBlocks.HALL_OF_ARMOR.get().defaultBlockState(), 3);
        // Both halves, as a player places it: a lone lower half breaks when anything is set in the air above it.
        ModBlocks.HALL_OF_ARMOR.get().setPlacedBy(helper.getLevel(), pos, helper.getLevel().getBlockState(pos), null, ItemStack.EMPTY);
        HallOfArmorBlockEntity hall = (HallOfArmorBlockEntity)helper.getLevel().getBlockEntity(pos);
        ArmorySavedData data = ArmorySavedData.get(owner.server);
        data.hallOwner(GlobalPos.of(helper.getLevel().dimension(), pos), owner.getUUID(), false);
        NonNullList<ItemStack> items = TestSuits.items(TestSuits.suit(suit));
        ArmoryRecord record = data.create(UUID.randomUUID(), owner.getUUID(), TestSuits.suit(suit));
        for (EquipmentSlot slot : SuitRack.SLOTS) {
            ItemStack stack = items.get(SuitRack.index(slot));
            SuitIds.stamp(stack, record.id());
            hall.rack().set(slot, stack);
        }

        record.setHall(helper.getLevel().dimension(), pos, hall.rack().stacks());
        return record;
    }

    private static int carried(ServerPlayer player, UUID id) {
        int count = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            count += id.equals(SuitIds.get(player.getInventory().getItem(i))) ? 1 : 0;
        }

        return count;
    }

    private static int inCase(ServerPlayer player, ArmoryRecord record) {
        return record.state() == ArmoryState.HALL && player.level().getBlockEntity(record.pos()) instanceof HallOfArmorBlockEntity hall
            ? (int)hall.rack().stacks().stream().filter(stack -> record.id().equals(SuitIds.get(stack))).count()
            : 0;
    }

    static void end(GameTestHelper helper, ServerPlayer... players) {
        for (ServerPlayer player : players) {
            for (ArmoryRecord record : ArmorySavedData.get(player.server).owned(player.getUUID())) {
                SuitShellEntity shell = Deploy.find(player, record);
                if (shell != null) {
                    shell.takeItems();
                    shell.discard();
                }
            }

            player.discard();
        }

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ordersNeedTheOwnerAndADevice(GameTestHelper helper) {
        ServerPlayer owner = owner(helper);
        ServerPlayer stranger = owner(helper);
        ArmoryRecord first = stored(helper, owner, "mark_7", new BlockPos(0, 1, 0));
        ArmoryRecord second = stored(helper, owner, "mark_42", new BlockPos(4, 1, 0));
        ArmoryRecord crude = stored(helper, owner, "mark_1", new BlockPos(0, 1, 4));
        List<UUID> all = List.of(first.id(), second.id(), crude.id());
        for (Order order : Order.values()) {
            check(AssistantOrders.give(stranger, order, all, owner.getUUID()) == 0, "a stranger gave the order " + order);
        }

        check(first.state() == ArmoryState.HALL && second.state() == ArmoryState.HALL, "a stranger moved a suit");
        ItemStack tablet = owner.getInventory().removeItem(owner.getInventory().findSlotMatchingItem(new ItemStack(ModItems.ARMORY_TABLET.get())), 1);
        check(AssistantOrders.give(owner, Order.FOLLOW, all, null) == 0, "followed without a tablet");
        owner.getInventory().add(tablet);

        // The first suit cannot move on its own; the others can, and the same one named twice counts once.
        check(AssistantOrders.give(owner, Order.FOLLOW, List.of(first.id(), second.id(), crude.id(), first.id()), null) == 2, "wrong number of followers");
        check(crude.state() == ArmoryState.HALL, "the crude suit left");
        SuitShellEntity shell = Deploy.find(owner, first);
        check(shell != null && shell.mode() == ShellMode.LEGION, "does not follow");
        check(Deploy.find(owner, second).formationSlot() != shell.formationSlot(), "two suits in one place");
        check(AssistantOrders.give(owner, Order.DEFEND, List.of(first.id()), null) == 1 && shell.mode() == ShellMode.SENTRY, "does not defend");
        check(AssistantOrders.give(owner, Order.HOME, all, null) == 2 && shell.mode() == ShellMode.RETURNING, "does not go home");
        helper.succeedWhen(() -> {
            check(inCase(owner, first) == 4 && inCase(owner, second) == 4, "not home yet: " + first.state() + " " + second.state());
            end(helper, owner, stranger);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void callWithoutImplantsLandsAndOpens(GameTestHelper helper) {
        ServerPlayer owner = owner(helper);
        ArmoryRecord record = stored(helper, owner, "mark_1", new BlockPos(0, 1, 0));
        check(AssistantOrders.give(owner, Order.CALL, List.of(record.id()), null) == 1, "not called");
        helper.succeedWhen(() -> {
            SuitShellEntity shell = Deploy.find(owner, record);
            check(shell != null && shell.mode() == ShellMode.OPEN, "not open yet");
            end(helper, owner);
        });
    }

    /** Nothing leaves before the yes; the friend wears it, cannot keep it, and the owner has it back at any time. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void aFriendBorrowsButCannotKeep(GameTestHelper helper) {
        ServerPlayer owner = owner(helper);
        ServerPlayer friend = TestSuits.rider(helper);
        friend.setPos(owner.position().add(1.0, 0.0, 1.0));
        ArmoryRecord record = stored(helper, owner, "mark_7", new BlockPos(0, 1, 0));
        List<UUID> suit = List.of(record.id());
        check(!SuitOffers.answer(friend, SuitOffers.Answer.WEAR), "accepted nothing");
        check(AssistantOrders.give(owner, Order.SEND, suit, owner.getUUID()) == 0, "sent to its owner");
        check(AssistantOrders.give(owner, Order.SEND, suit, friend.getUUID()) == 1, "not offered");
        check(record.state() == ArmoryState.HALL, "left before the answer");
        check(SuitOffers.answer(friend, SuitOffers.Answer.DECLINE) && record.state() == ArmoryState.HALL, "left after a no");
        check(!SuitOffers.answer(friend, SuitOffers.Answer.WEAR), "a refused offer is still open");

        check(AssistantOrders.give(owner, Order.SEND, suit, friend.getUUID()) == 1, "not offered again");
        check(SuitOffers.answer(friend, SuitOffers.Answer.DEFEND), "not accepted");
        SuitShellEntity shell = Deploy.find(owner, record);
        check(shell != null && shell.mode() == ShellMode.LEGION && friend.getUUID().equals(shell.leaderId()), "does not follow the friend");
        check(shell.ownerNearby(helper.getLevel()) == friend, "looks after the wrong player");
        check(com.starksolution.ability.Allegiance.allies(shell, owner) && com.starksolution.ability.Allegiance.allies(shell, friend), "one of the two is an enemy");
        ArmoryRecord loaded = ArmoryRecord.load(record.save());
        check(friend.getUUID().equals(loaded.lentTo()), "the loan is not saved");

        shell.enter(friend);
        check(record.state() == ArmoryState.WORN && carried(friend, record.id()) == 4, "the friend is not inside");
        check(AssistantOrders.give(owner, Order.DESTRUCT, suit, null) == 0 && record.state() == ArmoryState.WORN, "blown up with somebody inside");
        // Back from the friend's body.
        check(AssistantOrders.give(owner, Order.HOME, suit, null) == 1, "the owner cannot have it back");
        check(carried(friend, record.id()) == 0 && record.lentTo() == null, "the friend still has it");
        shell = Deploy.find(owner, record);
        check(shell != null && shell.mode() == ShellMode.RETURNING, "not on its way home");
        shell.discard();
        com.starksolution.armory.Homecoming.suit(owner.server, record, record.copySnapshot());

        // Once more: a piece taken off sends the whole suit home.
        check(AssistantOrders.give(owner, Order.SEND, suit, friend.getUUID()) == 1 && SuitOffers.answer(friend, SuitOffers.Answer.DEFEND), "third offer");
        Deploy.find(owner, record).enter(friend);
        friend.getInventory().setItem(5, friend.getItemBySlot(EquipmentSlot.HEAD));
        friend.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        friend.tickCount = 5 * (friend.tickCount / 5 + 1);
        Lending.tick(friend);
        check(carried(friend, record.id()) == 0 && inCase(owner, record) == 4, "kept a borrowed piece: " + carried(friend, record.id()) + " " + record.state());

        // And whoever leaves the game leaves it behind.
        check(AssistantOrders.give(owner, Order.SEND, suit, friend.getUUID()) == 1 && SuitOffers.answer(friend, SuitOffers.Answer.DEFEND), "fourth offer");
        Deploy.find(owner, record).enter(friend);
        Lending.onLogout(new net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent(friend));
        check(carried(friend, record.id()) == 0 && inCase(owner, record) == 4, "logged out with it");
        end(helper, owner, friend);
    }

    /** Held for two seconds, no block touched, only enemies hurt, the suit gone from the list of the living. */
    @GameTest(template = "empty", batch = "destruct", timeoutTicks = 300)
    public static void selfDestructSparesBlocksAndFriends(GameTestHelper helper) {
        ServerPlayer owner = owner(helper);
        ArmoryRecord record = stored(helper, owner, "mark_7", new BlockPos(2, 1, 0));
        List<UUID> suit = List.of(record.id());
        check(AssistantOrders.give(owner, Order.DESTRUCT, suit, null) == 0, "went off without being held");
        AssistantOrders.give(owner, Order.ARM, suit, null);
        check(AssistantOrders.give(owner, Order.DESTRUCT, suit, null) == 0 && record.state() == ArmoryState.HALL, "went off at once");
        BlockPos glass = helper.absolutePos(new BlockPos(3, 1, 0));
        helper.getLevel().setBlock(glass, Blocks.GLASS.defaultBlockState(), 3);
        Husk enemy = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 2));
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(1, 1, 2));
        String[] hurt = new String[1];
        long since = helper.getTick();
        helper.onEachTick(() -> {
            if (hurt[0] == null && cow.getHealth() < cow.getMaxHealth()) {
                var by = cow.getLastDamageSource();
                hurt[0] = (by == null ? null : by.getMsgId() + " by " + by.getDirectEntity() + " / " + by.getEntity()) + " in tick " + (helper.getTick() - since) + " at " + helper.relativeVec(cow.position()) + ", case front " + helper.getLevel().getBlockState(helper.absolutePos(new BlockPos(2, 1, 0)));
            }
        });
        List<UUID> armed = new ArrayList<>(suit);
        AssistantOrders.give(owner, Order.ARM, armed, null);
        helper.runAfterDelay(41L, () -> {
            check(AssistantOrders.give(owner, Order.DESTRUCT, armed, null) == 1, "held for two seconds and nothing happened");
            check(record.state() == ArmoryState.DESTROYED, "state " + record.state());
        });
        helper.runAfterDelay(120L, () -> {
            check(helper.getLevel().getEntitiesOfClass(SuitShellEntity.class, new net.minecraft.world.phys.AABB(glass).inflate(4.0)).isEmpty(), "still standing");
            check(helper.getLevel().getBlockState(glass).is(Blocks.GLASS), "the glass broke");
            check(helper.getLevel().getBlockState(record.pos()).is(ModBlocks.HALL_OF_ARMOR.get()), "the case broke");
            check(!enemy.isAlive() || enemy.getHealth() < enemy.getMaxHealth(), "the enemy is unhurt");
            check(cow.getHealth() == cow.getMaxHealth(), "the cow is hurt: " + hurt[0]);
            check(AssistantOrders.give(owner, Order.CALL, suit, null) == 0, "called a destroyed suit");
            end(helper, owner);
        });
    }

    @GameTest(template = "empty")
    public static void theNameIsCleanAndKept(GameTestHelper helper) {
        ServerPlayer player = owner(helper);
        check(Assistant.name(player).equals("JARVIS"), "wrong first name");
        Assistant.rename(player, "  \u00a7cGiorgio\n  il   calmo e saggio ");
        String name = Assistant.name(player);
        check(name.length() <= Assistant.NAME_LENGTH && name.contains("Giorgio il") && !name.contains("\u00a7") && !name.contains("\n"), "not clean: " + name);
        StarkPlayerData data = StarkPlayerData.get(player).orElseThrow();
        StarkPlayerData copy = new StarkPlayerData();
        copy.load(data.save());
        check(copy.assistant().equals(name), "not saved: " + copy.assistant());
        copy.load(new CompoundTag());
        check(copy.assistant().equals("JARVIS"), "old worlds have no name: " + copy.assistant());
        CompoundTag old = new CompoundTag();
        old.putString("Assistant", "VESPER");
        copy.load(old);
        check(copy.assistant().equals("JARVIS"), "the old default is still there: " + copy.assistant());
        old.putString("Assistant", "Friday");
        copy.load(old);
        check(copy.assistant().equals("Friday"), "a chosen name was lost: " + copy.assistant());
        Assistant.rename(player, "   ");
        check(Assistant.name(player).equals("JARVIS"), "an empty name was accepted");
        end(helper, player);
    }

    /** Whoever never chose follows the server; whoever chose keeps the choice. */
    // Alone: the file with the settings is read again a moment after it is written, and the chat tests need the usual name.
    @GameTest(template = "empty", batch = "settings", timeoutTicks = 200)
    public static void theFirstNameComesFromTheServer(GameTestHelper helper) {
        ServerPlayer plain = owner(helper);
        ServerPlayer picky = owner(helper);
        Assistant.rename(picky, "Giorgio");
        StarkPlayerData old = new StarkPlayerData();
        CompoundTag tag = new CompoundTag();
        tag.putString("Assistant", "JARVIS");
        tag.putBoolean("AssistantChosen", true);
        old.load(tag);
        com.starksolution.config.CommonConfig.ASSISTANT_NAME.set("Ada");
        String[] names = new String[3];
        // Two seconds each: written twice in the same moment, the file can stay with the first name.
        helper.runAfterDelay(40, () -> {
            names[0] = Assistant.name(plain);
            names[1] = Assistant.name(picky);
            names[2] = old.assistant();
            com.starksolution.config.CommonConfig.ASSISTANT_NAME.set("");
        });
        helper.runAfterDelay(80, () -> {
            check(names[0].equals("Ada") && names[1].equals("Giorgio") && names[2].equals("Ada"), String.join(" ", names));
            check(Assistant.name(plain).equals("JARVIS"), "not back: " + Assistant.name(plain));
            end(helper, plain, picky);
        });
    }

    /** The name is written once, in the language files: everywhere else there is a place for it. */
    @GameTest(template = "empty")
    public static void noTextSpellsTheName(GameTestHelper helper) {
        for (String file : List.of("lang/it_it", "lang/en_us", "guide/it_it", "guide/en_us")) {
            try (var in = AssistantTests.class.getResourceAsStream("/assets/starkarmory/" + file + ".json")) {
                for (String line : new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).split("\n")) {
                    String text = line.replaceAll("starkarmory:jarvis_core|^\\s*\"[^\"]*\": ?|entry:[a-z_/]*|\"id\": \"[a-z_]*\"", "");
                    check(!text.toLowerCase(java.util.Locale.ROOT).matches(".*(jarvis|vesper).*") || line.contains("assistant.starkarmory.default_name") || line.contains("\"id\": \"vesper\""), file + ": " + line.strip());
                }
            } catch (java.io.IOException problem) {
                throw new net.minecraft.gametest.framework.GameTestAssertException(problem.toString());
            }
        }

        helper.succeed();
    }

    /** Whole or not at all; it hears the reactors and gives orders without a tablet. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void theTableStandsWholeAndListens(GameTestHelper helper) {
        BlockPos main = helper.absolutePos(new BlockPos(1, 1, 2));
        ModBlocks.HOLO_TABLE.get().build(helper.getLevel(), main, Direction.NORTH);
        HoloTableBlockEntity table = (HoloTableBlockEntity)helper.getLevel().getBlockEntity(main);
        table.show(HoloTableBlockEntity.PAGES + 1);
        check(table.page() == HoloTableBlockEntity.MAP, "page " + table.page());
        helper.setBlock(new BlockPos(4, 1, 4), com.starksolution.registry.ModBlocks.ARC_REACTOR.get());
        ServerPlayer player = TestSuits.rider(helper);
        player.setPos(table.center().add(0.0, 1.0, 0.0));
        check(Assistant.linked(player), "the table is not a device");
        helper.succeedWhen(() -> {
            check(table.reactors().size() == 1 && table.reactors().get(0).capacity() > 0 && table.reactors().get(0).output() > 0, "reactors heard: " + table.reactors());
            helper.getLevel().destroyBlock(HoloTableBlock.part(main, Direction.NORTH, 3), false);
            for (int i = 0; i < 4; i++) {
                check(helper.getLevel().getBlockState(HoloTableBlock.part(main, Direction.NORTH, i)).isAir(), "part " + i + " still stands");
            }

            check(!Assistant.linked(player), "linked to nothing");
            end(helper, player);
        });
    }
}
