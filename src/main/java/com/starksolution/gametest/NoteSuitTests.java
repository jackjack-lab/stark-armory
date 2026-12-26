package com.starksolution.gametest;

import static com.starksolution.gametest.TestSuits.check;
import static com.starksolution.gametest.TestSuits.near;

import com.starksolution.entity.ai.AirPath;
import com.starksolution.ability.AbilityToggles;
import com.starksolution.ability.ModAbilities;
import com.starksolution.ability.impl.NanoShieldAbility;
import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.armory.ArmoryState;
import com.starksolution.armory.SuitIds;
import com.starksolution.block.entity.DressingPlatformBlockEntity;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.client.screen.Selection;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.entity.RepulsorBlastEntity;
import com.starksolution.entity.SuitShellEntity;
import com.starksolution.flight.FlightServer;
import com.starksolution.recall.RecallService;
import com.starksolution.recall.SuitAssembly;
import com.starksolution.recall.SuitPiece;
import com.starksolution.registry.ModBlocks;
import com.starksolution.registry.ModItems;
import com.starksolution.suit.SuitCapabilities;
import com.starksolution.suit.SuitDefinition;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Suits on their own near walls, shields, the combined pulse, the dressing machine, the call key, the table. */
@GameTestHolder("starkarmory")
@PrefixGameTestTemplate(false)
public final class NoteSuitTests {
    private static void run(GameTestHelper helper, Vec3 at, java.util.function.IntConsumer step) {
        int[] age = {0};
        helper.onEachTick(() -> {
            if (TestSuits.areaTicking(helper, at)) {
                step.accept(++age[0]);
            }
        });
    }

    private static SuitShellEntity shell(ServerPlayer owner, String id, Vec3 at) {
        SuitDefinition suit = TestSuits.suit(id);
        SuitShellEntity shell = SuitShellEntity.forSuit(owner.serverLevel(), suit, TestSuits.items(suit), at, 0.0F, null, owner.getUUID());
        owner.serverLevel().addFreshEntity(shell);
        return shell;
    }

    private static boolean stuck(SuitShellEntity shell) {
        AABB body = shell.getBoundingBox().deflate(0.1);
        return !shell.level().noCollision(null, body);
    }

    private static void box(ServerLevel level, BlockPos from, BlockPos to) {
        for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
            boolean edge = pos.getX() == from.getX() || pos.getX() == to.getX() || pos.getY() == from.getY() || pos.getY() == to.getY() || pos.getZ() == from.getZ() || pos.getZ() == to.getZ();
            level.setBlock(pos, (edge ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 2);
        }
    }

