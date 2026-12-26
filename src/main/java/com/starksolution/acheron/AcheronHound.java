package com.starksolution.acheron;

import java.util.EnumSet;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A machine on four legs: quick, light, and dead weight after a pulse. */
public class AcheronHound extends AcheronMob implements AcheronMachine {
    private int off;

    public AcheronHound(EntityType<? extends AcheronHound> type, Level level) {
        super(type, level);
        this.setMaxUpStep(1.0F);
        this.xpReward = 5;
    }

    @Override
    public AcheronKind kind() {
        return AcheronKind.HOUND;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new Hunt());
        this.goalSelector.addGoal(3, new Rounds.Search(this));
        this.goalSelector.addGoal(4, new Rounds.Walk(this));
        this.goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 0.9));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.seekPlayers();
    }

    @Override
    public void disrupt(int ticks) {
        this.off = ticks;
    }

    @Override
    public boolean disrupted() {
        return this.off > 0;
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || this.off > 0;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level() instanceof ServerLevel level && this.off > 0) {
            this.off--;
            this.getNavigation().stop();
            if (this.tickCount % 8 == 0) {
                level.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY(0.8), this.getZ(), 2, 0.2, 0.1, 0.2, 0.01);
            }
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (target instanceof LivingEntity victim && this.foe(victim)) {
            this.strike(victim, this.damageSources().mobAttack(this), 4.0F);
            return true;
        }

        return false;
    }

    /** Runs, jumps the last blocks and bites whenever it touches; the usual goals would cancel each other. */
    private final class Hunt extends Goal {
        private int leap;
        private int bite;

        private Hunt() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return AcheronHound.this.getTarget() != null && AcheronHound.this.getTarget().isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            AcheronHound me = AcheronHound.this;
            LivingEntity target = me.getTarget();
            if (target == null) {
                return;
            }

            me.getLookControl().setLookAt(target, 30.0F, 30.0F);
            this.leap--;
            this.bite--;
            double distance = me.distanceTo(target);
            if (me.tickCount % 4 == 0) {
                me.getNavigation().moveTo(target, 1.15);
            }

            if (this.leap <= 0 && me.onGround() && distance > 2.5 && distance < 5.0 && me.hasLineOfSight(target)) {
                Vec3 way = target.position().subtract(me.position()).multiply(1.0, 0.0, 1.0).normalize();
                me.setDeltaMovement(way.x * 0.6, 0.38, way.z * 0.6);
                this.leap = 50;
            }

            if (this.bite <= 0 && me.getBoundingBox().inflate(0.6).intersects(target.getBoundingBox())) {
                me.swing(InteractionHand.MAIN_HAND);
                me.doHurtTarget(target);
                this.bite = 22;
            }
        }

        @Override
        public void stop() {
            AcheronHound.this.getNavigation().stop();
        }
    }
}
