package com.starksolution.flight;

import com.starksolution.suit.SuitTraits;
import com.starksolution.suit.SuitTrait;
import net.minecraft.util.Mth;
import com.starksolution.suit.Stabilizers;
import com.starksolution.config.CommonConfig;
import com.starksolution.suit.SuitCapabilities;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** How a flying suit moves. The client flies with it, the server uses the same speeds to check the client. */
public final class FlightModel {
    private static final double GRIP = 1.35;
    private static final double BRAKING = 1.5;
    /** With no key pressed the suit glides to a stop instead of braking. */
    private static final double COASTING = 0.7;
    /** How slowly the speed won in a dive, or left over from a boost, goes away. */
    private static final double OVERSPEED = 0.02;
    /** Agility from which a suit counts as one of the heaviest, and as one of the quickest. */
    private static final double HEAVY_AGILITY = 0.55;
    /** Blocks per tick a falling body gets to on its arms alone. */
    private static final double FALL_STEERED = 0.5;
    private static final double QUICK_AGILITY = 1.4;

    private FlightModel() {
    }

    /**
     * What pushes a suit right now. top: blocks per tick at full power; push: share of the missing speed won in a tick;
     * slip: share of the sideways speed lost in a tick.
     */
    public record Drive(double top, double push, double slip) {
        /** Top speed at once, wherever the pilot looks. */
        public static Drive ram(double top) {
            return new Drive(top, 1.0, 1.0);
        }
    }

    /** Normal flight, boost and mega thruster differ only in these numbers: how they push is the same for all, in {@link #thrust}. */
    public static Drive drive(Player player, SuitCapabilities caps, boolean boosting, boolean stabilized) {
        double quick = quick(agility(player, caps, stabilized));
        double top = boosting ? boostSpeed(player, caps, stabilized) : speed(player, caps);
        if (FlightModifiers.megaThruster(player)) {
            return new Drive(top, turning(CommonConfig.MEGA_THRUSTER_TURN.get()), CommonConfig.MEGA_THRUSTER_SLIP.get());
        } else if (boosting) {
            return new Drive(
                top,
                turning(Mth.lerp(quick, CommonConfig.BOOST_TURN_HEAVY.get(), CommonConfig.BOOST_TURN_AGILE.get())),
                Mth.lerp(quick, CommonConfig.BOOST_SLIP_HEAVY.get(), CommonConfig.BOOST_SLIP_AGILE.get())
            );
        } else {
            double push = caps.suit() == null ? 0.0 : caps.suit().stats().acceleration();
            return new Drive(top, push, Mth.lerp(quick, CommonConfig.FLIGHT_SLIP_HEAVY.get(), CommonConfig.FLIGHT_SLIP_AGILE.get()));
        }
    }

    /** The push that goes from full speed one way to nine tenths of it the other way in this many ticks: first the stop, then the new start. */
    private static double turning(double ticks) {
        return (1.0 / CommonConfig.THRUST_COUNTER.get() + Math.log(10.0)) / ticks;
    }

    /**
     * One tick of thrust, the only one there is. It always goes where the pilot looks: the speed along the sight grows towards the
     * top one, the speed across it fades, and what still goes the other way is pushed back harder. Turning right round is one curve:
     * slower, round, off again. power: 0 = gliding, 1 = all of it. brake: the airbrake.
     */
    public static Vec3 thrust(Vec3 velocity, Vec3 nose, double power, boolean brake, Drive drive) {
        double top = drive.top();
        double along = velocity.dot(nose);
        Vec3 across = velocity.subtract(nose.scale(along));
        // A gliding body turns the slip into speed ahead, like a wing does; under power the thrust takes care of it.
        double wing = brake ? 0.0 : (1.0 - power) * drive.slip() * across.length();
        across = across.scale(1.0 - drive.slip());
        if (brake) {
            along *= 1.0 - CommonConfig.AIRBRAKE.get();
            across = across.scale(1.0 - CommonConfig.AIRBRAKE.get());
        } else if (along < 0.0) {
            double push = drive.push() * top * power;
            along = Math.min(along * (1.0 - drive.slip() * (1.0 - power)) + CommonConfig.THRUST_COUNTER.get() * push, push);
        } else {
            double hover = CommonConfig.HOVER_BELOW.get() / 20.0;
            double glide = Math.log(Math.max(1.5, top / Math.max(0.05, hover))) / CommonConfig.GLIDE_TICKS.get();
            along *= 1.0 - glide * (1.0 - power);
            along += (top - along) * power * (along < top ? Math.min(1.0, drive.push()) : OVERSPEED);
        }

        along += wing - CommonConfig.DIVE_PULL.get() * nose.y;
        Vec3 next = nose.scale(along).add(across);
        // The limit shortens the speed as a whole: the new direction stays.
        double most = Math.max(top * CommonConfig.DIVE_SPEED.get(), velocity.length() * 0.97);
        return next.lengthSqr() > most * most ? next.normalize().scale(most) : next;
    }

