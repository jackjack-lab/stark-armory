package com.starksolution.client.flight;

import com.starksolution.flight.BoostKey;
import com.starksolution.flight.Thrusters;
import com.starksolution.network.BrakeInputPacket;
import com.starksolution.config.CommonConfig;
import net.minecraft.util.Mth;
import com.starksolution.flight.FlightRegime;
import com.starksolution.suit.Stabilizers;
import com.starksolution.network.BoostInputPacket;
import com.starksolution.flight.BoostPhase;
import org.joml.Vector3f;
import net.minecraft.client.Minecraft;
import com.starksolution.network.RollRequestPacket;
import com.starksolution.network.ModNetwork;
import com.starksolution.network.BarrelRollPacket;
import com.starksolution.flight.FlightTuning;
import com.starksolution.flight.FlightModel;
import com.starksolution.flight.FlightControl;
import com.starksolution.flight.Attitude;
import com.starksolution.registry.ModEffects;
import com.starksolution.suit.SuitCapabilities;
import com.starksolution.flight.FlightModifiers;
import com.starksolution.flight.FlightState;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.suit.SuitDefinition;
import com.starksolution.suit.SuitStats;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ComputeFovModifierEvent;

public final class LocalFlightController {
    private static final float BOOST_FOV = 1.22F;
    private static final int DOUBLE_TAP = 7;
    /** Ticks from no thrust to full thrust. */
    private static final double THROTTLE = 1.0 / 15.0;
    private static final FlightRegime REGIME = new FlightRegime();
    private static double thrust;
    private static Vec3 lastPosition;
    /** The movement the flight asked for last tick: moving much further than that is not flying. */
    private static Vec3 asked = Vec3.ZERO;
    /** In the air since the thrusters went off; the second one after the first tick of it. */
    private static boolean falling;
    private static boolean thrustOff;
    private static int rollTicks = FlightControl.ROLL_TICKS;
    private static Vec3 rollStep = Vec3.ZERO;
    private static Vec3 rollMoved = Vec3.ZERO;
    private static boolean leftDown;
    private static boolean rightDown;
    private static int lastTap;
    private static int sinceTap = 100;
    private static final BoostKey BOOST_KEY = new BoostKey();
    private static boolean boostHeld;
    private static boolean brakeHeld;
    private static boolean braking;
    /** After an emergency brake the suit stands still until the key comes up, instead of going backwards. */
    private static boolean stopped;

    private LocalFlightController() {
    }

