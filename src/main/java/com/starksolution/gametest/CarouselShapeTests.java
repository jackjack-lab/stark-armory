package com.starksolution.gametest;

import static com.starksolution.gametest.TestSuits.check;

import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.armory.ArmoryState;
import com.starksolution.block.CarouselBlock;
import com.starksolution.block.entity.CarouselBlockEntity;
import com.starksolution.block.entity.HallOfArmorBlockEntity;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.carousel.CarouselAssembly;
import com.starksolution.carousel.CarouselPlan;
import com.starksolution.carousel.CarouselShape;
import com.starksolution.registry.ModBlocks;
import com.starksolution.armory.SuitIds;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Carousels of every size: where the suits stand, what happens when the frame grows or shrinks, and the old 7x7 ones. */
@GameTestHolder("starkarmory")
@PrefixGameTestTemplate(false)
public final class CarouselShapeTests {
    private static final String[] SUITS = {"mark_7", "mark_17", "mark_24", "mark_42", "mark_35", "mark_22"};

    /** Each test high above the others: the shapes are wider than the ground of a test. */
    private static BlockPos origin(GameTestHelper helper, int height) {
        BlockPos origin = helper.absolutePos(new BlockPos(0, height, 0));
        TestSuits.keepLoaded(helper, origin.getCenter());
        return origin;
    }

    private static void base(ServerLevel level, BlockPos origin, int x, int z) {
        for (int i = 0; i < x * z; i++) {
            if (level.isEmptyBlock(origin.offset(i % x, 0, i / x))) {
                level.setBlockAndUpdate(origin.offset(i % x, 0, i / x), ModBlocks.CAROUSEL_MODULE.get().defaultBlockState());
            }
        }
    }

    private static void posts(ServerLevel level, BlockPos origin, int x, int z, int height) {
        for (int y = 1; y < height; y++) {
            for (int corner = 0; corner < 4; corner++) {
                BlockPos at = origin.offset((corner & 1) * (x - 1), y, (corner >> 1) * (z - 1));
                if (level.isEmptyBlock(at)) {
                    level.setBlockAndUpdate(at, ModBlocks.CAROUSEL_POST.get().defaultBlockState());
                }
            }
        }
    }

    private static CarouselBlockEntity frame(ServerLevel level, BlockPos origin, int x, int z, int height, UUID owner) {
        base(level, origin, x, z);
        posts(level, origin, x, z, height);
        CarouselAssembly.assemble(level, origin, owner);
        return CarouselAssembly.at(level, origin);
    }

    private static ArmoryRecord fill(ServerLevel level, HallOfArmorBlockEntity seat, UUID owner, String name) {
        NonNullList<ItemStack> items = TestSuits.items(TestSuits.suit(name));
        UUID id = UUID.randomUUID();
        items.forEach(stack -> SuitIds.stamp(stack, id));
        ArmoryRecord record = ArmorySavedData.get(level.getServer()).create(id, owner, TestSuits.suit(name));
        seat.ensureValidated();
        for (EquipmentSlot slot : SuitRack.SLOTS) {
            seat.rack().set(slot, items.get(SuitRack.index(slot)));
        }

        check(record.state() == ArmoryState.HALL, "not in the armory: " + record.state());
        return record;
    }

    private static List<ItemEntity> dropped(ServerLevel level, BlockPos origin) {
        return level.getEntitiesOfClass(ItemEntity.class, new AABB(origin).inflate(14.0, 12.0, 14.0));
    }

    private static int inDeposit(ServerLevel level, UUID owner) {
        return ArmorySavedData.get(level.getServer()).depositOf(owner).size();
    }

    /** Corners of what a suit takes up, seen from above, made larger by the given margin. */
    private static double[][] corners(CarouselPlan.Pose pose, double[] suit, double margin) {
        double yaw = Math.toRadians(pose.yaw());
        double half = suit[0] / 2.0 + margin;
        double thick = suit[1] / 2.0 + margin;
        double[][] out = new double[4][];
        for (int i = 0; i < 4; i++) {
            double across = i == 0 || i == 3 ? half : -half;
            double away = i < 2 ? thick : -thick;
            out[i] = new double[]{pose.side() + across * Math.cos(yaw) + away * Math.sin(yaw), pose.ahead() - across * Math.sin(yaw) + away * Math.cos(yaw)};
        }

        return out;
    }

    private static boolean apart(CarouselPlan.Pose pose, CarouselPlan.Pose other) {
        for (double[] one : CarouselPlan.SUITS) {
            for (double[] two : CarouselPlan.SUITS) {
                if (!apart(corners(pose, one, 0.015), corners(other, two, 0.015))) {
                    return false;
                }
            }
        }

        return true;
    }

