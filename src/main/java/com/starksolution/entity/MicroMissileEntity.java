package com.starksolution.entity;

import com.starksolution.ability.AbilityExplosions;
import com.starksolution.ability.AbilityTargets;
import com.starksolution.registry.ModDamageTypes;
import com.starksolution.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.event.ForgeEventFactory;
import org.jetbrains.annotations.Nullable;

public class MicroMissileEntity extends Projectile implements StarkProjectile {
    private static final int LIFETIME = 100;
    private float damage = 6.0F;
    private float blastRadius = 1.6F;
    private int launchTicks = 6;
    private float turnRate = 0.28F;
    private float maxSpeed = 1.6F;
    private float acceleration = 0.08F;
    private int targetId = -1;
    private Vec3 aimPoint;
    private boolean piercing;

    public MicroMissileEntity(EntityType<? extends MicroMissileEntity> type, Level level) {
        super(type, level);
    }

    public static MicroMissileEntity create(
        Level level, LivingEntity owner, Vec3 from, Vec3 launchVelocity, @Nullable Entity target, Vec3 aimPoint, float damage, float blastRadius
    ) {
        MicroMissileEntity missile = new MicroMissileEntity(ModEntities.MICRO_MISSILE.get(), level);
        missile.setOwner(owner);
        missile.setPos(from);
        missile.setDeltaMovement(launchVelocity);
        missile.targetId = target == null ? -1 : target.getId();
        missile.aimPoint = aimPoint;
        missile.damage = damage;
        missile.blastRadius = blastRadius;
        missile.faceMovement();
        return missile;
    }

    public MicroMissileEntity piercing() {
        this.piercing = true;
        return this;
    }

    public MicroMissileEntity flight(int launchTicks, float turnRate, float maxSpeed, float acceleration) {
        this.launchTicks = launchTicks;
        this.turnRate = turnRate;
        this.maxSpeed = maxSpeed;
        this.acceleration = acceleration;
        return this;
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.exhaust();
        } else {
            this.steer();
            if (com.starksolution.config.CommonConfig.LIGHTS_SHOTS.get() && this.level() instanceof net.minecraft.server.level.ServerLevel server) {
                com.starksolution.suit.SuitLights.near(server, this.position(), com.starksolution.suit.SuitLights.SHOT - 2, 2);
            }

            HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
            if (hit.getType() != Type.MISS && !ForgeEventFactory.onProjectileImpact(this, hit)) {
                this.onHit(hit);
                if (this.isRemoved()) {
                    return;
                }
            }

            Entity target = this.target();
            if (target != null && target.getBoundingBox().inflate(0.5).contains(this.position())) {
                this.detonate(this.position());
            } else if (this.tickCount > 100) {
                this.detonate(this.position());
            } else {
                Vec3 motion = this.getDeltaMovement();
                this.setPos(this.getX() + motion.x, this.getY() + motion.y, this.getZ() + motion.z);
                this.faceMovement();
            }
        }
    }

    private void steer() {
        Vec3 velocity = this.getDeltaMovement();
        Vec3 dir = velocity.lengthSqr() < 1.0E-6 ? new Vec3(0.0, 1.0, 0.0) : velocity.normalize();
        if (this.tickCount <= this.launchTicks) {
            this.setDeltaMovement(dir.scale(Math.max(0.3, velocity.length() * 0.9)));
        } else {
            Entity target = this.target();
            Vec3 goal = target != null && target.isAlive() ? target.getBoundingBox().getCenter() : this.aimPoint;
            if (goal != null) {
                Vec3 wanted = goal.subtract(this.position());
                if (wanted.lengthSqr() > 1.0E-4) {
                    dir = dir.add(wanted.normalize().subtract(dir).scale(this.turnRate)).normalize();
                }
            }

            double speed = Math.min(this.maxSpeed, velocity.length() + this.acceleration);
            this.setDeltaMovement(dir.scale(speed));
        }
    }

    @Nullable
    private Entity target() {
        return this.targetId < 0 ? null : this.level().getEntity(this.targetId);
    }

    private void exhaust() {
        Vec3 back = new Vec3(this.getX() - this.xo, this.getY() - this.yo, this.getZ() - this.zo);
        if (!(back.lengthSqr() < 1.0E-6)) {
            Vec3 tail = this.position().subtract(back.normalize().scale(0.25));
            if (this.isInWater()) {
                for (int i = 0; i < 3; i++) {
                    this.level().addParticle(ParticleTypes.BUBBLE, tail.x, tail.y + 0.1, tail.z, 0.0, 0.02, 0.0);
                }

                return;
            }

            this.level().addParticle(ParticleTypes.SMALL_FLAME, tail.x, tail.y + 0.1, tail.z, 0.0, 0.0, 0.0);
            if (com.starksolution.config.ClientConfig.SHOT_DETAILS.get()) {
                // A glowing tail and a trail of smoke that stays a while.
                this.level().addParticle(com.starksolution.registry.ModParticles.FLASH.get(), tail.x, tail.y + 0.1, tail.z, 0.35, 2.0, 0xFFC27A);
                for (int i = 0; i < 2; i++) {
                    Vec3 at = tail.subtract(back.scale(i * 0.5));
                    this.level().addParticle(com.starksolution.registry.ModParticles.SMOKE.get(), at.x, at.y + 0.1, at.z, 0.0, 0.008, 0.0);
                }
            } else {
                this.level().addParticle(ParticleTypes.SMOKE, tail.x, tail.y + 0.1, tail.z, 0.0, 0.01, 0.0);
            }
        }
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return super.canHitEntity(entity) && AbilityTargets.canHarm(this.getOwner(), entity);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        this.detonate(result.getLocation());
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        this.detonate(result.getLocation());
    }

    private void detonate(Vec3 pos) {
        AbilityExplosions.detonate(
            this,
            this.getOwner(),
            pos,
            this.blastRadius,
            this.damage,
            this.piercing ? ModDamageTypes.source(this.level(), ModDamageTypes.ARMOR_PIERCING, this, this.getOwner()) : null
        );
        this.discard();
    }

    private void faceMovement() {
        Vec3 v = this.getDeltaMovement();
        if (!(v.lengthSqr() < 1.0E-6)) {
            this.setYRot((float)(Mth.atan2(v.x, v.z) * 180.0F / (float)Math.PI));
            this.setXRot((float)(Mth.atan2(v.y, v.horizontalDistance()) * 180.0F / (float)Math.PI));
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distanceSq) {
        return distanceSq < 16384.0;
    }

    @Override
    public boolean isNoGravity() {
        return true;
    }
}
