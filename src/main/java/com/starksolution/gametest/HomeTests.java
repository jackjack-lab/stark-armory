package com.starksolution.gametest;

import com.starksolution.recall.DeliveryManager;
import com.starksolution.suit.PlatformSuits;
import java.util.ArrayList;
import com.starksolution.armory.SuitIds;
import com.starksolution.suit.NanoReactors;
import com.starksolution.suit.DeployType;
import com.starksolution.suit.ModSuits;
import com.starksolution.suit.SuitDefinition;
import com.starksolution.gadget.Gadget;
import com.starksolution.gadget.Glasses;
import static com.starksolution.gametest.TestSuits.check;

import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.armory.ArmoryState;
import com.starksolution.armory.HomePlaces;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.entity.ShellMode;
import com.starksolution.protocol.Deploy;
import com.starksolution.recall.RecallService;
import com.starksolution.registry.ModBlocks;
import com.starksolution.registry.ModItems;
import com.starksolution.assistant.AssistantOrders;
import com.starksolution.assistant.AssistantOrders.Order;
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
@GameTestHolder("starkarmory_b")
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
        ArmoryRecord record = AssistantTests.stored(helper, owner, "mark_7", new BlockPos(0, 1, 0));
        GlobalPos home = record.home();
        GlobalPos other = other(helper, owner);
        List<HomePlaces.Place> places = HomePlaces.of(owner, List.of(record));
        check(places.size() == 2 && places.get(0).own() && !places.get(1).own() && places.get(1).free() == 1, "places: " + places);
        AssistantOrders.give(owner, Order.FOLLOW, List.of(record.id()), null);
        check(AssistantOrders.give(owner, Order.HOME, List.of(record.id()), null) == 0, "did not ask where");
        check(Deploy.find(owner, record).mode() == ShellMode.LEGION && home.equals(record.home()), "left before the answer");
        check(AssistantOrders.give(owner, Order.HOME, List.of(record.id()), null, other) == 1, "does not go to the other one");
        check(Deploy.find(owner, record).mode() == ShellMode.RETURNING && other.equals(record.home()), "goes to " + record.home());
        helper.succeedWhen(() -> {
            check(at(record, other), "not there yet: " + record.state() + " " + record.pos());
            AssistantTests.end(helper, owner);
        });
    }

    /** Where something is, seen from a case: how far out of the front, and how far to the side of that way. */
    private record Way(double out, double aside, double up) {
        static Way of(GameTestHelper helper, BlockPos at, Vec3 where, Vec3 start) {
            float yaw = com.starksolution.block.SuitCase.yaw(helper.getLevel(), at) * net.minecraft.util.Mth.DEG_TO_RAD;
            Vec3 front = new Vec3(-Math.sin(yaw), 0.0, Math.cos(yaw));
            Vec3 rel = where.subtract(start);
            double out = rel.dot(front);
            return new Way(out, rel.subtract(front.scale(out)).multiply(1.0, 0.0, 1.0).length(), Math.abs(rel.y));
        }

        /** Still in the block of the case. */
        boolean within() {
            return Math.abs(this.out) < 0.5 && this.aside < 0.5 && this.up < 1.0;
        }

        void check(boolean open, String what) {
            TestSuits.check(this.aside < 0.2 && this.up < 0.2 && this.out > -0.1, what + " goes through the walls: " + this);
            TestSuits.check(open || this.out < 0.05, what + " goes through the glass: " + this);
        }
    }

    /** The glass goes up, the suit slides out of the front, the glass comes down; the same on the way back, slowly. */
    @GameTest(template = "empty", timeoutTicks = 500)
    public static void wholeSuitsUseTheDoor(GameTestHelper helper) {
        ServerPlayer owner = owner(helper, true);
        ArmoryRecord record = AssistantTests.stored(helper, owner, "mark_7", new BlockPos(0, 1, 0));
        GlobalPos home = record.home();
        var hall = (com.starksolution.block.entity.HallOfArmorBlockEntity)helper.getLevel().getBlockEntity(home.pos());
        Vec3 feet = com.starksolution.block.SuitCase.feet(helper.getLevel(), home.pos());
        AssistantOrders.give(owner, Order.FOLLOW, List.of(record.id()), null);
        var shell = Deploy.find(owner, record);
        check(shell.position().distanceTo(feet) < 0.1, "does not start in its case");
        int[] state = new int[3];
        Vec3[] last = {feet};
        helper.onEachTick(() -> {
            if (shell.isRemoved()) {
                return;
            }

            Way way = Way.of(helper, home.pos(), shell.position(), feet);
            // Once out it follows whoever called it, also past the case.
            if (way.within() && (shell.inDoor() || state[0] == 1)) {
                way.check(hall.doorOpen(), "the suit (" + shell.mode() + ", " + state[0] + ", in the door " + shell.inDoor() + ", ghost " + shell.noPhysics + ", from " + last[0].subtract(feet) + ")");
                check(shell.position().distanceTo(last[0]) < 0.35, "not slowly: " + shell.position().distanceTo(last[0]));
                state[state[0] == 0 ? 1 : 2]++;
            } else if (state[0] == 0 && !shell.inDoor() && !hall.doorOpen()) {
                state[0] = 1;
                check(AssistantOrders.give(owner, Order.HOME, List.of(record.id()), null, home) == 1, "does not go home");
            }

            last[0] = shell.position();
        });
        helper.succeedWhen(() -> {
            check(state[0] == 1 && at(record, home), "not back yet: " + record.state() + " " + java.util.Arrays.toString(state));
            check(!hall.doorOpen(), "the glass stays up");
            if (state[1] < 8 || state[2] < 6) {
                helper.fail("too quick to be seen: " + java.util.Arrays.toString(state));
            }

            AssistantTests.end(helper, owner);
        });
    }

    /** A called suit that travels in pieces: they stand in the case until the glass is up, then go out one by one. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void calledPiecesUseTheDoor(GameTestHelper helper) {
        ServerPlayer owner = owner(helper, false);
        ArmoryRecord record = AssistantTests.stored(helper, owner, "mark_42", new BlockPos(0, 1, 0));
        GlobalPos home = record.home();
        var hall = (com.starksolution.block.entity.HallOfArmorBlockEntity)helper.getLevel().getBlockEntity(home.pos());
        Vec3 feet = com.starksolution.block.SuitCase.feet(helper.getLevel(), home.pos());
        float yaw = com.starksolution.block.SuitCase.yaw(helper.getLevel(), home.pos());
        StarkPlayerData.get(owner).ifPresent(data -> data.setImplant(true));
        RecallService.call(owner, record.id(), null);
        java.util.Set<com.starksolution.recall.SuitPiece> seen = java.util.EnumSet.noneOf(com.starksolution.recall.SuitPiece.class);
        java.util.Set<com.starksolution.recall.SuitPiece> left = java.util.EnumSet.noneOf(com.starksolution.recall.SuitPiece.class);
        int[] together = new int[1];
        helper.onEachTick(() -> {
            int now = 0;
            for (var piece : helper.getLevel().getEntitiesOfClass(com.starksolution.entity.SuitPieceEntity.class, new net.minecraft.world.phys.AABB(home.pos()).inflate(4.0))) {
                if (piece.suit() == record.suit() && !left.contains(piece.piece())) {
                    Way way = Way.of(helper, home.pos(), piece.center(), piece.piece().anchor(feet, yaw));
                    if (way.within()) {
                        way.check(hall.doorOpen(), piece.piece().toString());
                        seen.add(piece.piece());
                        now++;
                    } else {
                        left.add(piece.piece());
                    }
                }
            }

            together[0] = Math.max(together[0], now);
        });
        helper.succeedWhen(() -> {
            check(com.starksolution.suit.SuitCapabilities.fullSuit(owner) == record.suit(), "not dressed yet");
            check(!hall.doorOpen(), "the glass stays up");
            if (seen.size() != 8 || together[0] != 8) {
                helper.fail("the suit does not wait in the case: " + seen + ", together " + together[0]);
            }

            AssistantTests.end(helper, owner);
        });
    }

    /** Jumping off a tower: the suit gets there before the ground does. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void theSuitCatchesWhoFalls(GameTestHelper helper) {
        ServerPlayer owner = owner(helper, false);
        ArmoryRecord record = AssistantTests.stored(helper, owner, "mark_42", new BlockPos(0, 1, 0));
        StarkPlayerData.get(owner).ifPresent(data -> data.setImplant(true));
        Vec3 ground = helper.absoluteVec(new Vec3(2.5, 1.0, 2.5));
        double[] fall = {70.0, 0.0, 0.0};
        owner.setPos(ground.add(0.0, 70.0, 0.0));
        helper.onEachTick(() -> {
            boolean dressed = com.starksolution.suit.SuitCapabilities.fullSuit(owner) == record.suit();
            if (!dressed) {
                fall[1] = (fall[1] + 0.08) * 0.98;
                fall[0] = Math.max(0.0, fall[0] - fall[1]);
                owner.setPos(ground.add(0.0, fall[0], 0.0));
                if (++fall[2] == 10.0) {
                    RecallService.call(owner, record.id(), null);
                }

                if (fall[0] <= 0.0) {
                    helper.fail("on the ground after " + fall[2] + " ticks, wearing " + owner.getInventory().armor);
                }
            }
        });
        helper.succeedWhen(() -> {
            check(com.starksolution.suit.SuitCapabilities.fullSuit(owner) == record.suit(), "not dressed yet");
            AssistantTests.end(helper, owner);
        });
    }

    /** The big ones have a door too: out through the front, up into the sky, down in the pod; home is the sky, for those of older worlds too. */
    @GameTest(template = "empty", timeoutTicks = 900, batch = "mechcase")
    public static void aMechUsesTheDoorOfItsCase(GameTestHelper helper) {
        ServerPlayer owner = owner(helper, true);
        BlockPos base = helper.absolutePos(new BlockPos(2, 1, 24));
        owner.setPos(helper.absoluteVec(new Vec3(2.5, 1.0, 2.5)));
        var level = helper.getLevel();
        ModBlocks.MECH_CASE.get().build(level, base, net.minecraft.core.Direction.NORTH);
        var data = com.starksolution.armory.ArmorySavedData.get(owner.server);
        data.hallOwner(GlobalPos.of(level.dimension(), base), owner.getUUID(), true);
        var suit = TestSuits.suit("mark_44");
        var items = TestSuits.items(suit);
        ArmoryRecord record = data.create(java.util.UUID.randomUUID(), owner.getUUID(), suit);
        var hall = (com.starksolution.block.entity.HallOfArmorBlockEntity)level.getBlockEntity(base);
        for (var slot : com.starksolution.block.entity.SuitRack.SLOTS) {
            ItemStack stack = items.get(com.starksolution.block.entity.SuitRack.index(slot));
            com.starksolution.armory.SuitIds.stamp(stack, record.id());
            hall.rack().set(slot, stack);
        }

        record.setHall(level.dimension(), base, hall.rack().stacks());
        Vec3 feet = com.starksolution.block.SuitCase.feet(level, base);
        StarkPlayerData.get(owner).ifPresent(own -> own.setImplant(true));
        RecallService.call(owner, record.id(), null);
        check(Deploy.find(owner, record) != null && Deploy.find(owner, record).inDoor(), "does not start in its case: " + record.state() + " " + owner.position().distanceTo(feet));
        boolean[] seen = new boolean[4];
        helper.onEachTick(() -> {
            var shell = Deploy.find(owner, record);
            if (shell != null && !shell.isRemoved() && shell.inDoor()) {
                Way way = Way.of(helper, base, shell.position(), feet);
                if (way.out() < 2.3) {
                    way.check(hall.doorOpen(), "the mech");
                }

                seen[0] |= way.out() > 0.5;
            }

            if (!level.getEntitiesOfClass(com.starksolution.entity.DropPodEntity.class, owner.getBoundingBox().inflate(200.0)).isEmpty()) {
                seen[1] = true;
            }

            if (seen[1] && !seen[3] && shell != null && record.state() == ArmoryState.SHELL || record.state() == ArmoryState.WORN && !seen[3]) {
                seen[3] = AssistantOrders.give(owner, Order.HOME, List.of(record.id()), null, GlobalPos.of(level.dimension(), base)) == 1;
            }
        });
        helper.succeedWhen(() -> {
            check(seen[0] && seen[1] && seen[3], "out, pod, -, sent: " + java.util.Arrays.toString(seen) + " " + record.state());
            check(record.state() == ArmoryState.ORBIT && hall.rack().isEmpty(), "not in the sky: " + record.state());
            AssistantTests.end(helper, owner);
        });
    }

    /** The foot on the ground does not slide, the other one clears it, and one of the two always carries. */
    @GameTest(template = "empty")
    public static void aMechPutsItsFeetDown(GameTestHelper helper) {
        for (boolean right : new boolean[]{true, false}) {
            Double planted = null;
            double highest = 0.0;
            for (double at = 0.0; at < com.starksolution.entity.MechGait.CYCLE * 2.0; at += 0.02) {
                var leg = com.starksolution.entity.MechGait.leg(at, right, 1.0F);
                var other = com.starksolution.entity.MechGait.leg(at, !right, 1.0F);
                check(leg.air() <= 0.01F || other.air() <= 0.01F, "both feet in the air at " + at);
                double hips = com.starksolution.entity.MechGait.LEG - com.starksolution.entity.MechGait.sink(at, 1.0F);
                if (leg.air() <= 0.0F) {
                    double foot = at + leg.forward();
                    check(planted == null || Math.abs(foot - planted) < 0.01, "slides from " + planted + " to " + foot);
                    check(Math.abs(hips - leg.down()) < 0.01, "sole at " + (hips - leg.down()) + " at " + at);
                    planted = foot;
                } else {
                    planted = null;
                    highest = Math.max(highest, hips - leg.down());
                    check(hips - leg.down() > -0.01, "through the ground: " + (hips - leg.down()) + " at " + at);
                }
            }

            check(highest > 0.1, "drags its feet: " + highest);
        }

        helper.succeed();
    }

    /** No faster than somebody on foot, and without scurrying. */
    @GameTest(template = "empty")
    public static void aMechWalksHeavily(GameTestHelper helper) {
        var suit = TestSuits.suit("mark_44");
        var mech = com.starksolution.entity.MechEntity.create(helper.getLevel(), suit, TestSuits.items(suit), Vec3.ZERO, 0.0F, null, null);
        // What vanilla makes of it on plain ground: 0.1 is a player walking at 4.3 blocks per second.
        double pace = mech.getRiddenSpeed(null) * 43.17;
        check(pace > 2.0 && pace <= 4.32, "walks at " + pace);
        double steps = pace / com.starksolution.entity.MechGait.CYCLE * 2.0;
        check(steps < 3.0, steps + " steps per second");
        helper.succeed();
    }

    /** Whatever is solid in a case is drawn before its glass: behind the pane that slides up it was cut out of the picture. */
    @GameTest(template = "empty")
    public static void theCasesAreSolidBehindTheirGlass(GameTestHelper helper) {
        for (String state : new String[]{"hall_of_armor", "mech_case"}) {
            var models = java.util.regex.Pattern.compile("starkarmory:(block/[a-z_0-9]+)").matcher(resource("blockstates/" + state)).results().map(m -> m.group(1)).distinct().toList();
            check(!models.isEmpty(), "no models for " + state);
            for (String model : models) {
                check(!resource("models/" + model).contains("translucent"), model + " is in the see-through layer");
            }
        }

        helper.succeed();
    }

    private static String resource(String path) {
        try (var in = HomeTests.class.getResourceAsStream("/assets/starkarmory/" + path + ".json")) {
            return new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    /** One piece after the other out of the pod, each to its own place, and only then the machine is there. */
    @GameTest(template = "empty", timeoutTicks = 500, batch = "podpieces")
    public static void aPodSendsOutOnePieceAtATime(GameTestHelper helper) {
        ServerPlayer owner = owner(helper, false);
        var level = helper.getLevel();
        var suit = TestSuits.suit("mark_44");
        Vec3 landing = helper.absoluteVec(new Vec3(2.5, 1.0, 12.5));
        com.starksolution.recall.DropPodDelivery.launch(level, null, owner, owner.getUUID(), suit, TestSuits.items(suit), landing);
        java.util.Map<com.starksolution.recall.SuitPiece, Integer> out = new java.util.EnumMap<>(com.starksolution.recall.SuitPiece.class);
        java.util.Map<com.starksolution.recall.SuitPiece, Vec3> last = new java.util.EnumMap<>(com.starksolution.recall.SuitPiece.class);
        var box = new net.minecraft.world.phys.AABB(landing, landing).inflate(8.0);
        int[] tick = {0};
        float[] yaw = {0.0F};
        helper.onEachTick(() -> {
            tick[0]++;
            var mechs = level.getEntitiesOfClass(com.starksolution.entity.MechEntity.class, box);
            for (var piece : level.getEntitiesOfClass(com.starksolution.entity.SuitPieceEntity.class, box)) {
                check(mechs.isEmpty() || out.size() == 8, "the machine is there before its pieces");
                out.putIfAbsent(piece.piece(), tick[0]);
                last.put(piece.piece(), piece.center());
                yaw[0] = piece.getYRot();
            }

            if (!mechs.isEmpty()) {
                var mech = mechs.get(0);
                check(out.size() == 8, "pieces seen: " + out);
                check(new java.util.HashSet<>(out.values()).size() == 8, "several at once: " + out);
                last.forEach((piece, at) -> check(
                    at.distanceTo(piece.anchor(mech.position(), yaw[0], com.starksolution.entity.MechEntity.SCALE)) < 0.1, piece + " is not in its place: " + at.subtract(mech.position())
                ));
                mech.discard();
                level.getEntitiesOfClass(com.starksolution.entity.DropPodEntity.class, box).forEach(net.minecraft.world.entity.Entity::discard);
                AssistantTests.end(helper, owner);
                helper.succeed();
            }
        });
    }

    /** The suit taken off goes into its case piece by piece: none waits at the glass, all are there before the suit is whole. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void piecesGoIntoTheCaseOneByOne(GameTestHelper helper) {
        ServerPlayer owner = owner(helper, false);
        ArmoryRecord record = AssistantTests.stored(helper, owner, "mark_42", new BlockPos(0, 1, 0));
        GlobalPos home = record.home();
        var items = com.starksolution.recall.SuitSource.take(owner.server, owner, record, true).items();
        for (var slot : com.starksolution.block.entity.SuitRack.SLOTS) {
            owner.setItemSlot(slot, items.get(com.starksolution.block.entity.SuitRack.index(slot)));
        }

        record.setInFlight(home.dimension(), owner.blockPosition());
        com.starksolution.recall.DeliveryManager.start(new com.starksolution.recall.ReturnDelivery(helper.getLevel(), record.id(), owner, record.suit(), home, items));
        intoTheCase(helper, owner, record, home);
    }

    /** A suit of the Legion that travels in pieces comes home whole and takes itself apart in front of the case. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void aSuitInPiecesComesApartAtItsCase(GameTestHelper helper) {
        ServerPlayer owner = owner(helper, true);
        ArmoryRecord record = AssistantTests.stored(helper, owner, "mark_42", new BlockPos(0, 1, 0));
        GlobalPos home = record.home();
        AssistantOrders.give(owner, Order.FOLLOW, List.of(record.id()), null);
        check(Deploy.find(owner, record).mode() == ShellMode.LEGION, "does not follow");
        Deploy.find(owner, record).setPos(helper.absoluteVec(new Vec3(3.5, 9.0, 3.5)));
        check(AssistantOrders.give(owner, Order.HOME, List.of(record.id()), null, home) == 1, "does not go home");
        intoTheCase(helper, owner, record, home);
    }

    private static void intoTheCase(GameTestHelper helper, ServerPlayer owner, ArmoryRecord record, GlobalPos home) {
        java.util.Map<com.starksolution.recall.SuitPiece, Integer> near = new java.util.EnumMap<>(com.starksolution.recall.SuitPiece.class);
        java.util.Map<com.starksolution.recall.SuitPiece, Integer> in = new java.util.EnumMap<>(com.starksolution.recall.SuitPiece.class);
        Vec3 middle = Vec3.atBottomCenterOf(home.pos()).add(0.0, 1.0, 0.0);
        int[] tick = new int[1];
        int[] most = new int[1];
        helper.onEachTick(() -> {
            tick[0]++;
            int now = 0;
            for (var piece : helper.getLevel().getEntitiesOfClass(com.starksolution.entity.SuitPieceEntity.class, new net.minecraft.world.phys.AABB(home.pos()).inflate(4.0))) {
                if (piece.suit() == record.suit()) {
                    if (piece.center().distanceTo(middle) < 2.5) {
                        near.putIfAbsent(piece.piece(), tick[0]);
                    }

                    if (piece.arrived()) {
                        in.putIfAbsent(piece.piece(), tick[0]);
                        now++;
                    }
                }
            }

            most[0] = Math.max(most[0], now);
        });
        helper.succeedWhen(() -> {
            check(at(record, home), "not there yet: " + record.state() + ", near " + near + ", in " + in);
            var rack = ((com.starksolution.block.entity.HallOfArmorBlockEntity)helper.getLevel().getBlockEntity(home.pos())).rack();
            for (var slot : com.starksolution.block.entity.SuitRack.SLOTS) {
                check(!rack.get(slot).isEmpty() && owner.getItemBySlot(slot).isEmpty(), "missing or doubled: " + slot);
            }

            if (in.size() != 8 || most[0] != 8) {
                helper.fail("in the case one by one: " + in + ", together " + most[0]);
            }

            near.forEach((piece, since) -> {
                if (in.get(piece) - since > 40) {
                    helper.fail(piece + " waited at the glass for " + (in.get(piece) - since) + " ticks");
                }
            });
            if (new java.util.HashSet<>(in.values()).size() < 5) {
                helper.fail("all at once: " + in);
            }

            AssistantTests.end(helper, owner);
        });
    }

    /** From one to the other without anybody in between; a case somebody is flying to is taken. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void aSuitMovesFromOneHallToAnother(GameTestHelper helper) {
        ServerPlayer owner = owner(helper, true);
        ArmoryRecord first = AssistantTests.stored(helper, owner, "mark_7", new BlockPos(0, 1, 0));
        ArmoryRecord second = AssistantTests.stored(helper, owner, "mark_42", new BlockPos(4, 1, 0));
        GlobalPos other = other(helper, owner);
        check(AssistantOrders.give(owner, Order.HOME, List.of(first.id()), null, first.home()) == 0 && first.state() == ArmoryState.HALL, "left to come back");
        check(AssistantOrders.give(owner, Order.HOME, List.of(first.id()), null, other) == 1 && first.state() == ArmoryState.SHELL, "does not leave: " + first.state());
        GlobalPos home = second.home();
        check(AssistantOrders.give(owner, Order.HOME, List.of(second.id()), null, other) == 0, "two suits for one case");
        check(second.state() == ArmoryState.HALL && home.equals(second.home()), "forgot its own case");
        helper.succeedWhen(() -> {
            check(at(first, other), "not there yet: " + first.state());
            check(AssistantOrders.give(owner, Order.OWN_HOME, List.of(second.id()), null) == 0, "not in its own case");
            AssistantTests.end(helper, owner);
        });
    }

    /** The glasses may be off by the time the player answers: it counts, once, and only for those suits. */
    @GameTest(template = "empty")
    public static void theAnswerNeedsNoTablet(GameTestHelper helper) {
        ServerPlayer owner = owner(helper, true);
        ArmoryRecord first = AssistantTests.stored(helper, owner, "mark_7", new BlockPos(0, 1, 0));
        ArmoryRecord second = AssistantTests.stored(helper, owner, "mark_42", new BlockPos(4, 1, 0));
        GlobalPos other = other(helper, owner);
        check(AssistantOrders.give(owner, Order.HOME, List.of(first.id()), null) == 0 && first.state() == ArmoryState.HALL, "did not ask");
        owner.getInventory().clearContent();
        check(AssistantOrders.give(owner, Order.HOME, List.of(second.id()), null, other) == 0, "an answer for another suit");
        check(AssistantOrders.give(owner, Order.HOME, List.of(first.id()), null, other) == 1 && first.state() == ArmoryState.SHELL, "the answer does not count");
        check(AssistantOrders.give(owner, Order.HOME, List.of(first.id()), null, other) == 0, "counts twice");
        AssistantTests.end(helper, owner);
    }

    /** What the key does now: nothing for a suit that would have to come from somewhere. */
    @GameTest(template = "empty")
    public static void theKeyCallsNoSuit(GameTestHelper helper) {
        ServerPlayer owner = owner(helper, true);
        ArmoryRecord record = AssistantTests.stored(helper, owner, "mark_7", new BlockPos(0, 1, 0));
        StarkPlayerData.get(owner).ifPresent(data -> {
            data.setImplant(true);
            data.setLastSuit(record.id());
        });
        check(!RecallService.nano(owner) && record.state() == ArmoryState.HALL, "the key called a suit: " + record.state());
        check(AssistantOrders.give(owner, Order.CALL, List.of(record.id()), null) == 1 && record.state() != ArmoryState.HALL, "the glasses do not");
        AssistantTests.end(helper, owner);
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
                ArmoryRecord record = AssistantTests.stored(helper, owner, suit.id(), new BlockPos(0, 1, 0));
                if (standing) {
                    Deploy.near(owner, record, 0).stand();
                    check(Deploy.find(owner, record) != null, suit.id() + " does not stand");
                }

                AssistantOrders.give(owner, Order.CALL, List.of(record.id()), null);
                if (Deploy.find(owner, record) != null || !DeliveryManager.isBusy(record.id())) {
                    whole.add(suit.id() + (standing ? " standing" : " in its case"));
                }
            }
        }

        check(whole.isEmpty(), "in one piece: " + whole);
        AssistantTests.end(helper, owner);
    }

    /** All the way: the pieces end up on the player. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void thePiecesDressWhoeverHasNoImplants(GameTestHelper helper) {
        ServerPlayer owner = owner(helper, false);
        Glasses.wear(owner, new ItemStack(Gadget.SCAN_GLASSES.item()));
        Glasses.toggle(owner);
        ArmoryRecord record = AssistantTests.stored(helper, owner, "mark_42", new BlockPos(0, 1, 0));
        AssistantOrders.give(owner, Order.CALL, List.of(record.id()), null);
        helper.succeedWhen(() -> {
            check(record.id().equals(SuitIds.wornWhole(owner)), "not worn: " + record.state());
            AssistantTests.end(helper, owner);
        });
    }

    /** What grew back into the body is still brought out by the key, as it is taken in by it. */
    @GameTest(template = "empty")
    public static void theKeyBringsExtremisOut(GameTestHelper helper) {
        ServerPlayer owner = owner(helper, false);
        ArmoryRecord record = AssistantTests.stored(helper, owner, "extremis", new BlockPos(0, 1, 0));
        record.setStowed(owner.getUUID(), owner.level().dimension(), owner.blockPosition(), TestSuits.items(record.suit()));
        StarkPlayerData.get(owner).ifPresent(data -> {
            data.setImplant(true);
            data.setLastSuit(record.id());
        });
        check(RecallService.nano(owner) && DeliveryManager.isBusy(record.id()), "stays in: " + record.state());
        AssistantTests.end(helper, owner);
    }
}
