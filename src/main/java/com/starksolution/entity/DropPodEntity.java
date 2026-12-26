package com.starksolution.entity;

import com.starksolution.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class DropPodEntity extends Entity implements GeoEntity {
    private static final EntityDataAccessor<Byte> STAGE = SynchedEntityData.defineId(DropPodEntity.class, EntityDataSerializers.BYTE);
    private static final RawAnimation OPEN = RawAnimation.begin().thenPlayAndHold("open");
    private static final int WAIT_BEFORE_LEAVING = 140;
    private static final int LEAVING_TICKS = 80;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int stageTicks;
    private int lerpSteps;
    private double lerpX;
    private double lerpY;
    private double lerpZ;

    public DropPodEntity(EntityType<? extends DropPodEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static DropPodEntity create(ServerLevel level, Vec3 top, float yaw) {
        DropPodEntity pod = new DropPodEntity(ModEntities.DROP_POD.get(), level);
        pod.moveTo(top.x, top.y, top.z, yaw, 0.0F);
        return pod;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(STAGE, (byte)DropPodEntity.Stage.FALLING.ordinal());
    }

    public DropPodEntity.Stage stage() {
        return DropPodEntity.Stage.values()[Mth.clamp(this.entityData.get(STAGE), 0, DropPodEntity.Stage.values().length - 1)];
    }

    public void setStage(DropPodEntity.Stage stage) {
        this.entityData.set(STAGE, (byte)stage.ordinal());
        this.stageTicks = 0;
    }

    @Override
    public void tick() {
        super.tick();
        this.stageTicks++;
        if (this.level().isClientSide) {
            this.clientTick();
        } else {
            Vec3 v = this.getDeltaMovement();
            if (v.lengthSqr() > 0.0) {
                this.setPos(this.getX() + v.x, this.getY() + v.y, this.getZ() + v.z);
            }

            switch (this.stage()) {
                case OPEN:
                    if (this.stageTicks > 140) {
                        this.setStage(DropPodEntity.Stage.LEAVING);
                    }
                    break;
                case LEAVING:
                    this.setDeltaMovement(0.0, Math.min(2.5, 0.05 + this.stageTicks * 0.04), 0.0);
                    if (this.stageTicks > 80) {
                        this.discard();
                    }
            }
        }
    }

    private void clientTick() {
        if (this.lerpSteps > 0) {
            this.setPos(
                this.getX() + (this.lerpX - this.getX()) / this.lerpSteps,
                this.getY() + (this.lerpY - this.getY()) / this.lerpSteps,
                this.getZ() + (this.lerpZ - this.getZ()) / this.lerpSteps
            );
            this.lerpSteps--;
        }

        DropPodEntity.Stage stage = this.stage();
        if (stage == DropPodEntity.Stage.FALLING) {
            for (int i = 0; i < 6; i++) {
                double y = this.getY() + this.getBbHeight() + this.random.nextDouble() * 3.0;
                double dx = (this.random.nextDouble() - 0.5) * 0.8;
                double dz = (this.random.nextDouble() - 0.5) * 0.8;
                this.level().addParticle(ParticleTypes.FLAME, this.getX() + dx, y - 1.5, this.getZ() + dz, 0.0, 0.05, 0.0);
                this.level().addParticle(ParticleTypes.LARGE_SMOKE, this.getX() + dx, y, this.getZ() + dz, 0.0, 0.1, 0.0);
                this.level().addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, this.getX() + dx, y + 1.0, this.getZ() + dz, 0.0, 0.02, 0.0);
            }
        } else if (stage == DropPodEntity.Stage.LEAVING) {
            for (int i = 0; i < 3; i++) {
                double dx = (this.random.nextDouble() - 0.5) * 0.6;
                double dz = (this.random.nextDouble() - 0.5) * 0.6;
                this.level().addParticle(ParticleTypes.FLAME, this.getX() + dx, this.getY() - 0.2, this.getZ() + dz, 0.0, -0.3, 0.0);
                this.level().addParticle(ParticleTypes.LARGE_SMOKE, this.getX() + dx, this.getY() - 0.6, this.getZ() + dz, 0.0, -0.1, 0.0);
            }
        } else if (stage == DropPodEntity.Stage.LANDED && this.stageTicks < 30 && this.random.nextInt(2) == 0) {
            this.level()
                .addParticle(
                    ParticleTypes.LARGE_SMOKE,
                    this.getX() + (this.random.nextDouble() - 0.5) * 2.0,
                    this.getY() + 0.3,
                    this.getZ() + (this.random.nextDouble() - 0.5) * 2.0,
                    0.0,
                    0.04,
                    0.0
                );
        }
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
        this.lerpX = x;
        this.lerpY = y;
        this.lerpZ = z;
        this.setYRot(yRot);
        this.lerpSteps = Math.max(1, steps);
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 65536.0;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public void registerControllers(ControllerRegistrar controllers) {
        controllers.add(
            new AnimationController<>(
                this, "doors", 0, state -> this.stage().ordinal() >= DropPodEntity.Stage.OPEN.ordinal() ? state.setAndContinue(OPEN) : PlayState.STOP
            )
        );
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    public enum Stage {
        FALLING,
        LANDED,
        OPEN,
        LEAVING;
    }
}
