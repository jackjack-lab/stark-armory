package com.starksolution.acheron;

import com.starksolution.registry.ModDamageTypes;
import com.starksolution.registry.ModSounds;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Walks up behind a wall of iron. A beam goes through it, and nothing protects its back. */
public class AcheronShieldBearer extends AcheronSoldier {
    private static final float STOPPED = 0.15F;
    private static final int OPEN_TICKS = 14;
    private int open;

    public AcheronShieldBearer(EntityType<? extends AcheronShieldBearer> type, Level level) {
        super(type, level);
    }

    @Override
    public AcheronKind kind() {
        return AcheronKind.SHIELD;
    }

    @Override
    protected int burst() {
        return 1;
    }

    @Override
    protected double range(LivingEntity target) {
        return this.airborne(target) ? 24.0 : 7.0;
    }

    @Override
    protected boolean hides() {
        return false;
    }

    @Override
    protected boolean flanks() {
        return false;
    }

    /** To shoot it has to look past its own shield. */
    @Override
    protected void fire(LivingEntity target) {
        this.open = OPEN_TICKS;
        super.fire(target);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (this.open > 0) {
            this.open--;
        }
    }

    /** Whether a blow from there finds the shield. */
    static boolean covered(LivingEntity bearer, DamageSource source) {
        Vec3 from = source.getSourcePosition();
        if (from == null || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.is(DamageTypeTags.BYPASSES_SHIELD) || source.is(ModDamageTypes.UNIBEAM)) {
            return false;
        }

        Vec3 way = from.subtract(bearer.position()).multiply(1.0, 0.0, 1.0);
        return way.lengthSqr() > 0.01 && way.normalize().dot(Vec3.directionFromRotation(0.0F, bearer.yBodyRot)) > 0.3;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide && this.alerted() && this.open == 0 && covered(this, source)) {
            amount *= STOPPED;
            this.playSound(ModSounds.SHIELD_HIT.get(), 0.8F, 0.8F);
        }

        return super.hurt(source, amount);
    }
}
