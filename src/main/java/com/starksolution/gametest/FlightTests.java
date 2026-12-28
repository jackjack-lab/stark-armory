package com.starksolution.gametest;

import net.minecraft.util.Mth;
import com.starksolution.suit.SuitPoints;
import com.starksolution.flight.Jet;
import com.starksolution.flight.BodyFrame;
import net.minecraft.world.entity.EquipmentSlot;
import com.starksolution.flight.FlightModifiers;
import com.starksolution.ability.ModAbilities;
import com.starksolution.ability.AbilityToggles;
import com.starksolution.flight.Stance;
import com.starksolution.flight.Thrusters;
import com.starksolution.flight.FlightTuning;
import com.starksolution.suit.SuitDefinition;
import com.starksolution.suit.SuitCapabilities;
import com.starksolution.suit.Stabilizers;
import com.starksolution.suit.ModSuits;
import com.starksolution.flight.FlightState;
import com.starksolution.flight.BoostPhase;
import static com.starksolution.gametest.TestSuits.check;
import static com.starksolution.gametest.TestSuits.near;

import com.starksolution.ability.ArmAim;
import com.starksolution.config.CommonConfig;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.flight.Attitude;
import com.starksolution.flight.BodyLean;
import com.starksolution.flight.FlightControl;
import com.starksolution.flight.FlightModel;
import com.starksolution.flight.FlightServer;
import com.starksolution.recall.SuitPiece;
import net.minecraft.core.BlockPos;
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

    /** With the thrusters off, high up, the body lies on the wind; it gets up again before the ground, and a hop is not a fall. */
    @GameTest(template = "empty")
    public static void withoutThrustThePilotFallsBellyDown(GameTestHelper helper) {
        Pilot pilot = new Pilot(helper, "mark_7");
        pilot.player.setYRot(0.0F);
        pilot.player.setXRot(20.0F);
        pilot.tick(10, new Vec3(0.0, 0.0, 0.1));
        check(pilot.data.lean().tilt() < 20.0F, "not upright in a hover: " + pilot.data.lean().tilt());
        pilot.player.getAbilities().flying = false;
        pilot.tick(1, new Vec3(0.0, -0.1, 0.1));
        check(pilot.data.lastFlightState() == FlightState.FALL, "state " + pilot.data.lastFlightState());
        float first = pilot.data.lean().tilt();
        pilot.tick(15, new Vec3(0.0, -0.6, 0.1));
        check(pilot.data.lastFlightState() == FlightState.FALL, "stopped falling: " + pilot.data.lastFlightState());
        float tilt = pilot.data.lean().tilt();
        check(first < 40.0F && tilt > 70.0F && tilt < 100.0F, "lies at " + tilt + " after " + first);
        Vector3f belly = pilot.data.lean().world(0.0F).transform(new Vector3f(0.0F, 0.0F, 1.0F));
        check(belly.y < -0.9F, "the belly looks to " + belly);

        // Back to the thrusters: at once.
        pilot.player.getAbilities().flying = true;
        pilot.tick(1, Vec3.ZERO);
        check(pilot.data.lastFlightState() == FlightState.HOVER, "does not take off again: " + pilot.data.lastFlightState());

        // Close to the ground the feet come first.
        pilot.player.getAbilities().flying = false;
        pilot.tick(5, new Vec3(0.0, -0.5, 0.0));
        BlockPos under = pilot.player.blockPosition().below(4);
        helper.getLevel().setBlock(under, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 3);
        pilot.tick(2, new Vec3(0.0, -0.8, 0.0));
        check(pilot.data.lastFlightState() == FlightState.NONE, "belly first on the ground: " + pilot.data.lastFlightState());
        pilot.player.setPos(under.getX() + 0.5, under.getY() + 2.0, under.getZ() + 0.5);
        pilot.player.getAbilities().flying = true;
        pilot.tick(3, Vec3.ZERO);
        pilot.player.getAbilities().flying = false;
        pilot.tick(1, new Vec3(0.0, -0.1, 0.0));
        check(pilot.data.lastFlightState() != FlightState.FALL, "a hop is a fall");
        pilot.player.discard();
        helper.succeed();
    }

    /** What the suit was doing when the thrusters went off goes on: the speed fades slowly, the arms only bend the way. */
    @GameTest(template = "empty")
    public static void theFallKeepsTheSpeed(GameTestHelper helper) {
        Vec3 moved = new Vec3(1.5, 0.4, 0.0);
        for (int i = 0; i < 40; i++) {
            moved = FlightModel.fall(moved, new Vec3(0.0, moved.y - 0.08, 0.0), Vec3.ZERO);
        }

        check(moved.x > 0.9 && moved.x < 1.5, "two seconds later at " + moved.x + " of 1.5");
        near(0.4 - 40 * 0.08, moved.y, "the fall itself is not touched");
        Vec3 bent = new Vec3(1.0, 0.0, 0.0);
        for (int i = 0; i < 20; i++) {
            bent = FlightModel.fall(bent, Vec3.ZERO, new Vec3(0.0, 0.0, 1.0));
        }

        check(bent.z > 0.08 && bent.z < bent.x, "the arms bend the way by " + bent);
        Vec3 pushed = Vec3.ZERO;
        for (int i = 0; i < 400; i++) {
            pushed = FlightModel.fall(pushed, Vec3.ZERO, new Vec3(0.0, 0.0, 1.0));
        }

        check(pushed.z < 0.6, "flies without thrusters: " + pushed.z);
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

    /** Blocks a right angle carries the suit past the corner. */
    private static double corner(double speed, double slip) {
        FlightModel.Drive drive = new FlightModel.Drive(speed, 0.08, slip);
        Vec3 velocity = new Vec3(speed, 0.0, 0.0);
        double aside = 0.0;
        double least = speed;
        for (int i = 0; i < 100; i++) {
            velocity = FlightModel.thrust(velocity, new Vec3(0.0, 0.0, -1.0), 1.0, false, drive);
            aside += velocity.x;
            least = Math.min(least, velocity.length());
        }

        check(least < speed * 0.9, "a tight turn costs no speed");
        return aside;
    }

    @GameTest(template = "empty")
    public static void flyingHasInertia(GameTestHelper helper) {
        Vec3 ahead = new Vec3(1.0, 0.0, 0.0);
        double top = 0.9;
        FlightModel.Drive drive = new FlightModel.Drive(top, 0.08, 0.1);
        Vec3 velocity = ahead.scale(top);
        int glide = 0;
        while (velocity.length() * 20.0 > CommonConfig.HOVER_BELOW.get() && glide < 1000) {
            velocity = FlightModel.thrust(velocity, ahead, 0.0, false, drive);
            glide++;
        }

        check(Math.abs(glide - CommonConfig.GLIDE_TICKS.get()) < 8, "glided for " + glide + " ticks");
        double slow = corner(0.8, 0.1);
        check(corner(2.0, 0.1) > slow * 2.0, "faster is not wider");
        check(corner(0.8, 0.08) > slow && corner(0.8, 0.12) < slow, "heavy and agile suits turn alike");
        Vec3 north = new Vec3(0.0, 0.0, 1.0);
        Vec3 once = FlightModel.thrust(ahead.scale(top), north, 1.0, false, drive);
        check(once.normalize().dot(ahead) > 0.99, "the path jumps to where the pilot looks");
        // Without the key a turn still bends the glide, and a look back lets it die.
        Vec3 gliding = ahead.scale(top);
        Vec3 leaving = ahead.scale(top);
        for (int i = 0; i < 30; i++) {
            gliding = FlightModel.thrust(gliding, north, 0.0, false, drive);
            leaving = FlightModel.thrust(leaving, ahead.scale(-1.0), 0.0, false, drive);
        }

        check(gliding.normalize().dot(north) > 0.98 && gliding.length() > top * 0.4, "gliding round a corner ends at " + gliding);
        check(leaving.length() * 20.0 < CommonConfig.HOVER_BELOW.get(), "still dragged backwards at " + leaving.length() * 20.0);
        Vec3 up = new Vec3(0.0, 1.0, 0.0);
        Vec3 climb = up.scale(top);
        Vec3 dive = up.scale(-top);
        for (int i = 0; i < 60; i++) {
            climb = FlightModel.thrust(climb, up, 1.0, false, drive);
            dive = FlightModel.thrust(dive, up.scale(-1.0), 1.0, false, drive);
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
            FlightModel.Drive drive = FlightModel.drive(player, caps, true, fins);
            for (Vec3 back : new Vec3[]{new Vec3(-1.0, 0.0, 0.0), new Vec3(-1.0, 0.0, 0.05).normalize()}) {
                Vec3 velocity = new Vec3(top, 0.0, 0.0);
                int ticks = 0;
                double before = velocity.dot(back);
                while (velocity.dot(back) < top * 0.9 && ticks < 400) {
                    velocity = FlightModel.thrust(velocity, back, 1.0, false, drive);
                    check(velocity.dot(back) > before, suit.id() + " stops pushing on tick " + ticks);
                    before = velocity.dot(back);
                    ticks++;
                }

                check(ticks >= agile - 2 && ticks <= heavy + 3, suit.id() + " turned round in " + ticks + " ticks");
                least = Math.min(least, ticks);
                most = Math.max(most, ticks);
                for (int i = 0; i < 200; i++) {
                    velocity = FlightModel.thrust(velocity, back, 1.0, false, drive);
                }

                check(velocity.dot(back) > top * 0.99 && velocity.length() < top * 1.01, suit.id() + " ends at " + velocity.length() + " of " + top);
            }
        }

        com.starksolution.StarkSolution.LOGGER.info("BOOST TURN from {} to {} ticks", least, most);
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
        FlightModel.Drive drive = FlightModel.drive(pilot.player, caps, true, flight.stabilized());
        Vec3 velocity = new Vec3(0.0, 0.0, top);
        pilot.tick(3, velocity);
        pilot.player.setYRot(180.0F);
        for (int i = 0; i < 40; i++) {
            velocity = FlightModel.thrust(velocity, pilot.player.getLookAngle(), 1.0, false, drive);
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

    /** Every nanotech suit there is, whatever is added later. */
    private static java.util.List<SuitDefinition> nanotech() {
        java.util.List<SuitDefinition> suits = ModSuits.all().stream().filter(SuitDefinition::nanotech).toList();
        java.util.Set<String> ids = new java.util.TreeSet<>();
        suits.forEach(suit -> ids.add(suit.id()));
        check(ids.containsAll(java.util.List.of("bleeding_edge", "mark_50", "mark_85")), "nanotech suits: " + ids);
        return suits;
    }

    private static boolean hasMega(SuitDefinition suit) {
        return suit.abilities().contains(ModAbilities.NANO_THRUSTER.get().id());
    }

    private static void mega(ServerPlayer player, boolean on) {
        AbilityToggles.set(player.getItemBySlot(EquipmentSlot.CHEST), ModAbilities.NANO_THRUSTER.get(), on);
    }

    /** Ticks until the path is within five degrees of the sight, looking at a right angle from it. */
    private static int quarterTurn(FlightModel.Drive drive, String what) {
        Vec3 look = new Vec3(0.0, 0.0, 1.0);
        Vec3 velocity = new Vec3(drive.top(), 0.0, 0.0);
        int ticks = 0;
        while (velocity.normalize().dot(look) < Math.cos(Math.toRadians(5.0)) && ticks < 400) {
            Vec3 next = FlightModel.thrust(velocity, look, 1.0, false, drive);
            check(next.x < velocity.x && next.z > velocity.z, what + " is dragged along on tick " + ticks);
            velocity = next;
            ticks++;
        }

        return ticks;
    }

    /** Ticks until nine tenths of the top speed are back, looking the other way. */
    private static int halfTurn(FlightModel.Drive drive, String what) {
        Vec3 look = new Vec3(-1.0, 0.0, 0.0);
        Vec3 velocity = new Vec3(drive.top(), 0.0, 0.0);
        int ticks = 0;
        while (velocity.dot(look) < drive.top() * 0.9 && ticks < 400) {
            Vec3 next = FlightModel.thrust(velocity, look, 1.0, false, drive);
            check(next.dot(look) > velocity.dot(look), what + " does not push where it looks on tick " + ticks);
            velocity = next;
            ticks++;
        }

        return ticks;
    }

    /** Right angle and right round for every nanotech suit, in normal flight, in a boost and with the mega thruster. */
    @GameTest(template = "empty")
    public static void nanotechSuitsTurnInEveryFlight(GameTestHelper helper) {
        ServerPlayer player = TestSuits.player(helper);
        int shaped = 0;
        for (SuitDefinition suit : nanotech()) {
            TestSuits.wear(player, suit, SuitPiece.BODY.toArray(new SuitPiece[0]));
            SuitCapabilities caps = SuitCapabilities.of(player);
            boolean fins = Stabilizers.has(suit);
            FlightModel.Drive normal = FlightModel.drive(player, caps, false, false);
            int[] flying = {quarterTurn(normal, suit.id() + " flying"), halfTurn(normal, suit.id() + " flying")};
            FlightModel.Drive boost = FlightModel.drive(player, caps, true, fins);
            int[] boosting = {quarterTurn(boost, suit.id() + " boosting"), halfTurn(boost, suit.id() + " boosting")};
            check(flying[0] <= 30 && flying[1] <= 40, suit.id() + " flying turns in " + flying[0] + " and " + flying[1]);
            check(boosting[0] <= 25 && boosting[1] <= CommonConfig.BOOST_TURN_HEAVY.get() + 3, suit.id() + " boosting turns in " + boosting[0] + " and " + boosting[1]);
            com.starksolution.StarkSolution.LOGGER.info("NANO TURNS {} flying {} boost {}", suit.id(), java.util.Arrays.toString(flying), java.util.Arrays.toString(boosting));
            if (!hasMega(suit)) {
                continue;
            }

            shaped++;
            float before = FlightModel.speed(player, caps);
            mega(player, true);
            caps = SuitCapabilities.of(player);
            check(FlightModifiers.megaThruster(player), suit.id() + " has no mega thruster on");
            for (boolean both : new boolean[]{false, true}) {
                String what = suit.id() + " with the mega thruster" + (both ? " in a boost" : "");
                FlightModel.Drive drive = FlightModel.drive(player, caps, both, both && fins);
                int quarter = quarterTurn(drive, what);
                int half = halfTurn(drive, what);
                com.starksolution.StarkSolution.LOGGER.info("NANO TURNS {} {} {} at {} blocks per second", what, quarter, half, Math.round(drive.top() * 20.0));
                check(quarter >= 25 && quarter <= 34, what + " turns by 90 degrees in " + quarter + " ticks");
                check(half >= 54 && half <= 66, what + " turns right round in " + half + " ticks");
                check(quarter > boosting[0] && half > boosting[1], what + " turns tighter than a boost");
                Vec3 across = FlightModel.thrust(new Vec3(1.0, 0.0, 0.0), new Vec3(0.0, 0.0, 1.0), 1.0, false, drive);
                check(across.x >= 0.88 && across.x <= 0.92, what + " keeps " + across.x + " of the sideways speed");
                double start = FlightModel.thrust(Vec3.ZERO, new Vec3(0.0, 0.0, 1.0), 1.0, false, drive).z;
                double against = FlightModel.thrust(new Vec3(0.0, 0.0, -drive.top()), new Vec3(0.0, 0.0, 1.0), 1.0, false, drive).z + drive.top();
                near(3.0, against / start, what + " pushing against the motion");
                Vec3 velocity = Vec3.ZERO;
                for (int i = 0; i < 300; i++) {
                    velocity = FlightModel.thrust(velocity, new Vec3(0.0, 0.0, 1.0), 1.0, false, drive);
                }

                near(drive.top(), velocity.length(), what + " top speed");
            }

            near(before * CommonConfig.MEGA_THRUSTER_SPEED.get(), FlightModel.speed(player, caps), suit.id() + " speed with the mega thruster");
            // Folded back in flight: the extra speed fades, it does not vanish and it does not stay.
            Vec3 velocity = new Vec3(0.0, 0.0, FlightModel.speed(player, caps));
            mega(player, false);
            for (int i = 0; i < 160; i++) {
                Vec3 next = FlightModel.thrust(velocity, new Vec3(0.0, 0.0, 1.0), 1.0, false, normal);
                check(next.z > velocity.z * 0.94 && next.z <= velocity.z, suit.id() + " jumps from " + velocity.z + " to " + next.z);
                velocity = next;
            }

            check(velocity.z < before * 1.05 && velocity.z > before * 0.98, suit.id() + " ends at " + velocity.z + " of " + before);
        }

        check(shaped == 3, "suits with the mega thruster: " + shaped);
        player.discard();
        helper.succeed();
    }

    /** Normal flight, for all the suits: whoever turns is not dragged where the suit was going. */
    @GameTest(template = "empty")
    public static void everySuitTurnsInNormalFlight(GameTestHelper helper) {
        ServerPlayer player = TestSuits.player(helper);
        for (SuitDefinition suit : ModSuits.all()) {
            if (suit.mech() || !suit.stats().canFly()) {
                continue;
            }

            TestSuits.wear(player, suit, SuitPiece.BODY.toArray(new SuitPiece[0]));
            FlightModel.Drive drive = FlightModel.drive(player, SuitCapabilities.of(player), false, false);
            int quarter = quarterTurn(drive, suit.id());
            int half = halfTurn(drive, suit.id());
            check(quarter >= 12 && quarter <= 32 && half >= 18 && half <= 45, suit.id() + " turns in " + quarter + " and " + half + " ticks");
        }

        player.discard();
        helper.succeed();
    }

    /** Backwards with the mega thruster: the emergency brake, and the rocket folds back into the boots. Every nanotech suit that has it. */
    @GameTest(template = "empty")
    public static void theBrakeFoldsTheMegaThruster(GameTestHelper helper) {
        int tried = 0;
        for (SuitDefinition suit : nanotech()) {
            if (!hasMega(suit)) {
                continue;
            }

            tried++;
            Pilot pilot = new Pilot(helper, suit.id());
            FlightControl flight = pilot.data.flight();
            pilot.player.setYRot(0.0F);
            pilot.player.setXRot(0.0F);
            mega(pilot.player, true);
            SuitCapabilities caps = SuitCapabilities.of(pilot.player);
            // Below the full speed too: it is the rocket that makes it an emergency.
            Vec3 velocity = new Vec3(0.0, 0.0, FlightModel.speed(pilot.player, caps) * 0.8);
            pilot.tick(10, velocity);
            check(flight.cruising() && FlightModifiers.megaThruster(pilot.player), suit.id() + " is not flying with the mega thruster");
            flight.holdBrake(true);
            pilot.tick(1, velocity);
            check(flight.braking() && pilot.data.lastFlightState() == FlightState.BRAKE, suit.id() + ": no emergency brake, " + pilot.data.lastFlightState());
            check(!FlightModifiers.megaThruster(pilot.player), suit.id() + ": the mega thruster is still out");
            int ticks = 0;
            while (velocity.length() * 20.0 > CommonConfig.HOVER_BELOW.get() && ticks < 100) {
                velocity = FlightModel.brake(velocity, FlightModel.boostSpeed(pilot.player, caps, false), FlightModel.agility(pilot.player, caps, false), 4);
                pilot.tick(1, velocity);
                ticks++;
            }

            check(ticks < 30, suit.id() + " brakes for " + ticks + " ticks");
            pilot.tick(20, Vec3.ZERO);
            check(!flight.braking() && pilot.data.lastFlightState() == FlightState.HOVER, suit.id() + " ends in " + pilot.data.lastFlightState());
            pilot.player.discard();
        }

        check(tried == 3, "suits with the mega thruster: " + tried);
        helper.succeed();
    }

    /** Turning right round goes through standing still: the server keeps seeing a flight, normal or with the mega thruster. */
    @GameTest(template = "empty")
    public static void turningRightRoundIsStillFlying(GameTestHelper helper) {
        for (SuitDefinition suit : nanotech()) {
            for (boolean rocket : hasMega(suit) ? new boolean[]{false, true} : new boolean[]{false}) {
                Pilot pilot = new Pilot(helper, suit.id());
                pilot.player.setYRot(0.0F);
                pilot.player.setXRot(0.0F);
                mega(pilot.player, rocket);
                FlightModel.Drive drive = FlightModel.drive(pilot.player, SuitCapabilities.of(pilot.player), false, false);
                Vec3 velocity = new Vec3(0.0, 0.0, drive.top());
                pilot.tick(10, velocity);
                pilot.player.setYRot(180.0F);
                for (int i = 0; i < 70; i++) {
                    velocity = FlightModel.thrust(velocity, pilot.player.getLookAngle(), 1.0, false, drive);
                    pilot.tick(1, velocity);
                    check(pilot.data.lastFlightState() == FlightState.FLY, suit.id() + (rocket ? " (mega)" : "") + " on tick " + i + ": " + pilot.data.lastFlightState());
                }

                check(velocity.z < -drive.top() * 0.9, suit.id() + " still not going back: " + velocity);
                // Stopping while going backwards is no turn: soon it is a hover.
                pilot.player.setYRot(0.0F);
                pilot.tick(1, velocity);
                pilot.tick(30, Vec3.ZERO);
                check(pilot.data.lastFlightState() == FlightState.HOVER, suit.id() + " standing still in " + pilot.data.lastFlightState());
                pilot.player.discard();
            }
        }

        helper.succeed();
    }

    /** The closest any fire comes to the sight, in degrees: under 90 it is ahead of the eyes. */
    private static double nearestFire(BodyFrame body, Vec3 eye, Vec3 look, SuitPoints points, boolean single, float stretch, float brake) {
        double nearest = 180.0;
        for (Jet jet : Jet.of(points, Thrusters.ALL, single, stretch, brake)) {
            for (double far = 0.0; far <= 2.0; far += 0.25) {
                Vec3 at = body.point(jet.at()).add(body.direction(jet.out()).scale(far)).subtract(eye);
                nearest = Math.min(nearest, Math.toDegrees(Math.acos(Mth.clamp(at.normalize().dot(look), -1.0, 1.0))));
            }
        }

        return nearest;
    }

    /** What the eyes of the pilot meet, for every nanotech suit and every way of flying, however they look up, down or lean. */
    @GameTest(template = "empty")
    public static void fireStaysBehindThePilot(GameTestHelper helper) {
        Vec3 eye = new Vec3(0.0, 1.62, 0.0);
        double worst = 180.0;
        double outside = 180.0;
        java.util.List<SuitDefinition> suits = new java.util.ArrayList<>(nanotech());
        suits.add(TestSuits.suit("mark_7"));
        for (SuitDefinition suit : suits) {
            SuitPoints points = SuitPoints.of(suit);
            for (boolean single : hasMega(suit) ? new boolean[]{false, true} : new boolean[]{false}) {
                for (FlightState state : new FlightState[]{FlightState.FLY, FlightState.BOOST}) {
                    for (int pitch = -90; pitch <= 90; pitch += 10) {
                        Vec3 look = Vec3.directionFromRotation(pitch, 30.0F);
                        // Backwards and sideways are the first ticks of a turn; the bank is the one of the tightest.
                        for (double speed : new double[]{-2.5, -0.4, 0.0, 0.4, 1.0, 4.0}) {
                            for (float roll : new float[]{0.0F, 30.0F, -30.0F}) {
                                BodyLean lean = new BodyLean(BodyLean.targetTilt(state, Stance.FULL, pitch, speed, 7), roll);
                                worst = Math.min(worst, nearestFire(BodyFrame.inside(eye, 1.62, lean, 30.0F), eye, look, points, single, 1.0F, 0.0F));
                                outside = Math.min(outside, nearestFire(BodyFrame.of(Vec3.ZERO, lean, 30.0F), eye, look, points, single, 1.0F, 0.0F));
                            }

                            Attitude upsideDown = new Attitude(30.0F, pitch, 170.0F);
                            BodyLean free = new BodyLean(BodyLean.freeTilt(state, Stance.FULL, pitch, speed), 0.0F, upsideDown);
                            worst = Math.min(worst, nearestFire(BodyFrame.inside(eye, 1.62, free, 30.0F), eye, look, points, single, 1.0F, 0.0F));
                        }

                        // The sight flicked here from anywhere, the pose still on its way.
                        for (int from = -90; from <= 90; from += 30) {
                            BodyLean late = new BodyLean(BodyLean.targetTilt(state, Stance.FULL, from, 1.0, 7), 0.0F).aimed(from, 30.0F, pitch, false);
                            worst = Math.min(worst, nearestFire(BodyFrame.inside(eye, 1.62, late, 30.0F), eye, look, points, single, 1.0F, 0.0F));
                        }
                    }
                }
            }

            BodyLean hover = new BodyLean(BodyLean.targetTilt(FlightState.HOVER, Stance.FULL, 0.0F, 0.0, 7), 0.0F);
            double level = nearestFire(BodyFrame.inside(eye, 1.62, hover, 30.0F), eye, Vec3.directionFromRotation(0.0F, 30.0F), points, false, 0.0F, 0.0F);
            double down = nearestFire(BodyFrame.inside(eye, 1.62, hover, 30.0F), eye, Vec3.directionFromRotation(80.0F, 30.0F), points, false, 0.0F, 0.0F);
            check(level > 80.0 && down < 40.0, suit.id() + " hovering: fire at " + level + " degrees looking ahead and " + down + " looking down");
            BodyLean brake = new BodyLean(BodyLean.targetTilt(FlightState.BRAKE, Stance.FULL, 0.0F, 2.0, 7), 0.0F);
            double braking = nearestFire(BodyFrame.inside(eye, 1.62, brake, 30.0F), eye, Vec3.directionFromRotation(0.0F, 30.0F), points, false, 0.0F, 1.0F);
            check(braking < 40.0, suit.id() + " braking: no fire ahead, the nearest at " + braking);
        }

        com.starksolution.StarkSolution.LOGGER.info("FIRE nearest {} degrees from the sight, {} with the pose others see", Math.round(worst), Math.round(outside));
        check(outside < 60.0, "this test would not have seen the old mistake: " + outside);
        check(worst > 80.0, "fire at " + worst + " degrees from the sight");
        helper.succeed();
    }

    /** Past the speed of sound: one boom, not one a tick; only slowing down well under it arms the next, and never a moment later. */
    @GameTest(template = "empty")
    public static void theSoundBarrierBoomsOnce(GameTestHelper helper) {
        com.starksolution.flight.SonicBoom.Barrier barrier = new com.starksolution.flight.SonicBoom.Barrier();
        double limit = 50.0;
        long now = 0L;
        check(!barrier.passes(30.0, now++, limit), "a boom under the speed of sound");
        // A few blocks in a single tick is a short teleport, not flight.
        check(!barrier.passes(140.0, now++, limit), "a boom from one tick of a jump");
        check(!barrier.passes(30.0, now++, limit), "a boom after the jump");
        check(!barrier.passes(55.0, now++, limit), "a boom the first tick past it");
        check(barrier.passes(55.0, now++, limit), "no boom staying past it");
        for (int i = 0; i < 100; i++) {
            check(!barrier.passes(70.0, now++, limit), "a boom every tick above it");
        }

        check(!barrier.passes(45.0, now++, limit), "a boom just under it");
        check(!barrier.passes(52.0, now++, limit), "a boom dipping just under it and back");
        check(!barrier.passes(30.0, now++, limit), "a boom slowing down");
        check(!barrier.passes(60.0, now++, limit), "a boom the first tick past it again");
        check(barrier.passes(60.0, now++, limit), "no boom the second time past it");
        check(!barrier.passes(30.0, now++, limit), "a boom slowing down again");
        check(!barrier.passes(60.0, now++, limit), "a boom a moment later, first tick");
        check(!barrier.passes(60.0, now++, limit), "two booms a moment apart");
        check(!barrier.passes(500.0, now++, 0.0), "a boom with the boom turned off");
        // A pilot really flying that fast, told by the flight.
        ServerPlayer player = TestSuits.player(helper);
        com.starksolution.flight.SonicBoom.tick(player, true, new Vec3(0.0, 0.0, 3.5));
        com.starksolution.flight.SonicBoom.tick(player, true, new Vec3(0.0, 0.0, 3.5));
        check(com.starksolution.flight.SonicBoom.booms(player) == 1, "booms of a pilot at 70 blocks a second: " + com.starksolution.flight.SonicBoom.booms(player));
        com.starksolution.flight.SonicBoom.tick(player, false, new Vec3(0.0, 0.0, 3.5));
        check(com.starksolution.flight.SonicBoom.booms(player) == 1, "a boom walking");
        player.discard();
        helper.succeed();
    }

    /** A few blocks in one tick that the flight did not ask for is a teleport: no speed is left behind. A push from outside still counts. */
    @GameTest(template = "empty")
    public static void aShortTeleportLeavesNoSpeed(GameTestHelper helper) {
        Vec3 asked = new Vec3(0.0, 0.0, 2.5);
        check(com.starksolution.flight.FlightModel.travelled(new Vec3(0.0, 0.0, 2.4), asked, new Vec3(0.0, 0.0, 2.2)).equals(new Vec3(0.0, 0.0, 2.4)), "the flight itself is not kept");
        check(com.starksolution.flight.FlightModel.travelled(new Vec3(6.5, 0.5, 2.0), Vec3.ZERO, Vec3.ZERO).equals(Vec3.ZERO), "a teleport of seven blocks leaves speed behind");
        check(com.starksolution.flight.FlightModel.travelled(new Vec3(1.6, 0.2, 0.0), Vec3.ZERO, new Vec3(1.2, 0.1, 0.0)).equals(new Vec3(1.2, 0.1, 0.0)), "a blast that pushed the suit is lost");
        helper.succeed();
    }

    private FlightTests() {
    }
}
