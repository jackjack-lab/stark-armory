package com.starksolution.gametest;

import com.starksolution.network.CarouselPacket;
import static com.starksolution.gametest.TestSuits.check;

import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.armory.SuitIds;
import com.starksolution.armory.SuitPlace;
import com.starksolution.armory.SuitPlace.Kind;
import com.starksolution.block.entity.HallOfArmorBlockEntity;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.carousel.CarouselAssembly;
import com.starksolution.carousel.CarouselShape;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.registry.ModBlocks;
import java.util.Map;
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
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** How the glasses sort the suits, and which ones the player took off it. */
@GameTestHolder("starkarmory_b")
@PrefixGameTestTemplate(false)
public final class SuitPlaceTests {
    private static ArmoryRecord register(ServerLevel level, UUID owner, NonNullList<ItemStack> items, String suit) {
        UUID id = UUID.randomUUID();
        items.forEach(stack -> SuitIds.stamp(stack, id));
        return ArmorySavedData.get(level.getServer()).create(id, owner, TestSuits.suit(suit));
    }

    static UUID put(ServerLevel level, BlockPos seat, UUID owner, String suit) {
        NonNullList<ItemStack> items = TestSuits.items(TestSuits.suit(suit));
        ArmoryRecord record = register(level, owner, items, suit);
        HallOfArmorBlockEntity hall = (HallOfArmorBlockEntity)level.getBlockEntity(seat);
        hall.ensureValidated();
        for (EquipmentSlot slot : SuitRack.SLOTS) {
            hall.rack().set(slot, items.get(SuitRack.index(slot)));
        }

        return record.id();
    }

    static UUID inCase(ServerLevel level, BlockPos at, UUID owner, String suit) {
        level.setBlock(at, ModBlocks.HALL_OF_ARMOR.get().defaultBlockState(), 18);
        ArmorySavedData.get(level.getServer()).hallOwner(GlobalPos.of(level.dimension(), at), owner, false);
        return put(level, at, owner, suit);
    }

    private static UUID onCarousel(ServerLevel level, BlockPos origin, UUID owner, String suit) {
        CarouselShape shape = new CarouselShape(origin, 3, 3, 3, Direction.NORTH);
        CarouselAssembly.build(level, shape, owner);
        return put(level, shape.seatBlocks().get(0), owner, suit);
    }

