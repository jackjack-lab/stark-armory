package com.starksolution.gametest;

import java.util.List;
import com.starksolution.carousel.CarouselShape;
import com.starksolution.carousel.CarouselAssembly;
import net.minecraft.server.level.ServerLevel;
import static com.starksolution.gametest.TestSuits.check;

import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.armory.ArmoryState;
import com.starksolution.armory.Homecoming;
import com.starksolution.armory.SuitIds;
import com.starksolution.block.CarouselBlock;
import com.starksolution.block.SuitCase;
import com.starksolution.block.entity.CarouselBlockEntity;
import com.starksolution.energy.WirelessReceiver;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.energy.SuitEnergy;
import com.starksolution.network.CarouselPacket;
import com.starksolution.registry.ModBlocks;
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

@GameTestHolder("starkarmory_b")
@PrefixGameTestTemplate(false)
public final class CarouselTests {
    private static final BlockPos MIDDLE = new BlockPos(2, 1, 2);

    private static CarouselBlockEntity carousel(GameTestHelper helper) {
        BlockPos middle = helper.absolutePos(MIDDLE);
        CarouselAssembly.build(helper.getLevel(), new CarouselShape(middle.offset(-3, 0, -3), 7, 7, 4, Direction.NORTH), null);
        CarouselBlockEntity made = CarouselAssembly.at(helper.getLevel(), middle);
        check(made != null, "no carousel");
        return made;
    }

    private static void insert(CarouselBlockEntity carousel, ServerPlayer player, NonNullList<ItemStack> items) {
        for (ItemStack stack : items) {
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            carousel.use(player, InteractionHand.MAIN_HAND);
            check(player.getMainHandItem().isEmpty(), "a piece was refused");
        }
    }

