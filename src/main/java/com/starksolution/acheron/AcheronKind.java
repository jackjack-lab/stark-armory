package com.starksolution.acheron;

import java.util.Locale;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;

/** Everybody in the Consortium: size of the model and strength of the body. */
public enum AcheronKind {
    SOLDIER(1.0F, 34.0, 10.0, 0.26, 0.2),
    TECHNICIAN(0.95F, 24.0, 4.0, 0.3, 0.0),
    SCOUT(0.75F, 14.0, 2.0, 0.3, 0.0),
    TURRET(1.0F, 30.0, 12.0, 0.0, 1.0),
    SMELTER(1.7F, 320.0, 14.0, 0.24, 1.0),
    FLOCK(1.25F, 280.0, 10.0, 0.3, 1.0),
    AUDITOR(1.4F, 380.0, 12.0, 0.28, 1.0),
    SHIELD(1.05F, 44.0, 12.0, 0.23, 0.6),
    SNIPER(1.0F, 22.0, 6.0, 0.27, 0.0),
    RAIDER(1.0F, 26.0, 8.0, 0.3, 0.1),
    MORTAR(1.0F, 32.0, 10.0, 0.22, 0.3),
    HOUND(1.0F, 18.0, 6.0, 0.36, 0.0),
    JAMMER(1.0F, 40.0, 10.0, 0.0, 1.0),
    CAPTAIN(1.1F, 60.0, 14.0, 0.27, 0.4),
    CASTELLAN(1.5F, 240.0, 14.0, 0.27, 1.0);

    private final float scale;
    private final double health;
    private final double armor;
    private final double speed;
    private final double steadiness;

    AcheronKind(float scale, double health, double armor, double speed, double steadiness) {
        this.scale = scale;
        this.health = health;
        this.armor = armor;
        this.speed = speed;
        this.steadiness = steadiness;
    }

    public static double health(AcheronKind kind) {
        return kind.health;
    }

    public boolean boss() {
        return this == SMELTER || this == FLOCK || this == AUDITOR || this == CASTELLAN;
    }

    /** Whether what it carries on its back is its weak point. */
    public boolean softBack() {
        return switch (this) {
            case SOLDIER, TECHNICIAN, SHIELD, SNIPER, RAIDER, MORTAR, CAPTAIN -> true;
            default -> false;
        };
    }

    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    public float scale() {
        return this.scale;
    }

    public AttributeSupplier attributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, this.health)
            .add(Attributes.ARMOR, this.armor)
            .add(Attributes.MOVEMENT_SPEED, this.speed)
            .add(Attributes.ATTACK_DAMAGE, 6.0)
            .add(Attributes.FOLLOW_RANGE, 48.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, this.steadiness)
            .build();
    }
}