    private static void is(Map<UUID, SuitPlace> places, UUID suit, Kind kind, int number) {
        check(new SuitPlace(kind, number).equals(places.get(suit)), "in " + places.get(suit) + " instead of " + kind + " " + number);
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void suitsAreSortedByWhereTheyStand(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ArmorySavedData data = ArmorySavedData.get(level.getServer());
        BlockPos origin = helper.absolutePos(new BlockPos(0, 160, 0));
        TestSuits.keepLoaded(helper, origin.getCenter());
        UUID owner = UUID.randomUUID();
        UUID first = onCarousel(level, origin, owner, "mark_7");
        UUID second = onCarousel(level, origin.offset(0, 8, 0), owner, "mark_17");
        UUID left = inCase(level, origin.offset(0, 16, 0), owner, "mark_3");
        UUID right = inCase(level, origin.offset(2, 16, 0), owner, "mark_4");
        UUID far = inCase(level, origin.offset(0, 30, 0), owner, "mark_6");
        UUID loose = register(level, owner, TestSuits.items(TestSuits.suit("mark_24")), "mark_24").id();
        NonNullList<ItemStack> kept = TestSuits.items(TestSuits.suit("mark_35"));
        ArmoryRecord stored = register(level, owner, kept, "mark_35");
        stored.setDeposit(kept);
        ArmoryRecord ready = register(level, owner, kept, "mark_42");
        ready.setPlatform(level.dimension(), origin.offset(0, 40, 0), kept);
        UUID stranger = onCarousel(level, origin.offset(0, 24, 0), UUID.randomUUID(), "mark_22");

        // A larger carousel in the place of the first one is still the first one.
        CarouselShape larger = new CarouselShape(origin, 3, 5, 3, Direction.NORTH);
        larger.base().filter(at -> level.isEmptyBlock(at)).forEach(at -> level.setBlockAndUpdate(at, ModBlocks.CAROUSEL_MODULE.get().defaultBlockState()));
        for (int y = 1; y < 3; y++) {
            level.setBlockAndUpdate(origin.offset(0, y, 4), ModBlocks.CAROUSEL_POST.get().defaultBlockState());
            level.setBlockAndUpdate(origin.offset(2, y, 4), ModBlocks.CAROUSEL_POST.get().defaultBlockState());
        }

        CarouselAssembly.assemble(level, origin, owner);
        check(CarouselAssembly.at(level, origin).shape().z() == 5, "it did not grow");
        for (ArmorySavedData each : new ArmorySavedData[]{data, ArmorySavedData.load(data.save(new CompoundTag()))}) {
            Map<UUID, SuitPlace> places = SuitPlace.of(each, owner);
            is(places, first, Kind.CAROUSEL, 1);
            is(places, second, Kind.CAROUSEL, 2);
            is(places, left, Kind.HALL, 1);
            is(places, right, Kind.HALL, 1);
            is(places, far, Kind.HALL, 2);
            is(places, loose, Kind.ELSEWHERE, 0);
            is(places, stored.id(), Kind.DEPOSIT, 0);
            is(places, ready.id(), Kind.PLATFORM, 0);
            check(!places.containsKey(stranger), "suits of somebody else");
        }

        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void aCarouselKeepsTheNameItWasGiven(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ArmorySavedData data = ArmorySavedData.get(level.getServer());
        ServerPlayer player = TestSuits.rider(helper);
        BlockPos origin = helper.absolutePos(new BlockPos(0, 220, 0));
        TestSuits.keepLoaded(helper, origin.getCenter());
        UUID suit = onCarousel(level, origin, player.getUUID(), "mark_7");
        UUID other = onCarousel(level, origin.offset(0, 8, 0), player.getUUID(), "mark_17");
        player.setPos(origin.getCenter().add(60.0, 0.0, 0.0));
        CarouselPacket.apply(player, new CarouselPacket(origin, CarouselPacket.Action.RENAME, 0, "Garage"));
        is(SuitPlace.of(data, player.getUUID()), suit, Kind.CAROUSEL, 1);
        player.setPos(origin.getCenter().add(-3.0, 0.0, 0.0));
        CarouselPacket.apply(player, new CarouselPacket(origin, CarouselPacket.Action.RENAME, 0, "  Garage di casa, quello vicino al mare "));
        SuitPlace garage = SuitPlace.of(data, player.getUUID()).get(suit);
        check(garage.given().equals("Garage di casa, quello v") && garage.name().getString().equals(garage.given()), "called " + garage);
        is(SuitPlace.of(data, player.getUUID()), other, Kind.CAROUSEL, 2);

        CarouselShape larger = new CarouselShape(origin, 3, 5, 3, Direction.NORTH);
        larger.base().filter(at -> level.isEmptyBlock(at)).forEach(at -> level.setBlockAndUpdate(at, ModBlocks.CAROUSEL_MODULE.get().defaultBlockState()));
        for (int y = 1; y < 3; y++) {
            level.setBlockAndUpdate(origin.offset(0, y, 4), ModBlocks.CAROUSEL_POST.get().defaultBlockState());
            level.setBlockAndUpdate(origin.offset(2, y, 4), ModBlocks.CAROUSEL_POST.get().defaultBlockState());
        }

        CarouselAssembly.assemble(level, origin, player.getUUID());
        check(CarouselAssembly.at(level, origin).shape().z() == 5, "it did not grow");
        check(garage.equals(SuitPlace.of(data, player.getUUID()).get(suit)), "forgotten when it grew");
        check(garage.equals(SuitPlace.of(ArmorySavedData.load(data.save(new CompoundTag())), player.getUUID()).get(suit)), "not saved with the world");
        net.minecraft.world.level.block.entity.BlockEntity core = level.getBlockEntity(origin);
        CompoundTag saved = core.saveWithoutMetadata();
        core.load(saved);
        check(garage.given().equals(CarouselAssembly.at(level, origin).name()), "not saved with the block");
        CarouselPacket.apply(player, new CarouselPacket(origin, CarouselPacket.Action.RENAME, 0, " "));
        is(SuitPlace.of(data, player.getUUID()), suit, Kind.CAROUSEL, 1);
        AssistantTests.end(helper, player);
    }

    @GameTest(template = "empty")
    public static void suitsTakenOffTheListStayOff(GameTestHelper helper) {
        ServerPlayer player = TestSuits.rider(helper);
        ServerLevel level = helper.getLevel();
        UUID mine = register(level, player.getUUID(), TestSuits.items(TestSuits.suit("mark_7")), "mark_7").id();
        UUID other = register(level, UUID.randomUUID(), TestSuits.items(TestSuits.suit("mark_7")), "mark_7").id();
        StarkPlayerData data = StarkPlayerData.get(player).orElseThrow();
        check(SuitPlace.hide(player, mine, true) && data.hiddenSuits().contains(mine), "still on the list");
        check(!SuitPlace.hide(player, other, true) && !data.hiddenSuits().contains(other), "a suit of somebody else");
        StarkPlayerData loaded = new StarkPlayerData();
        loaded.load(data.save());
        StarkPlayerData reborn = new StarkPlayerData();
        reborn.copyFrom(loaded, true);
        check(reborn.hiddenSuits().contains(mine), "forgotten");
        check(ArmorySavedData.get(player.server).get(mine) != null, "the suit itself is gone");
        check(SuitPlace.hide(player, mine, false) && !data.hiddenSuits().contains(mine), "does not come back");
        AssistantTests.end(helper, player);
    }
}
