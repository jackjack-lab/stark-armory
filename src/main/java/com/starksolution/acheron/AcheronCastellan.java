package com.starksolution.acheron;

import net.minecraft.util.Mth;
import com.starksolution.registry.ModEntities;
import com.starksolution.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Holds the outpost: a hammer, a door for a shield, and two soldiers for every phase. A charge into a wall leaves it open. */
public class AcheronCastellan extends AcheronBoss {
    private static final float STOPPED = 0.25F;
    private static final double REACH = 5.0;
    private static final int WINDUP = 20;
    private static final int AIMING = 22;
    private static final int RUN = 24;
    private static final int STUNNED = 55;
    private int hammer = 30;
    private int windup;
    private int nextCharge = 120;
    /** Counts down through aim and run. */
    private int charge;
    private int stunned;
    private static final int LEAP = 24;
    private int leap;
    private Vec3 goal = Vec3.ZERO;
    private int volley = 40;
    private int shots;
    private boolean hit;
    private Vec3 way = Vec3.ZERO;

    public AcheronCastellan(EntityType<? extends AcheronCastellan> type, Level level) {
        super(type, level);
        this.setMaxUpStep(1.0F);
        this.xpReward = 60;
    }

    @Override
    public AcheronKind kind() {
        return AcheronKind.CASTELLAN;
    }

    @Override
    protected Feat feat() {
        return Feat.OUTPOST;
    }

    @Override
    protected void registerGoals() {
        this.seekPlayers();
    }

