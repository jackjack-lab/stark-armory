package com.starksolution.flight;

import com.starksolution.entity.SuitShellEntity;
import com.starksolution.suit.SuitCapabilities;
import net.minecraft.world.entity.LivingEntity;

/** How a body holds itself in the air, from what pushes it. */
public enum Stance {
    /** On the boots alone: upright, arms wide to keep the balance. */
    BALANCE(0.0F, 1.0F),
    /** The legs help: steadier, leaning a little. */
    STEADY(0.3F, 0.5F),
    /** Chest and arms too: the whole flight pose. */
    FULL(1.0F, 0.0F);

    private final float lean;
    private final float wobble;

    Stance(float lean, float wobble) {
        this.lean = lean;
        this.wobble = wobble;
    }

    public static Stance of(LivingEntity entity) {
        return entity instanceof SuitShellEntity ? FULL : of(SuitCapabilities.of(entity));
    }

    public static Stance of(SuitCapabilities caps) {
        if (!caps.any() || caps.chest() && caps.arm(true) && caps.arm(false)) {
            return FULL;
        }

        return caps.legs() == 2 ? STEADY : BALANCE;
    }

    /** Share of the usual lean into the flight. */
    public float lean() {
        return this.lean;
    }

    /** How much the arms are busy with the balance. */
    public float wobble() {
        return this.wobble;
    }
}
