package com.starksolution.gametest;

import static com.starksolution.gametest.TestSuits.check;

import com.starksolution.armory.ArmoryHalls;
import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.armory.ArmoryState;
import com.starksolution.armory.SuitDeposit;
import com.starksolution.armory.SuitIds;
import com.starksolution.block.entity.HallOfArmorBlockEntity;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.entity.SuitShellEntity;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.protocol.DepositTerminal;
import com.starksolution.registry.ModBlocks;
import com.starksolution.registry.ModItems;
import com.starksolution.suit.SuitDefinition;
import com.starksolution.suit.SuitIntegrity;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Dying in a suit: every piece is somewhere, and only once. */
@GameTestHolder("starkarmory_b")
@PrefixGameTestTemplate(false)
public final class DeathTests {
    private static final int WORN_OUT = 7;

    private static BlockPos spot(GameTestHelper helper, int index) {
        return helper.absolutePos(new BlockPos(1 + index * 2, 200, 1));
    }

    private static ServerPlayer pilot(GameTestHelper helper) {
        ServerPlayer player = TestSuits.rider(helper);
        player.setPos(Vec3.atCenterOf(spot(helper, 0)).add(0.0, 3.0, 0.0));
        return player;
    }

    private static HallOfArmorBlockEntity hall(ServerLevel level, BlockPos pos, ServerPlayer owner) {
        level.setBlock(pos, ModBlocks.HALL_OF_ARMOR.get().defaultBlockState(), 18);
        ArmorySavedData.get(level.getServer()).hallOwner(GlobalPos.of(level.dimension(), pos), owner.getUUID(), false);
        return (HallOfArmorBlockEntity)level.getBlockEntity(pos);
    }

    private static ArmoryRecord register(ServerPlayer owner, NonNullList<ItemStack> items, String suit) {
        UUID id = UUID.randomUUID();
        items.forEach(stack -> SuitIds.stamp(stack, id));
        items.forEach(stack -> SuitIntegrity.set(stack, WORN_OUT));
        ArmoryRecord record = ArmorySavedData.get(owner.server).create(id, owner.getUUID(), TestSuits.suit(suit));
        record.takeSnapshot(items);
        return record;
    }

    private static ArmoryRecord wear(ServerPlayer player, String suit, GlobalPos home) {
        NonNullList<ItemStack> items = TestSuits.items(TestSuits.suit(suit));
        ArmoryRecord record = register(player, items, suit);
        if (home != null) {
            record.setHall(home.dimension(), home.pos(), items);
        }

        record.setWorn(player.getUUID(), player.level().dimension(), player.blockPosition());
        for (EquipmentSlot slot : SuitRack.SLOTS) {
            player.setItemSlot(slot, items.get(SuitRack.index(slot)));
        }

        return record;
    }

    private static void die(ServerPlayer player, boolean keepInventory) {
        GameRules.BooleanValue rule = player.level().getGameRules().getRule(GameRules.RULE_KEEPINVENTORY);
        boolean before = rule.get();
        rule.set(keepInventory, player.server);
        player.setHealth(0.0F);
        player.die(player.damageSources().fellOutOfWorld());
        rule.set(before, player.server);
        for (EquipmentSlot slot : SuitRack.SLOTS) {
            check(!(player.getItemBySlot(slot).getItem() instanceof SuitArmorItem), "still wearing " + slot);
        }
    }