    @Override
    protected void entered(ServerLevel level, int phase) {
        this.windup = 0;
        this.charge = 0;
        this.stunned = 0;
        for (int side = -1; side <= 1; side += 2) {
            AcheronMob help = ModEntities.acheron(phase == 2 ? AcheronKind.SOLDIER : AcheronKind.HOUND).create(level);
            Vec3 at = this.position().add(Vec3.directionFromRotation(0.0F, this.yBodyRot + 90.0F * side).scale(2.0));
            help.moveTo(level.noCollision(help.getType().getAABB(at.x, at.y, at.z)) ? at : this.position());
            help.serve(this);
            level.addFreshEntity(help);
            level.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 1.0, at.z, 12, 0.3, 0.6, 0.3, 0.02);
        }
    }

    @Override
    protected void fight(ServerLevel level, LivingEntity target) {
        if (this.leap > 0) {
            this.getNavigation().stop();
            Vec3 left = this.goal.subtract(this.position()).scale(1.0 / this.leap);
            this.setDeltaMovement(left.x, this.getDeltaMovement().y, left.z);
            if (--this.leap == 0) {
                this.stance(REST);
            }

            return;
        }

        if (this.stunned > 0) {
            this.getNavigation().stop();
            if (--this.stunned % 6 == 0) {
                level.sendParticles(ParticleTypes.CRIT, this.getX(), this.getY() + this.getBbHeight() + 0.2, this.getZ(), 5, 0.4, 0.1, 0.4, 0.05);
            }

            return;
        }

        if (this.charge > 0) {
            this.run(level, target);
            return;
        }

        this.getLookControl().setLookAt(target, 10.0F, 30.0F);
        if (this.windup > 0) {
            this.smash(level);
            return;
        }

        this.hammer--;
        this.nextCharge--;
        double distance = this.distanceTo(target);
        boolean sees = this.hasLineOfSight(target);
        if (this.hammer <= 0 && distance < REACH) {
            this.windup = WINDUP;
            this.stance(RAISE);
            this.playSound(ModSounds.ACHERON_ALARM.get(), 1.0F, 0.6F);
        } else if (this.phase() > 1 && this.nextCharge <= 0 && sees && distance < 18.0 && Math.abs(target.getY() - this.getY()) < 2.0) {
            this.charge = AIMING + RUN;
            this.hit = false;
            this.playSound(ModSounds.ACHERON_ALARM.get(), 1.6F, 0.8F);
        } else if ((distance > 7.0 || this.airborne(target)) && sees && --this.volley <= 0) {
            this.stance(AIM);
            this.bolt(this.muzzle(), this.lead(target, this.muzzle(), BOLT_SPEED), 4.0F, 0.34F, 0.05);
            this.volley = ++this.shots % (1 + this.phase()) == 0 ? 55 : 7;
        }

        if (distance > 3.0) {
            this.getNavigation().moveTo(target, 0.95 + 0.1 * this.phase());
        } else {
            this.getNavigation().stop();
        }
    }

    /** Up, and down again with the hammer first. */
    @Override
    public void heavy(ServerLevel level, LivingEntity target) {
        this.leap = LEAP;
        this.goal = new Vec3(target.getX(), this.floor(target.position()), target.getZ());
        this.setDeltaMovement(0.0, 0.05 * LEAP + Mth.clamp(this.goal.y - this.getY(), -6.0, 10.0) / LEAP, 0.0);
        this.stance(RAISE);
        this.drop(this.goal, LEAP, 0.0, 3.4, 9.0F, ParticleTypes.CLOUD);
    }

    @Override
    protected boolean busy() {
        return this.charge > 0 || this.windup > 0 || this.stunned > 0;
    }

    private void smash(ServerLevel level) {
        this.getNavigation().stop();
        ring(level, ParticleTypes.CRIT, this.position(), REACH * (1.0 - this.windup / (double)WINDUP));
        if (--this.windup == 0) {
            this.hammer = 75 - 12 * this.phase();
            this.stance(REST);
            this.swing(InteractionHand.MAIN_HAND);
            this.playSound(ModSounds.HEAVY_PUNCH.get(), 1.6F, 0.7F);
            level.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY(), this.getZ(), 4, 1.6, 0.1, 1.6, 0.0);
            this.quake(this.position(), REACH, 1.6, 8.0F);
        }
    }

    private void run(ServerLevel level, LivingEntity target) {
        this.getNavigation().stop();
        this.charge--;
        if (this.charge >= RUN) {
            if (this.charge > RUN + 5) {
                this.way = target.position().subtract(this.position()).multiply(1.0, 0.0, 1.0).normalize();
            }

            this.turn();
            if (this.charge % 3 == 0) {
                line(level, ParticleTypes.WITCH, this.position().add(0.0, 0.4, 0.0), this.position().add(0.0, 0.4, 0.0).add(this.way.scale(15.0)), 0.9);
            }

            return;
        }

        this.turn();
        this.setDeltaMovement(this.way.x * 0.75, this.getDeltaMovement().y, this.way.z * 0.75);
        level.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 0.1, this.getZ(), 3, 0.4, 0.05, 0.4, 0.02);
        if (!this.hit) {
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(0.7, 0.0, 0.7))) {
                if (this.foe(victim)) {
                    this.hit = true;
                    this.strike(victim, this.damageSources().mobAttack(this), 8.0F);
                    fling(victim, this.way.x, 0.4, this.way.z);
                }
            }
        }

        if (this.horizontalCollision && this.charge < RUN - 3) {
            this.charge = 0;
            this.stunned = STUNNED;
            this.stance(OPEN);
            this.playSound(ModSounds.SHIELD_BREAK.get(), 1.4F, 0.7F);
            this.crumble(level, this.position().add(this.way.scale(1.8)), 1.8);
            level.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY(0.5), this.getZ(), 3, 0.5, 0.5, 0.5, 0.0);
        }

        if (this.charge == 0) {
            this.nextCharge = 170 - 30 * this.phase();
        }
    }

    private void turn() {
        this.setYRot((float)Math.toDegrees(Math.atan2(this.way.z, this.way.x)) - 90.0F);
        this.yBodyRot = this.getYRot();
        this.yHeadRot = this.getYRot();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide && this.stunned == 0 && this.windup == 0 && AcheronShieldBearer.covered(this, source)) {
            amount *= STOPPED;
            this.playSound(ModSounds.SHIELD_HIT.get(), 1.0F, 0.6F);
        }

        return super.hurt(source, amount);
    }

    /** Down from the sky, on both feet. */
    @Override
    protected void arrive(ServerLevel level, int left) {
        if (left == ENTRANCE - 1) {
            this.teleportTo(this.getX(), this.getY() + 16.0, this.getZ());
        }

        ring(level, ParticleTypes.SMOKE, Vec3.atBottomCenterOf(this.post()), 3.0);
        if (this.onGround() && !this.hit) {
            this.hit = true;
            this.playSound(ModSounds.HEAVY_PUNCH.get(), 2.0F, 0.5F);
            level.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY(), this.getZ(), 5, 1.5, 0.1, 1.5, 0.0);
        }
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }
}
