package com.starkarmory.gametest;

import static com.starkarmory.gametest.TestSuits.check;

import com.starkarmory.data.StarkPlayerData;
import com.starkarmory.flight.DiveSlam;
import com.starkarmory.flight.FlightServer;
import com.starkarmory.flight.FlightState;
import com.starkarmory.recall.SuitPiece;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("starkarmory")
@PrefixGameTestTemplate(false)
public final class SlamTests {
    private static final double GROUND = 1.0;

    /** A pilot above a stone floor, moved by hand the way position packets would. */
    private static final class Pilot {
        final GameTestHelper helper;
        final ServerPlayer player;
        final StarkPlayerData data;
        final Zombie zombie;
        double height;
        int poseTicks;

        Pilot(GameTestHelper helper, double height, float pitch) {
            this.helper = helper;
            for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, 4, 0, 4)) {
                helper.setBlock(pos, Blocks.STONE);
            }

            this.zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 1, 2));
            this.player = TestSuits.player(helper);
            this.player.setXRot(pitch);
            TestSuits.wear(this.player, TestSuits.suit("mark_3"), SuitPiece.BODY.toArray(new SuitPiece[0]));
            this.data = StarkPlayerData.get(this.player).orElseThrow(() -> new IllegalStateException("no data"));
            this.height = height;
            this.move(0.0);
            this.player.getAbilities().flying = true;
        }

        void move(double dy) {
            this.height = Math.max(GROUND, this.height + dy);
            this.player.setPos(this.helper.absoluteVec(new Vec3(2.0, this.height, 2.5)));
            this.player.setOnGround(this.height <= GROUND);
            FlightServer.tick(this.player, this.data);
            if (this.data.lastFlightState() == FlightState.SLAM) {
                this.poseTicks++;
            }
        }

        void dive(double speed) {
            for (int i = 0; i < 200 && this.height > GROUND; i++) {
                this.move(-speed);
            }
        }

        boolean slammed() {
            return this.data.landingTicks() > 0;
        }

        void finish() {
            this.player.discard();
            this.zombie.discard();
            this.helper.succeed();
        }
    }

    @GameTest(template = "empty")
    public static void diveSlam(GameTestHelper helper) {
        Pilot pilot = new Pilot(helper, 20.0, 70.0F);
        float health = pilot.player.getHealth();
        pilot.dive(0.9);
        check(pilot.slammed(), "no slam at the end of the dive");
        check(pilot.poseTicks >= 4 && pilot.poseTicks <= 6, "pose ready " + pilot.poseTicks + " ticks before the impact");
        check(!pilot.player.getAbilities().flying, "still flying after the impact");
        check(pilot.player.getAbilities().mayfly, "flight cannot be switched on again");
        check(pilot.player.getHealth() == health, "the pilot got hurt");
        float left = pilot.zombie.getHealth();
        check(left < pilot.zombie.getMaxHealth(), "the zombie was not hurt");
        helper.assertBlockPresent(Blocks.STONE, new BlockPos(2, 0, 2));
        pilot.zombie.invulnerableTime = 0;
        pilot.move(0.0);
        pilot.move(0.0);
        check(pilot.zombie.getHealth() == left, "the slam went off twice");
        pilot.player.getAbilities().flying = true;
        pilot.move(0.5);
        check(pilot.data.lastFlightState() != FlightState.LANDING, "the pose holds back the next take-off");
        pilot.finish();
    }

    /** The client cuts the thrusters one tick before the server sees the ground. */
    @GameTest(template = "empty")
    public static void diveSlamSurvivesLateGround(GameTestHelper helper) {
        Pilot pilot = new Pilot(helper, 10.0, 80.0F);
        for (int i = 0; i < 9; i++) {
            pilot.move(-0.9);
        }

        pilot.player.getAbilities().flying = false;
        pilot.move(0.0);
        pilot.move(-2.0);
        check(pilot.slammed(), "slam lost when flight stopped before the ground");
        pilot.finish();
    }

    @GameTest(template = "empty")
    public static void pullingUpCancelsTheSlam(GameTestHelper helper) {
        Pilot pilot = new Pilot(helper, 8.0, 70.0F);
        for (int i = 0; i < 7; i++) {
            pilot.move(-0.9);
        }

        check(pilot.data.lastFlightState() == FlightState.SLAM, "pose not ready");
        pilot.player.setXRot(-20.0F);
        pilot.move(0.4);
        check(pilot.data.lastFlightState() != FlightState.SLAM, "pose kept while climbing");
        pilot.dive(0.3);
        check(!pilot.slammed(), "slammed after pulling up");
        pilot.finish();
    }

    @GameTest(template = "empty")
    public static void slowOrSlantedLandingStaysNormal(GameTestHelper helper) {
        Pilot slow = new Pilot(helper, 8.0, 80.0F);
        slow.dive(0.3);
        check(!slow.slammed(), "slow landing slammed");
        slow.player.discard();
        slow.zombie.discard();
        Pilot slanted = new Pilot(helper, 12.0, 30.0F);
        slanted.dive(0.9);
        check(!slanted.slammed(), "slanted landing slammed");
        check(DiveSlam.damage(1.5) > DiveSlam.damage(0.6) && DiveSlam.radius(1.5) > DiveSlam.radius(0.6), "speed does not matter");
        check(DiveSlam.damage(50.0) == DiveSlam.damage(5.0) && DiveSlam.knockback(50.0) == DiveSlam.knockback(5.0), "no cap");
        slanted.finish();
    }
}
