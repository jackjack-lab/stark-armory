package com.starkarmory.acheron;

import net.minecraft.world.entity.MoverType;
import net.minecraft.util.Mth;
import com.starkarmory.ability.AbilityTargets;
import com.starkarmory.config.CommonConfig;
import com.starkarmory.entity.RepulsorBlastEntity;
import com.starkarmory.registry.ModSounds;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/** Anybody on the payroll of the Acheron Consortium. They guard a place and never leave it for long. */
public abstract class AcheronMob extends Monster {
    public static final int VIOLET = 0xC45CFF;
    /** What the body is doing, for the model. */
    public static final byte REST = 0;
    public static final byte AIM = 1;
    public static final byte RAISE = 2;
    public static final byte OPEN = 3;
    private static final EntityDataAccessor<Byte> POSE = SynchedEntityData.defineId(AcheronMob.class, EntityDataSerializers.BYTE);
    private static final int GUARD_RADIUS = 16;
    private static final double CHASE = 40.0;
    @Nullable
    private BlockPos post;

    protected AcheronMob(EntityType<? extends AcheronMob> type, Level level) {
        super(type, level);
        this.xpReward = 8;
        this.setNoGravity(this.flies());
    }

    /** Whoever flies steers toward a point, without paths: in the open sky there is nothing to walk around. */
    protected boolean flies() {
        return false;
    }

    protected void steer(Vec3 to, double speed, double grip) {
        Vec3 way = to.subtract(this.position());
        Vec3 wish = way.length() < 0.3 ? Vec3.ZERO : way.normalize().scale(Math.min(speed, way.length() * 0.25));
        this.setDeltaMovement(this.getDeltaMovement().lerp(wish, grip));
    }

    protected void face(Vec3 point) {
        Vec3 way = point.subtract(this.getEyePosition());
        float yaw = (float)Math.toDegrees(Math.atan2(way.z, way.x)) - 90.0F;
        this.setYRot(Mth.approachDegrees(this.getYRot(), yaw, 18.0F));
        this.yBodyRot = this.getYRot();
        this.yHeadRot = this.getYRot();
        this.setXRot((float)-Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())));
    }

    /** Height of the ground below, or far down when there is none. */
    protected double floor(Vec3 at) {
        BlockPos.MutableBlockPos pos = BlockPos.containing(at).mutable();
        for (int i = 0; i < 24; i++) {
            if (this.level().getBlockState(pos).blocksMotion()) {
                return pos.getY() + 1.0;
            }

            pos.move(0, -1, 0);
        }

        return at.y - 24.0;
    }

    @Override
    public void travel(Vec3 input) {
        if (!this.flies()) {
            super.travel(input);
            return;
        }

        if (this.isControlledByLocalInstance()) {
            this.move(MoverType.SELF, this.getDeltaMovement());
            this.setDeltaMovement(this.getDeltaMovement().scale(0.96));
        }

        this.calculateEntityAnimation(false);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return !this.flies() && super.causeFallDamage(distance, multiplier, source);
    }

    /** Which model it wears. */
    public abstract AcheronKind kind();

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(POSE, REST);
    }

    public byte stance() {
        return this.entityData.get(POSE);
    }

    protected void stance(byte pose) {
        this.entityData.set(POSE, pose);
    }

    protected void seekPlayers() {
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, AcheronMob.class).setAlertOthers());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public BlockPos post() {
        return this.post == null ? this.blockPosition() : this.post;
    }

    public void guard(BlockPos pos) {
        this.post = pos.immutable();
        this.restrictTo(this.post, GUARD_RADIUS);
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        this.toughen();
        this.guard(this.blockPosition());
        return super.finalizeSpawn(level, difficulty, reason, data, tag);
    }

    /** Health as the settings want it. */
    protected void toughen() {
        this.scaleHealth(CommonConfig.ACHERON_HEALTH.get());
    }

    protected final void scaleHealth(double scale) {
        this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(AcheronKind.health(this.kind()) * scale);
        this.setHealth(this.getMaxHealth());
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (this.tickCount % 20 == 0 && this.getTarget() != null && this.post != null && this.getTarget().distanceToSqr(this.post.getCenter()) > CHASE * CHASE) {
            this.setTarget(null);
        }
    }

    @Override
    public boolean isAlliedTo(Entity other) {
        return other instanceof AcheronMob || super.isAlliedTo(other);
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !(target instanceof AcheronMob) && super.canAttack(target);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return !(source.getEntity() instanceof AcheronMob) && super.hurt(source, amount);
    }

    protected float power(float base) {
        return base * CommonConfig.ACHERON_DAMAGE.get().floatValue();
    }

    protected Vec3 muzzle() {
        double yaw = Math.toRadians(this.yBodyRot);
        double side = 0.38 * this.getBbWidth() / 0.6;
        return this.position().add(-Math.cos(yaw) * side, this.getBbHeight() * 0.7, -Math.sin(yaw) * side);
    }

    protected static Vec3 middle(LivingEntity target) {
        return target.position().add(0.0, target.getBbHeight() * 0.55, 0.0);
    }

    /** An unstable copy of a repulsor: slow enough to step aside, never quite straight. */
    protected void bolt(Vec3 from, Vec3 at, float damage, float size, double wobble) {
        Vec3 aim = at.subtract(from).normalize().add(this.random.triangle(0.0, wobble), this.random.triangle(0.0, wobble), this.random.triangle(0.0, wobble)).normalize();
        this.level().addFreshEntity(RepulsorBlastEntity.create(this.level(), this, from, aim.scale(1.25), size, this.power(damage), 0.0F, this.glow()));
        this.playSound(ModSounds.ACHERON_SHOT.get(), 0.9F, 0.9F + 0.2F * this.random.nextFloat());
    }

    public int glow() {
        return VIOLET;
    }

    protected void strike(LivingEntity target, DamageSource source, float damage) {
        AbilityTargets.hurt(target, source, this.power(damage));
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.SUIT_POWER_DOWN.get();
    }

    @Override
    public float getVoicePitch() {
        return 1.3F + 0.2F * this.random.nextFloat();
    }

    /** They keep their post when nobody looks. */
    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (this.post != null) {
            tag.put("Post", NbtUtils.writeBlockPos(this.post));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Post")) {
            this.guard(NbtUtils.readBlockPos(tag.getCompound("Post")));
        }
    }
}