    public static void tick(LocalPlayer player) {
        SuitCapabilities caps = SuitCapabilities.of(player);
        SuitDefinition suit = caps.suit();
        taps(player, caps);
        boostKey(player);
        brakeKey(player);
        FreeFlight.tick(player);
        if (suitFlightActive(player) && !caps.canFly()) {
            stagger(player);
        } else if (caps.unstableHover() && caps.energy(player) > 0 && !player.onGround() && !player.isPassenger() && !player.isFallFlying()) {
            limp(player);
        }

        if (suit != null && caps.canFly() && suitFlightActive(player)) {
            // A teleport of a few blocks is no speed to fly on with.
            Vec3 current = lastPosition == null ? player.getDeltaMovement() : FlightModel.travelled(player.position().subtract(lastPosition), asked, player.getDeltaMovement());

            lastPosition = player.position();
            // The sidestep of a roll lies on top of the flight: it leaves no speed behind.
            current = current.subtract(rollMoved);
            boolean boosted = boosting(player) && player.input.forwardImpulse >= 0.0F;
            REGIME.update(true, current, player.getLookAngle(), boosted, brakeHeld);
            boolean ramming = player.hasEffect(ModEffects.BOOST_RUN.get());
            Vec3 next;
            boolean tooHigh = player.getY() > FlightModifiers.maxAltitude(player, suit.stats());
            braking = brakeHeld && REGIME.flying() && !tooHigh
                && (braking || boosting(player) || FlightModifiers.megaThruster(player) || current.length() > FlightModel.speed(player, caps) * FlightControl.EMERGENCY);
            stopped = brakeHeld && (stopped || braking);
            if (braking) {
                thrust = 0.0;
                next = FlightModel.brake(
                    current, FlightModel.boostSpeed(player, caps, stabilized(player)), FlightModel.agility(player, caps, stabilized(player)), Thrusters.of(caps).count()
                );
            } else if (!tooHigh && ramming && player.input.forwardImpulse >= 0.0F) {
                thrust = 1.0;
                next = FlightModel.thrust(current, nose(player), thrust, false, FlightModel.Drive.ram(FlightModel.speed(player, caps)));
            } else if (!tooHigh && (boosted || REGIME.flying())) {
                next = push(player, caps, current, boosted);
            } else {
                thrust = Math.max(0.0, player.input.forwardImpulse);
                next = step(player, current, targetVelocity(player, caps), suit.stats().acceleration());
            }

            rollMoved = rollStep();
            asked = next.add(rollMoved);
            player.setDeltaMovement(asked);
            falling = true;
            thrustOff = false;
        } else {
            fall(player);
            lastPosition = falling ? player.position() : null;
            asked = player.getDeltaMovement();
            braking = false;
            REGIME.reset();
            thrust = 0.0;
            rollMoved = Vec3.ZERO;
            rollTicks = FlightControl.ROLL_TICKS;
        }
    }

    /** The thrusters went off in the air: what the suit was doing goes on, and only the air slows it down. */
    private static void fall(LocalPlayer player) {
        falling &= !player.onGround() && !player.getAbilities().flying && !player.isPassenger() && !player.isSpectator() && !player.isFallFlying()
            && !player.isInWater() && !player.isInLava() && !player.onClimbable();
        if (!falling || lastPosition == null) {
            return;
        }

        Vec3 moved = player.position().subtract(lastPosition);
        // Put somewhere by the game, even a few blocks away: nothing of the flight goes on from there.
        if (!FlightModel.flown(moved, asked)) {
            falling = false;
            return;
        }

        double yaw = Math.toRadians(player.getYRot());
        Vec3 steer = new Vec3(
            Math.cos(yaw) * player.input.leftImpulse - Math.sin(yaw) * player.input.forwardImpulse, 0.0,
            Math.sin(yaw) * player.input.leftImpulse + Math.cos(yaw) * player.input.forwardImpulse
        );
        // The first tick still carries the climb or the dive of the flight.
        Vec3 motion = thrustOff ? player.getDeltaMovement() : moved;
        thrustOff = true;
        player.setDeltaMovement(FlightModel.fall(moved, motion, steer.lengthSqr() > 1.0 ? steer.normalize() : steer));
    }

    /** How far the pilot has it open, from 0 to 1. */
    public static float throttle(LocalPlayer player) {
        return (float)Math.max(thrust, player.input.jumping ? 0.8 : 0.0);
    }

    /** Fast enough to fly like a plane. */
    public static boolean cruising() {
        return REGIME.flying();
    }

    /** Flying: normal, in a boost or with the mega thruster. The boost gives all it has, the rest follows the key. */
    private static Vec3 push(LocalPlayer player, SuitCapabilities caps, Vec3 current, boolean boosted) {
        boolean brake = player.input.forwardImpulse < 0.0F;
        boolean ahead = !brake && (player.input.forwardImpulse > 0.0F || FlightModifiers.cruise(player));
        thrust = brake ? 0.0 : boosted ? 1.0 : Mth.clamp(thrust + (ahead ? THROTTLE : -2.0 * THROTTLE), 0.0, 1.0);
        return FlightModel.thrust(current, nose(player), thrust, brake, FlightModel.drive(player, caps, boosted, stabilized(player)));
    }

