package com.starkarmory.gametest;

import com.starkarmory.flight.Stance;
import com.starkarmory.flight.Thrusters;
import com.starkarmory.flight.FlightTuning;
import com.starkarmory.suit.SuitDefinition;
import com.starkarmory.suit.SuitCapabilities;
import com.starkarmory.suit.Stabilizers;
import com.starkarmory.suit.ModSuits;
import com.starkarmory.flight.FlightState;
import com.starkarmory.flight.BoostPhase;
import static com.starkarmory.gametest.TestSuits.check;
import static com.starkarmory.gametest.TestSuits.near;

import com.starkarmory.ability.ArmAim;
import com.starkarmory.config.CommonConfig;
import com.starkarmory.data.StarkPlayerData;
import com.starkarmory.flight.Attitude;
import com.starkarmory.flight.BodyLean;
import com.starkarmory.flight.FlightControl;
import com.starkarmory.flight.FlightModel;
import com.starkarmory.flight.FlightServer;
import com.starkarmory.recall.SuitPiece;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@GameTestHolder("starkarmory")
@PrefixGameTestTemplate(false)
public final class FlightTests {
    /** A pilot already in the air, moved by hand the way position packets would. */
    static final class Pilot {
        final ServerPlayer player;
        final StarkPlayerData data;

        Pilot(GameTestHelper helper, String suit) {
            this.player = TestSuits.player(helper);
            this.player.setPos(helper.absoluteVec(new Vec3(2.0, 40.0, 2.0)));
            TestSuits.wear(this.player, TestSuits.suit(suit), SuitPiece.BODY.toArray(new SuitPiece[0]));
            this.data = StarkPlayerData.get(this.player).orElseThrow();
            this.tick(1, Vec3.ZERO);
            this.player.getAbilities().flying = true;
            this.tick(1, Vec3.ZERO);
        }

        void tick(int times, Vec3 step) {
            for (int i = 0; i < times; i++) {
                this.player.setPos(this.player.position().add(step));
                FlightServer.tick(this.player, this.data);
            }
        }

        /** What an arrow flying into the pilot does. */
        ProjectileImpactEvent.ImpactResult arrow() {
            Arrow arrow = EntityType.ARROW.create(this.player.level());
            arrow.setPos(this.player.position().add(0.0, 1.0, 1.0));
            arrow.setDeltaMovement(0.0, 0.0, -2.0);
            ProjectileImpactEvent.ImpactResult result = ForgeEventFactory.onProjectileImpactResult(arrow, new EntityHitResult(this.player));
            check(result == ProjectileImpactEvent.ImpactResult.DEFAULT || arrow.getDeltaMovement().z > 0.0, "the arrow still flies at the pilot");
            return result;
        }
    }

