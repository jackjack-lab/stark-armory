package com.starkarmory.ability;

public enum AbilityFx {
    UNIBEAM_BEAM,
    LASER_BEAM,
    FLARES,
    NANO_FORM,
    PIECE_LOCK,
    NANO_WAVE,
    SHOCKWAVE;

    private static final AbilityFx[] VALUES = values();

    public static AbilityFx byId(int id) {
        return id >= 0 && id < VALUES.length ? VALUES[id] : FLARES;
    }

    public boolean isBeam() {
        return this == UNIBEAM_BEAM || this == LASER_BEAM;
    }

    public double beamRange() {
        return this == UNIBEAM_BEAM ? 32.0 : 24.0;
    }
}
