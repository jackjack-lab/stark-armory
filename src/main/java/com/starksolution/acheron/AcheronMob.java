package com.starksolution.acheron;

import net.minecraft.server.level.ServerLevel;
import com.starksolution.block.AcheronDoorBlock;
import net.minecraft.world.entity.MoverType;
import net.minecraft.util.Mth;
import com.starksolution.ability.AbilityTargets;
import com.starksolution.config.CommonConfig;
import com.starksolution.entity.RepulsorBlastEntity;
import com.starksolution.registry.ModSounds;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.entity.ai.control.LookControl;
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
    protected static final double BOLT_SPEED = 1.25;
    private static final int GUARD_RADIUS = 16;
    private static final double CHASE = 40.0;
    /** How far an alarm carries, and how far from its post a guard follows somebody who flies. */
    private static final double SHOUT = 48.0;
    private static final EntityDataAccessor<Boolean> ALERT = SynchedEntityData.defineId(AcheronMob.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> RANK = SynchedEntityData.defineId(AcheronMob.class, EntityDataSerializers.BYTE);
    private static final int RANKS = 2;
    private static final int NOBODY = -1;
    private static final int LED_TICKS = 40;
    private static final int MEMORY = 100;
    private static final double AIRBORNE = 4.0;
    @Nullable
    private BlockPos post;
    /** Points it walks between while everything is quiet. */
    private List<BlockPos> round = List.of();
    private int alarm;
    private int led;
    private int master = NOBODY;
    private boolean prepared;
    private double challenge = 1.0;
    @Nullable
    private Vec3 lastSeen;
    private int unseen;
    /** How fast the target really moves: the server knows no speed for a player. */
    private Vec3 pace = Vec3.ZERO;
    @Nullable
    private Vec3 paceFrom;

    protected AcheronMob(EntityType<? extends AcheronMob> type, Level level) {
        super(type, level);
        this.xpReward = 8;
        this.setNoGravity(this.flies());
        if (this.flies()) {
            // The usual one levels the head after every tick, and undoes what face() has done.
            this.lookControl = new LookControl(this) {
                @Override
                public void tick() {
                }
            };
        }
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
        this.entityData.define(ALERT, false);
        this.entityData.define(RANK, (byte)0);
    }

    public byte stance() {
        return this.entityData.get(POSE);
    }

    protected void stance(byte pose) {
        this.entityData.set(POSE, pose);
    }

    /** Recruit, veteran or elite: it shows on the plates. */
    public int rank() {
        return this.entityData.get(RANK);
    }

    public void rank(int rank) {
        this.entityData.set(RANK, (byte)Mth.clamp(rank, 0, RANKS));
        this.toughen();
    }

    private boolean ranked() {
        return switch (this.kind()) {
            case SOLDIER, SHIELD, SNIPER, RAIDER, MORTAR, HOUND, TECHNICIAN -> true;
            default -> false;
        };
    }

    /** Whether a captain is near. */
    public boolean led() {
        return this.led > 0;
    }

    void follow() {
        this.led = LED_TICKS;
    }

    /** From now on it belongs to a boss: gone with it, never saved, worth nothing. */
    public void serve(AcheronBoss master) {
        this.master = master.getId();
        this.xpReward = 0;
        this.guard(master.post());
    }

    public boolean serves(AcheronBoss boss) {
        return this.master == boss.getId();
    }

    @Nullable
    protected AcheronBoss master() {
        return this.level().getEntity(this.master) instanceof AcheronBoss boss ? boss : null;
    }

    protected boolean servant() {
        return this.master != NOBODY;
    }

    /** Whoever comes with a name, or with friends, finds the base better prepared. It counts once. */
    private void prepare(LivingEntity threat) {
        if (this.prepared || !(threat instanceof ServerPlayer player) || !CommonConfig.ACHERON_CHALLENGE.get()) {
            return;
        }

        this.prepared = true;
        long bosses = java.util.Arrays.stream(Feat.values()).filter(feat -> Feat.has(player, feat)).count();
        long friends = player.serverLevel().getPlayers(other -> other != player && other.isAlive() && !other.isSpectator() && other.distanceTo(player) < SHOUT).size();
        double before = this.challenge;
        this.challenge = 1.0 + 0.15 * bosses + 0.25 * friends;
        float share = this.getHealth() / this.getMaxHealth();
        if (this.challenge != before) {
            this.toughen();
            this.setHealth(this.getMaxHealth() * share);
        }
    }

    /** Whether it is one of the guards of a base: they warn each other. The bosses and their servants mind their own fight. */
    protected boolean guards() {
        return !this.servant();
    }

    /** Whether its console stays closed while it stands. */
    public boolean defends() {
        return this.guards() && this.kind() != AcheronKind.TECHNICIAN && this.kind() != AcheronKind.SCOUT;
    }

    /** Whether it goes after whoever it is warned of. */
    protected boolean fights() {
        return true;
    }

    public boolean alerted() {
        return this.entityData.get(ALERT);
    }

    /** Everybody around knows about this one now, walls or not. */
    public void alarm(LivingEntity threat) {
        if (this.level().isClientSide || !this.guards()) {
            return;
        }

        if (!this.alerted()) {
            this.playSound(ModSounds.ACHERON_ALARM.get(), 1.6F, 1.0F);
        }

        for (AcheronMob mob : this.level().getEntitiesOfClass(AcheronMob.class, this.getBoundingBox().inflate(SHOUT), other -> other.isAlive() && other.guards())) {
            mob.warned(threat);
        }
    }

    private void warned(LivingEntity threat) {
        this.alarm = CommonConfig.ACHERON_ALERT_SECONDS.get() * 20;
        this.entityData.set(ALERT, this.alarm > 0);
        this.lastSeen = threat.position();
        this.unseen = 0;
        this.prepare(threat);
        if (this.getTarget() == null && this.fights() && this.canAttack(threat)) {
            this.setTarget(threat);
        }
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        super.setTarget(target);
        if (this.getTarget() != null && this.guards() && !this.level().isClientSide && !this.alerted()) {
            this.alarm(this.getTarget());
        }
    }

    /** Whether it would see somebody who stands in the open: in front of it, near enough, or against the sky. */
    public boolean notices(LivingEntity who) {
        if (this.alerted() || !this.guards()) {
            return true;
        }

        double distance = this.distanceTo(who);
        return distance < (who.isDiscrete() ? 1.5 : 3.0) || distance <= this.reach(who) && (!CommonConfig.ACHERON_STEALTH.get() || this.inView(who));
    }

    protected double reach(LivingEntity who) {
        return this.airborne(who) ? CommonConfig.ACHERON_FLYER_SIGHT.get() : CommonConfig.ACHERON_SIGHT.get() * (who.isDiscrete() ? 0.6 : 1.0);
    }

    protected boolean inView(LivingEntity who) {
        Vec3 way = who.position().subtract(this.position()).multiply(1.0, 0.0, 1.0);
        return way.lengthSqr() < 0.01 || way.normalize().dot(Vec3.directionFromRotation(0.0F, this.getYHeadRot())) > 0.4;
    }

    protected boolean airborne(LivingEntity who) {
        return !who.onGround() && this.floor(who.position()) < who.getY() - AIRBORNE;
    }

    /** Where the last enemy was seen, while somebody still has to go and look. */
    @Nullable
    public Vec3 lastSeen() {
        return this.lastSeen;
    }

    public void forget() {
        this.lastSeen = null;
    }

    public void patrol(List<BlockPos> round) {
        this.round = List.copyOf(round);
    }

    public List<BlockPos> round() {
        return this.round;
    }

    /** Where to shoot so that something this fast meets a target that keeps its way; whoever turns gets off. */
    public Vec3 lead(LivingEntity target, Vec3 from, double speed) {
        Vec3 at = middle(target);
        return target == this.getTarget() ? at.add(this.pace.scale(0.8 * Math.min(30.0, at.distanceTo(from) / speed))) : at;
    }

    protected void seekPlayers() {
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, AcheronMob.class));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 5, true, false, this::notices));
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
        int luck = this.random.nextInt(100);
        this.rank(!this.ranked() || luck < 60 ? 0 : luck < 88 ? 1 : 2);
        this.guard(this.blockPosition());
        return super.finalizeSpawn(level, difficulty, reason, data, tag);
    }

    /** Health as the settings want it. */
    protected void toughen() {
        this.scaleHealth(CommonConfig.ACHERON_HEALTH.get() * (1.0 + 0.25 * this.rank()) * this.challenge);
    }

    protected final void scaleHealth(double scale) {
        this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(AcheronKind.health(this.kind()) * scale);
        this.setHealth(this.getMaxHealth());
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (this.led > 0) {
            this.led--;
        }

        if (this.servant() && this.tickCount % 5 == 0 && (this.master() == null || !this.master().isAlive())) {
            this.discard();
            return;
        }

        LivingEntity target = this.getTarget();
        if (this.tickCount % 20 == 0 && target != null && this.post != null) {
            double chase = this.airborne(target) ? Math.max(CHASE, CommonConfig.ACHERON_FLYER_SIGHT.get() + 8.0) : CHASE;
            if (target.distanceToSqr(this.post.getCenter()) > chase * chase) {
                this.setTarget(null);
                target = null;
            }
        }

        if (this.horizontalCollision && this.tickCount % 5 == 0) {
            this.openDoor();
        }

        this.measure(target);
        if (this.guards()) {
            this.watch(target);
        }
    }

    /** Their own armoured doors let them through. */
    private void openDoor() {
        BlockPos.betweenClosedStream(this.getBoundingBox().inflate(0.6, 0.0, 0.6))
            .filter(pos -> this.level().getBlockState(pos).getBlock() instanceof AcheronDoorBlock)
            .findFirst()
            .ifPresent(pos -> AcheronDoorBlock.open((ServerLevel)this.level(), pos.immutable()));
    }

    private void measure(@Nullable LivingEntity target) {
        Vec3 now = target == null ? null : target.position();
        Vec3 step = now == null || this.paceFrom == null ? Vec3.ZERO : now.subtract(this.paceFrom);
        // A jump this long is another target or a teleport.
        this.pace = now == null || step.lengthSqr() > 16.0 ? Vec3.ZERO : this.pace.lerp(step, 0.35);
        this.paceFrom = now;
    }

    /** Remembers where the enemy was, gives up on whoever stays hidden, and calms down in the end. */
    private void watch(@Nullable LivingEntity target) {
        if (target == null) {
            if (this.alarm > 0 && --this.alarm == 0) {
                this.lastSeen = null;
                this.entityData.set(ALERT, false);
            }

            return;
        }

        this.alarm = CommonConfig.ACHERON_ALERT_SECONDS.get() * 20;
        this.entityData.set(ALERT, this.alarm > 0);
        if (this.tickCount % 4 == 0) {
            if (this.hasLineOfSight(target)) {
                this.unseen = 0;
                this.lastSeen = target.position();
            } else if ((this.unseen += 4) > MEMORY) {
                this.unseen = 0;
                this.setTarget(null);
            }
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
        if (source.getEntity() instanceof AcheronMob) {
            return false;
        }

        if (!this.level().isClientSide && this.kind().softBack() && this.behind(source)) {
            amount *= CommonConfig.ACHERON_WEAK_POINT.get().floatValue();
            this.playSound(net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_CRIT, 0.8F, 0.7F);
        }

        boolean hurt = super.hurt(source, this.led() ? amount * 0.8F : amount);
        if (hurt && this.isAlive() && source.getEntity() instanceof LivingEntity enemy && this.canAttack(enemy)) {
            this.alarm(enemy);
        }

        return hurt;
    }

    private boolean behind(DamageSource source) {
        Vec3 from = source.getSourcePosition();
        if (from == null || source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }

        Vec3 way = from.subtract(this.position()).multiply(1.0, 0.0, 1.0);
        return way.lengthSqr() > 0.01 && way.normalize().dot(Vec3.directionFromRotation(0.0F, this.yBodyRot)) < -0.4;
    }

    protected float power(float base) {
        return base * CommonConfig.ACHERON_DAMAGE.get().floatValue() * (1.0F + 0.1F * this.rank()) * (this.led() ? 1.25F : 1.0F);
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
        this.level().addFreshEntity(RepulsorBlastEntity.create(this.level(), this, from, aim.scale(BOLT_SPEED), size, this.power(damage), 0.0F, this.glow()));
        this.playSound(ModSounds.ACHERON_SHOT.get(), 0.9F, 0.9F + 0.2F * this.random.nextFloat());
    }

    public int glow() {
        return VIOLET;
    }

    protected boolean foe(LivingEntity entity) {
        return entity != this && AbilityTargets.canHarm(this, entity) && !(entity instanceof Player player && player.isCreative());
    }

    @Override
    protected boolean shouldDropLoot() {
        return !this.servant() && super.shouldDropLoot();
    }

    @Override
    public boolean shouldBeSaved() {
        return !this.servant() && super.shouldBeSaved();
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

        tag.putByte("Rank", (byte)this.rank());
        tag.putBoolean("Prepared", this.prepared);
        tag.putDouble("Challenge", this.challenge);
        if (!this.round.isEmpty()) {
            tag.putLongArray("Round", this.round.stream().mapToLong(BlockPos::asLong).toArray());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(RANK, tag.getByte("Rank"));
        this.prepared = tag.getBoolean("Prepared");
        this.challenge = tag.contains("Challenge") ? tag.getDouble("Challenge") : 1.0;
        if (tag.contains("Post")) {
            this.guard(NbtUtils.readBlockPos(tag.getCompound("Post")));
        }

        this.round = java.util.Arrays.stream(tag.getLongArray("Round")).mapToObj(BlockPos::of).toList();
    }
}