    /** The place in the formation is inside the rock on both sides: they stay in the tunnel with their owner. */
    @GameTest(template = "empty", timeoutTicks = 700)
    public static void theLegionStaysOutOfTheRock(GameTestHelper helper) {
        Vec3 origin = TestSuits.remote(helper, 123);
        BlockPos feet = BlockPos.containing(origin);
        ServerLevel level = helper.getLevel();
        for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-9, -3, -12), feet.offset(9, 8, 40))) {
            boolean hollow = Math.abs(pos.getX() - feet.getX()) <= 2 && pos.getY() >= feet.getY() && pos.getY() < feet.getY() + 5 && pos.getZ() > feet.getZ() - 12 && pos.getZ() < feet.getZ() + 40;
            level.setBlock(pos, (hollow ? Blocks.AIR : Blocks.STONE).defaultBlockState(), 2);
        }

        ServerPlayer owner = TestSuits.player(helper);
        TestSuits.wear(owner, TestSuits.suit("mark_3"), SuitPiece.BODY.toArray(new SuitPiece[0]));
        owner.setPos(origin);
        StarkPlayerData data = StarkPlayerData.get(owner).orElseThrow(() -> new IllegalStateException("no data"));
        List<SuitShellEntity> suits = new ArrayList<>();
        for (String id : new String[]{"mark_7", "mark_17", "mark_24", "mark_42"}) {
            SuitShellEntity shell = shell(owner, id, origin.add(suits.size() % 2 * 1.6 - 0.8, 0.1, -3.0 - suits.size()));
            shell.follow(suits.size());
            suits.add(shell);
        }

        int[] inside = {0};
        run(helper, origin, t -> {
            owner.setPos(origin.add(0.0, 1.0, Math.min(26.0, Math.max(0, t - 40) * 0.25)));
            owner.setOnGround(false);
            owner.getAbilities().flying = true;
            FlightServer.tick(owner, data);
            inside[0] += (int)suits.stream().filter(NoteSuitTests::stuck).count();
            if (t == 200) {
                double far = suits.stream().mapToDouble(shell -> shell.distanceTo(owner)).max().orElse(0.0);
                suits.forEach(SuitShellEntity::discard);
                owner.discard();
                check(inside[0] == 0, "ticks spent in the rock: " + inside[0]);
                check(far < 12.0, "left behind by " + far);
                helper.succeed();
            }
        });
    }

    /** Around a corner and through a door: the way there is flown, not cut through the wall. */
    @GameTest(template = "empty", timeoutTicks = 900)
    public static void aGuardGoesThroughTheDoor(GameTestHelper helper) {
        Vec3 origin = TestSuits.remote(helper, 124);
        BlockPos feet = BlockPos.containing(origin);
        ServerLevel level = helper.getLevel();
        box(level, feet.offset(-6, -1, -6), feet.offset(6, 5, 6));
        for (int y = 0; y < 3; y++) {
            level.removeBlock(feet.offset(6, y, 4), false);
            level.removeBlock(feet.offset(6, y, 3), false);
        }

        ServerPlayer owner = TestSuits.player(helper);
        owner.setPos(origin);
        SuitShellEntity shell = shell(owner, "mark_7", origin.add(13.0, 1.0, -4.0));
        shell.guard(origin.add(-3.0, 0.0, -3.0));
        int[] inside = {0};
        String[] where = {""};
        run(helper, origin, t -> {
            if (stuck(shell)) {
                inside[0]++;
                where[0] += " " + t + ":" + shell.position().subtract(origin);
            }

            boolean there = shell.position().distanceTo(origin.add(-3.0, 0.0, -3.0)) < 1.5;
            if (there || t > 400) {
                double left = shell.position().distanceTo(origin.add(-3.0, 0.0, -3.0));
                shell.discard();
                owner.discard();
                check(inside[0] == 0, "ticks spent in the wall: " + inside[0] + where[0]);
                check(there, "never arrived, still " + left + " away");
                helper.succeed();
            }
        });
    }

    /** From wherever around the room, the roof too, there is a way to the door; into a room without one there is none. */
    @GameTest(template = "empty", timeoutTicks = 700)
    public static void theDoorIsFoundFromEverywhere(GameTestHelper helper) {
        Vec3 origin = TestSuits.remote(helper, 131);
        BlockPos feet = BlockPos.containing(origin);
        ServerLevel level = helper.getLevel();
        box(level, feet.offset(-6, -1, -6), feet.offset(6, 5, 6));
        for (int y = 0; y < 3; y++) {
            level.removeBlock(feet.offset(6, y, 4), false);
            level.removeBlock(feet.offset(6, y, 3), false);
        }

        ServerPlayer owner = TestSuits.player(helper);
        SuitDefinition suit = TestSuits.suit("mark_7");
        SuitShellEntity shell = SuitShellEntity.forSuit(level, suit, TestSuits.items(suit), origin, 0.0F, null, owner.getUUID());
        Vec3 goal = origin.add(-3.0, 1.0, -3.0);
        run(helper, origin, t -> {
            if (t != 1) {
                return;
            }

            StringBuilder without = new StringBuilder();
            int tried = 0;
            long start = System.nanoTime();
            for (int x = -9; x <= 9; x += 3) {
                for (int z = -9; z <= 9; z += 3) {
                    for (int y = Math.max(Math.abs(x), Math.abs(z)) > 7 ? 1 : 7; y <= 7; y += 3) {
                        tried++;
                        if (AirPath.find(shell, origin.add(x, y, z), goal).isEmpty()) {
                            without.append(" ").append(x).append(",").append(y).append(",").append(z);
                        }
                    }
                }
            }

            long each = (System.nanoTime() - start) / 1000L / tried;
            com.starksolution.StarkSolution.LOGGER.info("AIRPATH {} searches, {} us each, none from:{}", tried, each, without);
            check(without.isEmpty(), "no way from" + without);
            for (int y = 0; y < 3; y++) {
                level.setBlockAndUpdate(feet.offset(6, y, 4), Blocks.STONE.defaultBlockState());
                level.setBlockAndUpdate(feet.offset(6, y, 3), Blocks.STONE.defaultBlockState());
            }

            check(AirPath.find(shell, origin.add(-3.0, 7.0, -3.0), goal).isEmpty(), "a way into a closed room");
            owner.discard();
            helper.succeed();
        });
    }

    /** Whoever fights in a small room circles inside of it. */
    @GameTest(template = "empty", timeoutTicks = 700)
    public static void aFightInARoomStaysInTheRoom(GameTestHelper helper) {
        Vec3 origin = TestSuits.remote(helper, 125);
        BlockPos feet = BlockPos.containing(origin);
        box(helper.getLevel(), feet.offset(-5, -1, -5), feet.offset(5, 5, 5));
        ServerPlayer owner = TestSuits.player(helper);
        owner.setPos(origin.add(3.0, 0.0, 3.0));
        Ravager foe = TestSuits.target(owner, 0.0, 0.0);
        foe.setPos(origin.add(-3.0, 0.0, -3.0));
        SuitShellEntity shell = shell(owner, "mark_7", origin.add(2.0, 0.5, 2.0));
        shell.guard(origin.add(2.0, 0.0, 2.0));
        int[] inside = {0};
        run(helper, origin, t -> {
            foe.setHealth(foe.getMaxHealth());
            inside[0] += stuck(shell) ? 1 : 0;
            if (t == 240) {
                shell.discard();
                foe.discard();
                owner.discard();
                check(inside[0] == 0, "ticks spent in the wall: " + inside[0]);
                helper.succeed();
            }
        });
    }

    /** Nanites or not: forty damage, then it breaks and has to recharge. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void everyShieldIsTheSame(GameTestHelper helper) {
        String[][] suits = {{"mark_33", "energy_shield"}, {"mark_46", "energy_shield"}, {"mark_49", "energy_shield"}, {"mark_85", "nano_shield"}, {"bleeding_edge", "nano_shield"}};
        List<ServerPlayer> players = new ArrayList<>();
        List<LivingEntity> foes = new ArrayList<>();
        for (int i = 0; i < suits.length; i++) {
            // Forge's fake players cannot be hurt.
            ServerPlayer player = TestSuits.rider(helper);
            player.setPos(helper.absoluteVec(new Vec3(0.5, 3000.0 + 12 * i, 0.5)));
            player.setYRot(0.0F);
            player.setYHeadRot(0.0F);
            TestSuits.wear(player, TestSuits.suit(suits[i][0]), SuitPiece.BODY.toArray(new SuitPiece[0]));
            players.add(player);
            foes.add(TestSuits.target(player, 3.0, 0.0));
        }

        AbilityTests.run(helper, players.get(0), age -> {
            for (int i = 1; i < players.size(); i++) {
                TestSuits.tick(players.get(i));
            }

            if (age != 70) {
                return;
            }

            for (int i = 0; i < suits.length; i++) {
                ServerPlayer player = players.get(i);
                String name = suits[i][0] + ": ";
                SuitDefinition suit = TestSuits.suit(suits[i][0]);
                ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
                NanoShieldAbility shield = (NanoShieldAbility)ModAbilities.get(new ResourceLocation("starkarmory", suits[i][1]));
                DamageSource blow = helper.getLevel().damageSources().mobAttack(foes.get(i));
                TestSuits.use(player, suits[i][1]);
                float before = player.getHealth();
                player.hurt(blow, 30.0F);
                near(before, player.getHealth(), name + "health behind the shield");
                near(10.0, shield.left(suit, chest, helper.getLevel().getGameTime()), name + "left");
                player.hurt(blow, 30.0F);
                check(!AbilityToggles.isOn(chest, shield), name + "still up after 60 damage");
                TestSuits.use(player, suits[i][1]);
                check(!AbilityToggles.isOn(chest, shield), name + "up again without a recharge");
            }

            players.forEach(ServerPlayer::discard);
            foes.forEach(LivingEntity::discard);
            helper.succeed();
        });
    }

    /** A ball of light grows between the hands, then goes; it hits who stands close to the target too, and needs both hands. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void thePulseGrowsBetweenTheHands(GameTestHelper helper) {
        ServerPlayer player = TestSuits.duelist(helper, "mark_47", 3100);
        LivingEntity target = TestSuits.target(player, 10.0, 0.0);
        LivingEntity beside = TestSuits.target(player, 10.0, 2.6);
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        float[] size = new float[2];
        AbilityTests.run(helper, player, age -> {
            if (age == 5) {
                SuitAssembly.setLaunched(chest, SuitPiece.LEFT_GLOVE, true);
                TestSuits.use(player, "twin_pulse");
            } else if (age == 12) {
                check(balls(player).isEmpty(), "fired with one hand");
                SuitAssembly.setLaunched(chest, SuitPiece.LEFT_GLOVE, false);
                TestSuits.use(player, "twin_pulse");
            } else if (age == 15 || age == 23) {
                List<RepulsorBlastEntity> balls = balls(player);
                check(balls.size() == 1 && balls.get(0).position().distanceTo(player.getEyePosition()) < 2.0, "nothing between the hands: " + balls.size());
                size[age == 15 ? 0 : 1] = balls.get(0).size();
            } else if (age == 45) {
                check(size[1] > size[0] * 1.5F, "does not grow: " + size[0] + ", " + size[1]);
                near(20.0, TestSuits.lost(target), "damage");
                check(TestSuits.lost(beside) > 3.0F, "the one beside took " + TestSuits.lost(beside));
                AbilityTests.done(helper, player, target, beside);
            }
        });
    }

    private static List<RepulsorBlastEntity> balls(ServerPlayer player) {
        return player.level().getEntitiesOfClass(RepulsorBlastEntity.class, player.getBoundingBox().inflate(30.0));
    }

    private static DressingPlatformBlockEntity[] row(GameTestHelper helper, int height, int size) {
        BlockPos first = helper.absolutePos(new BlockPos(2, height, 2));
        TestSuits.keepLoaded(helper, first.getCenter());
        DressingPlatformBlockEntity[] row = new DressingPlatformBlockEntity[size];
        for (int i = 0; i < size; i++) {
            BlockPos at = first.offset(3 * i, 0, 0);
            ModBlocks.DRESSING_PLATFORM.get().build(helper.getLevel(), at, Direction.NORTH);
            row[i] = (DressingPlatformBlockEntity)helper.getLevel().getBlockEntity(at);
            row[i].energy().set(DressingPlatformBlockEntity.CAPACITY);
        }

        return row;
    }

    private static void load(DressingPlatformBlockEntity platform, String suit) {
        NonNullList<ItemStack> items = TestSuits.items(TestSuits.suit(suit));
        for (EquipmentSlot slot : SuitRack.SLOTS) {
            platform.rack().set(slot, items.get(SuitRack.index(slot)));
        }
    }

    /** With several suits under the floor the player decides which goes on: the first put in or the last left. */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void theMachineTakesTheChosenOrder(GameTestHelper helper) {
        DressingPlatformBlockEntity[] first = row(helper, 130, 3);
        DressingPlatformBlockEntity[] last = row(helper, 140, 3);
        last[1].setLastFirst(true);
        String[] order = {"mark_4", "mark_6", "mark_2"};
        int[] places = {1, 2, 0};
        ServerPlayer[] players = new ServerPlayer[2];
        helper.onEachTick(() -> {
            long tick = helper.getTick();
            if (tick % 4 == 0 && tick / 4 >= 1 && tick / 4 <= 3) {
                int i = (int)(tick / 4) - 1;
                load(first[places[i]], order[i]);
                load(last[places[i]], order[i]);
            } else if (tick == 20) {
                check(last[0].lastFirst() && !first[0].lastFirst(), "the choice is not that of the whole row");
                for (int i = 0; i < 2; i++) {
                    players[i] = TestSuits.player(helper);
                    players[i].setGameMode(GameType.SURVIVAL);
                    players[i].setPos((i == 0 ? first : last)[1].floor());
                }
            }

            if (tick > 20) {
                SuitDefinition a = SuitCapabilities.wornSuit(players[0]);
                SuitDefinition b = SuitCapabilities.wornSuit(players[1]);
                if (a != null && b != null && !first[0].working() && !last[0].working()) {
                    check(a.id().equals("mark_4"), "first put in: " + a.id());
                    check(b.id().equals("mark_2"), "last left: " + b.id());
                    players[0].discard();
                    players[1].discard();
                    helper.succeed();
                }
            }
        });
    }

    /** What only the machine screws on, only the machine takes off, in creative too; then it can send it home. */
    @GameTest(template = "empty", timeoutTicks = 900)
    public static void onlyTheMachineTakesItOff(GameTestHelper helper) {
        DressingPlatformBlockEntity[] row = row(helper, 150, 2);
        ServerPlayer player = TestSuits.player(helper);
        player.getInventory().add(new ItemStack(ModItems.ARMORY_TABLET.get()));
        ServerLevel level = helper.getLevel();
        BlockPos hall = row[0].getBlockPos().offset(0, 0, 9);
        BlockPos.betweenClosed(hall.offset(-3, -1, -5), hall.offset(3, -1, 3)).forEach(pos -> level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState()));
        level.setBlock(hall, ModBlocks.HALL_OF_ARMOR.get().defaultBlockState(), 3);
        ArmorySavedData data = ArmorySavedData.get(player.server);
        data.hallOwner(net.minecraft.core.GlobalPos.of(level.dimension(), hall), player.getUUID(), false);
        SuitDefinition suit = TestSuits.suit("mark_3");
        ArmoryRecord record = data.create(UUID.randomUUID(), player.getUUID(), suit);
        TestSuits.wear(player, suit);
        for (EquipmentSlot slot : SuitRack.SLOTS) {
            ItemStack piece = TestSuits.items(suit).get(SuitRack.index(slot));
            SuitIds.stamp(piece, record.id());
            player.setItemSlot(slot, piece);
        }

        record.setWorn(player.getUUID(), level.dimension(), player.blockPosition());
        record.setHome(net.minecraft.core.GlobalPos.of(level.dimension(), hall));
        for (GameType mode : new GameType[]{GameType.SURVIVAL, GameType.CREATIVE}) {
            player.setGameMode(mode);
            for (int slot = 5; slot < 9; slot++) {
                check(!player.inventoryMenu.getSlot(slot).mayPickup(player), "comes off by hand in " + mode.getName() + ", slot " + slot);
            }
        }

        player.setGameMode(GameType.SURVIVAL);
        player.setPos(row[0].floor());
        check(row[1].wishHome(player), "the machine refuses");
        helper.succeedWhen(() -> {
            check(SuitCapabilities.wornSuit(player) == null, "still on");
            check(record.state() == ArmoryState.HALL && record.pos().equals(hall), "not home: " + record.state() + " " + record.pos());
            check(row[0].rack().isEmpty() && row[1].rack().isEmpty(), "still under the floor");
            AssistantTests.end(helper, player);
        });
    }

    /** The key calls the suit used last, not only nanites. */
    @GameTest(template = "empty")
    public static void theKeyCallsTheLastSuit(GameTestHelper helper) {
        ServerPlayer owner = TestSuits.rider(helper);
        owner.setPos(helper.absoluteVec(new Vec3(2.5, 1.0, 2.5)));
        owner.getInventory().add(new ItemStack(ModItems.ARMORY_TABLET.get()));
        ArmoryRecord first = AssistantTests.stored(helper, owner, "mark_7", new BlockPos(0, 1, 0));
        ArmoryRecord last = AssistantTests.stored(helper, owner, "mark_9", new BlockPos(4, 1, 0));
        StarkPlayerData.get(owner).ifPresent(data -> {
            data.setImplant(true);
            data.setLastSuit(last.id());
        });
        RecallService.callKey(owner);
        check(first.state() == ArmoryState.HALL, "the wrong one came");
        check(last.state() != ArmoryState.HALL, "nothing came");
        AssistantTests.end(helper, owner);
    }

    /** One click picks one, CTRL adds or takes away, SHIFT takes everything in between. */
    @GameTest(template = "empty")
    public static void theTablePicksLikeAFileList(GameTestHelper helper) {
        List<UUID> rows = java.util.stream.IntStream.range(0, 6).mapToObj(i -> new UUID(0L, i)).toList();
        Set<UUID> chosen = new LinkedHashSet<>();
        UUID anchor = Selection.click(rows, chosen, rows.get(1), null, false, false);
        check(chosen.equals(Set.of(rows.get(1))), "one click: " + chosen);
        anchor = Selection.click(rows, chosen, rows.get(3), anchor, true, false);
        check(chosen.equals(Set.of(rows.get(1), rows.get(3))), "ctrl: " + chosen);
        anchor = Selection.click(rows, chosen, rows.get(5), anchor, false, true);
        check(chosen.equals(Set.of(rows.get(3), rows.get(4), rows.get(5))), "shift: " + chosen);
        anchor = Selection.click(rows, chosen, rows.get(2), anchor, false, true);
        check(chosen.equals(Set.of(rows.get(2), rows.get(3))), "shift the other way, from the same start: " + chosen);
        anchor = Selection.click(rows, chosen, rows.get(0), anchor, true, false);
        anchor = Selection.click(rows, chosen, rows.get(2), anchor, true, false);
        check(chosen.equals(Set.of(rows.get(3), rows.get(0))), "ctrl again: " + chosen);
        Selection.click(rows, chosen, rows.get(3), anchor, false, false);
        check(chosen.equals(Set.of(rows.get(3))), "a plain click starts over: " + chosen);
        helper.succeed();
    }
}