    /** Pieces of a suit that really exist: on the ground, in shells, in the given racks, on the player, in the deposit. */
    private static int count(ServerPlayer player, UUID id, HallOfArmorBlockEntity... halls) {
        int count = 0;
        for (ServerLevel level : player.server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof ItemEntity item && id.equals(SuitIds.get(item.getItem()))) {
                    count++;
                } else if (entity instanceof SuitShellEntity shell) {
                    count += in(shell.items(), id);
                }
            }
        }

        for (HallOfArmorBlockEntity hall : halls) {
            count += in(hall.rack().stacks(), id);
        }

        count += in(player.getInventory().items, id) + in(player.getInventory().armor, id);
        for (SuitDeposit entry : ArmorySavedData.get(player.server).depositOf(player.getUUID())) {
            count += in(entry.pieces(), id);
        }

        return count;
    }

    private static int in(List<ItemStack> stacks, UUID id) {
        return (int)stacks.stream().filter(stack -> id.equals(SuitIds.get(stack))).count();
    }

    private static void whole(HallOfArmorBlockEntity hall, ArmoryRecord record, String where) {
        check(record.id().equals(SuitIds.common(hall.rack().stacks())), "suit not in " + where + ", its state is " + record.state());
        check(record.state() == ArmoryState.HALL && record.at(hall.getLevel().dimension(), hall.getBlockPos()), "record does not say " + where);
        for (ItemStack stack : hall.rack().stacks()) {
            check(SuitIntegrity.get(stack) == WORN_OUT, "came home with integrity " + SuitIntegrity.get(stack));
        }
    }

    private static void done(GameTestHelper helper, ServerPlayer... players) {
        for (ServerPlayer player : players) {
            player.discard();
        }

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void deathSendsTheSuitToItsCase(GameTestHelper helper) {
        for (boolean keep : new boolean[]{false, true}) {
            ServerPlayer player = pilot(helper);
            HallOfArmorBlockEntity hall = hall(helper.getLevel(), spot(helper, keep ? 1 : 0), player);
            ArmoryRecord record = wear(player, "mark_3", GlobalPos.of(helper.getLevel().dimension(), hall.getBlockPos()));
            die(player, keep);
            whole(hall, record, "its case, keepInventory " + keep);
            check(count(player, record.id(), hall) == 4, "pieces: " + count(player, record.id(), hall));
            player.discard();
        }

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void deathFindsAnotherCaseThenTheDeposit(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = pilot(helper);
        ServerPlayer stranger = pilot(helper);
        HallOfArmorBlockEntity home = hall(level, spot(helper, 0), player);
        HallOfArmorBlockEntity other = hall(level, spot(helper, 1), player);
        HallOfArmorBlockEntity foreign = hall(level, spot(helper, 2), stranger);
        home.rack().set(EquipmentSlot.HEAD, TestSuits.items(TestSuits.suit("mark_7")).get(0));
        GlobalPos at = GlobalPos.of(level.dimension(), home.getBlockPos());
        ArmoryRecord first = wear(player, "mark_3", at);
        die(player, false);
        whole(other, first, "the other case");
        check(home.rack().stacks().stream().filter(stack -> !stack.isEmpty()).count() == 1, "the occupied case was touched");

        ArmoryRecord second = wear(player, "mark_4", at);
        die(player, false);
        check(second.state() == ArmoryState.DEPOSIT, "no case was free, but the state is " + second.state());
        check(foreign.rack().isEmpty(), "went into somebody else's case");
        check(count(player, second.id(), home, other, foreign) == 4, "pieces after deposit: " + count(player, second.id(), home, other, foreign));

        ArmorySavedData data = ArmorySavedData.get(player.server);
        SuitDeposit entry = data.depositOf(player.getUUID()).get(0);
        ArmorySavedData reloaded = ArmorySavedData.load(data.save(new CompoundTag()));
        check(in(reloaded.depositOf(player.getUUID()).get(0).pieces(), second.id()) == 4, "the deposit is not saved");
        check(reloaded.hallsOf(player.getUUID(), false).size() == 2, "the cases are not saved");
        check(!DepositTerminal.claim(player, entry.id(), false), "took a suit without a tablet");
        for (ServerPlayer each : new ServerPlayer[]{player, stranger}) {
            each.getInventory().add(new ItemStack(ModItems.ARMORY_TABLET.get()));
        }

        check(!DepositTerminal.claim(stranger, entry.id(), false), "a stranger took the suit");
        check(!DepositTerminal.claim(player, entry.id(), true), "sent to a case that does not exist");
        check(!DepositTerminal.claim(player, entry.id(), false), "taken at once, without the minutes it has to stay");
        data.depositReady(entry.id(), 0L);
        check(DepositTerminal.claim(player, entry.id(), false), "the owner could not take the suit");
        check(!DepositTerminal.claim(player, entry.id(), false), "took the same suit twice");
        check(in(player.getInventory().items, second.id()) == 4 && count(player, second.id(), home, other, foreign) == 4, "wrong pieces after taking");
        done(helper, player, stranger);
    }

    /** The case is in a chunk nobody loaded, here and in the Nether: the suit is there when the chunk comes. */
    @GameTest(template = "empty")
    public static void deathReachesUnloadedCases(GameTestHelper helper) {
        int index = 0;
        for (var dimension : List.of(Level.OVERWORLD, Level.NETHER)) {
            ServerLevel level = helper.getLevel().getServer().getLevel(dimension);
            if (level == null) {
                continue;
            }

            ServerPlayer player = pilot(helper);
            BlockPos far = new BlockPos(30000 + 64 * index++, 100, 30000);
            GlobalPos at = GlobalPos.of(dimension, far);
            check(!level.isLoaded(far), "the far chunk is loaded");
            ArmorySavedData.get(player.server).hallOwner(at, player.getUUID(), false);
            ArmoryRecord record = wear(player, "mark_7", at);
            ArmoryRecord late = wear(player, "mark_4", at);
            for (EquipmentSlot slot : SuitRack.SLOTS) {
                player.setItemSlot(slot, late.copySnapshot().get(SuitRack.index(slot)));
            }

            // Two suits with the same home: the second must not be booked into the same case.
            die(player, false);
            check(late.state() == ArmoryState.HALL && late.at(dimension, far), "not booked: " + late.state());
            check(count(player, late.id()) == 0, "pieces left behind: " + count(player, late.id()));
            for (EquipmentSlot slot : SuitRack.SLOTS) {
                player.setItemSlot(slot, record.copySnapshot().get(SuitRack.index(slot)));
            }

            die(player, false);
            check(record.state() == ArmoryState.DEPOSIT, "booked into a taken case: " + record.state());

            level.getChunk(far);
            HallOfArmorBlockEntity hall = hall(level, far, player);
            hall.ensureValidated();
            whole(hall, late, "the far case");
            check(count(player, late.id(), hall) == 4, "pieces in the far case: " + count(player, late.id(), hall));
            level.setBlock(far, Blocks.AIR.defaultBlockState(), 18);
            player.discard();
        }

        helper.succeed();
    }

    /** A booked case that is not there any more gives the suit back to the deposit. */
    @GameTest(template = "empty")
    public static void missingCaseGivesTheSuitBack(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = pilot(helper);
        BlockPos pos = spot(helper, 0);
        GlobalPos at = GlobalPos.of(level.dimension(), pos);
        NonNullList<ItemStack> items = TestSuits.items(TestSuits.suit("mark_3"));
        ArmoryRecord record = register(player, items, "mark_3");
        record.setHall(level.dimension(), pos, items);
        ArmoryHalls.checkMissing(level, at);
        check(record.state() == ArmoryState.DEPOSIT && count(player, record.id()) == 4, "state " + record.state() + ", pieces " + count(player, record.id()));
        done(helper, player);
    }

    @GameTest(template = "empty")
    public static void mixedPiecesAreNeitherLostNorDoubled(GameTestHelper helper) {
        ServerPlayer player = pilot(helper);
        HallOfArmorBlockEntity home = hall(helper.getLevel(), spot(helper, 0), player);
        ArmoryRecord record = wear(player, "mark_3", GlobalPos.of(helper.getLevel().dimension(), home.getBlockPos()));
        SuitDefinition stray = TestSuits.suit("mark_7");
        // The boots stayed in the case, the helmet belongs to a suit nobody registered.
        home.rack().set(EquipmentSlot.FEET, player.getItemBySlot(EquipmentSlot.FEET));
        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        ItemStack ownHelmet = player.getItemBySlot(EquipmentSlot.HEAD);
        player.getInventory().add(ownHelmet.copy());
        player.setItemSlot(EquipmentSlot.HEAD, TestSuits.items(stray).get(0));
        die(player, true);
        check(in(home.rack().stacks(), record.id()) == 3, "beside the boots: " + in(home.rack().stacks(), record.id()));
        check(count(player, record.id(), home) == 4, "pieces: " + count(player, record.id(), home));
        List<SuitDeposit> kept = ArmorySavedData.get(player.server).depositOf(player.getUUID());
        check(kept.size() == 1 && kept.get(0).suitId().equals("mark_7") && kept.get(0).pieces().size() == 1, "deposit: " + kept);

        // The same case after its chunk was saved and loaded: single pieces must survive.
        CompoundTag saved = home.saveWithoutMetadata();
        HallOfArmorBlockEntity again = new HallOfArmorBlockEntity(home.getBlockPos(), home.getBlockState());
        again.load(saved);
        helper.getLevel().setBlockEntity(again);
        again.ensureValidated();
        check(in(again.rack().stacks(), record.id()) == 3, "after reload: " + in(again.rack().stacks(), record.id()));
        done(helper, player);
    }

    /** The mech goes up into the sky even if there are cases; the big case of older worlds still feeds from any side, breaks as one and gives back what was in it. */
    @GameTest(template = "empty")
    public static void mechsLiveInTheSky(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = pilot(helper);
        HallOfArmorBlockEntity slim = hall(level, spot(helper, 0), player);
        BlockPos base = spot(helper, 0).above(20);
        ModBlocks.MECH_CASE.get().build(level, base, Direction.WEST);
        ArmorySavedData.get(player.server).hallOwner(GlobalPos.of(level.dimension(), base), player.getUUID(), true);
        HallOfArmorBlockEntity big = (HallOfArmorBlockEntity)level.getBlockEntity(base);
        int parts = 0;
        for (BlockPos pos : BlockPos.betweenClosed(base.offset(-1, 0, -1), base.offset(1, 2, 1))) {
            BlockState state = level.getBlockState(pos);
            check(state.is(ModBlocks.MECH_CASE.get()), "no part at " + pos.subtract(base));
            check(ModBlocks.MECH_CASE.get().basePos(helper.getLevel(), state, pos).equals(base), "part " + pos.subtract(base) + " points elsewhere");
            parts++;
        }

        check(parts == 27, "parts: " + parts);
        level.getBlockEntity(base.offset(1, 0, -1)).getCapability(ForgeCapabilities.ENERGY, Direction.EAST).ifPresent(energy -> energy.receiveEnergy(1000, false));
        check(big.energy().getEnergyStored() == 1000, "energy through a side: " + big.energy().getEnergyStored());

        NonNullList<ItemStack> items = TestSuits.items(TestSuits.suit("mark_44"));
        ArmoryRecord record = register(player, items, "mark_44");
        SuitShellEntity mech = SuitShellEntity.forSuit(level, TestSuits.suit("mark_44"), items, player.position(), 0.0F, record.id(), player.getUUID());
        record.setShell(mech.getUUID(), level.dimension(), mech.blockPosition(), items);
        level.addFreshEntity(mech);
        die(player, false);
        check(slim.rack().isEmpty(), "the mech is in the slim case");
        check(big.rack().isEmpty() && record.state() == ArmoryState.ORBIT, "not in the sky: " + record.state());
        for (EquipmentSlot slot : SuitRack.SLOTS) {
            big.rack().set(slot, record.copySnapshot().get(SuitRack.index(slot)));
        }

        record.setHall(level.dimension(), base, big.rack().stacks());

        level.destroyBlock(base.offset(-1, 2, 1), true);
        for (BlockPos pos : BlockPos.betweenClosed(base.offset(-1, 0, -1), base.offset(1, 2, 1))) {
            check(level.getBlockState(pos).isAir(), "left standing: " + pos.subtract(base));
        }

        int dropped = 0;
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof ItemEntity item && item.getItem().is(ModBlocks.MECH_CASE.get().asItem()) && item.blockPosition().closerThan(base, 6.0)) {
                dropped += item.getItem().getCount();
            }
        }

        check(dropped == 1, "cases dropped: " + dropped);
        check(count(player, record.id()) == 4, "pieces of the mech: " + count(player, record.id()));
        done(helper, player);
    }

    @GameTest(template = "empty")
    public static void deathCallsDeployedSuitsHome(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = pilot(helper);
        HallOfArmorBlockEntity nearCase = hall(level, spot(helper, 0), player);
        HallOfArmorBlockEntity farCase = hall(level, spot(helper, 1), player);
        NonNullList<ItemStack> items = TestSuits.items(TestSuits.suit("mark_7"));
        ArmoryRecord near = register(player, items, "mark_7");
        SuitShellEntity shell = SuitShellEntity.forSuit(level, TestSuits.suit("mark_7"), items, player.position(), 0.0F, near.id(), player.getUUID());
        near.setShell(shell.getUUID(), level.dimension(), shell.blockPosition(), items);
        level.addFreshEntity(shell);
        // This one stands in a chunk that is not loaded: only its record is here.
        NonNullList<ItemStack> away = TestSuits.items(TestSuits.suit("mark_4"));
        ArmoryRecord far = register(player, away, "mark_4");
        SuitShellEntity late = SuitShellEntity.forSuit(level, TestSuits.suit("mark_4"), away, player.position(), 0.0F, far.id(), player.getUUID());
        far.setShell(late.getUUID(), level.dimension(), late.blockPosition(), away);
        die(player, false);
        check(shell.isRemoved(), "the deployed suit is still standing");
        whole(nearCase, near, "the first case");
        whole(farCase, far, "the second case");
        level.addFreshEntity(late);
        helper.runAfterDelay(5, () -> {
            check(late.isRemoved(), "the suit left behind did not remove itself");
            check(count(player, near.id(), nearCase, farCase) == 4 && count(player, far.id(), nearCase, farCase) == 4, "wrong number of pieces");
            done(helper, player);
        });
    }
}
