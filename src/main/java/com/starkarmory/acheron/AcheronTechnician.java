package com.starkarmory.acheron;

import java.util.Comparator;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Has no weapon and wants none: mends whoever is damaged, starts what a pulse has stopped, runs from players. */
public class AcheronTechnician extends AcheronMob {
    private static final double SEARCH = 14.0;
    private static final double REACH = 3.2;
    private static final float MEND = 1.5F;

    public AcheronTechnician(EntityType<? extends AcheronTechnician> type, Level level) {
        super(type, level);
    }

    @Override
    public AcheronKind kind() {
        return AcheronKind.TECHNICIAN;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new Mend());
        this.goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Player.class, 7.0F, 1.0, 1.25));
        this.goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 0.9));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, AcheronMob.class).setAlertOthers());
    }

    private boolean needsMe(AcheronMob mob) {
        return mob != this && mob.isAlive() && (mob.getHealth() < mob.getMaxHealth() || mob instanceof AcheronMachine machine && machine.disrupted());
    }

    @Nullable
    private AcheronMob patient() {
        return this.level()
            .getEntitiesOfClass(AcheronMob.class, this.getBoundingBox().inflate(SEARCH), this::needsMe)
            .stream()
            .min(Comparator.comparingDouble(mob -> mob.getHealth() / mob.getMaxHealth()))
            .orElse(null);
    }

    private final class Mend extends Goal {
        @Nullable
        private AcheronMob patient;

        private Mend() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            this.patient = AcheronTechnician.this.random.nextInt(reducedTickDelay(10)) == 0 ? AcheronTechnician.this.patient() : null;
            return this.patient != null;
        }

        @Override
        public boolean canContinueToUse() {
            return this.patient != null && AcheronTechnician.this.needsMe(this.patient) && AcheronTechnician.this.distanceToSqr(this.patient) < SEARCH * SEARCH * 2.0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            AcheronTechnician me = AcheronTechnician.this;
            me.getLookControl().setLookAt(this.patient);
            double reach = REACH + this.patient.getBbWidth() / 2.0F;
            if (me.position().distanceTo(this.patient.position().with(net.minecraft.core.Direction.Axis.Y, me.getY())) > reach || Math.abs(this.patient.getY() - me.getY()) > 5.0) {
                me.stance(REST);
                if (me.tickCount % 10 == 0) {
                    me.getNavigation().moveTo(this.patient, 1.15);
                }

                return;
            }

            me.getNavigation().stop();
            me.stance(AIM);
            if (me.tickCount % 10 == 0) {
                this.patient.heal(MEND);
                if (this.patient instanceof AcheronMachine machine) {
                    machine.disrupt(0);
                }

                if (me.level() instanceof ServerLevel level) {
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.patient.getX(), this.patient.getY(0.6), this.patient.getZ(), 6, 0.25, 0.3, 0.25, 0.1);
                }

                me.playSound(SoundEvents.CHAIN_PLACE, 0.5F, 1.6F);
            }
        }

        @Override
        public void stop() {
            this.patient = null;
            AcheronTechnician.this.stance(REST);
        }
    }
}
