package com.starksolution.entity;

import com.starksolution.flight.BodyLean;
import com.starksolution.ability.AbilityTargets;
import com.starksolution.client.recall.PieceEffects;
import com.starksolution.config.CommonConfig;
import com.starksolution.recall.PieceSteering;
import com.starksolution.recall.SuitPiece;
import com.starksolution.registry.ModDamageTypes;
import com.starksolution.registry.ModEntities;
import com.starksolution.registry.ModSounds;
import com.starksolution.suit.ModSuits;
import com.starksolution.suit.SuitDefinition;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public class SuitPieceEntity extends Entity implements GeoEntity {
    private static final EntityDataAccessor<Byte> PIECE = SynchedEntityData.defineId(SuitPieceEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<String> SUIT = SynchedEntityData.defineId(SuitPieceEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> IN_CASE = SynchedEntityData.defineId(SuitPieceEntity.class, EntityDataSerializers.BOOLEAN);
    private static final int STUCK_TICKS = 60;
    private static final int DOCK_STUCK_TICKS = 10;
    private static final int NOCLIP_TICKS = 30;
    private static final double LOCK_DISTANCE = 0.4;
    private static final float MAX_LEAN = 35.0F;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private boolean controlled;
    private Vec3 goal = Vec3.ZERO;
    private float goalYaw;
    private boolean lockable;
    private boolean arrived;
    private double maxSpeed = 1.1;
    private double maxForce = 0.14;
    private float impactDamage = 4.0F;
    private int noclipTicks;
    private int stuckTicks;
    private double bestDistance = Double.MAX_VALUE;
    @Nullable
    private UUID ownerId;
    @Nullable
    private UUID wearerId;
    private final IntSet struck = new IntOpenHashSet();
    private int hits;
    private boolean harmless;
    private boolean exact;
    private boolean blocked;
    private int lerpSteps;
    private double lerpX;
    private double lerpY;
    private double lerpZ;
    private float lerpYRot;
    private float lerpXRot;
    private boolean effectsStarted;
    private static final double TELEPORT_SQR = 144.0;
    @Nullable
    private LivingEntity dockTarget;
    @Nullable
    private Vec3 lastWearerPos;
    private Vec3 wearerVelocity = Vec3.ZERO;
    /** Velocity in the wearer's frame: this is what steering controls while docking. */
    private Vec3 approach = Vec3.ZERO;
    private int dockAge;
    private static final float CASE_TICKS = 4.0F;
    private int caseTicks;
    /** Above zero: straight to the goal at this pace, whatever is in the way. */
    private double slide;
    private int hurry;
    private int fade;
    private int lockAge = -1;
    private int lockDuration;
    private Vec3 lockOffset = Vec3.ZERO;

    public SuitPieceEntity(EntityType<? extends SuitPieceEntity> type, Level level) {
        super(type, level);
    }

    public static SuitPieceEntity create(ServerLevel level, SuitDefinition suit, SuitPiece piece, Vec3 center, Vec3 velocity, float yaw) {
        SuitPieceEntity entity = new SuitPieceEntity(ModEntities.SUIT_PIECE.get(), level);
        entity.entityData.set(PIECE, (byte)piece.ordinal());
        entity.entityData.set(SUIT, suit.id());
        entity.setCenter(center);
        entity.setDeltaMovement(velocity);
        entity.setYRot(yaw);
        entity.yRotO = yaw;
        entity.goal = center;
        entity.goalYaw = yaw;
        entity.controlled = true;
        return entity;
    }

    /** Never added to a level: something for a machine to hold. */
    public static SuitPieceEntity display(Level level, SuitPiece piece) {
        SuitPieceEntity entity = new SuitPieceEntity(ModEntities.SUIT_PIECE.get(), level);
        entity.entityData.set(PIECE, (byte)piece.ordinal());
        return entity;
    }

    public void show(SuitDefinition suit, float yaw) {
        this.entityData.set(SUIT, suit.id());
        this.setYRot(yaw);
        this.yRotO = yaw;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(PIECE, (byte)0);
        this.entityData.define(SUIT, "");
        this.entityData.define(IN_CASE, false);
    }

    public SuitPiece piece() {
        return SuitPiece.byId(this.entityData.get(PIECE));
    }

    @Nullable
    public SuitDefinition suit() {
        return ModSuits.byId(this.entityData.get(SUIT));
    }

    /** Standing in a case: drawn as large as the case shows its suits. */
    public void inCase(boolean inside) {
        this.entityData.set(IN_CASE, inside);
    }

    /** The wearer hits the ground in so many ticks: be there before. 0 = no hurry. */
    public void hurry(int ticks) {
        this.hurry = ticks;
    }

    /** Leaves the picture to whatever takes its place, once that is there to be seen. */
    public void fadeIn(int ticks) {
        this.fade = ticks;
    }

    /** Hangs still in its place. */
    public SuitPieceEntity hold() {
        this.arrived = true;
        return this;
    }

    /** In or out of a case: a straight line at an even pace. */
    public void slide(Vec3 goal, double speed) {
        this.goal = goal;
        this.slide = speed;
        this.arrived = false;
    }

    private void slideStep() {
        Vec3 way = this.goal.subtract(this.center());
        this.noPhysics = true;
        this.setYRot(Mth.rotLerp(0.3F, this.getYRot(), this.goalYaw));
        this.setXRot(this.getXRot() * 0.7F);
        if (way.length() <= this.slide) {
            this.slide = 0.0;
            this.arrived = true;
            this.setCenter(this.goal);
            this.setYRot(this.goalYaw);
            this.setXRot(0.0F);
            this.setDeltaMovement(Vec3.ZERO);
        } else {
            Vec3 step = way.normalize().scale(this.slide);
            this.setDeltaMovement(step);
            this.setCenter(this.center().add(step));
        }
    }

    /** 0 = as large as life, 1 = as the case shows it. */
    public float inCase(float partialTick) {
        boolean inside = this.entityData.get(IN_CASE);
        return this.tickCount == 0 ? (inside ? 1.0F : 0.0F) : Mth.clamp((this.caseTicks + (inside ? partialTick : -partialTick)) / CASE_TICKS, 0.0F, 1.0F);
    }

    public void plan(Vec3 goal, float goalYaw, boolean lockable) {
        this.goal = goal;
        this.goalYaw = goalYaw;
        this.lockable = lockable;
    }

    /**
     * Flies onto the body of a wearer who may be running, falling or flying. Steering happens in the wearer's
     * own frame, so the piece always gains on them by its closing speed, however fast they move.
     */
    public void dock(LivingEntity wearer) {
        if (this.dockTarget != wearer) {
            this.dockTarget = wearer;
            this.lastWearerPos = null;
            this.wearerVelocity = Vec3.ZERO;
            this.dockAge = 0;
            this.lockAge = -1;
            this.lockable = true;
            this.arrived = false;
            this.slide = 0.0;
        }
    }

    /** Ticks spent chasing the wearer. */
    public int dockAge() {
        return this.dockAge;
    }

    private void dockTick(LivingEntity wearer) {
        Vec3 position = wearer.position();
        Vec3 moved = this.lastWearerPos == null ? Vec3.ZERO : position.subtract(this.lastWearerPos);
        if (moved.lengthSqr() > TELEPORT_SQR) {
            moved = Vec3.ZERO;
        }

        if (this.lastWearerPos == null) {
            this.approach = this.getDeltaMovement();
        }

        this.lastWearerPos = position;
        this.wearerVelocity = this.wearerVelocity.lerp(moved, 0.6);
        this.dockAge++;
        this.goal = this.piece().anchor(wearer);
        this.goalYaw = wearer.yBodyRot;
        if (this.arrived) {
            this.setDeltaMovement(Vec3.ZERO);
            this.setCenter(this.goal);
        } else if (this.lockAge >= 0) {
            this.closeOn();
        } else {
            this.chase();
        }
    }

    private void chase() {
        double runningSpeed = this.wearerVelocity.length();
        double closing = this.maxSpeed / 1.1 * CommonConfig.PIECE_CLOSING_SPEED.get() + this.dockAge * CommonConfig.PIECE_CLOSING_GROWTH.get();
        double force = this.maxForce + this.dockAge * 0.01;
        Vec3 center = this.center();
        if (this.hurry > 0) {
            closing = Math.max(closing, center.distanceTo(this.goal) / Math.max(2.0, this.hurry * 0.5));
            force = Math.max(force, closing * 0.4);
        }

        Vec3 predicted = this.goal.add(this.wearerVelocity);
        this.trackStuck(center.distanceTo(this.goal));
        boolean ghost = this.noclipTicks > 0;
        if (ghost) {
            this.noclipTicks--;
        }

        this.noPhysics = ghost;
        this.approach = PieceSteering.step(this.level(), this, center, this.approach, this.goal, closing, force, !ghost, this.getId());
        Vec3 velocity = this.approach.add(this.wearerVelocity);
        this.setDeltaMovement(velocity);
        this.move(MoverType.SELF, velocity);
        if (!ghost && (this.horizontalCollision || this.verticalCollision)) {
            this.approach = this.approach.scale(0.6);
        }

        this.setDeltaMovement(velocity);
        Vec3 from = center.subtract(this.goal);
        Vec3 to = this.center().subtract(predicted);
        double miss = closestToOrigin(from, to);
        double latch = CommonConfig.PIECE_LATCH_RADIUS.get() + 0.35 * runningSpeed;
        double dock = CommonConfig.PIECE_DOCK_RADIUS.get() + 0.5 * runningSpeed;
        this.orient(velocity, to.length());
        if (miss <= dock) {
            this.lockAge = 0;
            this.lockDuration = miss <= latch ? 4 : 6;
            this.lockOffset = to.length() > dock ? to.normalize().scale(dock) : to;
            this.noPhysics = true;
        } else {
            this.strike(velocity);
        }
    }

    private void closeOn() {
        this.lockAge++;
        double left = 1.0 - Math.min(1.0, (double)this.lockAge / this.lockDuration);
        this.setCenter(this.goal.add(this.lockOffset.scale(left * left)));
        this.setDeltaMovement(this.wearerVelocity);
        this.setYRot(Mth.rotLerp(0.5F, this.getYRot(), this.goalYaw));
        this.setXRot(Mth.lerp(0.5F, this.getXRot(), this.dockTarget == null ? 0.0F : BodyLean.of(this.dockTarget, 1.0F).tilt()));
        if (this.lockAge >= this.lockDuration) {
            this.arrived = true;
            this.setYRot(this.goalYaw);
        }
    }

    /** Smallest distance from the origin to the segment a-b: a fast piece cannot jump over its target. */
    private static double closestToOrigin(Vec3 a, Vec3 b) {
        Vec3 path = b.subtract(a);
        double lengthSqr = path.lengthSqr();
        double t = lengthSqr < 1.0E-8 ? 0.0 : Mth.clamp(-a.dot(path) / lengthSqr, 0.0, 1.0);
        return a.add(path.scale(t)).length();
    }

    public SuitPieceEntity tune(double maxSpeed, double maxForce, float impactDamage) {
        this.maxSpeed = maxSpeed;
        this.maxForce = maxForce;
        this.impactDamage = impactDamage;
        return this;
    }

    /** Touches nobody on its way. */
    public SuitPieceEntity harmless() {
        this.harmless = true;
        return this;
    }

    /** Hits for its damage as written, however fast it is. */
    public SuitPieceEntity exact() {
        this.exact = true;
        return this;
    }

    public SuitPieceEntity ghost(int ticks) {
        this.noclipTicks = ticks;
        return this;
    }

    public SuitPieceEntity people(@Nullable UUID owner, @Nullable UUID wearer) {
        this.ownerId = owner;
        this.wearerId = wearer;
        return this;
    }

    public void release() {
        this.controlled = false;
    }

    public boolean arrived() {
        return this.arrived;
    }

    public int hits() {
        return this.hits;
    }

    public boolean blocked() {
        return this.blocked;
    }

    public Vec3 center() {
        return this.position().add(0.0, this.getBbHeight() / 2.0F, 0.0);
    }

    public void setCenter(Vec3 center) {
        this.setPos(center.x, center.y - this.getBbHeight() / 2.0F, center.z);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.clientTick();
        } else if (this.fade > 0) {
            if (--this.fade == 0) {
                this.discard();
            }
        } else if (!this.controlled) {
            this.discard();
        } else {
            this.serverTick();
        }
    }

    private void serverTick() {
        if (this.dockTarget != null) {
            if (this.dockTarget.isRemoved() || this.dockTarget.level() != this.level()) {
                this.setDeltaMovement(Vec3.ZERO);
            } else {
                this.dockTick(this.dockTarget);
            }
        } else if (this.slide > 0.0) {
            this.slideStep();
        } else if (this.arrived) {
            this.setDeltaMovement(Vec3.ZERO);
            this.setCenter(this.goal);
        } else {
            Vec3 center = this.center();
            double distance = center.distanceTo(this.goal);
            if (this.lockable && distance < 0.4) {
                this.arrived = true;
                this.setCenter(this.goal);
                this.setDeltaMovement(Vec3.ZERO);
                this.setYRot(this.goalYaw);
            } else {
                this.trackStuck(distance);
                boolean ghost = this.noclipTicks > 0;
                if (ghost) {
                    this.noclipTicks--;
                }

                this.noPhysics = ghost;
                // A thrown piece goes straight where it was aimed; the others weave their way.
                Vec3 velocity = this.exact && !this.harmless
                    ? this.goal.subtract(center).normalize().scale(Math.min(this.maxSpeed, distance))
                    : PieceSteering.step(
                        this.level(), this, center, this.getDeltaMovement(), this.goal, this.maxSpeed, this.maxForce, !ghost, this.getId()
                    );
                this.setDeltaMovement(velocity);
                this.move(MoverType.SELF, velocity);
                if (!ghost && (this.horizontalCollision || this.verticalCollision)) {
                    this.blocked = this.horizontalCollision && velocity.horizontalDistance() > 0.4;
                    this.setDeltaMovement(
                        this.getDeltaMovement()
                            .multiply(this.horizontalCollision ? 0.4 : 1.0, this.verticalCollision ? 0.3 : 1.0, this.horizontalCollision ? 0.4 : 1.0)
                    );
                }

                this.orient(velocity, distance);
                if (!this.lockable || distance > 2.0) {
                    this.strike(velocity);
                }
            }
        }
    }

    private void trackStuck(double distance) {
        if (!(distance < 1.5) && !(distance < this.bestDistance - 0.1)) {
            if (++this.stuckTicks > (this.dockTarget == null ? STUCK_TICKS : DOCK_STUCK_TICKS)) {
                this.noclipTicks = 30;
                this.stuckTicks = 0;
                this.bestDistance = distance;
            }
        } else {
            this.bestDistance = Math.min(this.bestDistance, distance);
            this.stuckTicks = 0;
        }
    }

    private void orient(Vec3 velocity, double distance) {
        float yaw = this.getYRot();
        if (velocity.horizontalDistanceSqr() > 1.0E-4) {
            yaw = (float)(Mth.atan2(-velocity.x, velocity.z) * 180.0F / (float)Math.PI);
        }

        if (this.lockable) {
            float blend = (float)Mth.clamp(1.0 - (distance - 0.5) / 3.0, 0.0, 1.0);
            yaw = Mth.rotLerp(blend, yaw, this.goalYaw);
        }

        this.setYRot(yaw);
        float lean = (float)Math.min(35.0, velocity.horizontalDistance() * 40.0);
        if (this.lockable && distance < 3.0) {
            lean *= (float)(distance / 3.0);
        }

        this.setXRot(lean);
    }

    private void strike(Vec3 velocity) {
        double speed = velocity.length();
        if (!(speed < 0.25) && !this.harmless) {
            Entity owner = this.ownerId == null ? null : ((ServerLevel)this.level()).getEntity(this.ownerId);

            for (LivingEntity victim : this.level()
                .getEntitiesOfClass(
                    LivingEntity.class,
                    this.getBoundingBox().inflate(0.25),
                    e -> e.isAlive()
                        && !e.getUUID().equals(this.wearerId)
                        && !e.getUUID().equals(this.ownerId)
                        && !this.struck.contains(e.getId())
                        && AbilityTargets.canHarm(owner, e)
                )) {
                this.struck.add(victim.getId());
                this.hits++;
                float damage = this.exact ? this.impactDamage : this.impactDamage * (float)(0.6 + speed);
                AbilityTargets.hurt(victim, ModDamageTypes.source(this.level(), ModDamageTypes.SUIT_PIECE, this, owner), damage);
                victim.knockback(0.5 + speed * 0.6, -velocity.x, -velocity.z);
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(), ModSounds.METAL_CLANK.get(), SoundSource.NEUTRAL, 0.9F, 0.8F);
            }
        }
    }

    private void clientTick() {
        if (!this.effectsStarted) {
            this.effectsStarted = true;
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> PieceEffects.start(this));
        }

        if (this.lerpSteps > 0) {
            double x = this.getX() + (this.lerpX - this.getX()) / this.lerpSteps;
            double y = this.getY() + (this.lerpY - this.getY()) / this.lerpSteps;
            double z = this.getZ() + (this.lerpZ - this.getZ()) / this.lerpSteps;
            this.setYRot(this.getYRot() + Mth.wrapDegrees(this.lerpYRot - this.getYRot()) / this.lerpSteps);
            this.setXRot(this.getXRot() + (this.lerpXRot - this.getXRot()) / this.lerpSteps);
            this.lerpSteps--;
            this.setPos(x, y, z);
        }

        boolean inside = this.entityData.get(IN_CASE);
        this.caseTicks = this.tickCount <= 1 ? (inside ? (int)CASE_TICKS : 0) : Mth.clamp(this.caseTicks + (inside ? 1 : -1), 0, (int)CASE_TICKS);

        this.thrusters();
    }

    private void thrusters() {
        Vec3 motion = new Vec3(this.getX() - this.xo, this.getY() - this.yo, this.getZ() - this.zo);
        if (!(motion.lengthSqr() < 0.05)) {
            Vec3 back = this.center().subtract(motion.normalize().scale(0.3));
            this.level().addParticle(ParticleTypes.SMALL_FLAME, back.x, back.y, back.z, -motion.x * 0.1, -motion.y * 0.1, -motion.z * 0.1);
            if (this.random.nextBoolean()) {
                this.level().addParticle(ParticleTypes.ELECTRIC_SPARK, back.x, back.y, back.z, 0.0, 0.0, 0.0);
            }
        }
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
        this.lerpX = x;
        this.lerpY = y;
        this.lerpZ = z;
        this.lerpYRot = yRot;
        this.lerpXRot = xRot;
        this.lerpSteps = Math.max(1, steps);
    }

    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distanceSq) {
        return distanceSq < 36864.0;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public void registerControllers(ControllerRegistrar controllers) {
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
