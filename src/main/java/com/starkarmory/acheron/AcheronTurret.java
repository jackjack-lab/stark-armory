package com.starkarmory.acheron;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Bolted to the floor: three quick shots, then it has to cool. */
public class AcheronTurret extends AcheronMob implements AcheronMachine {
    private static final int BURST = 3;
    private static final int GAP = 6;
    private static final int COOLING = 45;
    private int off;
    private int wait = COOLING;
    private int left = BURST;

    public AcheronTurret(EntityType<? extends AcheronTurret> type, Level level) {
        super(type, level);
    }

    @Override
    public AcheronKind kind() {
        return AcheronKind.TURRET;
    }

    @Override
    protected void registerGoals() {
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
    protected void customServerAiStep() {
        super.customServerAiStep();
        this.setDeltaMovement(0.0, Math.min(0.0, this.getDeltaMovement().y), 0.0);
        if (this.off > 0) {
            this.off--;
            this.setXRot(35.0F);
            if (this.tickCount % 8 == 0 && this.level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY(0.8), this.getZ(), 2, 0.1, 0.1, 0.1, 0.01);
            }

            return;
        }

        LivingEntity target = this.getTarget();
        if (target == null) {
            return;
        }

        this.getLookControl().setLookAt(target, 12.0F, 50.0F);
        if (--this.wait <= 0 && this.hasLineOfSight(target)) {
            Vec3 aim = Vec3.directionFromRotation(this.getXRot(), this.getYHeadRot());
            Vec3 side = Vec3.directionFromRotation(0.0F, this.getYHeadRot() + 90.0F).scale(this.left % 2 == 0 ? 0.42 : -0.42);
            this.bolt(this.getEyePosition().add(aim.scale(0.8)).add(side), middle(target), 3.0F, 0.2F, 0.03);
            this.wait = --this.left > 0 ? GAP : COOLING;
            this.left = this.left > 0 ? this.left : BURST;
        }
    }

    @Override
    public int getMaxHeadXRot() {
        return 80;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }
}
