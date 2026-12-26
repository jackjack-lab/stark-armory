package com.starksolution.gametest;

import static com.starksolution.gametest.TestSuits.check;

import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.armory.ArmoryState;
import com.starksolution.armory.LostPieces;
import com.starksolution.armory.SuitIds;
import com.starksolution.block.entity.HallOfArmorBlockEntity;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.registry.ModBlocks;
import com.starksolution.suit.SuitIntegrity;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Pieces left around come home by themselves, and never twice. */
@GameTestHolder("starkarmory_b")
@PrefixGameTestTemplate(false)
public final class RecoveryTests {
    private record Lost(ServerPlayer owner, ArmoryRecord record, NonNullList<ItemStack> items) {
    }

    private static Lost lost(GameTestHelper helper, String suit) {
        ServerPlayer owner = TestSuits.rider(helper);
        owner.setPos(helper.absoluteVec(new Vec3(2.5, 2.0, 2.5)));
        UUID id = UUID.randomUUID();
        NonNullList<ItemStack> items = TestSuits.items(TestSuits.suit(suit));
        items.forEach(stack -> SuitIds.stamp(stack, id));
        items.forEach(stack -> SuitIntegrity.set(stack, 150));
        return new Lost(owner, ArmorySavedData.get(owner.server).create(id, owner.getUUID(), TestSuits.suit(suit)), items);
    }

    private static ItemEntity drop(GameTestHelper helper, ItemStack stack, double x) {
        Vec3 at = helper.absoluteVec(new Vec3(x, 1.2, 1.5));
        ItemEntity item = new ItemEntity(helper.getLevel(), at.x, at.y, at.z, stack, 0.0, 0.0, 0.0);
        item.setNoGravity(true);
        item.setNeverPickUp();
        helper.getLevel().addFreshEntity(item);
        return item;
    }

    private static HallOfArmorBlockEntity hall(GameTestHelper helper, ServerPlayer owner) {
        BlockPos at = new BlockPos(3, 1, 3);
        helper.setBlock(at, ModBlocks.HALL_OF_ARMOR.get());
        ArmorySavedData.get(owner.server).hallOwner(GlobalPos.of(helper.getLevel().dimension(), helper.absolutePos(at)), owner.getUUID(), false);
        return (HallOfArmorBlockEntity)helper.getBlockEntity(at);
    }

    private static List<ItemStack> deposit(ServerPlayer owner) {
        List<ItemStack> all = new ArrayList<>();
        ArmorySavedData.get(owner.server).depositOf(owner.getUUID()).forEach(entry -> all.addAll(entry.pieces()));
        return all;
    }

