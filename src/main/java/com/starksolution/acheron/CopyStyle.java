package com.starksolution.acheron;

import com.starksolution.ability.Ability;
import com.starksolution.ability.impl.*;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What the Auditor makes of an ability it has seen. */
public enum CopyStyle {
    BOLT,
    BEAM,
    MISSILES,
    RAM,
    PULSE,
    GUARD;

    private static final Map<CopyStyle, List<Class<? extends Ability>>> SEEN = new LinkedHashMap<>();

    static {
        SEEN.put(BOLT, List.of(RepulsorAbility.class, DartGunAbility.class, RapidPunchAbility.class));
        SEEN.put(BEAM, List.of(UnibeamAbility.class, WristLaserAbility.class, LaserSweepAbility.class, SonicCannonAbility.class, FlamethrowerAbility.class, NanoCannonAbility.class, NanoPanelsAbility.class));
        SEEN.put(
            MISSILES,
            List.of(
                MicroMissilesAbility.class, ForearmRocketsAbility.class, CaveRocketAbility.class, ArmRocketAbility.class, GauntletBombAbility.class,
                VolleyAbility.class, DroneCannonAbility.class, BoneSwarmAbility.class, NanoDronesAbility.class, RocketPunchAbility.class, PieceThrowAbility.class
            )
        );
        SEEN.put(
            RAM,
            List.of(
                PunchAbility.class, DashStrikeAbility.class, NanoHammerAbility.class, NanoBladesAbility.class, NanoRamAbility.class, MobilityAbility.class, ManeuverAbility.class,
                BoostRunAbility.class, GrappleClawsAbility.class, TargetedStrikeAbility.class, MechPunchAbility.class, MechGrabAbility.class, HoldGripAbility.class
            )
        );
        SEEN.put(
            PULSE,
            List.of(
                AreaPulseAbility.class, GroundSlamAbility.class, RepulseWaveAbility.class, TwinPulseAbility.class, LightningCallAbility.class,
                NanoGauntletAbility.class, FlaresAbility.class, SonarAbility.class, RescueFieldAbility.class
            )
        );
    }

    /** Shields, camouflage and whatever else only helps the wearer become a guard. */
    public static CopyStyle of(Ability ability) {
        for (Map.Entry<CopyStyle, List<Class<? extends Ability>>> style : SEEN.entrySet()) {
            if (style.getValue().stream().anyMatch(type -> type.isInstance(ability))) {
                return style.getKey();
            }
        }

        return GUARD;
    }
}