    /** The body of a dead player is thrown away: a suit put on it would go with it. */
    @GameTest(template = "empty")
    public static void theDeadTakeNoSuit(GameTestHelper helper) {
        CarouselBlockEntity carousel = carousel(helper);
        ServerPlayer player = TestSuits.player(helper);
        player.setPos(carousel.feet(0, 1.0F).add(0.0, 0.0, -2.0));
        insert(carousel, player, TestSuits.items(TestSuits.suit("mark_3")));
        player.setHealth(0.0F);
        CarouselPacket.apply(player, new CarouselPacket(carousel.getBlockPos(), CarouselPacket.Action.WEAR, 0));
        check(carousel.seat(0).rack().isComplete(), "a dead player took the suit");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void turnsByHandByWireAndByChoice(GameTestHelper helper) {
        CarouselBlockEntity carousel = carousel(helper);
        ServerPlayer player = TestSuits.player(helper);
        player.setPos(carousel.feet(0, 1.0F).add(0.0, 0.0, -2.0));
        String[] suits = {"mark_7", "mark_17", "mark_24", "mark_42", "mark_35", "mark_22"};
        for (int i = 0; i < carousel.seats(); i++) {
            insert(carousel, player, TestSuits.items(TestSuits.suit(suits[i % suits.length])));
        }

        for (int i = 0; i < carousel.seats(); i++) {
            String suit = suits[i % suits.length];
            check(carousel.seat(i).rack().isComplete() && carousel.seat(i).rack().suit() == TestSuits.suit(suit), "seat " + i + " does not hold " + suit);
        }

        player.setItemInHand(InteractionHand.MAIN_HAND, TestSuits.items(TestSuits.suit("mark_3")).get(0));
        carousel.use(player, InteractionHand.MAIN_HAND);
        check(!player.getMainHandItem().isEmpty(), "one suit too many went in");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        carousel.use(player, InteractionHand.MAIN_HAND);
        carousel.use(player, InteractionHand.MAIN_HAND);
        check(carousel.position() == 1, "one click has to turn it by one, not " + carousel.position());
        helper.runAfterDelay(30L, () -> {
            check(!carousel.turning(), "still turning");
            Vec3 ahead = carousel.feet(1, 1.0F).subtract(Vec3.atBottomCenterOf(helper.absolutePos(MIDDLE)));
            check(ahead.z < -0.9 && Math.abs(ahead.x) < 0.01, "the second suit is not in front: " + ahead);
            helper.setBlock(MIDDLE.offset(4, 0, 0), Blocks.REDSTONE_BLOCK);
            check(carousel.position() == 2, "a pulse did not turn it by one: " + carousel.position());
            helper.setBlock(MIDDLE.offset(4, 0, 1), Blocks.REDSTONE_BLOCK);
        });
        helper.runAfterDelay(60L, () -> {
            check(carousel.position() == 2, "it turned again on the same signal");
            var state = helper.getLevel().getBlockState(helper.absolutePos(MIDDLE).offset(1, 1, 1));
            check(state.getAnalogOutputSignal(helper.getLevel(), helper.absolutePos(MIDDLE).offset(1, 1, 1)) == 3, "wrong comparator signal");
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
        BlockPos fifth = carousel.shape().seatPos(4);
        for (EquipmentSlot slot : com.starksolution.block.entity.SuitRack.SLOTS) {
            carousel.seat(4).rack().set(slot, items.get(com.starksolution.block.entity.SuitRack.index(slot)));
        }

        check(record.state() == ArmoryState.HALL && record.pos().equals(fifth), "the armory does not see the suit: " + record.state());
        check(record.home() != null && record.home().equals(GlobalPos.of(helper.getLevel().dimension(), fifth)), "the seat is not its home");
        check(SuitCase.feet(helper.getLevel(), fifth).distanceTo(carousel.feet(4, 1.0F)) < 0.01, "a called suit would leave from elsewhere");
        NonNullList<ItemStack> out = NonNullList.withSize(4, ItemStack.EMPTY);
        for (EquipmentSlot slot : com.starksolution.block.entity.SuitRack.SLOTS) {
            out.set(com.starksolution.block.entity.SuitRack.index(slot), carousel.seat(4).rack().get(slot));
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
            helper.getLevel().destroyBlock(carousel.shape().origin().above(), true);
            AABB area = new AABB(helper.absolutePos(MIDDLE)).inflate(6.0);
            check(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area).stream().noneMatch(e -> e.getItem().getItem() instanceof SuitArmorItem), "a registered suit on the ground");
            check(record.state() == ArmoryState.DEPOSIT && data.depositOf(owner.getUUID()).size() == 1, "not in the deposit: " + record.state());
            helper.succeed();
        });
    }

    /** A carousel from an older world, with a registered suit and an unregistered one: larger where it fits, else an item. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void oldCarouselGrowsOrGoesToTheDeposit(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer owner = TestSuits.player(helper);
        owner.setPos(helper.absoluteVec(new Vec3(2.5, 40.0, 2.5)));
        ArmorySavedData data = ArmorySavedData.get(level.getServer());
        BlockPos middle = helper.absolutePos(MIDDLE);
        for (boolean room : new boolean[]{true, false}) {
            ModBlocks.OLD_CAROUSEL.get().build(level, middle, Direction.EAST);
            NonNullList<ItemStack> items = TestSuits.items(TestSuits.suit("mark_42"));
            UUID id = UUID.randomUUID();
            items.forEach(stack -> SuitIds.stamp(stack, id));
            ArmoryRecord record = data.create(id, owner.getUUID(), TestSuits.suit("mark_42"));
            for (int seat : new int[]{2, 5}) {
                BlockPos at = com.starksolution.block.OldCarouselBlock.seat(middle, Direction.EAST, seat);
                data.hallOwner(GlobalPos.of(level.dimension(), at), owner.getUUID(), false);
                com.starksolution.block.entity.SuitRack rack = ((com.starksolution.block.entity.HallOfArmorBlockEntity)level.getBlockEntity(at)).rack();
                for (EquipmentSlot slot : com.starksolution.block.entity.SuitRack.SLOTS) {
                    rack.set(slot, (seat == 2 ? items : TestSuits.items(TestSuits.suit("mark_3"))).get(com.starksolution.block.entity.SuitRack.index(slot)));
                }
            }

            if (!room) {
                level.setBlockAndUpdate(middle.offset(3, 2, 0), Blocks.STONE.defaultBlockState());
            }

            check(com.starksolution.block.OldCarouselBlock.convert(level, middle), "not converted");
            java.util.List<ItemEntity> dropped = level.getEntitiesOfClass(ItemEntity.class, new AABB(middle).inflate(5.0));
            if (room) {
                CarouselBlockEntity large = CarouselAssembly.at(level, middle);
                check(large != null && large.shape().x() == 7 && dropped.isEmpty(), "no large carousel, or something fell out");
                check(large.seat(2).rack().isComplete() && large.seat(5).rack().isComplete(), "the suits are not on their seats");
                check(record.state() == ArmoryState.HALL && record.pos().equals(large.shape().seatPos(2)), "the armory does not know the new seat");
                large.seat(2).rack().takeAll();
                large.seat(5).rack().takeAll();
                List<BlockPos> cells = large.shape().cells().toList();
                cells.forEach(pos -> level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()));
                check(cells.stream().allMatch(level::isEmptyBlock), "parts left behind");
                level.getEntitiesOfClass(ItemEntity.class, new AABB(middle).inflate(6.0)).forEach(ItemEntity::discard);
            } else {
                check(dropped.size() == 1 && dropped.get(0).getItem().is(ModBlocks.CAROUSEL.get().asItem()), "expected only the item, found " + dropped.size());
                check(record.state() == ArmoryState.DEPOSIT && record.home() == null, "state " + record.state());
                check(data.depositOf(owner.getUUID()).stream().mapToInt(entry -> entry.pieces().size()).sum() == 8, "not both suits in the deposit");
                check(level.isEmptyBlock(middle) && level.isEmptyBlock(middle.offset(1, 1, 1)), "the old one still stands");
            }
        }

        owner.discard();
        helper.succeed();
    }
}
