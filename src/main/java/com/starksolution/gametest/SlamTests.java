package com.starksolution.gametest;

import static com.starksolution.gametest.TestSuits.check;

import com.starksolution.data.StarkPlayerData;
import com.starksolution.flight.DiveSlam;
import com.starksolution.flight.FlightServer;
import com.starksolution.flight.FlightMix;
import com.starksolution.flight.FlightState;
import com.starksolution.recall.SuitPiece;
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

    /** A turn, and a pilot going back and forth between hovering and flying, must not be heard as steps in the engine sound. */
    @GameTest(template = "empty")
    public static void engineSoundStaysSmoothInTurns(GameTestHelper helper) {
        FlightMix straight = new FlightMix();
        FlightMix turning = new FlightMix();
        for (int tick = 0; tick < 300; tick++) {
            // Uneven steps and flickering states, as the client really sees them.
            double speed = tick < 100 ? 0.9 : 0.9 + (tick % 3 - 1) * 0.35;
            FlightState state = tick < 100 || tick % 7 > 2 ? FlightState.FLY : FlightState.HOVER;
            float[] before = levels(turning);
            straight.tick(FlightState.FLY, 0.9, 0.0F);
            turning.tick(state, speed, tick < 100 ? 0.0F : 14.0F);
            float[] after = levels(turning);
            for (int i = 0; i < after.length && tick > 100; i++) {
                check(Math.abs(after[i] - before[i]) < 0.03F, "step of " + (after[i] - before[i]) + " in value " + i + " at tick " + tick);
            }
        }

        for (int layer = 0; layer < FlightMix.LAYERS; layer++) {
            float bend = Math.abs(turning.pitch(layer) / straight.pitch(layer) - 1.0F);
            check(bend < 0.05F, "a turn bends layer " + layer + " by " + bend);
            check(straight.volume(layer) > 0.02F, "layer " + layer + " is mute in flight");
        }

        for (int tick = 0; tick < 40; tick++) {
            turning.tick(FlightState.NONE, 0.0, 0.0F);
        }

        check(turning.silent(), "the engines never go quiet");
        helper.succeed();
    }

    /** The engines do what the suit does: they swell when it gains speed, ease off when it glides, and sink with it in a brake. */
    @GameTest(template = "empty")
    public static void enginesFollowTheFlight(GameTestHelper helper) {
        FlightMix mix = new FlightMix();
        double speed = 0.7;
        for (int tick = 0; tick < 80; tick++) {
            mix.tick(FlightState.FLY, speed, 0.0F);
        }

        float[] cruise = levels(mix);
        for (int tick = 0; tick < 15; tick++) {
            mix.tick(FlightState.FLY, speed += 0.05, 0.0F);
        }

        float[] gaining = levels(mix);
        check(gaining[0] > cruise[0] * 1.2F && gaining[3] > cruise[3] * 1.06F, "speeding up is not heard: " + cruise[0] + " to " + gaining[0] + ", pitch " + cruise[3] + " to " + gaining[3]);
        for (int tick = 0; tick < 12; tick++) {
            mix.tick(FlightState.FLY, speed -= 0.03, 0.0F);
        }

        float[] gliding = levels(mix);
        check(gliding[0] < gaining[0] * 0.8F && gliding[3] < gaining[3], "easing off is not heard: " + gaining[0] + " to " + gliding[0]);
        for (int tick = 0; tick < 60; tick++) {
            mix.tick(FlightState.BOOST, speed = Math.min(2.2, speed + 0.1), 0.0F);
        }

        float[] boost = levels(mix);
        // The fire is what flies: too much air over it and the whole suit sounds like wind.
        check(boost[2] < boost[0] * 0.25F, "wind at " + boost[2] + " over a thrust of " + boost[0]);
        check(boost[1] < boost[0] * 0.25F, "turbine at " + boost[1] + " over a thrust of " + boost[0]);
        for (int tick = 0; tick < 30; tick++) {
            mix.tick(FlightState.BRAKE, speed = Math.max(0.05, speed - 0.1), 0.0F);
        }

        float[] stopped = levels(mix);
        check(stopped[0] < boost[0] * 0.6F && stopped[3] < boost[3] * 0.9F, "the brake does not wind down: " + boost[0] + " to " + stopped[0]);
        helper.succeed();
    }

    /** Thrusters off: nothing of the engines is left in a free fall, however fast it gets. */
    @GameTest(template = "empty")
    public static void aFreeFallIsSilent(GameTestHelper helper) {
        FlightMix mix = new FlightMix();
        for (int tick = 0; tick < 60; tick++) {
            mix.tick(FlightState.BOOST, 2.0, 0.0F);
        }

        for (int tick = 0; tick < 60; tick++) {
            mix.tick(FlightState.FALL, 2.0 + tick * 0.03, 0.0F);
            for (int layer = 0; layer < FlightMix.LAYERS && tick >= 15; layer++) {
                check(mix.volume(layer) < 0.01F, "layer " + layer + " at " + mix.volume(layer) + " after " + tick);
            }
        }

        helper.succeed();
    }

    private static float[] levels(FlightMix mix) {
        return new float[]{mix.volume(0), mix.volume(1), mix.volume(2), mix.pitch(0), mix.pitch(1), mix.pitch(2)};
    }
}
