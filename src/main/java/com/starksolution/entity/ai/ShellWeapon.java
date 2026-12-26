package com.starksolution.entity.ai;

import com.starksolution.suit.SuitDefinition;
import java.util.Locale;

public enum ShellWeapon {
    REPULSOR(40),
    MISSILES(80),
    LASER(45),
    BEAM(100),
    MELEE(16);

    public final int cooldown;

    ShellWeapon(int cooldown) {
        this.cooldown = cooldown;
    }

    public static ShellWeapon of(SuitDefinition suit) {
        if (suit.mech()) {
            return MELEE;
        } else {
            String id = suit.signature() == null ? "" : suit.signature().getPath().toLowerCase(Locale.ROOT);
            if (has(id, "punch", "blade", "claw", "slam", "hammer", "fist", "melee")) {
                return MELEE;
            } else if (has(id, "missile", "rocket", "flare", "cannon", "minigun", "gun")) {
                return MISSILES;
            } else if (has(id, "laser")) {
                return LASER;
            } else {
                return has(id, "beam", "pulse") ? BEAM : REPULSOR;
            }
        }
    }

    private static boolean has(String id, String... words) {
        for (String word : words) {
            if (id.contains(word)) {
                return true;
            }
        }

        return false;
    }
}
