package com.starkarmory.flight;

import com.starkarmory.suit.SuitTraits;
import com.starkarmory.suit.SuitTrait;
import net.minecraft.util.Mth;
import com.starkarmory.suit.Stabilizers;
import com.starkarmory.config.CommonConfig;
import com.starkarmory.suit.SuitCapabilities;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** How a flying suit moves. The client flies with it, the server uses the same speeds to check the client. */
public final class FlightModel {
    private static final double GRIP = 1.35;
    private static final double BRAKING = 1.5;
    /** With no key pressed the suit glides to a stop instead of braking. */
    private static final double COASTING = 0.7;
    /** Share of the angle to the nose closed in a tick, when the turn is not at its limit: this is the slip. */
    private static final double FOLLOW = 0.3;
    /** How slowly the speed won in a dive goes away. */
    private static final double OVERSPEED = 0.02;
    /** Agility from which a suit counts as one of the heaviest, and as one of the quickest. */
    private static final double HEAVY_AGILITY = 0.55;
    private static final double QUICK_AGILITY = 1.4;

    private FlightModel() {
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

        return agility * FlightModifiers.grip(player);
    }

    /**
     * One tick of flying like a plane: the nose is already where the pilot looks, the path follows it as fast as the suit can.
     * thrust: 0 = gliding, 1 = full power. top: speed at full power, blocks per tick.
     */
    public static Vec3 fly(Vec3 velocity, Vec3 nose, double thrust, boolean brake, double top, double acceleration, double agility) {
        double speed = velocity.length();
        if (speed < 1.0E-4) {
            return nose.scale(acceleration * top * thrust);
        }

        Vec3 path = velocity.scale(1.0 / speed);
        double angle = Math.acos(Mth.clamp(path.dot(nose), -1.0, 1.0));
        // The same pull at any speed: the faster, the wider the turn.
        double turn = Math.min(angle * FOLLOW, CommonConfig.TURN_FORCE.get() * agility / Math.sqrt(speed));
        path = turned(path, nose, angle, turn);
        speed *= 1.0 - Math.min(0.5, CommonConfig.TURN_LOSS.get() * turn);
        speed -= CommonConfig.DIVE_PULL.get() * path.y;
        if (brake) {
            speed *= 1.0 - CommonConfig.AIRBRAKE.get();
        } else {
            double hover = CommonConfig.HOVER_BELOW.get() / 20.0;
            double glide = Math.log(Math.max(1.5, top / Math.max(0.05, hover))) / CommonConfig.GLIDE_TICKS.get();
            speed *= 1.0 - glide * (1.0 - thrust);
            speed += (top - speed) * thrust * (speed < top ? acceleration : OVERSPEED);
        }

        return path.scale(Mth.clamp(speed, 0.0, Math.max(top, velocity.length() * 0.97) * CommonConfig.DIVE_SPEED.get()));
    }

    /**
     * One tick of boost. The thrust is always where the pilot looks: the speed along the sight grows towards the top one, the speed
     * across it fades, and what still goes the other way is pushed back harder. Turning right round is one curve: slower, round, off again.
     */
    public static Vec3 boost(Vec3 velocity, Vec3 nose, double top, double agility) {
        double quick = quick(agility);
        double counter = CommonConfig.BOOST_COUNTER.get();
        // From full speed one way to nine tenths of it the other way in the ticks of the config: first the stop, then the new start.
        double push = (1.0 / counter + Math.log(10.0)) / Mth.lerp(quick, CommonConfig.BOOST_TURN_HEAVY.get(), CommonConfig.BOOST_TURN_AGILE.get());
        double along = velocity.dot(nose);
        Vec3 across = velocity.subtract(nose.scale(along)).scale(1.0 - Mth.lerp(quick, CommonConfig.BOOST_SLIP_HEAVY.get(), CommonConfig.BOOST_SLIP_AGILE.get()));
        if (along < 0.0) {
            along = Math.min(along + counter * push * top, push * top);
        } else {
            along += (top - along) * (along < top ? Math.min(1.0, push) : OVERSPEED);
        }

        along -= CommonConfig.DIVE_PULL.get() * nose.y;
        Vec3 next = nose.scale(along).add(across);
        // The limit shortens the speed as a whole: the new direction stays.
        double most = Math.max(top * CommonConfig.DIVE_SPEED.get(), velocity.length() * 0.97);
        return next.lengthSqr() > most * most ? next.normalize().scale(most) : next;
    }

    /** 0 for the heaviest suits, 1 for the quickest. */
    private static double quick(double agility) {
        return Mth.clamp((agility - HEAVY_AGILITY) / (QUICK_AGILITY - HEAVY_AGILITY), 0.0, 1.0);
    }

    /** One tick of emergency brake: the same push all along, so from top speed to a stop it takes the ticks of the config. nozzles: how many of the four are mounted. */
    public static Vec3 brake(Vec3 velocity, double top, double agility, int nozzles) {
        double ticks = Mth.lerp(quick(agility), CommonConfig.BRAKE_TICKS_HEAVY.get(), CommonConfig.BRAKE_TICKS_AGILE.get())
            * (1.0 + CommonConfig.BRAKE_MISSING.get() * (4 - nozzles));
        double speed = velocity.length();
        return speed < 1.0E-4 ? Vec3.ZERO : velocity.scale(Math.max(0.0, speed - top / ticks) / speed);
    }

    private static Vec3 turned(Vec3 path, Vec3 nose, double angle, double turn) {
        if (turn < 1.0E-6) {
            return path;
        }

        Vec3 side = nose.subtract(path.scale(nose.dot(path)));
        if (side.lengthSqr() < 1.0E-8) {
            if (angle < 1.0) {
                return path;
            }

            // Straight behind: any way round will do.
            side = Math.abs(path.y) < 0.9 ? path.cross(new Vec3(0.0, 1.0, 0.0)) : new Vec3(1.0, 0.0, 0.0);
        }

        return path.scale(Math.cos(turn)).add(side.normalize().scale(Math.sin(turn))).normalize();
    }

    /** Blocks per tick at full thrust. */
    public static float speed(Player player, SuitCapabilities caps) {
        return caps.suit() == null ? 0.0F : caps.suit().stats().flightSpeed() * FlightTuning.CRUISE * FlightModifiers.speed(player) * caps.flightFactor();
    }

    /** The same during a boost, with or without the fins out. */
    public static float boostSpeed(Player player, SuitCapabilities caps, boolean stabilized) {
        float normal = speed(player, caps);
        float boosted = caps.suit() == null ? 0.0F : normal * caps.suit().stats().boostSpeed() * (stabilized ? Stabilizers.SPEED : 1.0F);
        return Math.max(normal, Math.min(boosted, CommonConfig.BOOST_MAX_SPEED.get().floatValue() / 20.0F));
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
