package com.starksolution.acheron;

import com.starksolution.ability.AbilityTargets;
import com.starksolution.registry.ModDamageTypes;
import com.starksolution.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** One heavy shot from far away. The red line shows where it will go; at the end the line no longer follows. */
public class AcheronSniper extends AcheronSoldier {
    private static final EntityDataAccessor<Boolean> AIMING = SynchedEntityData.defineId(AcheronSniper.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Vector3f> LINE = SynchedEntityData.defineId(AcheronSniper.class, EntityDataSerializers.VECTOR3);
    private static final int AIM_TICKS = 34;
    private static final int LOCKED = 7;
    private static final double SHOT = 36.0;
    private static final float DAMAGE = 10.0F;
    private int aim;
    private Vec3 way = Vec3.ZERO;

    public AcheronSniper(EntityType<? extends AcheronSniper> type, Level level) {
        super(type, level);
    }

    @Override
    public AcheronKind kind() {
        return AcheronKind.SNIPER;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(AIMING, false);
        this.entityData.define(LINE, new Vector3f());
    }

    public boolean aiming() {
        return this.entityData.get(AIMING);
    }

    /** Where the red line ends. */
    public Vector3f line() {
        return this.entityData.get(LINE);
    }

    @Override
    protected int burst() {
        return 1;
    }

    @Override
    protected double range(LivingEntity target) {
        return 32.0;
    }

    @Override
    protected int rest() {
        return 80 + AIM_TICKS;
    }

    @Override
    protected boolean flanks() {
        return false;
    }

    @Override
    protected boolean busy() {
        return this.aim > 0;
    }

    @Override
    protected void fire(LivingEntity target) {
        this.aim = AIM_TICKS;
        this.playSound(ModSounds.ACHERON_ALARM.get(), 0.6F, 1.9F);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (this.aim <= 0) {
            return;
        }

        LivingEntity target = this.getTarget();
        this.aim--;
        if (target == null || this.aim > LOCKED && !this.hasLineOfSight(target)) {
            this.aim = 0;
            this.entityData.set(AIMING, false);
            return;
        }

        this.getNavigation().stop();
        Vec3 from = this.muzzle();
        if (this.aim >= LOCKED) {
            this.way = middle(target).subtract(from).normalize();
        }

        Vec3 end = AbilityTargets.beamEnd(this.level(), this, from, this.way, SHOT);
        this.entityData.set(LINE, end.toVector3f());
        this.entityData.set(AIMING, this.aim > 0);
        if (this.aim == 0 && this.level() instanceof ServerLevel level) {
            this.playSound(ModSounds.ACHERON_SHOT.get(), 2.0F, 0.5F);
            AcheronBoss.line(level, ParticleTypes.END_ROD, from, end, 0.7);
            for (LivingEntity victim : AbilityTargets.alongBeam(level, this, from, end, 0.2)) {
                this.strike(victim, ModDamageTypes.source(level, ModDamageTypes.REPULSOR, this, this), DAMAGE);
            }
        }
    }
}
