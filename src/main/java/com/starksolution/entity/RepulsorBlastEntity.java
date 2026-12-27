package com.starksolution.entity;

import com.starksolution.ability.AbilityExplosions;
import com.starksolution.ability.AbilityTargets;
import com.starksolution.ability.MechRubble;
import com.starksolution.registry.ModDamageTypes;
import com.starksolution.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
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

public class RepulsorBlastEntity extends Projectile implements StarkProjectile {
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(RepulsorBlastEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(RepulsorBlastEntity.class, EntityDataSerializers.INT);
    private static final int LIFETIME = 30;
    /** From this size on a shot can bring down an armoured door. */
    private static final float STRONG = 0.45F;
    /** Still between the hands of its owner, growing. */
    private static final EntityDataAccessor<Boolean> HELD = SynchedEntityData.defineId(RepulsorBlastEntity.class, EntityDataSerializers.BOOLEAN);
    private static final int LONGEST_HOLD = 40;
    private float damage = 4.0F;
    private float blastRadius;

    public RepulsorBlastEntity(EntityType<? extends RepulsorBlastEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static RepulsorBlastEntity create(Level level, LivingEntity owner, Vec3 from, Vec3 velocity, float size, float damage, float blastRadius, int color) {
        RepulsorBlastEntity blast = new RepulsorBlastEntity(ModEntities.REPULSOR_BLAST.get(), level);
        blast.setOwner(owner);
        blast.setPos(from);
        blast.setDeltaMovement(velocity);
        blast.faceMovement();
        blast.entityData.set(SIZE, size);
        blast.entityData.set(COLOR, color);
        blast.damage = damage;
        blast.blastRadius = blastRadius;
        return blast;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(SIZE, 0.2F);
        this.entityData.define(HELD, false);
        this.entityData.define(COLOR, 12580095);
    }

    /** Kept between two hands until it is let go. */
    public static RepulsorBlastEntity hold(Level level, LivingEntity owner, int color) {
        RepulsorBlastEntity blast = create(level, owner, between(owner, 1.0F), Vec3.ZERO, 0.1F, 0.0F, 0.0F, color);
        blast.entityData.set(HELD, true);
        return blast;
    }

    public void grow(float size) {
        this.entityData.set(SIZE, size);
    }

    public void release(Vec3 velocity, float damage, float blastRadius) {
        this.entityData.set(HELD, false);
        this.tickCount = 0;
        this.damage = damage;
        this.blastRadius = blastRadius;
        this.setDeltaMovement(velocity);
        this.faceMovement();
    }

    public boolean held() {
        return this.entityData.get(HELD);
    }

    /** In front of the chest, where the palms meet. */
    public static Vec3 between(LivingEntity owner, float partialTick) {
        return owner.getEyePosition(partialTick).add(owner.getViewVector(partialTick).scale(1.05)).subtract(0.0, 0.42, 0.0);
    }

    public float size() {
        return this.entityData.get(SIZE);
    }

    public int color() {
        return this.entityData.get(COLOR);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.held()) {
            if (this.getOwner() instanceof LivingEntity owner && owner.isAlive() && this.tickCount < LONGEST_HOLD) {
                this.setPos(between(owner, 1.0F));
                this.setDeltaMovement(Vec3.ZERO);
            } else if (!this.level().isClientSide) {
                this.discard();
            }

            return;
        }

        Vec3 motion = this.getDeltaMovement();
        if (this.level().isClientSide && this.tickCount == 1 && com.starksolution.config.ClientConfig.SHOT_DETAILS.get()) {
            // The flash of the shot where it leaves.
            int rgb = this.color() & 0xFFFFFF;
            this.level().addParticle(com.starksolution.registry.ModParticles.FLASH.get(), this.getX(), this.getY(), this.getZ(), 1.1, 3.0, rgb == 0 ? 0xE0F4FF : rgb);
        }

        if (!this.level().isClientSide) {
            if (com.starksolution.config.CommonConfig.LIGHTS_SHOTS.get() && this.level() instanceof ServerLevel server) {
                com.starksolution.suit.SuitLights.near(server, this.position(), com.starksolution.suit.SuitLights.SHOT, 2);
            }

            HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
            if (hit.getType() != Type.MISS && !ForgeEventFactory.onProjectileImpact(this, hit)) {
                this.onHit(hit);
                if (this.isRemoved()) {
                    return;
                }
            }

            if (this.tickCount > 30) {
                if (this.blastRadius > 0.0F) {
                    this.burst(this.position());
                } else {
                    this.discard();
                }

                return;
            }
        } else {
            this.trail(motion);
        }

        this.setPos(this.getX() + motion.x, this.getY() + motion.y, this.getZ() + motion.z);
    }

    private void trail(Vec3 motion) {
        int steps = 2 + Math.round(this.size() * 4.0F);

        for (int i = 0; i < steps; i++) {
            double t = (double)i / steps;
            this.level()
                .addParticle(
                    ParticleTypes.ELECTRIC_SPARK,
                    this.getX() - motion.x * t,
                    this.getY() + this.getBbHeight() / 2.0F - motion.y * t,
                    this.getZ() - motion.z * t,
                    0.0,
                    0.0,
                    0.0
                );
        }
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return super.canHitEntity(entity) && AbilityTargets.canHarm(this.getOwner(), entity);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (this.blastRadius > 0.0F) {
            this.burst(result.getLocation());
        } else {
            if (result.getEntity() instanceof LivingEntity target) {
                AbilityTargets.hurt(target, ModDamageTypes.source(this.level(), ModDamageTypes.REPULSOR, this, this.getOwner()), this.damage);
                Vec3 push = this.getDeltaMovement().normalize().scale(0.35 + this.size());
                target.push(push.x, 0.15, push.z);
            }

            this.sparks(result.getLocation());
            this.discard();
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (this.blastRadius > 0.0F) {
            this.burst(result.getLocation());
        } else {
            this.sparks(result.getLocation());
            MechRubble.shot(this.getOwner(), result.getLocation(), 1.3);
            if (this.size() >= STRONG && !(this.getOwner() instanceof com.starksolution.acheron.AcheronMob)) {
                com.starksolution.block.AcheronDoorBlock.blast(this.level(), result.getLocation(), 0.3);
            }
            this.discard();
        }
    }

    private void burst(Vec3 pos) {
        AbilityExplosions.detonate(this, this.getOwner(), pos, this.blastRadius, this.damage);
        this.discard();
    }

    private void sparks(Vec3 pos) {
        if (this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y, pos.z, 10, 0.15, 0.15, 0.15, 0.3);
            server.sendParticles(ParticleTypes.SMOKE, pos.x, pos.y, pos.z, 3, 0.1, 0.1, 0.1, 0.02);
        }
    }

    private void faceMovement() {
        Vec3 v = this.getDeltaMovement();
        this.setYRot((float)(Mth.atan2(v.x, v.z) * 180.0F / (float)Math.PI));
        this.setXRot((float)(Mth.atan2(v.y, v.horizontalDistance()) * 180.0F / (float)Math.PI));
        this.yRotO = this.getYRot();
        this.xRotO = this.getXRot();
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
