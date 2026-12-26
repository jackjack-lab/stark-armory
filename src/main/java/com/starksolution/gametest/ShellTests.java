package com.starksolution.gametest;

import static com.starksolution.gametest.TestSuits.check;

import com.starksolution.entity.ShellMode;
import com.starksolution.entity.SuitShellEntity;
import com.starksolution.entity.ai.Spacing;
import com.starksolution.suit.SuitCapabilities;
import com.starksolution.suit.SuitDefinition;
import com.starksolution.recall.SuitPiece;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Called suits: landing, opening, being walked into. And no two suits on the same spot. */
@GameTestHolder("starkarmory_b")
@PrefixGameTestTemplate(false)
public final class ShellTests {
    private static Vec3 platform(GameTestHelper helper, int place, int radius, boolean walls) {
        Vec3 origin = TestSuits.remote(helper, place);
        BlockPos center = BlockPos.containing(origin).below();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, 0, -radius), center.offset(radius, walls ? 4 : 0, radius))) {
            boolean edge = Math.max(Math.abs(pos.getX() - center.getX()), Math.abs(pos.getZ() - center.getZ())) == radius;
            if (pos.getY() == center.getY() || edge) {
                helper.getLevel().setBlock(pos, Blocks.STONE.defaultBlockState(), 2);
            }
        }

        return origin;
    }

    private static void run(GameTestHelper helper, Vec3 origin, IntConsumer body) {
        int[] tick = {0};
        helper.onEachTick(() -> {
            if (TestSuits.areaTicking(helper, origin)) {
                body.accept(++tick[0]);
            }
        });
    }

    private static SuitShellEntity shell(ServerLevel level, String id, Vec3 at, ServerPlayer owner) {
        SuitDefinition suit = TestSuits.suit(id);
        SuitShellEntity shell = SuitShellEntity.forSuit(level, suit, TestSuits.items(suit), at, 0.0F, null, owner.getUUID());
        level.addFreshEntity(shell);
        return shell;
    }

    /** Flies in, lands in front, opens; standing next to it does nothing, walking into it puts it on. */
    @GameTest(template = "empty", timeoutTicks = 1500)
    public static void calledSuitIsWalkedInto(GameTestHelper helper) {
        Vec3 origin = platform(helper, 0, 8, false);
        ServerPlayer player = TestSuits.player(helper);
        player.setPos(origin);
        SuitShellEntity shell = shell(helper.getLevel(), "mark_7", origin.add(0.0, 5.0, 12.0), player);
        shell.flyTo(player, false, 0);
        int[] opened = {0};
        run(helper, origin, t -> {
            if (opened[0] == 0) {
                // Looking around while it approaches must not matter.
                player.setYRot(t % 40 - 20);
                if (shell.mode() == ShellMode.OPEN) {
                    opened[0] = t;
                }

                check(t < 200, "never landed: " + shell.position().subtract(origin));
            } else {
                int age = t - opened[0];
                if (age == 40) {
                    check(shell.mode() == ShellMode.OPEN && shell.distanceTo(player) > 1.5, "it should wait, open: " + shell.mode());
                    player.setPos(shell.position().add(0.3, 0.0, 0.3));
                } else if (age == 44) {
                    check(shell.mode() == ShellMode.CLOSING, "it does not close around the pilot: " + shell.mode());
                    player.setPos(player.position().add(1.0, 0.0, 0.0));
                } else if (age == 60) {
                    check(shell.isRemoved(), "the shell is still there");
                    check(SuitCapabilities.fullSuit(player) == TestSuits.suit("mark_7"), "the suit is not on");
                    player.discard();
                    helper.succeed();
                }
            }
        });
    }

    /** Whoever keeps walking stays inside: the clients know who it is, and the suit is on before the open one is gone. */
    @GameTest(template = "empty", timeoutTicks = 1500)
    public static void theSuitShutsAroundAWalkingPilot(GameTestHelper helper) {
        Vec3 origin = platform(helper, 2, 8, false);
        ServerPlayer player = TestSuits.player(helper);
        player.setPos(origin);
        SuitShellEntity shell = shell(helper.getLevel(), "mark_7", origin.add(0.0, 0.0, 2.5), player);
        boolean[] seen = new boolean[1];
        run(helper, origin, t -> {
            if (t == 1) {
                shell.openFor(player);
            } else if (t >= 30 && !shell.isRemoved()) {
                player.setPos(player.position().add(0.0, 0.0, 0.215));
                if (shell.mode() == ShellMode.CLOSING) {
                    seen[0] = true;
                    check(shell.pilot() == player, "the clients do not know who is inside: " + shell.pilot());
                } else {
                    check(shell.pilot() == null, "somebody inside before closing");
                }
            } else if (shell.isRemoved()) {
                check(seen[0], "never closed");
                check(SuitCapabilities.fullSuit(player) == TestSuits.suit("mark_7"), "the suit is not on");
                player.discard();
                helper.succeed();
            }
        });

        // Drawn: from where it stood to around the pilot, never behind, and there to stay.
        Vec3 stood = new Vec3(0.0, 0.0, 0.75);
        for (float age = 0.0F; age <= 9.0F; age += 0.25F) {
            Vec3 pilot = new Vec3(0.0, 0.0, 0.215 * age);
            Vec3 drawn = pilot.add(SuitShellEntity.shutting(stood, age));
            check(drawn.z >= pilot.z - 0.001 && drawn.z <= pilot.z + 0.751, "pilot at " + pilot.z + ", suit at " + drawn.z);
            check(age < 2.0F || drawn.distanceTo(pilot) < 0.001, "still " + drawn.distanceTo(pilot) + " off after " + age);
        }
    }

    /** Walking into another suit while wearing one swaps them. */
    @GameTest(template = "empty", timeoutTicks = 1500)
    public static void walkingIntoAnotherSuitSwaps(GameTestHelper helper) {
        Vec3 origin = platform(helper, 1, 8, false);
        ServerPlayer player = TestSuits.player(helper);
        player.setPos(origin);
        TestSuits.wear(player, TestSuits.suit("mark_9"), SuitPiece.BODY.toArray(new SuitPiece[0]));
        SuitShellEntity shell = shell(helper.getLevel(), "mark_7", origin.add(0.0, 0.0, 2.5), player);
        run(helper, origin, t -> {
            if (t == 1) {
                shell.openFor(player);
            } else if (t == 30) {
                player.setPos(shell.position());
            } else if (t == 40) {
                check(SuitCapabilities.fullSuit(player) == TestSuits.suit("mark_7"), "not swapped");
                List<SuitShellEntity> left = helper.getLevel().getEntitiesOfClass(SuitShellEntity.class, player.getBoundingBox().inflate(6.0));
                check(left.size() == 1 && left.get(0).suit() == TestSuits.suit("mark_9"), "the old suit is not there: " + left.size());
                left.get(0).discard();
                player.discard();
                helper.succeed();
            }
        });
    }

    /** House Party with every kind of suit, mechs included: started on the same spot, then crowded into a room, then in flight. */
    private static void crowd(GameTestHelper helper, int place, int radius, boolean walls, boolean flying) {
        Vec3 origin = platform(helper, place, radius, walls);
        com.starksolution.data.StarkPlayerData[] data = new com.starksolution.data.StarkPlayerData[1];
        ServerPlayer owner = TestSuits.player(helper);
        TestSuits.wear(owner, TestSuits.suit("mark_3"), SuitPiece.BODY.toArray(new SuitPiece[0]));
        owner.setPos(origin);
        data[0] = com.starksolution.data.StarkPlayerData.get(owner).orElseThrow(() -> new IllegalStateException("no data"));
        String[] ids = {"mark_7", "mark_17", "mark_19", "mark_24", "mark_42", "mark_35", "mark_22", "mark_16", "mark_30", "mark_36", "mark_39", "mark_44"};
        List<SuitShellEntity> suits = new ArrayList<>();
        for (int i = 0; i < ids.length; i++) {
            SuitShellEntity shell = shell(helper.getLevel(), ids[i], origin.add(i % 3 * 0.1, 0.2, -2.0), owner);
            shell.follow(i);
            suits.add(shell);
        }

        run(helper, origin, t -> {
            check(t > 1 || !helper.getLevel().isEmptyBlock(BlockPos.containing(origin).below()), "no floor");
            Vec3 at = flying ? origin.add(0.0, Math.min(6.0, t * 0.1), t > 80 ? Math.min(12.0, (t - 80) * 0.4) : 0.0) : origin;
            if (flying && t > 80) {
                owner.setYRot((t - 80) * 3.0F);
            }

            owner.setPos(at);
            owner.setOnGround(!flying);
            owner.getAbilities().flying = flying;
            com.starksolution.flight.FlightServer.tick(owner, data[0]);
            if (t > 60) {
                for (SuitShellEntity a : suits) {
                    for (SuitShellEntity b : suits) {
                        if (a.getId() < b.getId() && Math.abs(a.getY() - b.getY()) < 1.7) {
                            double flat = net.minecraft.util.Mth.length(a.getX() - b.getX(), a.getZ() - b.getZ());
                            check(flat > Spacing.gap(a, b) * 0.7, String.format("tick %d: %s and %s %.2f apart, wanted %.2f",
                                t, a.suit().id(), b.suit().id(), flat, Spacing.gap(a, b)));
                        }
                    }
                }
            }

            if (t == 220) {
                suits.forEach(SuitShellEntity::discard);
                owner.discard();
                helper.succeed();
            }
        });
    }

    @GameTest(template = "empty", timeoutTicks = 1500)
    public static void legionNeverOverlapsOnTheGround(GameTestHelper helper) {
        crowd(helper, 2, 14, false, false);
    }

    @GameTest(template = "empty", timeoutTicks = 1500)
    public static void legionNeverOverlapsInARoom(GameTestHelper helper) {
        crowd(helper, 3, 7, true, false);
    }

    @GameTest(template = "empty", timeoutTicks = 1500)
    public static void legionNeverOverlapsInFlight(GameTestHelper helper) {
        crowd(helper, 4, 14, false, true);
    }
}
