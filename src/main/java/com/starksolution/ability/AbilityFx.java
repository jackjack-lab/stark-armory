package com.starksolution.ability;

public enum AbilityFx {
    UNIBEAM_BEAM,
    LASER_BEAM,
    FLARES,
    NANO_FORM,
    PIECE_LOCK,
    NANO_WAVE,
    SHOCKWAVE,
    SONIC_BOOM;

    private static final AbilityFx[] VALUES = values();

    public static AbilityFx byId(int id) {
        return id >= 0 && id < VALUES.length ? VALUES[id] : FLARES;
    }

    public boolean isBeam() {
        return this == UNIBEAM_BEAM || this == LASER_BEAM;
    }

    /** Of the unibeam, in blocks, for the power it is shown with. */
    public static float beamWidth(float power) {
        return 0.35F + 0.45F * power;
    }

    /** The other way round. */
    public static float beamPower(float width) {
        return (width - 0.35F) / 0.45F;
    }

    public double beamRange() {
        return this == UNIBEAM_BEAM ? 32.0 : 24.0;
    }
}
