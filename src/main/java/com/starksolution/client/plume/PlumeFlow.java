package com.starksolution.client.plume;

import com.starksolution.client.flight.FlightVisuals;
import com.starksolution.flight.BoostPhase;
import com.starksolution.flight.FlightModifiers;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * How the jets of one pilot burn right now. Every state has its own values; between states the values move smoothly, a
 * new turbo starts with a short flash, and when the thrusters go off the jet shrinks to nothing in 8 ticks, the disks
 * going from the tail, while the nozzles stay hot for a second.
 */
public final class PlumeFlow {
    private static final Map<LivingEntity, PlumeFlow> FLOWS = new WeakHashMap<>();
    /** Seconds for most of a change between two states. */
    private static final float SMOOTH = 0.15F;

    private PlumeParams now;
    @Nullable
    private String state;
    private float on;
    private float hot;
    private float flash;
    private double last = Double.NaN;

    private PlumeFlow() {
    }

    public static PlumeFlow of(LivingEntity pilot) {
        return FLOWS.computeIfAbsent(pilot, entity -> new PlumeFlow());
    }

    @Nullable
    public static PlumeFlow existing(LivingEntity pilot) {
        return FLOWS.get(pilot);
    }

    public static void clear() {
        FLOWS.clear();
    }

    /** The state the jets of this pilot should show, or null when the thrusters are off. */
    @Nullable
    public static String wanted(LivingEntity pilot) {
        String locked = PlumeTuner.lockedState(pilot);
        if (locked != null) {
            return locked;
        }

        FlightVisuals.Entry entry = FlightVisuals.get(pilot);
        if (entry == null) {
            return null;
        }

        return switch (entry.state()) {
            case BRAKE -> PlumeLibrary.BRAKE;
            case BOOST -> FlightModifiers.megaThruster(pilot) ? PlumeLibrary.MEGA : PlumeLibrary.TURBO;
            case HOVER -> PlumeLibrary.HOVER;
            case FLY, ICED, SLAM -> entry.boost() == BoostPhase.CHARGING ? PlumeLibrary.CHARGE : PlumeLibrary.FLIGHT;
            default -> null;
        };
    }

    /** Moves everything on to this moment; seconds is the time of the world with the part of a tick. */
    public void update(LivingEntity pilot, double seconds, float partialTick) {
        float dt = Double.isNaN(this.last) ? 0.0F : (float)Mth.clamp(seconds - this.last, 0.0, 0.25);
        this.last = seconds;
        String wanted = wanted(pilot);
        PlumeParams target = target(pilot, wanted, partialTick);
        if (this.now == null) {
            this.now = target.copy();
        } else {
            this.now.approach(target, 1.0F - (float)Math.exp(-dt / SMOOTH));
        }

        boolean burning = wanted != null;
        boolean fast = PlumeLibrary.TURBO.equals(wanted) || PlumeLibrary.MEGA.equals(wanted);
        if (fast && !PlumeLibrary.TURBO.equals(this.state) && !PlumeLibrary.MEGA.equals(this.state) && this.on > 0.0F) {
            this.flash = 1.0F;
        }

        if (burning) {
            this.state = wanted;
        }

        // Lit in 4 ticks, out in 8; the nozzle cools down in a second; the flash lasts 3 ticks.
        this.on = burning ? Math.min(1.0F, this.on + dt * 20.0F / 4.0F) : Math.max(0.0F, this.on - dt * 20.0F / 8.0F);
        this.hot = burning ? 1.0F : Math.max(0.0F, this.hot - dt);
        this.flash = Math.max(0.0F, this.flash - dt * 20.0F / 3.0F);
    }

    /** The values the jets go towards: while charging the turbo, between normal flight and the end of the charge. */
    private PlumeParams target(LivingEntity pilot, @Nullable String wanted, float partialTick) {
        if (wanted == null) {
            return this.now != null ? this.now : PlumeLibrary.get(PlumeLibrary.HOVER);
        }

        if (PlumeLibrary.CHARGE.equals(wanted)) {
            FlightVisuals.Entry entry = FlightVisuals.get(pilot);
            float charge = PlumeTuner.lockedState(pilot) != null ? 1.0F : entry == null ? 0.0F : entry.charge(partialTick);
            return PlumeParams.between(PlumeLibrary.get(PlumeLibrary.FLIGHT), PlumeLibrary.get(PlumeLibrary.CHARGE), charge);
        }

        return PlumeLibrary.get(wanted);
    }

    public PlumeParams now() {
        return this.now;
    }

    /** 1 burning, down to 0 while going off. */
    public float on() {
        return this.on;
    }

    /** The nozzle still glowing after the thrusters went off. */
    public float hot() {
        return this.hot;
    }

    /** 1 at the start of a turbo, gone in 3 ticks. */
    public float flash() {
        return this.flash;
    }

    /** Nothing left to draw. */
    public boolean out() {
        return this.now == null || this.on <= 0.0F && this.hot <= 0.0F;
    }

    @Nullable
    public String state() {
        return this.state;
    }

    /** For the flight states that take their length from the push: how fast the pilot goes, 0 to 1. */
    public static float push(LivingEntity pilot) {
        double moved = pilot.position().subtract(pilot.xo, pilot.yo, pilot.zo).length();
        return (float)Mth.clamp(moved / 1.2, 0.0, 1.0);
    }
}