    @GameTest(template = "empty")
    public static void everyOrientationHasItsAngles(GameTestHelper helper) {
        RandomSource random = RandomSource.create(7L);
        for (int i = 0; i < 400; i++) {
            Quaternionf view = new Quaternionf((float)random.nextGaussian(), (float)random.nextGaussian(), (float)random.nextGaussian(), (float)random.nextGaussian())
                .normalize();
            Attitude attitude = Attitude.of(view);
            check(Math.abs(attitude.view().dot(view)) > 0.99999F, "orientation lost: " + attitude);
            Vec3 look = Vec3.directionFromRotation(attitude.pitch(), attitude.yaw());
            check(look.distanceTo(new Vec3(view.transform(new Vector3f(0.0F, 0.0F, 1.0F)))) < 1.0E-3, "the gaze and the view disagree");
        }

        // Through the zenith in small steps: no step may be larger than the turn itself.
        Quaternionf view = new Attitude(30.0F, -80.0F, 0.0F).view();
        for (int i = 0; i < 40; i++) {
            Quaternionf before = Attitude.of(view).view();
            view.rotateX((float)Math.toRadians(-1.0));
            check(Math.abs(Attitude.of(view).view().dot(before)) > 0.9998F, "a jump at the zenith");
        }

        near(180.0, Math.abs(Attitude.of(view).bank()), "upside down after passing the zenith");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bodyAndPalmFollowTheBank(GameTestHelper helper) {
        Pilot pilot = new Pilot(helper, "mark_7");
        pilot.player.setYRot(0.0F);
        pilot.player.setYHeadRot(0.0F);
        pilot.player.setXRot(0.0F);
        pilot.tick(30, Vec3.ZERO);
        double upright = ArmAim.palm(pilot.player, 1.0F, false).y - pilot.player.getY();
        double side = ArmAim.palm(pilot.player, 1.0F, false).x - pilot.player.getX();
        Vec3 ahead = new Vec3(0.0, 0.0, 0.8);
        pilot.tick(10, ahead);
        pilot.data.flight().steer(true, 180.0F);
        pilot.tick(30, ahead);
        Vector3f head = pilot.data.lean().world(0.0F).transform(new Vector3f(0.0F, 1.0F, 0.0F));
        check(head.y < -0.1F, "the body is not upside down: " + head);
        Vec3 palm = ArmAim.palm(pilot.player, 1.0F, false);
        check(Math.signum(palm.x - pilot.player.getX()) == -Math.signum(side), "side of the palm upside down");
        check(palm.y - pilot.player.getY() < 2.0 * BodyLean.PIVOT && upright > 0.0, "height of the palm upside down");
        pilot.player.getAbilities().flying = false;
        pilot.tick(1, Vec3.ZERO);
        check(!pilot.data.flight().free() && pilot.data.lean().attitude() == null, "free flight survived the landing");
        pilot.player.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void barrelRollThrowsArrowsAside(GameTestHelper helper) {
        Pilot pilot = new Pilot(helper, "mark_3");
        check(pilot.arrow() == ProjectileImpactEvent.ImpactResult.DEFAULT, "an arrow missed a pilot flying straight");
        Vec3 ahead = new Vec3(0.0, 0.0, 0.8);
        pilot.player.setYRot(0.0F);
        pilot.player.setXRot(0.0F);
        pilot.tick(10, ahead);
        check(pilot.data.flight().roll(pilot.player, 1), "no roll");
        check(pilot.arrow() == ProjectileImpactEvent.ImpactResult.SKIP_ENTITY, "the roll did not throw the arrow aside");
        pilot.tick(CommonConfig.ROLL_DEFLECT_TICKS.get(), ahead);
        check(pilot.arrow() == ProjectileImpactEvent.ImpactResult.DEFAULT, "arrows are thrown aside for too long");
        check(pilot.data.flight().rolling(), "the roll ended early");
        pilot.tick(FlightControl.ROLL_TICKS - CommonConfig.ROLL_DEFLECT_TICKS.get(), ahead);
        check(!pilot.data.flight().rolling(), "the roll never ends");
        check(!pilot.data.flight().roll(pilot.player, 1), "a second roll without waiting");
        pilot.tick(CommonConfig.ROLL_COOLDOWN.get(), ahead);
        check(pilot.data.flight().roll(pilot.player, -1), "no roll after waiting");
        pilot.player.getAbilities().flying = false;
        pilot.tick(CommonConfig.ROLL_COOLDOWN.get(), Vec3.ZERO);
        check(!pilot.data.flight().roll(pilot.player, 1), "a barrel roll on foot");
        pilot.player.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void turnsAreArcs(GameTestHelper helper) {
        Vec3 east = new Vec3(1.0, 0.0, 0.0);
        Vec3 velocity = Vec3.ZERO;
        double last = 0.0;
        for (int i = 0; i < 80; i++) {
            velocity = FlightModel.step(velocity, east, 0.09, 1.0);
            check(velocity.x >= last && velocity.x - last <= 0.0901, "the start is not soft");
            last = velocity.x;
        }

        check(last > 0.99, "full speed never reached: " + last);
        Vec3 north = new Vec3(0.0, 0.0, -1.0);
        int ticks = 0;
        for (; velocity.x > 0.1 && ticks < 200; ticks++) {
            velocity = FlightModel.step(velocity, north, 0.09, 1.0);
        }

        check(ticks > 8 && ticks < 40, "a right angle took " + ticks + " ticks");
        for (int i = 0; i < 120; i++) {
            velocity = FlightModel.step(velocity, Vec3.ZERO, 0.09, 1.0);
        }

        check(velocity.length() < 0.01, "the suit never stops");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void boostNeedsThreeSeconds(GameTestHelper helper) {
        Pilot pilot = new Pilot(helper, "mark_7");
        FlightControl flight = pilot.data.flight();
        int charge = CommonConfig.BOOST_CHARGE_TICKS.get();
        flight.holdBoost(true);
        pilot.tick(charge, Vec3.ZERO);
        check(flight.boost() == BoostPhase.CHARGING, "no charge after " + charge + " ticks: " + flight.boost());
        flight.holdBoost(false);
        pilot.tick(1, Vec3.ZERO);
        check(flight.boost() == BoostPhase.OFF, "letting go did not call the boost off");
        flight.holdBoost(true);
        pilot.tick(charge, Vec3.ZERO);
        check(flight.boost() == BoostPhase.CHARGING, "the charge did not start again from zero");
        pilot.tick(1, Vec3.ZERO);
        check(flight.boosting() && flight.stabilized(), "no boost, or no fins on the Mark VII");
        pilot.player.setYRot(0.0F);
        pilot.player.setXRot(0.0F);
        pilot.tick(5, new Vec3(0.0, 0.0, 1.0));
        check(flight.roll(pilot.player, 1), "no roll in a boost");
        pilot.tick(FlightControl.ROLL_TICKS, new Vec3(0.0, 0.0, 1.0));
        check(flight.roll(pilot.player, 1), "with the fins out the roll still has to wait");
        check(pilot.data.lastFlightState() == FlightState.BOOST, "state " + pilot.data.lastFlightState());
        flight.holdBoost(false);
        pilot.tick(1, Vec3.ZERO);
        check(!flight.boosting() && !flight.stabilized(), "the boost outlived the key");
        flight.holdBoost(true);
        pilot.tick(charge + 1, Vec3.ZERO);
        pilot.player.getAbilities().flying = false;
        pilot.tick(1, Vec3.ZERO);
        check(!flight.boosting(), "a boost on foot");
        pilot.player.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void boostSpeedsAndFins(GameTestHelper helper) {
        java.util.Set<String> fins = new java.util.TreeSet<>();
        for (SuitDefinition suit : ModSuits.all()) {
            float boost = suit.stats().boostSpeed();
            check(boost >= 2.2F && boost <= 3.5F, suit.id() + " boosts by " + boost);
            if (Stabilizers.has(suit)) {
                fins.add(suit.id());
                check(!suit.mech(), suit.id() + " should not be steadier");
                check(Stabilizers.of(suit).isEmpty() != suit.nanotech(), suit.id() + ": fins are for nanites only");
            }
        }

        check(
            fins.equals(new java.util.TreeSet<>(java.util.List.of(
                "mark_7", "mark_22", "mark_30", "mark_39", "mark_40", "mark_42", "mark_43", "mark_45", "mark_46", "mark_47", "mark_49", "mark_50", "mark_85"
            ))), "suits with fins: " + fins
        );
        Pilot pilot = new Pilot(helper, "mark_4");
        SuitCapabilities caps = SuitCapabilities.of(pilot.player);
        float ratio = FlightModel.boostSpeed(pilot.player, caps, false) / FlightModel.speed(pilot.player, caps);
        near(caps.suit().stats().boostSpeed(), ratio, "boost of the Mark IV");
        near(ratio * Stabilizers.SPEED, FlightModel.boostSpeed(pilot.player, caps, true) / FlightModel.speed(pilot.player, caps), "boost with fins");
        pilot.data.flight().holdBoost(true);
        pilot.tick(CommonConfig.BOOST_CHARGE_TICKS.get() + 1, Vec3.ZERO);
        check(pilot.data.flight().boosting() && !pilot.data.flight().stabilized(), "the Mark IV has no fins");
        pilot.player.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hoveringIsAlwaysUpright(GameTestHelper helper) {
        Pilot pilot = new Pilot(helper, "mark_7");
        FlightControl flight = pilot.data.flight();
        pilot.player.setYRot(0.0F);
        pilot.player.setXRot(0.0F);
        pilot.tick(10, new Vec3(0.0, 0.0, 0.42));
        check(!flight.cruising(), "flying at 8 blocks per second, coming from a hover");
        flight.steer(true, 180.0F);
        pilot.tick(30, new Vec3(0.0, 0.0, 0.3));
        check(!flight.free() && flight.attitude(pilot.player) == null && pilot.data.lean().attitude() == null, "upside down in a hover");
        check(!flight.roll(pilot.player, 1), "a barrel roll in a hover");
        pilot.tick(20, new Vec3(0.0, 0.7, 0.0));
        check(!flight.cruising(), "going straight up is not flying");
        pilot.tick(10, new Vec3(0.0, 0.0, 0.6));
        check(flight.cruising(), "not flying at 12 blocks per second");
        pilot.tick(10, new Vec3(0.0, 0.0, 0.42));
        check(flight.cruising(), "no gap between the two speeds");
        flight.steer(true, 180.0F);
        pilot.tick(1, new Vec3(0.0, 0.0, 0.42));
        check(flight.free() && flight.attitude(pilot.player) != null, "no flying upside down at speed");
        for (int i = 0; i < 40; i++) {
            flight.steer(true, 180.0F);
            pilot.tick(1, new Vec3(0.0, 0.0, 0.1));
        }

        check(!flight.free() && !flight.cruising(), "still flying after slowing down");
        flight.steer(false, 0.0F);
        pilot.tick(30, Vec3.ZERO);
        check(flight.attitude(pilot.player) == null && pilot.data.lean().attitude() == null, "never upright again");
        pilot.player.discard();
        helper.succeed();
    }

    /** Ticks to turn the path by a right angle at this speed. */
    private static int rightAngle(double speed, double agility) {
        Vec3 velocity = new Vec3(speed, 0.0, 0.0);
        Vec3 north = new Vec3(0.0, 0.0, -1.0);
        int ticks = 0;
        while (velocity.normalize().dot(north) < 0.98 && ticks < 1000) {
            velocity = FlightModel.fly(velocity, north, 1.0, false, speed, 0.08, agility);
            ticks++;
        }

        check(velocity.length() < speed, "a tight turn costs no speed");
        return ticks;
    }

    @GameTest(template = "empty")
    public static void flyingHasInertia(GameTestHelper helper) {
        Vec3 ahead = new Vec3(1.0, 0.0, 0.0);
        double top = 0.9;
        Vec3 velocity = ahead.scale(top);
        int glide = 0;
        while (velocity.length() * 20.0 > CommonConfig.HOVER_BELOW.get() && glide < 1000) {
            velocity = FlightModel.fly(velocity, ahead, 0.0, false, top, 0.08, 1.0);
            glide++;
        }

        check(Math.abs(glide - CommonConfig.GLIDE_TICKS.get()) < 8, "glided for " + glide + " ticks");
        int slow = rightAngle(0.8, 1.0);
        int fast = rightAngle(2.0, 1.0);
        check(fast * 2.0 > slow * 0.8 * 1.5 && fast > slow, "faster is not wider: " + slow + " and " + fast);
        check(rightAngle(0.8, 0.6) > slow && rightAngle(0.8, 1.6) < slow, "heavy and agile suits turn alike");
        Vec3 once = FlightModel.fly(ahead.scale(top), new Vec3(0.0, 0.0, 1.0), 1.0, false, top, 0.08, 1.0);
        check(once.normalize().dot(ahead) > 0.99, "the path jumps to where the pilot looks");
        Vec3 up = new Vec3(0.0, 1.0, 0.0);
        Vec3 climb = up.scale(top);
        Vec3 dive = up.scale(-top);
        for (int i = 0; i < 60; i++) {
            climb = FlightModel.fly(climb, up, 1.0, false, top, 0.08, 1.0);
            dive = FlightModel.fly(dive, up.scale(-1.0), 1.0, false, top, 0.08, 1.0);
        }

        check(climb.length() < top - 0.05 && dive.length() > top + 0.05, "climb " + climb.length() + ", dive " + dive.length());
        check(climb.length() * 20.0 > CommonConfig.FLIGHT_ABOVE.get(), "a climb stalls");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void onlyMountedPiecesPush(GameTestHelper helper) {
        ServerPlayer player = TestSuits.player(helper);
        SuitDefinition suit = TestSuits.suit("mark_7");
        SuitPiece[] nozzles = {SuitPiece.LEFT_ARM, SuitPiece.RIGHT_ARM, SuitPiece.LEFT_BOOT, SuitPiece.RIGHT_BOOT};
        for (int mask = 0; mask < 16; mask++) {
            java.util.List<SuitPiece> worn = new java.util.ArrayList<>(java.util.List.of(SuitPiece.CHEST));
            for (int i = 0; i < 4; i++) {
                if ((mask >> i & 1) != 0) {
                    worn.add(nozzles[i]);
                }
            }

            TestSuits.wear(player, suit, worn.toArray(new SuitPiece[0]));
            Thrusters on = Thrusters.of(player);
            boolean[] lit = {on.hand(true), on.hand(false), on.foot(true), on.foot(false)};
            for (int i = 0; i < 4; i++) {
                check(lit[i] == ((mask >> i & 1) != 0), nozzles[i] + " with " + worn + ": " + lit[i]);
            }
        }

        TestSuits.wear(player, suit, SuitPiece.LEFT_BOOT, SuitPiece.RIGHT_BOOT);
        check(Thrusters.of(player).equals(new Thrusters(false, false, true, true, false)) && Stance.of(player) == Stance.BALANCE, "boots alone: " + Thrusters.of(player));
        check(Math.abs(BodyLean.targetTilt(FlightState.FLY, Stance.of(player), 0.0F, 0.9, 7)) < 6.0F, "on the boots alone the body lies down");
        TestSuits.wear(player, suit, SuitPiece.LEFT_BOOT, SuitPiece.RIGHT_BOOT, SuitPiece.LEFT_LEG, SuitPiece.RIGHT_LEG);
        check(Thrusters.of(player).equals(new Thrusters(false, false, true, true, false)) && Stance.of(player) == Stance.STEADY, "boots and legs: " + Thrusters.of(player));
        float steady = BodyLean.targetTilt(FlightState.FLY, Stance.of(player), 0.0F, 0.9, 7);
        check(steady > 15.0F && steady < 40.0F, "boots and legs lean by " + steady);
        TestSuits.wear(player, suit, SuitPiece.BODY.toArray(new SuitPiece[0]));
        check(Thrusters.of(player).equals(Thrusters.ALL) && Stance.of(player) == Stance.FULL, "the whole suit: " + Thrusters.of(player));
        near(90.0, BodyLean.targetTilt(FlightState.FLY, Stance.FULL, 0.0F, 0.9, 7), "whole suit at full speed");
        player.discard();
        helper.succeed();
    }

    /** Turning right round with the boost held, for every suit: in time, without ever stopping the boost or losing the top speed. */
    @GameTest(template = "empty")
    public static void boostTurnsRightRound(GameTestHelper helper) {
        ServerPlayer player = TestSuits.player(helper);
        int agile = CommonConfig.BOOST_TURN_AGILE.get();
        int heavy = CommonConfig.BOOST_TURN_HEAVY.get();
        int least = 1000;
        int most = 0;
        for (SuitDefinition suit : ModSuits.all()) {
            if (suit.mech() || !suit.stats().canFly()) {
                continue;
            }

            TestSuits.wear(player, suit, SuitPiece.BODY.toArray(new SuitPiece[0]));
            SuitCapabilities caps = SuitCapabilities.of(player);
            boolean fins = Stabilizers.has(suit);
            double top = FlightModel.boostSpeed(player, caps, fins);
            double agility = FlightModel.agility(player, caps, fins);
            for (Vec3 back : new Vec3[]{new Vec3(-1.0, 0.0, 0.0), new Vec3(-1.0, 0.0, 0.05).normalize()}) {
                Vec3 velocity = new Vec3(top, 0.0, 0.0);
                int ticks = 0;
                double before = velocity.dot(back);
                while (velocity.dot(back) < top * 0.9 && ticks < 400) {
                    velocity = FlightModel.boost(velocity, back, top, agility);
                    check(velocity.dot(back) > before, suit.id() + " stops pushing on tick " + ticks);
                    before = velocity.dot(back);
                    ticks++;
                }

                check(ticks >= agile - 2 && ticks <= heavy + 3, suit.id() + " turned round in " + ticks + " ticks");
                least = Math.min(least, ticks);
                most = Math.max(most, ticks);
                for (int i = 0; i < 200; i++) {
                    velocity = FlightModel.boost(velocity, back, top, agility);
                }

                check(velocity.dot(back) > top * 0.99 && velocity.length() < top * 1.01, suit.id() + " ends at " + velocity.length() + " of " + top);
            }
        }

        com.starkarmory.StarkArmory.LOGGER.info("BOOST TURN from {} to {} ticks", least, most);
        check(least < agile + 4 && most > heavy - 12, "quick and heavy suits turn alike: " + least + " and " + most);
        player.discard();
        helper.succeed();
    }

    /** The server sees the pilot come to a stop and go back: the boost goes on, with no second countdown. */
    @GameTest(template = "empty")
    public static void turningKeepsTheBoost(GameTestHelper helper) {
        Pilot pilot = new Pilot(helper, "mark_7");
        FlightControl flight = pilot.data.flight();
        pilot.player.setYRot(0.0F);
        pilot.player.setXRot(0.0F);
        flight.holdBoost(true);
        pilot.tick(CommonConfig.BOOST_CHARGE_TICKS.get() + 1, new Vec3(0.0, 0.0, 0.8));
        SuitCapabilities caps = SuitCapabilities.of(pilot.player);
        double top = FlightModel.boostSpeed(pilot.player, caps, flight.stabilized());
        double agility = FlightModel.agility(pilot.player, caps, flight.stabilized());
        Vec3 velocity = new Vec3(0.0, 0.0, top);
        pilot.tick(3, velocity);
        pilot.player.setYRot(180.0F);
        for (int i = 0; i < 40; i++) {
            velocity = FlightModel.boost(velocity, pilot.player.getLookAngle(), top, agility);
            pilot.tick(1, velocity);
            check(flight.boosting() && flight.cruising() && pilot.data.lastFlightState() == FlightState.BOOST, "tick " + i + ": " + flight.boost() + ", " + pilot.data.lastFlightState());
        }

        check(velocity.z < -top * 0.9, "still not going back: " + velocity);
        pilot.player.discard();
        helper.succeed();
    }

    /** The bank a steady turn settles on. */
    private static float bank(FlightState state, double speed, float degrees) {
        float turn = 0.0F;
        float roll = 0.0F;
        float before = 0.0F;
        for (int i = 0; i < 60; i++) {
            turn = BodyLean.turning(turn, degrees, 0.0F);
            roll = BodyLean.bank(roll, BodyLean.targetRoll(state, Stance.FULL, turn, speed));
            check(Math.abs(roll - before) < 16.0F, "the bank jumps by " + (roll - before));
            before = roll;
        }

        return roll;
    }

    @GameTest(template = "empty")
    public static void banksWithSpeedAndTightness(GameTestHelper helper) {
        float soft = bank(FlightState.FLY, 1.05, 2.4F);
        float tight = bank(FlightState.BOOST, 3.5, 8.0F);
        check(soft > 21.0F && soft < 29.0F, "a soft turn leans by " + soft);
        check(tight > 62.0F && tight <= BodyLean.MAX_BANK, "a tight turn in a boost leans by " + tight);
        near(-soft, bank(FlightState.FLY, 1.05, -2.4F), "left and right");
        check(bank(FlightState.FLY, 1.05, 5.0F) > soft + 5.0F && bank(FlightState.FLY, 1.6, 2.4F) > soft + 3.0F, "neither tightness nor speed counts");
        check(bank(FlightState.HOVER, 0.3, 10.0F) == 0.0F, "a hover leans");
        Pilot pilot = new Pilot(helper, "mark_7");
        pilot.player.setXRot(0.0F);
        float yaw = 0.0F;
        for (int i = 0; i < 40; i++) {
            pilot.player.setYRot(yaw += 2.4F);
            pilot.tick(1, pilot.player.getLookAngle().scale(1.05));
        }

        check(Math.abs(pilot.data.lean().roll() - soft) < 3.0F, "the server leans by " + pilot.data.lean().roll() + ", the screen by " + soft);
        pilot.player.discard();
        helper.succeed();
    }

    /** Ticks of emergency brake from full boost down to a hover. */
    private static int brakeTicks(ServerPlayer player, SuitCapabilities caps) {
        boolean fins = caps.full() && Stabilizers.has(caps.suit());
        double top = FlightModel.boostSpeed(player, caps, fins);
        double agility = FlightModel.agility(player, caps, fins);
        Vec3 velocity = new Vec3(0.6, 0.0, 0.8).scale(top);
        int ticks = 0;
        while (velocity.length() * 20.0 > CommonConfig.HOVER_BELOW.get() && ticks < 400) {
            Vec3 next = FlightModel.brake(velocity, top, agility, Thrusters.of(caps).count());
            check(next.normalize().dot(velocity.normalize()) > 0.999, "the brake bends the path");
            velocity = next;
            ticks++;
        }

        return ticks;
    }

    @GameTest(template = "empty")
    public static void emergencyBrakeStopsInTime(GameTestHelper helper) {
        ServerPlayer player = TestSuits.player(helper);
        int least = 1000;
        int most = 0;
        for (SuitDefinition suit : ModSuits.all()) {
            if (suit.mech() || !suit.stats().canFly()) {
                continue;
            }

            TestSuits.wear(player, suit, SuitPiece.BODY.toArray(new SuitPiece[0]));
            int ticks = brakeTicks(player, SuitCapabilities.of(player));
            check(ticks >= 13 && ticks <= 30, suit.id() + " stops in " + ticks + " ticks");
            least = Math.min(least, ticks);
            most = Math.max(most, ticks);
        }

        check(least <= 17 && most >= 22, "every suit brakes alike: " + least + " to " + most);
        SuitDefinition suit = TestSuits.suit("mark_7");
        TestSuits.wear(player, suit, SuitPiece.BODY.toArray(new SuitPiece[0]));
        int whole = brakeTicks(player, SuitCapabilities.of(player));
        TestSuits.wear(player, suit, SuitPiece.LEFT_BOOT, SuitPiece.RIGHT_BOOT);
        int boots = brakeTicks(player, SuitCapabilities.of(player));
        check(boots > whole * 1.2, "boots alone brake in " + boots + " ticks, the whole suit in " + whole);
        player.discard();
        helper.succeed();
    }

    /** The server: a brake at cruising speed is the airbrake, in a boost it is the emergency one and wins over the boost key. */
    @GameTest(template = "empty")
    public static void brakeWinsOverTheBoost(GameTestHelper helper) {
        Pilot pilot = new Pilot(helper, "mark_7");
        FlightControl flight = pilot.data.flight();
        pilot.player.setYRot(0.0F);
        pilot.player.setXRot(0.0F);
        SuitCapabilities caps = SuitCapabilities.of(pilot.player);
        pilot.tick(10, new Vec3(0.0, 0.0, FlightModel.speed(pilot.player, caps) * 0.9));
        flight.holdBrake(true);
        pilot.tick(3, new Vec3(0.0, 0.0, FlightModel.speed(pilot.player, caps) * 0.85));
        check(!flight.braking() && pilot.data.lastFlightState() == FlightState.FLY, "an emergency at cruising speed");
        flight.holdBrake(false);
        flight.holdBoost(true);
        double top = FlightModel.boostSpeed(pilot.player, caps, true);
        pilot.tick(CommonConfig.BOOST_CHARGE_TICKS.get() + 5, new Vec3(0.0, 0.0, top));
        check(flight.boosting(), "no boost to brake from");
        int before = caps.energy(pilot.player);
        flight.holdBrake(true);
        Vec3 velocity = new Vec3(0.0, 0.0, top);
        for (int i = 0; i < 8; i++) {
            velocity = FlightModel.brake(velocity, top, FlightModel.agility(pilot.player, caps, false), 4);
            pilot.tick(1, velocity);
            check(flight.braking() && !flight.boosting() && pilot.data.lastFlightState() == FlightState.BRAKE, "tick " + i + ": " + flight.boost() + ", " + pilot.data.lastFlightState());
        }

        check(before - caps.energy(pilot.player) >= CommonConfig.BRAKE_COST.get(), "the brake costs nothing");
        check(pilot.data.lean().tilt() < -25.0F, "the body does not lean back: " + pilot.data.lean().tilt());
        pilot.tick(8, Vec3.ZERO);
        check(!flight.braking() && pilot.data.lastFlightState() == FlightState.HOVER, "still braking while standing: " + pilot.data.lastFlightState());
        check(Math.abs(pilot.data.lean().tilt()) < 3.0F, "not upright after 8 ticks: " + pilot.data.lean().tilt());
        pilot.player.discard();
        helper.succeed();
    }

    private FlightTests() {
    }
}
