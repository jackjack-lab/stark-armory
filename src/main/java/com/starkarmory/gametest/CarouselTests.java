package com.starkarmory.gametest;

import static com.starkarmory.gametest.TestSuits.check;

import com.starkarmory.armory.ArmoryRecord;
import com.starkarmory.armory.ArmorySavedData;
import com.starkarmory.armory.ArmoryState;
import com.starkarmory.armory.Homecoming;
import com.starkarmory.armory.SuitIds;
import com.starkarmory.block.CarouselBlock;
import com.starkarmory.block.SuitCase;
import com.starkarmory.block.entity.CarouselBlockEntity;
import com.starkarmory.energy.WirelessReceiver;
import com.starkarmory.item.SuitArmorItem;
import com.starkarmory.energy.SuitEnergy;
import com.starkarmory.network.CarouselPacket;
import com.starkarmory.registry.ModBlocks;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("starkarmory")
@PrefixGameTestTemplate(false)
public final class CarouselTests {
    private static final BlockPos MIDDLE = new BlockPos(2, 1, 2);

    private static CarouselBlockEntity carousel(GameTestHelper helper) {
        BlockPos middle = helper.absolutePos(MIDDLE);
        ModBlocks.CAROUSEL.get().build(helper.getLevel(), middle, Direction.NORTH);
        return (CarouselBlockEntity)helper.getLevel().getBlockEntity(middle);
    }

    private static void insert(CarouselBlockEntity carousel, ServerPlayer player, NonNullList<ItemStack> items) {
        for (ItemStack stack : items) {
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            carousel.use(player, InteractionHand.MAIN_HAND);
            check(player.getMainHandItem().isEmpty(), "a piece was refused");
        }
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void turnsByHandByWireAndByChoice(GameTestHelper helper) {
        CarouselBlockEntity carousel = carousel(helper);
        ServerPlayer player = TestSuits.player(helper);
        player.setPos(carousel.feet(0, 1.0F).add(0.0, 0.0, -2.0));
        String[] suits = {"mark_7", "mark_17", "mark_24", "mark_42", "mark_35", "mark_22"};
        for (String suit : suits) {
            insert(carousel, player, TestSuits.items(TestSuits.suit(suit)));
        }

        for (int i = 0; i < CarouselBlock.SEATS; i++) {
            check(carousel.seat(i).rack().isComplete() && carousel.seat(i).rack().suit() == TestSuits.suit(suits[i]), "seat " + i + " does not hold " + suits[i]);
        }

        player.setItemInHand(InteractionHand.MAIN_HAND, TestSuits.items(TestSuits.suit("mark_3")).get(0));
        carousel.use(player, InteractionHand.MAIN_HAND);
        check(!player.getMainHandItem().isEmpty(), "a seventh suit went in");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        carousel.use(player, InteractionHand.MAIN_HAND);
        carousel.use(player, InteractionHand.MAIN_HAND);
        check(carousel.position() == 1, "one click has to turn it by one, not " + carousel.position());
        helper.runAfterDelay(30L, () -> {
            check(!carousel.turning(), "still turning");
            Vec3 ahead = carousel.feet(1, 1.0F).subtract(Vec3.atBottomCenterOf(carousel.getBlockPos()));
            check(ahead.z < -0.9 && Math.abs(ahead.x) < 0.01, "the second suit is not in front: " + ahead);
            helper.setBlock(MIDDLE.offset(2, 0, 0), Blocks.REDSTONE_BLOCK);
            check(carousel.position() == 2, "a pulse did not turn it by one: " + carousel.position());
            helper.setBlock(MIDDLE.offset(2, 0, 1), Blocks.REDSTONE_BLOCK);
        });
        helper.runAfterDelay(60L, () -> {
            check(carousel.position() == 2, "it turned again on the same signal");
            var state = helper.getLevel().getBlockState(carousel.getBlockPos().offset(1, 1, 1));
            check(state.getAnalogOutputSignal(helper.getLevel(), carousel.getBlockPos().offset(1, 1, 1)) == 3, "wrong comparator signal");
            CarouselPacket.apply(player, new CarouselPacket(carousel.getBlockPos(), CarouselPacket.Action.FRONT, 0));
            check(carousel.position() == 0, "the chosen suit is not in front");
            player.setPos(player.position().add(30.0, 0.0, 0.0));
        });
        helper.runAfterDelay(110L, () -> {
            CarouselPacket.apply(player, new CarouselPacket(carousel.getBlockPos(), CarouselPacket.Action.FRONT, 3));
            check(carousel.position() == 0, "turned from thirty blocks away");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void eachSeatIsACase(GameTestHelper helper) {
        CarouselBlockEntity carousel = carousel(helper);
        ServerPlayer owner = TestSuits.player(helper);
        owner.setPos(carousel.feet(0, 1.0F).add(0.0, 0.0, -2.0));
        NonNullList<ItemStack> items = TestSuits.items(TestSuits.suit("mark_42"));
        UUID id = UUID.randomUUID();
        items.forEach(stack -> SuitIds.stamp(stack, id));
        ArmorySavedData data = ArmorySavedData.get(helper.getLevel().getServer());
        ArmoryRecord record = data.create(id, owner.getUUID(), TestSuits.suit("mark_42"));
        BlockPos fifth = CarouselBlock.seat(carousel.getBlockPos(), Direction.NORTH, 4);
        for (EquipmentSlot slot : com.starkarmory.block.entity.SuitRack.SLOTS) {
            carousel.seat(4).rack().set(slot, items.get(com.starkarmory.block.entity.SuitRack.index(slot)));
        }

        check(record.state() == ArmoryState.HALL && record.pos().equals(fifth), "the armory does not see the suit: " + record.state());
        check(record.home() != null && record.home().equals(GlobalPos.of(helper.getLevel().dimension(), fifth)), "the seat is not its home");
        check(SuitCase.feet(helper.getLevel(), fifth).distanceTo(carousel.feet(4, 1.0F)) < 0.01, "a called suit would leave from elsewhere");
        NonNullList<ItemStack> out = NonNullList.withSize(4, ItemStack.EMPTY);
        for (EquipmentSlot slot : com.starkarmory.block.entity.SuitRack.SLOTS) {
            out.set(com.starkarmory.block.entity.SuitRack.index(slot), carousel.seat(4).rack().get(slot));
        }

        ItemStack chest = out.get(1);
        SuitEnergy.extract(chest, Integer.MAX_VALUE, false);
        int before = SuitEnergy.get(chest);
        record.setInFlight(helper.getLevel().dimension(), fifth);
        carousel.seat(4).rack().takeAll();
        carousel.turn(2);
        check(Homecoming.suit(helper.getLevel().getServer(), record, out) && carousel.seat(4).rack().isComplete(), "it did not come back to its seat");
        ((WirelessReceiver)carousel.seat(4)).receiveWireless(50000);
        helper.runAfterDelay(20L, () -> {
            check(SuitEnergy.get(carousel.seat(4).rack().get(EquipmentSlot.CHEST)) > before, "a seat does not charge");
            helper.getLevel().destroyBlock(carousel.getBlockPos().offset(0, 1, 0), true);
            AABB area = new AABB(carousel.getBlockPos()).inflate(3.0);
            check(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area).size() == 5, "expected four pieces and one carousel");
            check(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area).stream().filter(e -> e.getItem().getItem() instanceof SuitArmorItem).count() == 4L, "pieces lost");
            helper.succeed();
        });
    }
}
