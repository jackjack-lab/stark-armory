package com.starksolution.entity;

import com.starksolution.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public class SuitcaseEntity extends Entity implements GeoEntity {
    private static final RawAnimation OPEN = RawAnimation.begin().thenPlayAndHold("open");
    private static final int LIFETIME = 70;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public SuitcaseEntity(EntityType<? extends SuitcaseEntity> type, Level level) {
        super(type, level);
    }

    public static SuitcaseEntity create(ServerLevel level, Vec3 where, float yaw) {
        SuitcaseEntity suitcase = new SuitcaseEntity(ModEntities.SUITCASE.get(), level);
        suitcase.moveTo(where.x, where.y, where.z, yaw, 0.0F);
        return suitcase;
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.onGround()) {
            this.setDeltaMovement(this.getDeltaMovement().add(0.0, -0.04, 0.0));
            this.move(MoverType.SELF, this.getDeltaMovement());
            this.setDeltaMovement(this.getDeltaMovement().scale(0.9));
        }

        if (this.level().isClientSide) {
            if (this.tickCount > 4 && this.tickCount < 40 && this.random.nextInt(3) == 0) {
                this.level()
                    .addParticle(
                        ParticleTypes.ELECTRIC_SPARK,
                        this.getX() + (this.random.nextDouble() - 0.5) * 0.8,
                        this.getY() + 0.3,
                        this.getZ() + (this.random.nextDouble() - 0.5) * 0.8,
                        0.0,
                        0.05,
                        0.0
                    );
            }
        } else {
            if (this.tickCount > 70) {
                ((ServerLevel)this.level()).sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 0.2, this.getZ(), 6, 0.3, 0.1, 0.3, 0.02);
                this.discard();
            }
        }
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public void registerControllers(ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "lid", 0, state -> state.setAndContinue(OPEN)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