    /** How willingly a suit turns: the quick ones have little inertia, the heavy ones a lot. */
    public static double agility(Player player, SuitCapabilities caps, boolean stabilized) {
        if (caps.suit() == null) {
            return 1.0;
        }

        double agility = Mth.clamp(caps.suit().stats().acceleration() / 0.08, 0.5, 1.8);
        if (SuitTraits.has(player, SuitTrait.HEAVY)) {
            agility *= 0.65;
        } else if (SuitTraits.has(player, SuitTrait.LIGHTWEIGHT)) {
            agility *= 1.2;
        }

        if (stabilized) {
            agility /= Stabilizers.TIGHTER;
        } else if (caps.full() && Stabilizers.has(caps.suit())) {
            agility *= CommonConfig.STABILIZER_GRIP.get();
        }

        return agility;
    }

    /** 0 for the heaviest suits, 1 for the quickest. */
    private static double quick(double agility) {
        return Mth.clamp((agility - HEAVY_AGILITY) / (QUICK_AGILITY - HEAVY_AGILITY), 0.0, 1.0);
    }

    /** One tick of free fall with the thrusters off. moved: what the last tick covered; motion: what the game makes of it; steer: where the arms push, at most one long. */
    public static Vec3 fall(Vec3 moved, Vec3 motion, Vec3 steer) {
        Vec3 kept = new Vec3(moved.x, 0.0, moved.z).scale(1.0 - CommonConfig.FALL_DRAG.get());
        double most = Math.max(kept.length(), FALL_STEERED);
        Vec3 next = kept.add(new Vec3(steer.x, 0.0, steer.z).scale(CommonConfig.FALL_STEER.get()));
        double speed = next.length();
        if (speed > most) {
            next = next.scale(most / speed);
        }

        return new Vec3(next.x, motion.y, next.z);
    }

    /** More than this past what the flight asked for, in blocks, and the suit did not fly there: a teleport or a push from outside. */
    static final double NOT_FLOWN = 1.0;

    /**
     * The speed the flight goes on from: what the suit moved last tick (moved), against what the flight asked for (asked).
     * Moved much further than that, the game put it there: a teleport leaves no speed (motion is zero after one), a blast leaves its push (motion).
     */
    public static Vec3 travelled(Vec3 moved, Vec3 asked, Vec3 motion) {
        return flown(moved, asked) ? moved : motion;
    }

    /** The suit got there by itself, at about the speed it was asked for. */
    public static boolean flown(Vec3 moved, Vec3 asked) {
        return moved.length() <= asked.length() + NOT_FLOWN;
    }

    /** One tick of emergency brake: the same push all along, so from top speed to a stop it takes the ticks of the config. nozzles: how many of the four are mounted. */
    public static Vec3 brake(Vec3 velocity, double top, double agility, int nozzles) {
        double ticks = Mth.lerp(quick(agility), CommonConfig.BRAKE_TICKS_HEAVY.get(), CommonConfig.BRAKE_TICKS_AGILE.get())
            * (1.0 + CommonConfig.BRAKE_MISSING.get() * (4 - nozzles));
        double speed = velocity.length();
        return speed < 1.0E-4 ? Vec3.ZERO : velocity.scale(Math.max(0.0, speed - top / ticks) / speed);
    }

    /** Blocks per tick at full thrust. */
    public static float speed(Player player, SuitCapabilities caps) {
        return freeSpeed(player, caps) * FlightModifiers.aiming(player);
    }

    /** With the hands free to push. */
    private static float freeSpeed(Player player, SuitCapabilities caps) {
        return caps.suit() == null ? 0.0F : caps.suit().stats().flightSpeed() * FlightTuning.CRUISE * FlightModifiers.speed(player) * caps.flightFactor();
    }

    /** The same during a boost, with or without the fins out. */
    public static float boostSpeed(Player player, SuitCapabilities caps, boolean stabilized) {
        float normal = freeSpeed(player, caps);
        float boosted = caps.suit() == null ? 0.0F : normal * caps.suit().stats().boostSpeed() * (stabilized ? Stabilizers.SPEED : 1.0F);
        return Math.max(normal, Math.min(boosted, CommonConfig.BOOST_MAX_SPEED.get().floatValue() / 20.0F)) * FlightModifiers.aiming(player);
    }

    /**
     * One tick of soft inertia: the speed along the wanted direction and the slip across it change at their own rates,
     * so a turn is an arc and not a corner.
     */
    public static Vec3 step(Vec3 current, Vec3 target, double acceleration, double grip) {
        double wanted = target.length();
        if (wanted < 0.05) {
            return current.add(target.subtract(current).scale(Math.min(1.0, acceleration * COASTING)));
        }

        Vec3 ahead = target.scale(1.0 / wanted);
        double along = current.dot(ahead);
        Vec3 slip = current.subtract(ahead.scale(along));
        along += (wanted - along) * Math.min(1.0, acceleration * (wanted < along ? BRAKING : 1.0));
        return ahead.scale(along).add(slip.scale(1.0 - Math.min(1.0, acceleration * GRIP * grip)));
    }
}
