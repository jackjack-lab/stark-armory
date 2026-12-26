package com.starksolution.acheron;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Two rockets on its back: the only one who comes after whoever flies away. */
public class AcheronRaider extends AcheronMob {
    private static final int BURST = 3;
    private static final int GAP = 5;
    private static final int RELOAD = 55;
    private static final double RANGE = 26.0;
    private int reload = 20;
    private int left = BURST;

    public AcheronRaider(EntityType<? extends AcheronRaider> type, Level level) {
        super(type, level);
    }

    @Override
    public AcheronKind kind() {
        return AcheronKind.RAIDER;
    }

    @Override
    protected boolean flies() {
        return true;
    }

    @Override
    protected void registerGoals() {
        this.seekPlayers();
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide && this.isAlive()) {
            double yaw = Math.toRadians(this.yBodyRot);
            for (int side = -1; side <= 1; side += 2) {
                double x = this.getX() + Math.sin(yaw) * 0.35 + Math.cos(yaw) * 0.2 * side;
                double z = this.getZ() - Math.cos(yaw) * 0.35 + Math.sin(yaw) * 0.2 * side;
                this.level().addParticle(ParticleTypes.FLAME, x, this.getY() + 0.75, z, 0.0, -0.12, 0.0);
            }
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity target = this.getTarget();
        this.stance(target == null ? REST : AIM);
        if (target == null) {
            this.idle();
            return;
        }

        boolean sky = this.airborne(target);
        double turn = this.tickCount * 0.03 + this.getId() * 2.1;
        double ring = sky ? 6.0 : 9.0;
        Vec3 spot = target.position().add(Math.cos(turn) * ring, (sky ? 1.0 : 5.0) + Math.sin(turn * 2.0), Math.sin(turn) * ring);
        this.steer(spot, sky ? 0.85 : 0.42, 0.12);
        this.face(middle(target));
        if (--this.reload <= 0 && this.distanceTo(target) < RANGE && this.hasLineOfSight(target)) {
            Vec3 from = this.muzzle();
            this.bolt(from, this.lead(target, from, BOLT_SPEED), 3.0F, 0.22F, 0.05);
            this.reload = --this.left > 0 ? GAP : RELOAD;
            this.left = this.left > 0 ? this.left : BURST;
        }
    }

    /** Just above its post, or where somebody has disappeared. */
    private void idle() {
        Vec3 seen = this.lastSeen();
        Vec3 home = seen == null ? Vec3.atBottomCenterOf(this.post()).add(0.0, 0.6, 0.0) : seen.add(0.0, 5.0, 0.0);
        this.steer(home.add(0.0, 0.25 * Math.sin(this.tickCount * 0.08), 0.0), 0.35, 0.1);
        double turn = Math.sin(this.tickCount * 0.012 + this.getId()) * Math.PI;
        this.face(this.getEyePosition().add(Math.cos(turn) * 5.0, -0.5, Math.sin(turn) * 5.0));
    }
}