    private static int ground(GameTestHelper helper, UUID suit) {
        AABB area = new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(24.0);
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, item -> suit.equals(SuitIds.get(item.getItem()))).size();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void scatteredSuitFliesHome(GameTestHelper helper) {
        Lost lost = lost(helper, "mark_4");
        HallOfArmorBlockEntity hall = hall(helper, lost.owner);
        for (int i = 0; i < 4; i++) {
            ItemEntity item = drop(helper, lost.items.get(i), 0.5 + i);
            check(!item.hurt(lost.owner.damageSources().lava(), 100.0F) && item.isAlive(), "a piece can be destroyed");
        }

        boolean[] open = new boolean[1];
        helper.onEachTick(() -> {
            check(!hall.rack().isComplete() || open[0], "through the glass");
            open[0] |= hall.doorOpen();
        });
        helper.runAfterDelay(60, () -> check(ground(helper, lost.record.id()) == 4, "left too early"));
        helper.runAfterDelay(125, () -> check(ground(helper, lost.record.id()) == 0 && hall.rack().isEmpty(), "not on their way"));
        helper.runAfterDelay(330, () -> {
            check(hall.rack().isComplete() && lost.record.id().equals(SuitIds.common(hall.rack().stacks())), "not in the case");
            check(lost.record.state() == ArmoryState.HALL && deposit(lost.owner).isEmpty(), "state " + lost.record.state());
            check(SuitIntegrity.get(hall.rack().get(EquipmentSlot.CHEST)) == 150, "damage lost");
            lost.owner.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void piecesJoinTheWearer(GameTestHelper helper) {
        Lost lost = lost(helper, "mark_4");
        for (int i = 0; i < 3; i++) {
            lost.owner.setItemSlot(SuitRack.SLOTS[i], lost.items.get(i));
        }

        drop(helper, lost.items.get(3), 0.5);
        helper.runAfterDelay(290, () -> {
            check(lost.record.id().equals(SuitIds.wornWhole(lost.owner)), "the boots did not join the suit");
            check(ground(helper, lost.record.id()) == 0 && deposit(lost.owner).isEmpty(), "the boots are in two places");
            lost.owner.discard();
            helper.succeed();
        });
    }

    /** The chunk is gone with two pieces, one was destroyed: the copies come home, what turns up later is deleted. */
    @GameTest(template = "empty", timeoutTicks = 300)
    public static void unloadedPiecesAreNotDoubled(GameTestHelper helper) {
        Lost lost = lost(helper, "mark_4");
        List<ItemStack> old = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            ItemEntity item = drop(helper, lost.items.get(i), 0.5 + i);
            old.add(item.getItem().copy());
            item.remove(i == 2 ? Entity.RemovalReason.KILLED : Entity.RemovalReason.UNLOADED_TO_CHUNK);
        }

        helper.runAfterDelay(130, () -> {
            List<ItemStack> home = deposit(lost.owner);
            check(home.size() == 4 && lost.record.state() == ArmoryState.DEPOSIT, home.size() + " pieces, state " + lost.record.state());
            check(SuitIntegrity.isDamaged(home.get(2)) && !SuitIntegrity.isDamaged(home.get(1)), "the destroyed piece is not to repair");
            drop(helper, old.get(0).copy(), 0.5);
            check(ground(helper, lost.record.id()) == 0, "the old piece is back on the ground");
            lost.owner.getInventory().setItem(3, old.get(1).copy());
            lost.owner.setItemSlot(EquipmentSlot.FEET, old.get(3).copy());
            LostPieces.scan(lost.owner);
            check(lost.owner.getInventory().isEmpty(), "the old pieces are still carried");
            helper.setBlock(new BlockPos(1, 1, 3), Blocks.CHEST);
            ChestBlockEntity chest = (ChestBlockEntity)helper.getBlockEntity(new BlockPos(1, 1, 3));
            chest.setItem(4, old.get(0).copy());
            MinecraftForge.EVENT_BUS.post(new PlayerContainerEvent.Open(lost.owner, ChestMenu.threeRows(1, lost.owner.getInventory(), chest)));
            check(chest.isEmpty(), "the old piece is still in the chest");
            lost.owner.discard();
            helper.succeed();
        });
    }

    /** Put away on purpose: it stays, the tablet says where, and calls it back once. A suit that cannot fly goes to the deposit. */
    @GameTest(template = "empty", timeoutTicks = 300)
    public static void storedPiecesWaitForTheTablet(GameTestHelper helper) {
        Lost lost = lost(helper, "mark_1");
        HallOfArmorBlockEntity hall = hall(helper, lost.owner);
        BlockPos at = new BlockPos(1, 1, 3);
        helper.setBlock(at, Blocks.CHEST);
        ChestBlockEntity chest = (ChestBlockEntity)helper.getBlockEntity(at);
        ServerPlayer other = TestSuits.rider(helper);
        chest.setItem(0, lost.items.get(0));
        chest.setItem(1, lost.items.get(1));
        MinecraftForge.EVENT_BUS.post(new PlayerContainerEvent.Close(lost.owner, ChestMenu.threeRows(1, lost.owner.getInventory(), chest)));
        other.getInventory().setItem(5, lost.items.get(2));
        LostPieces.scan(other);
        drop(helper, lost.items.get(3), 0.5);
        helper.runAfterDelay(130, () -> {
            check(deposit(lost.owner).size() == 1, "the boots on the ground are not in the deposit");
            check(chest.countItem(lost.items.get(0).getItem()) == 1 && !other.getInventory().getItem(5).isEmpty(), "stored pieces moved by themselves");
            var lines = LostPieces.lines(lost.owner);
            check(lines.size() == 2 && lines.get(0).pieces() == 2, lines.size() + " lines");
            check(lines.get(0).where().getString().contains(String.valueOf(helper.absolutePos(at).getX())), "place not shown");
            check(!LostPieces.recall(other, lines.get(0).id()), "somebody else called them");
            lines.forEach(line -> check(LostPieces.recall(lost.owner, line.id()), "not called back"));
            check(chest.isEmpty() && other.getInventory().isEmpty(), "still there");
            check(deposit(lost.owner).size() == 4 && lost.record.state() == ArmoryState.DEPOSIT && hall.rack().isEmpty(), "not whole in the deposit");
            check(LostPieces.lines(lost.owner).isEmpty(), "still listed");
            lost.owner.discard();
            other.discard();
            helper.succeed();
        });
    }
}