    private static boolean apart(double[][] a, double[][] b) {
        for (double[][] box : new double[][][]{a, b}) {
            for (int i = 0; i < 2; i++) {
                double nx = box[i + 1][0] - box[i][0];
                double ny = box[i + 1][1] - box[i][1];
                double lowA = 1.0E9, highA = -1.0E9, lowB = 1.0E9, highB = -1.0E9;
                for (int k = 0; k < 4; k++) {
                    double onA = a[k][0] * nx + a[k][1] * ny;
                    double onB = b[k][0] * nx + b[k][1] * ny;
                    lowA = Math.min(lowA, onA);
                    highA = Math.max(highA, onA);
                    lowB = Math.min(lowB, onB);
                    highB = Math.max(highB, onB);
                }

                if (highA < lowB || highB < lowA) {
                    return true;
                }
            }
        }

        return false;
    }

    /** Every size and height, through a whole step: no suit touches another one, sticks out, or goes through the crown. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void suitsNeverTouchInAnyShape(GameTestHelper helper) {
        for (int wide = 3; wide <= 9; wide++) {
            for (int deep = 1; deep <= wide; deep++) {
                for (int height = 3; height <= 9; height++) {
                    CarouselPlan plan = CarouselPlan.of(wide, deep);
                    int floors = height / 3;
                    int seats = plan.seats(floors);
                    String name = wide + "x" + deep + "x" + height;
                    check(seats >= floors, name + " has only " + seats + " seats");
                    for (int step = 0; step <= 20; step++) {
                        List<CarouselPlan.Pose> poses = new ArrayList<>();
                        for (int slot = 0; slot < seats; slot++) {
                            List<CarouselPlan.Pose> shown = plan.poses(height, slot, step / 20.0);
                            check(step > 0 && step < 20 || shown.size() == 1, name + ": a suit at rest is not there");
                            poses.addAll(shown);
                        }

                        for (int i = 0; i < poses.size(); i++) {
                            CarouselPlan.Pose pose = poses.get(i);
                            double low = Math.max(pose.y(), pose.low());
                            double high = Math.min(pose.y() + CarouselPlan.TALL, pose.high());
                            for (double[] suit : CarouselPlan.SUITS) {
                                for (double[] corner : corners(pose, suit, 0.0)) {
                                    check(Math.abs(corner[0]) <= wide / 2.0 && Math.abs(corner[1]) <= deep / 2.0, name + ": out of the base at " + step);
                                }
                            }

                            check(low >= CarouselPlan.FLOOR - 1.0E-6 && high <= height - CarouselPlan.CROWN + 1.0E-6, name + ": through floor or crown at " + step);
                            for (int j = 0; j < i; j++) {
                                CarouselPlan.Pose other = poses.get(j);
                                boolean level = Math.min(high, Math.min(other.y() + CarouselPlan.TALL, other.high())) > Math.max(low, Math.max(other.y(), other.low()));
                                check(!level || apart(pose, other), name + ": two suits touch at " + step);
                            }
                        }
                    }
                }
            }
        }

        check(CarouselPlan.of(3, 1).seats(1) == 2, "1x3 holds " + CarouselPlan.of(3, 1).seats(1));
        check(CarouselPlan.of(7, 7).seats(1) >= 6, "a 7x7 holds less than before: " + CarouselPlan.of(7, 7).seats(1));
        check(CarouselPlan.of(9, 9).seats(3) > 2 * CarouselPlan.of(9, 9).seats(1), "more floors have to hold more");
        helper.succeed();
    }

    /** Only whole rectangles from 1x3 to 9x9 with four equal corners, three to nine blocks high. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void formsFromModulesAndPosts(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = origin(helper, 40);
        int[][] good = {{3, 1, 3}, {1, 4, 5}, {3, 3, 3}, {6, 4, 6}, {9, 9, 9}};
        for (int[] size : good) {
            String name = size[0] + "x" + size[1] + "x" + size[2];
            CarouselBlockEntity made = frame(level, origin, size[0], size[1], size[2], null);
            check(made != null, name + " does not form");
            CarouselShape shape = made.shape();
            check(shape.origin().equals(origin) && shape.x() == size[0] && shape.z() == size[1] && shape.height() == size[2], name + " formed as " + shape);
            check(made.seats() == CarouselPlan.of(Math.max(size[0], size[1]), Math.min(size[0], size[1])).seats(size[2] / 3), name + ": " + made.seats() + " seats");
            for (int i = 0; i < made.seats(); i++) {
                check(made.seat(i) != null, name + ": no case for seat " + i);
                check(shape.box().contains(made.feet(i, 1.0F)), name + ": seat " + i + " is outside");
            }

            shape.cells().forEach(cell -> check(CarouselAssembly.at(level, cell) == made, name + ": " + cell.subtract(origin) + " is not a part"));
            level.setBlockAndUpdate(origin.offset(0, 1, 0), Blocks.AIR.defaultBlockState());
            check(CarouselAssembly.at(level, origin) == null, name + " still stands without a corner");
            clear(level, origin);
        }

        int[][] bad = {{2, 2, 3}, {10, 3, 3}, {3, 3, 2}};
        for (int[] size : bad) {
            check(frame(level, origin, size[0], size[1], size[2], null) == null, "formed at " + size[0] + "x" + size[1] + "x" + size[2]);
            clear(level, origin);
        }

        base(level, origin, 4, 3);
        level.setBlockAndUpdate(origin.offset(1, 1, 1), Blocks.STONE.defaultBlockState());
        posts(level, origin, 4, 3, 3);
        CarouselAssembly.assemble(level, origin, null);
        check(CarouselAssembly.at(level, origin) == null, "formed around a stone");
        level.setBlockAndUpdate(origin.offset(1, 1, 1), Blocks.AIR.defaultBlockState());
        CarouselAssembly.assemble(level, origin, null);
        check(CarouselAssembly.at(level, origin) != null, "does not form once the stone is gone");
        clear(level, origin);
        helper.succeed();
    }

    private static void clear(ServerLevel level, BlockPos origin) {
        for (BlockPos pos : BlockPos.betweenClosed(origin, origin.offset(9, 9, 9))) {
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }

        for (BlockPos pos : BlockPos.betweenClosed(origin, origin.offset(9, 9, 9))) {
            check(level.isEmptyBlock(pos), "left behind: " + level.getBlockState(pos));
        }

        dropped(level, origin).forEach(ItemEntity::discard);
    }

    /** Lower, then narrower, then gone: what no longer fits goes to the deposit, and nothing is lost or dropped. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void shrinkingSendsTheRestToTheDeposit(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = origin(helper, 60);
        ServerPlayer owner = TestSuits.player(helper);
        owner.setPos(origin.getCenter().add(-6.0, 0.0, -6.0));
        CarouselBlockEntity carousel = frame(level, origin, 5, 5, 6, owner.getUUID());
        check(carousel != null, "does not form");
        int all = carousel.seats();
        List<ArmoryRecord> records = new ArrayList<>();
        for (int i = 0; i < all; i++) {
            records.add(fill(level, carousel.seat(i), owner.getUUID(), SUITS[i % SUITS.length]));
        }

        level.setBlockAndUpdate(origin.offset(4, 3, 4), Blocks.AIR.defaultBlockState());
        carousel = CarouselAssembly.at(level, origin);
        check(carousel != null && carousel.shape().height() == 3, "not three blocks high now");
        int low = carousel.seats();
        check(low < all && inDeposit(level, owner.getUUID()) == all - low, "in the deposit " + inDeposit(level, owner.getUUID()) + " of " + (all - low));
        level.setBlockAndUpdate(origin.offset(4, 0, 2), Blocks.AIR.defaultBlockState());
        carousel = CarouselAssembly.at(level, origin);
        check(carousel != null && carousel.shape().x() == 4 && carousel.shape().z() == 5, "not 4x5 now");
        check(inDeposit(level, owner.getUUID()) == all - carousel.seats(), "wrong count after 4x5");
        int here = 0;
        for (int i = 0; i < carousel.seats(); i++) {
            here += carousel.seat(i).rack().isComplete() ? 1 : 0;
        }

        check(here == carousel.seats(), "free seats while suits are in the deposit");
        check(records.stream().filter(record -> record.state() == ArmoryState.HALL && level.getBlockEntity(record.pos()) instanceof HallOfArmorBlockEntity).count() == here, "the armory has lost track");
        level.setBlockAndUpdate(origin.offset(0, 1, 0), Blocks.AIR.defaultBlockState());
        check(CarouselAssembly.at(level, origin) == null, "still formed");
        check(inDeposit(level, owner.getUUID()) == all && records.stream().allMatch(record -> record.state() == ArmoryState.DEPOSIT), "not all in the deposit");
        check(dropped(level, origin).stream().allMatch(item -> item.getItem().is(ModBlocks.CAROUSEL_POST.get().asItem()) || item.getItem().is(ModBlocks.CAROUSEL_MODULE.get().asItem())), "a suit was dropped");
        clear(level, origin);
        owner.discard();
        helper.succeed();
    }

    /** New modules and corners around a full one: it grows, every suit stays, the suit that is away finds its seat again. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void growingKeepsEverySuit(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = origin(helper, 80);
        UUID owner = UUID.randomUUID();
        CarouselBlockEntity carousel = frame(level, origin, 4, 4, 3, owner);
        check(carousel != null, "does not form");
        List<ArmoryRecord> records = new ArrayList<>();
        for (int i = 0; i < carousel.seats(); i++) {
            records.add(fill(level, carousel.seat(i), owner, SUITS[i]));
        }

        ArmoryRecord away = records.get(1);
        away.setInFlight(level.dimension(), origin);
        carousel.seat(1).rack().takeAll();
        carousel.turn(2);
        int front = carousel.position();
        frame(level, origin, 6, 5, 6, owner);
        carousel = CarouselAssembly.at(level, origin);
        check(carousel != null && carousel.shape().x() == 6 && carousel.shape().z() == 5 && carousel.shape().height() == 6, "did not grow");
        check(carousel.position() == front, "another suit is in front");
        for (int i = 0; i < records.size(); i++) {
            check(i == 1 || carousel.seat(i).rack().suit() == TestSuits.suit(SUITS[i]) && records.get(i).state() == ArmoryState.HALL, "seat " + i + " lost its suit");
            check(records.get(i).home().equals(GlobalPos.of(level.dimension(), carousel.shape().seatPos(i))), "suit " + i + " has another home");
        }

        check(inDeposit(level, owner) == 0, "something went to the deposit");
        clear(level, origin);
        helper.succeed();
    }

    /** A 7x7 one from an older world: same place, same front, same seats, same owner, and the suit that is out finds its way. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void oldLargeCarouselBecomesModular(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = origin(helper, 100);
        BlockPos middle = origin.offset(3, 0, 3);
        UUID owner = UUID.randomUUID();
        ModBlocks.CAROUSEL.get().build(level, middle, Direction.EAST);
        ArmorySavedData data = ArmorySavedData.get(level.getServer());
        List<ArmoryRecord> records = new ArrayList<>();
        for (int i = 0; i < CarouselBlock.SEATS; i++) {
            BlockPos at = CarouselBlock.seat(middle, Direction.EAST, i);
            data.hallOwner(GlobalPos.of(level.dimension(), at), owner, false);
            HallOfArmorBlockEntity seat = (HallOfArmorBlockEntity)level.getBlockEntity(at);
            seat.energy().set(1000 * (i + 1));
            records.add(fill(level, seat, owner, SUITS[i]));
        }

        net.minecraft.nbt.CompoundTag saved = new net.minecraft.nbt.CompoundTag();
        saved.putInt("Position", 4);
        level.getBlockEntity(middle).load(saved);
        records.get(2).setInFlight(level.dimension(), middle);
        ((HallOfArmorBlockEntity)level.getBlockEntity(CarouselBlock.seat(middle, Direction.EAST, 2))).rack().takeAll();
        check(CarouselBlock.convert(level, middle), "not converted");
        CarouselBlockEntity now = CarouselAssembly.at(level, middle);
        check(now != null && now.shape().equals(new CarouselShape(origin, 7, 7, 4, Direction.EAST)), "became " + (now == null ? null : now.shape()));
        check(now.position() == 4, "another suit is in front: " + now.position());
        for (int i = 0; i < CarouselBlock.SEATS; i++) {
            GlobalPos seat = GlobalPos.of(level.dimension(), now.shape().seatPos(i));
            check(i == 2 ? now.seat(i).rack().isEmpty() : now.seat(i).rack().suit() == TestSuits.suit(SUITS[i]) && now.seat(i).rack().isComplete(), "seat " + i);
            check(records.get(i).home().equals(seat) && owner.equals(data.hallOwner(seat)), "seat " + i + " has lost its suit or its owner");
            check(now.seat(i).energy().getEnergyStored() == 1000 * (i + 1), "energy of seat " + i);
        }

        check(dropped(level, origin).isEmpty() && inDeposit(level, owner) == 0, "something fell out or went to the deposit");
        clear(level, origin);
        helper.succeed();
    }

    /** The same without anybody asking for it: a loaded one converts by itself. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void oldLargeCarouselConvertsByItself(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = origin(helper, 140);
        ModBlocks.CAROUSEL.get().build(level, origin.offset(3, 0, 3), Direction.WEST);
        fill(level, (HallOfArmorBlockEntity)level.getBlockEntity(CarouselBlock.seat(origin.offset(3, 0, 3), Direction.WEST, 1)), UUID.randomUUID(), "mark_7");
        helper.succeedWhen(() -> {
            CarouselBlockEntity now = CarouselAssembly.at(level, origin);
            check(now != null && now.shape().front() == Direction.WEST && now.seat(1).rack().isComplete(), "still the old one");
            clear(level, origin);
        });
    }

    /** Down in steps of one from the full height: called suits leave from where they are shown, on every floor. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void theLiftBringsSuitsFromAbove(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = origin(helper, 120);
        CarouselBlockEntity carousel = frame(level, origin, 5, 3, 6, null);
        check(carousel != null, "does not form");
        int top = -1;
        for (int i = 0; i < carousel.seats(); i++) {
            if (carousel.feet(i, 1.0F).y > origin.getY() + 3) {
                top = i;
                break;
            }
        }

        check(top > 0, "nobody upstairs");
        int seat = top;
        check(com.starksolution.block.SuitCase.feet(level, carousel.shape().seatPos(seat)).distanceTo(carousel.feet(seat, 1.0F)) < 0.01, "would leave from elsewhere");
        check(carousel.bringToFront(seat), "does not turn");
        CarouselBlockEntity made = carousel;
        helper.succeedWhen(() -> {
            check(!made.turning(), "still turning");
            Vec3 feet = made.feet(seat, 1.0F).subtract(Vec3.atLowerCornerOf(origin));
            check(made.position() == seat && feet.y < 1.0 && (feet.z < 1.2 || feet.z > 1.8), "not in front on the ground: " + feet);
            clear(level, origin);
        });
    }

    /** The drawing in the manual, from above and from the side, built block by block as it is shown. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void theDrawingInTheManualMakesACarousel(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        int up = 200;
        for (String language : List.of("it_it", "en_us")) {
            com.google.gson.JsonObject drawing = drawing(language);
            check(drawing != null, "no drawing in " + language);
            List<String> top = rows(drawing, 0);
            List<String> side = rows(drawing, 1);
            int posts = (int)side.stream().filter(row -> row.contains("P")).count();
            check(side.size() == posts + 1 && side.get(posts).equals("M".repeat(top.get(0).length())), "side " + side);
            BlockPos origin = origin(helper, up);
            up += 12;
            for (int z = 0; z < top.size(); z++) {
                for (int x = 0; x < top.get(z).length(); x++) {
                    level.setBlockAndUpdate(origin.offset(x, 0, z), drawn(drawing, 'M'));
                    for (int y = 1; top.get(z).charAt(x) == 'P' && y <= posts; y++) {
                        level.setBlockAndUpdate(origin.offset(x, y, z), drawn(drawing, 'P'));
                    }
                }
            }

            CarouselAssembly.assemble(level, origin, UUID.randomUUID());
            CarouselBlockEntity made = CarouselAssembly.at(level, origin);
            check(made != null, "nothing made from " + top + side);
            check(made.shape().x() == top.get(0).length() && made.shape().z() == top.size() && made.shape().height() == side.size(), "made " + made.shape());
        }

        helper.succeed();
    }

    private static com.google.gson.JsonObject drawing(String language) {
        try (var in = new java.io.InputStreamReader(CarouselShapeTests.class.getResourceAsStream("/assets/starkarmory/guide/" + language + ".json"), java.nio.charset.StandardCharsets.UTF_8)) {
            for (var chapter : com.google.gson.JsonParser.parseReader(in).getAsJsonObject().getAsJsonArray("chapters")) {
                if (!chapter.getAsJsonObject().has("entries")) {
                    continue;
                }

                for (var entry : chapter.getAsJsonObject().getAsJsonArray("entries")) {
                    if (entry.getAsJsonObject().get("id").getAsString().equals("carousel")) {
                        for (var block : entry.getAsJsonObject().getAsJsonArray("content")) {
                            if (block.isJsonObject() && block.getAsJsonObject().has("drawings")) {
                                return block.getAsJsonObject();
                            }
                        }
                    }
                }
            }
        } catch (java.io.IOException problem) {
            throw new net.minecraft.gametest.framework.GameTestAssertException(problem.toString());
        }

        return null;
    }

    private static List<String> rows(com.google.gson.JsonObject drawing, int index) {
        List<String> rows = new ArrayList<>();
        drawing.getAsJsonArray("drawings").get(index).getAsJsonArray().forEach(row -> rows.add(row.getAsString()));
        return rows;
    }

    private static net.minecraft.world.level.block.state.BlockState drawn(com.google.gson.JsonObject drawing, char letter) {
        String id = drawing.getAsJsonObject("key").get(String.valueOf(letter)).getAsString();
        return net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(new net.minecraft.resources.ResourceLocation(id)).defaultBlockState();
    }
}
