package com.starksolution.acheron;

import com.starksolution.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Bolted to the floor and folded into its base until the alarm; then three quick shots, and it has to cool. */
public class AcheronTurret extends AcheronMob implements AcheronMachine {
    private static final int BURST = 3;
    private static final int GAP = 6;
    private static final int COOLING = 45;
    private static final float RISE = 0.05F;
    /** What a blow is worth on the closed shell. */
    private static final float SHELL = 0.5F;
    private int off;
    private int wait = COOLING;
    private int left = BURST;
    /** From 0, folded, to 1, up. Both sides count it from the alarm. */
    private float lift;
    private float liftBefore;
    private boolean rebuilt;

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
        if (target == null || !this.raised()) {
            this.wait = Math.max(this.wait, 12);
            return;
        }

        this.getLookControl().setLookAt(target, 12.0F, 50.0F);
        if (--this.wait <= 0 && this.hasLineOfSight(target)) {
            Vec3 aim = Vec3.directionFromRotation(this.getXRot(), this.getYHeadRot());
            Vec3 side = Vec3.directionFromRotation(0.0F, this.getYHeadRot() + 90.0F).scale(this.left % 2 == 0 ? 0.42 : -0.42);
            Vec3 from = this.getEyePosition().add(aim.scale(0.8)).add(side);
            this.bolt(from, this.lead(target, from, BOLT_SPEED), 3.0F, 0.2F, 0.03);
            this.wait = --this.left > 0 ? GAP : COOLING;
            this.left = this.left > 0 ? this.left : BURST;
        }
    }

    public boolean raised() {
        return this.lift >= 1.0F;
    }

    public float lift(float partialTick) {
        return Mth.lerp(partialTick, this.liftBefore, this.lift);
    }

    /** Put up again by a technician: half as strong, and nothing left in it to take. */
    public boolean rebuilt() {
        return this.rebuilt;
    }

    public static AcheronTurret rebuild(ServerLevel level, BlockPos post) {
        AcheronTurret turret = new AcheronTurret(ModEntities.ACHERON_TURRET.get(), level);
        turret.moveTo(post.getX() + 0.5, post.getY(), post.getZ() + 0.5, 0.0F, 0.0F);
        turret.toughen();
        turret.guard(post);
        turret.setHealth(turret.getMaxHealth() / 2.0F);
        turret.setPersistenceRequired();
        turret.rebuilt = true;
        turret.xpReward = 0;
        level.addFreshEntity(turret);
        return turret;
    }

    @Override
    public void tick() {
        super.tick();
        this.liftBefore = this.lift;
        if (this.lift != (this.alerted() ? 1.0F : 0.0F) && !this.disrupted()) {
            this.lift = Mth.clamp(this.lift + (this.alerted() ? RISE : -RISE), 0.0F, 1.0F);
            this.refreshDimensions();
        }
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        EntityDimensions up = super.getDimensions(pose);
        return up.scale(1.0F, 0.55F + 0.45F * this.lift);
    }

    @Override
    protected boolean inView(LivingEntity who) {
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return super.hurt(source, this.raised() || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) ? amount : amount * SHELL);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (this.level() instanceof ServerLevel level) {
            AcheronTechnician.fallen(level, this);
        }
    }

    @Override
    protected boolean shouldDropLoot() {
        return !this.rebuilt && super.shouldDropLoot();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Rebuilt", this.rebuilt);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.rebuilt = tag.getBoolean("Rebuilt");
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