    /** Where the thrust goes: along the sight, bent by the keys for up and down. */
    private static Vec3 nose(LocalPlayer player) {
        Vec3 nose = player.getLookAngle();
        double vertical = (player.input.jumping ? 1 : 0) - (player.input.shiftKeyDown ? 1 : 0);
        if (vertical != 0.0) {
            Vec3 up = FreeFlight.active() ? new Vec3(FreeFlight.attitude(1.0F).up()) : new Vec3(0.0, 1.0, 0.0);
            nose = nose.add(up.scale(vertical * FlightTuning.VERTICAL)).normalize();
        }

        return nose;
    }

    private static Vec3 step(LocalPlayer player, Vec3 current, Vec3 target, double acceleration) {
        if (!boosting(player)) {
            return FlightModel.step(current, target, acceleration, 1.0);
        }

        double grip = stabilized(player) ? FlightTuning.BOOST_GRIP / Stabilizers.TIGHTER : FlightTuning.BOOST_GRIP;
        return FlightModel.step(current, target, acceleration * FlightTuning.BOOST_ACCELERATION, grip / FlightTuning.BOOST_ACCELERATION);
    }

    /** The server says when a boost starts and ends; letting go of the key is felt at once. */
    private static boolean boosting(LocalPlayer player) {
        FlightVisuals.Entry entry = FlightVisuals.get(player);
        return boostHeld && entry != null && entry.boost() == BoostPhase.ON;
    }

    private static boolean stabilized(LocalPlayer player) {
        FlightVisuals.Entry entry = FlightVisuals.get(player);
        return entry != null && entry.stabilized();
    }

    private static void boostKey(LocalPlayer player) {
        boolean held = BOOST_KEY.held(Minecraft.getInstance().options.keySprint.isDown()) && suitFlightActive(player);
        if (held != boostHeld) {
            boostHeld = held;
            ModNetwork.sendToServer(new BoostInputPacket(held));
        }
    }

