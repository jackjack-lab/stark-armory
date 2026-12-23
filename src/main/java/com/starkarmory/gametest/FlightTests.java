package com.starkarmory.gametest;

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
        pilot.data.flight().steer(true, 180.0F);
        pilot.tick(30, Vec3.ZERO);
        Vector3f head = pilot.data.lean().world(0.0F).transform(new Vector3f(0.0F, 1.0F, 0.0F));
        check(head.y < -0.95F, "the body is not upside down: " + head);
        Vec3 palm = ArmAim.palm(pilot.player, 1.0F, false);
        near(2.0 * BodyLean.PIVOT - upright, palm.y - pilot.player.getY(), "height of the palm upside down");
        near(-side, palm.x - pilot.player.getX(), "side of the palm upside down");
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
        check(pilot.data.flight().roll(pilot.player, 1), "no roll");
        check(pilot.arrow() == ProjectileImpactEvent.ImpactResult.SKIP_ENTITY, "the roll did not throw the arrow aside");
        pilot.tick(CommonConfig.ROLL_DEFLECT_TICKS.get(), Vec3.ZERO);
        check(pilot.arrow() == ProjectileImpactEvent.ImpactResult.DEFAULT, "arrows are thrown aside for too long");
        check(pilot.data.flight().rolling(), "the roll ended early");
        pilot.tick(FlightControl.ROLL_TICKS - CommonConfig.ROLL_DEFLECT_TICKS.get(), Vec3.ZERO);
        check(!pilot.data.flight().rolling(), "the roll never ends");
        check(!pilot.data.flight().roll(pilot.player, 1), "a second roll without waiting");
        pilot.tick(CommonConfig.ROLL_COOLDOWN.get(), Vec3.ZERO);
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

    private FlightTests() {
    }
}