    /** In the middle of a boost: the list of the glasses stands still. */
    public static boolean boosting() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && boosting(player);
    }

    /** The wheel moved while the key of the boost was down: whoever plays is choosing a suit. */
    public static void cancelCountdown() {
        if (boostHeld && !boosting()) {
            BOOST_KEY.cancel();
        }
    }

    /** The server decides whether it is an emergency; here it is only felt a moment earlier. */
    private static void brakeKey(LocalPlayer player) {
        boolean held = player.input.down && !player.input.up && suitFlightActive(player);
        if (held != brakeHeld) {
            brakeHeld = held;
            ModNetwork.sendToServer(new BrakeInputPacket(held));
        }
    }

    /** Two quick taps to the same side ask the server for a barrel roll. */
    private static void taps(LocalPlayer player, SuitCapabilities caps) {
        boolean left = player.input.left && !player.input.right;
        boolean right = player.input.right && !player.input.left;
        int tap = left && !leftDown ? -1 : (right && !rightDown ? 1 : 0);
        sinceTap++;
        if (tap != 0) {
            if (tap == lastTap && sinceTap <= DOUBLE_TAP && REGIME.flying() && suitFlightActive(player) && caps.canFly()) {
                ModNetwork.sendToServer(new RollRequestPacket(tap < 0));
                tap = 0;
            }

            lastTap = tap;
            sinceTap = 0;
        }

        leftDown = left;
        rightDown = right;
    }

    /** The server agreed. */
    public static void roll(BarrelRollPacket packet) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && player.getId() == packet.entityId()) {
            Vector3f side = new Attitude(player.getYRot(), player.getXRot(), FreeFlight.bank()).view().transform(new Vector3f(-packet.direction(), 0.0F, 0.0F));
            rollStep = new Vec3(side).scale(packet.distance() / FlightControl.ROLL_TICKS);
            rollTicks = 0;
        }
    }

    private static Vec3 rollStep() {
        if (rollTicks >= FlightControl.ROLL_TICKS) {
            return Vec3.ZERO;
        }

        double t = (rollTicks++ + 0.5) / FlightControl.ROLL_TICKS;
        return rollStep.scale(Math.sin(t * Math.PI) * Math.PI / 2.0);
    }

    /** Flying without the pieces to do it: the server is about to cut the thrusters. */
    private static void stagger(LocalPlayer player) {
        double t = player.tickCount * 0.9;
        Vec3 motion = player.getDeltaMovement().scale(0.92);
        player.setDeltaMovement(motion.add(Math.sin(t) * 0.09, -0.05 + Math.cos(t * 1.3) * 0.05, Math.cos(t) * 0.09));
    }

    /** One boot: it brakes the fall and pushes sideways. */
    private static void limp(LocalPlayer player) {
        Vec3 motion = player.getDeltaMovement();
        if (motion.y < -0.22) {
            double t = player.tickCount * 0.35;
            player.setDeltaMovement(motion.x + Math.sin(t) * 0.025, Math.max(motion.y * 0.7, -0.45), motion.z + Math.cos(t * 0.8) * 0.025);
        }
    }

    static boolean suitFlightActive(LocalPlayer player) {
        Abilities abilities = player.getAbilities();
        return abilities.flying && abilities.getFlyingSpeed() == 0.0F && !player.isSpectator() && !player.isPassenger();
    }

    private static Vec3 targetVelocity(LocalPlayer player, SuitCapabilities caps) {
        SuitStats stats = caps.suit().stats();
        boolean boosting = boosting(player);
        float speed = boosting ? FlightModel.boostSpeed(player, caps, stabilized(player)) : FlightModel.speed(player, caps);

        Input input = player.input;
        double yaw = Math.toRadians(player.getYRot());
        Vec3 left = new Vec3(Math.cos(yaw), 0.0, Math.sin(yaw));
        double vertical = (input.jumping ? 1 : 0) - (input.shiftKeyDown ? 1 : 0);
        float forward = (boosting || FlightModifiers.cruise(player) || player.hasEffect(ModEffects.BOOST_RUN.get())) && input.forwardImpulse >= 0.0F ? 1.0F : input.forwardImpulse;
        if (stopped) {
            forward = Math.max(0.0F, forward);
        }

        Vec3 up = new Vec3(0.0, 1.0, 0.0);
        Vec3 direction = player.getLookAngle().scale(forward).add(left.scale(input.leftImpulse * FlightTuning.STRAFE)).add(up.scale(vertical * FlightTuning.VERTICAL));
        if (direction.lengthSqr() > 1.0) {
            direction = direction.normalize();
        }

        if (forward <= 0.0F) {
            // Only going forward turns a hover into flight: backwards, sideways and up stay slow.
            speed = Math.min(speed, CommonConfig.FLIGHT_ABOVE.get().floatValue() / 20.0F);
        }

        Vec3 target = direction.scale(speed);
        if (direction.lengthSqr() < 1.0E-4) {
            target = new Vec3(0.0, Math.sin(player.tickCount * 0.12) * 0.012, 0.0);
        }

        if (player.getY() > FlightModifiers.maxAltitude(player, stats)) {
            target = new Vec3(target.x * 0.2, -0.25, target.z * 0.2);
        }

        return target;
    }

    public static void adjustFov(ComputeFovModifierEvent event) {
        if (event.getPlayer() instanceof LocalPlayer player && suitFlightActive(player) && FlightVisuals.state(player) == FlightState.BOOST) {
            event.setNewFovModifier(event.getNewFovModifier() * BOOST_FOV);
        }
    }

    public static void reset() {
        falling = false;
        lastPosition = null;
        REGIME.reset();
        thrust = 0.0;
        rollMoved = Vec3.ZERO;
        rollTicks = FlightControl.ROLL_TICKS;
        FreeFlight.reset();
        boostHeld = false;
        brakeHeld = false;
        braking = false;
        stopped = false;
    }
}
