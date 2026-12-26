package com.starksolution.entity;

import net.minecraft.core.GlobalPos;
import com.starksolution.recall.ShellHome;
import com.starksolution.config.CommonConfig;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.world.entity.MoverType;
import net.minecraft.nbt.CompoundTag;
import com.starksolution.ability.AbilityTuning;
import com.starksolution.ability.AbilityTargets;
import net.minecraft.world.entity.item.FallingBlockEntity;
import com.starksolution.ability.AbilityToggles;
import com.starksolution.ability.ModAbilities;
import com.starksolution.ability.Shockwave;
import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.energy.SuitEnergy;
import com.starksolution.recall.RecallFx;
import com.starksolution.registry.ModEntities;
import com.starksolution.registry.ModSounds;
import com.starksolution.suit.SuitDamage;
import com.starksolution.suit.SuitDefinition;
import com.starksolution.suit.SuitStats;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.Entity.MoveFunction;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.core.object.PlayState;

public class MechEntity extends SuitShellEntity implements PlayerRideableJumping {
    private static final EntityDataAccessor<Float> CHARGE = SynchedEntityData.defineId(MechEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> HELD = SynchedEntityData.defineId(MechEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> LOCKED = SynchedEntityData.defineId(MechEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> ARMS = SynchedEntityData.defineId(MechEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> FLYING = SynchedEntityData.defineId(MechEntity.class, EntityDataSerializers.BOOLEAN);
    private static final int BROKEN = 1;
    private static final int LAUNCHED = 4;
    /** From this bit on, two for each arm: how worn it is. */
    private static final int WEAR = 4;
    private static final double FLIGHT_SPEED = 0.6;
    public static final float SCALE = 1.5F;
    /** Blocks per second on plain ground for each unit of the speed attribute. */
    private static final double BLOCKS_PER_SPEED = 43.17;
    private double gait;
    private double gaitBefore;
    private float stride;
    private float strideBefore;
    private static final double PILOT_HEIGHT = 1.1;
    private static final int LEAP_COST = 1200;
    private static final int STROKE_TICKS = 9;
    private static final float THROW_IMPACT_DAMAGE = 8.0F;
    private static final RawAnimation HOLD = RawAnimation.begin().thenLoop("hold");
    private final List<MechEntity.Thrown> thrown = new ArrayList<>();
    private final float[] armDamage = new float[2];
    private float pendingLeap;
    private boolean rightFist;
    private boolean digging;
    private int idle;
    private int nextStroke;
    /** It has left the ground since the thrusters were lit. */
    private boolean airborne;
    private int rising;
    private static final int RISE_TICKS = 50;

    public MechEntity(EntityType<? extends MechEntity> type, Level level) {
        super(type, level);
        this.setMaxUpStep(1.1F);
    }

    public static Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 120.0)
            .add(Attributes.MOVEMENT_SPEED, 0.22)
            .add(Attributes.FOLLOW_RANGE, 32.0)
            .add(Attributes.ATTACK_DAMAGE, 12.0)
            .add(Attributes.ARMOR, 20.0)
            .add(Attributes.ARMOR_TOUGHNESS, 8.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    public static MechEntity create(
        ServerLevel level, SuitDefinition suit, NonNullList<ItemStack> pieces, Vec3 feet, float yaw, @Nullable UUID recordId, @Nullable UUID ownerId
    ) {
        MechEntity mech = new MechEntity(ModEntities.MECH.get(), level);
        mech.setUp(suit, pieces, feet, yaw, recordId, ownerId);
        SuitStats stats = suit.stats();
        mech.getAttribute(Attributes.MAX_HEALTH).setBaseValue(60.0 + stats.integrity() / 20.0);
        mech.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.16 + 0.05 * Math.min(2.0F, stats.flightSpeed()));
        mech.getAttribute(Attributes.ARMOR).setBaseValue(Math.min(30, stats.helmetArmor() + stats.chestArmor() + stats.legsArmor() + stats.bootsArmor()));
        mech.healthFromPieces();
        mech.refreshCharge();
        return mech;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(CHARGE, 0.0F);
        this.entityData.define(HELD, -1);
        this.entityData.define(LOCKED, false);
        this.entityData.define(ARMS, (byte)0);
        this.entityData.define(FLYING, false);
    }

    public ItemStack reactor() {
        return this.items().get(SuitRack.index(EquipmentSlot.CHEST));
    }

    @Nullable
    public Player pilot() {
        return this.getControllingPassenger() instanceof Player player ? player : null;
    }

    /** The pilot sits inside, over a block above its feet: it is drawn where it stands, not where they are. */
    @Override
    public Vec3 aroundPilot(float partialTick) {
        return Vec3.ZERO;
    }

    /** The eyes of the pilot are inside the machine: without this every click of theirs would land on it, and never on what is in front. */
    @Override
    public boolean isPickable() {
        return super.isPickable() && !(this.getFirstPassenger() instanceof Player player && player.isLocalPlayer());
    }

    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        return this.hasPassenger(attacker) || super.skipAttackInteraction(attacker);
    }

    /** Nor do the explosions of its own pilot. */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return super.isInvulnerableTo(source)
            || source.getEntity() != null && this.hasPassenger(source.getEntity()) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    /** An arm to dig with, and the power to move it. */
    public boolean digs() {
        return this.freeArm(true) >= 0 && this.charge() > 0.0F;
    }

    /** The pilot has started or stopped working on a block. */
    public void digging(boolean digging) {
        this.digging = digging;
    }

    /** One arm after the other for as long as the pilot keeps at it. */
    private void tickDigging() {
        Player pilot = this.pilot();
        if (pilot == null || !pilot.swinging) {
            this.digging = this.digging && pilot != null && ++this.idle < 5;
        } else {
            this.idle = 0;
            if (this.digging && this.digs() && this.tickCount >= this.nextStroke) {
                this.nextStroke = this.tickCount + STROKE_TICKS;
                this.triggerAnim("arms", this.freeArm(this.nextFist()) == 0 ? "punch_right" : "punch_left");
            }
        }
    }

    @Override
    protected boolean shrugsOff() {
        return false;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && !this.isVehicle()) {
            ShellMode mode = this.mode();
            if (mode != ShellMode.OPEN && mode != ShellMode.STANDING && !mode.fights()) {
                return InteractionResult.PASS;
            }

            if (this.level().isClientSide) {
                return InteractionResult.SUCCESS;
            }

            if (!this.mayEnter(player)) {
                player.displayClientMessage(Component.translatable("message.starkarmory.shell_not_yours"), true);
                return InteractionResult.CONSUME;
            }

            if (player.isSecondaryUseActive()) {
                if (player.getMainHandItem().isEmpty()) {
                    this.pack(player);
                }

                return InteractionResult.CONSUME;
            } else {
                this.enter(player);
                return InteractionResult.CONSUME;
            }
        } else {
            return InteractionResult.PASS;
        }
    }

    @Override
    public void enter(LivingEntity wearer) {
        if (wearer instanceof Player player && !this.isVehicle()) {
            this.stand();
            if (player.startRiding(this, true)) {
                this.setYRot(player.getYRot());
                this.yBodyRot = this.yHeadRot = this.getYRot();
                this.level().playSound(null, this.getX(), this.getEyeY(), this.getZ(), ModSounds.FACEPLATE_CLOSE.get(), SoundSource.NEUTRAL, 1.0F, 0.7F);
                SuitDefinition suit = this.suit();
                if (player instanceof ServerPlayer server && suit != null) {
                    RecallFx.hud(server, Component.translatable("hud.starkarmory.suit_online", Component.translatable(suit.translationKey())), false);
                }
            }
        }
    }

    private void pack(Player player) {
        if (!this.stillMine()) {
            this.discard();
        } else {
            for (ItemStack piece : this.takeItems()) {
                if (!piece.isEmpty()) {
                    SuitDamage.giveOrDrop(player, piece);
                }
            }

            if (this.level() instanceof ServerLevel server) {
                ArmorySavedData data = ArmorySavedData.get(server.getServer());
                ArmoryRecord record = data.get(this.recordId());
                if (record != null && record.heldBy(this.getUUID())) {
                    record.setLoose(server.dimension(), this.blockPosition());
                    data.changed(record);
                }
            }

            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), ModSounds.FACEPLATE_OPEN.get(), SoundSource.NEUTRAL, 1.0F, 0.6F);
            this.discard();
        }
    }

    @Override
    protected void stepIn(LivingEntity target) {
        this.enter(target);
    }

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return this.getFirstPassenger() instanceof Player player ? player : null;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return this.getPassengers().isEmpty() && passenger instanceof Player;
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction move) {
        move.accept(passenger, this.getX(), this.getY() + 1.1, this.getZ());
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        this.release();
        if (!this.level().isClientSide) {
            this.landed();
            this.level().playSound(null, this.getX(), this.getEyeY(), this.getZ(), ModSounds.FACEPLATE_OPEN.get(), SoundSource.NEUTRAL, 0.9F, 0.7F);
        }
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        double reach = (this.getBbWidth() + passenger.getBbWidth()) / 2.0F + 0.4;

        for (float turn : new float[]{0.0F, 90.0F, -90.0F, 180.0F}) {
            Vec3 spot = this.position().add(Vec3.directionFromRotation(0.0F, this.getYRot() + turn).scale(reach));
            BlockPos column = BlockPos.containing(spot);

            for (int dy : new int[]{0, 1, -1}) {
                Vec3 safe = DismountHelper.findSafeDismountLocation(passenger.getType(), this.level(), column.above(dy), true);
                if (safe != null) {
                    return safe;
                }
            }
        }

        return super.getDismountLocationForPassenger(passenger);
    }

    @Override
    protected void tickRidden(Player player, Vec3 input) {
        super.tickRidden(player, input);
        this.setRot(player.getYRot(), player.getXRot() * 0.5F);
        this.yRotO = this.getYRot();
        this.yBodyRot = this.getYRot();
        this.yHeadRot = this.getYRot();
        if (this.pendingLeap > 0.0F && this.isControlledByLocalInstance()) {
            if (this.onGround()) {
                this.leap(this.pendingLeap);
            }

            this.pendingLeap = 0.0F;
        }
    }

    @Override
    protected Vec3 getRiddenInput(Player player, Vec3 input) {
        if (this.locked()) {
            return Vec3.ZERO;
        }

        float forward = player.zza < 0.0F ? player.zza * 0.4F : player.zza;
        return new Vec3(player.xxa * 0.5F, 0.0, forward);
    }

    @Override
    public float getRiddenSpeed(Player player) {
        // Effects still count, as a share of what the machine has without them.
        double effects = this.getAttributeValue(Attributes.MOVEMENT_SPEED) / this.getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
        return (float)(CommonConfig.MECH_WALK_SPEED.get() / BLOCKS_PER_SPEED * effects);
    }

    @Override
    public void onPlayerJump(int power) {
        if (power > 0) {
            this.pendingLeap = Mth.clamp(power / 90.0F, 0.2F, 1.0F);
        }
    }

    @Override
    public boolean canJump() {
        return this.isVehicle() && this.entityData.get(CHARGE) > 0.02F && !this.locked() && !this.flying();
    }

    @Override
    public void handleStartJump(int power) {
        ItemStack reactor = this.reactor();
        Player pilot = this.pilot();
        if (pilot == null || !pilot.getAbilities().instabuild) {
            SuitEnergy.extract(reactor, 1200 * Mth.clamp(power, 20, 100) / 100, false);
        }

        this.refreshCharge();
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), ModSounds.MISSILE_LAUNCH.get(), SoundSource.NEUTRAL, 1.2F, 0.6F);
    }

    @Override
    public void handleStopJump() {
    }

    private void leap(float power) {
        Vec3 ahead = Vec3.directionFromRotation(0.0F, this.getYRot()).scale(0.7 * power);
        this.setDeltaMovement(this.getDeltaMovement().add(ahead.x, 0.55 + 0.8 * power, ahead.z));
        this.hasImpulse = true;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        if (distance > 3.0F && this.level() instanceof ServerLevel server) {
            double radius = 2.0 + Math.min(12.0F, distance) * 0.3;
            Shockwave.blast(server, this, this.pilot(), this.position(), radius, 2.0F + Math.min(12.0F, distance) * 0.6F, 1.2F);
            Shockwave.effects(server, this, this.position(), radius, 1.4F, 0.8F);
        }

        return false;
    }

    /** Arm 0 is the right one. A broken or launched arm neither hits nor holds. */
    public boolean armGone(int arm) {
        return (this.entityData.get(ARMS) & (BROKEN | LAUNCHED) << arm) != 0;
    }

    /** Shot off, not just away for a moment. */
    public boolean armBroken(int arm) {
        return (this.entityData.get(ARMS) & BROKEN << arm) != 0;
    }

    /** 0 = as new, 1 = gone. In quarters, for the picture of the pilot. */
    public float armWear(int arm) {
        return this.armBroken(arm) ? 1.0F : (this.entityData.get(ARMS) >> WEAR + 2 * arm & 3) / 4.0F;
    }

    private void showWear(int arm, float share) {
        int shift = WEAR + 2 * arm;
        int quarters = Mth.clamp((int)(share * 4.0F), 0, 3);
        this.entityData.set(ARMS, (byte)(this.entityData.get(ARMS) & ~(3 << shift) | quarters << shift));
    }

    /** An arm that can be used, or -1. */
    public int freeArm(boolean right) {
        int wanted = right ? 0 : 1;
        return !this.armGone(wanted) ? wanted : (!this.armGone(1 - wanted) ? 1 - wanted : -1);
    }

    public int brokenArm() {
        byte arms = this.entityData.get(ARMS);
        return (arms & BROKEN) != 0 ? 0 : ((arms & BROKEN << 1) != 0 ? 1 : -1);
    }

    private void mark(int bit, boolean on) {
        byte arms = this.entityData.get(ARMS);
        this.entityData.set(ARMS, (byte)(on ? arms | bit : arms & ~bit));
    }

    public void setArmLaunched(boolean right, boolean launched) {
        this.mark(LAUNCHED << (right ? 0 : 1), launched);
    }

    /** What brings the arm mends some of the rest too. */
    public void replaceArm(int arm) {
        this.armDamage[arm] = 0.0F;
        this.mark(BROKEN << arm, false);
        this.showWear(arm, 0.0F);
        this.setHealth(Math.min(this.getMaxHealth(), this.getHealth() + this.getMaxHealth() * CommonConfig.MECH_ARM_MENDS.get().floatValue()));
        this.piecesFromHealth();
    }

    public Vec3 shoulder(boolean right) {
        Vec3 side = AbilityTargets.right(this.yBodyRot).scale(right ? 1.0 : -1.0);
        return this.position().add(side).add(0.0, 2.0, 0.0);
    }

    /** What hits the machine from one side wears out the arm on that side. */
    private void damageArm(DamageSource source, float amount) {
        float most = this.suit() == null ? 0.0F : AbilityTuning.passive(this.suit(), "arm_health", 0.0F);
        if (most <= 0.0F || amount <= 0.0F) {
            return;
        }

        Vec3 from = source.getSourcePosition();
        double side = from == null ? 0.0 : from.subtract(this.position()).normalize().dot(AbilityTargets.right(this.yBodyRot));
        int arm = Math.abs(side) > 0.2 ? (side > 0.0 ? 0 : 1) : (this.armDamage[0] <= this.armDamage[1] ? 0 : 1);
        if ((this.entityData.get(ARMS) & BROKEN << arm) != 0) {
            return;
        }

        this.armDamage[arm] += amount;
        this.showWear(arm, this.armDamage[arm] / most);
        if (this.armDamage[arm] >= most) {
            this.mark(BROKEN << arm, true);
            if (this.freeArm(true) < 0) {
                this.dropHeld();
            }

            Vec3 at = this.shoulder(arm == 0);
            if (this.level() instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 2, 0.2, 0.2, 0.2, 0.0);
                server.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 20, 0.3, 0.3, 0.3, 0.03);
                server.playSound(null, at.x, at.y, at.z, ModSounds.SUIT_CRASH.get(), SoundSource.NEUTRAL, 1.4F, 0.8F);
            }

            if (this.pilot() instanceof ServerPlayer player) {
                RecallFx.hud(player, Component.translatable(arm == 0 ? "hud.starkarmory.right_arm_lost" : "hud.starkarmory.left_arm_lost"), true);
            }
        }
    }

    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        float before = this.getHealth();
        super.actuallyHurt(source, amount);
        this.damageArm(source, before - this.getHealth());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte("BrokenArms", (byte)(this.entityData.get(ARMS) & (BROKEN | BROKEN << 1)));
        tag.putFloat("RightArmDamage", this.armDamage[0]);
        tag.putFloat("LeftArmDamage", this.armDamage[1]);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(ARMS, tag.getByte("BrokenArms"));
        this.armDamage[0] = tag.getFloat("RightArmDamage");
        this.armDamage[1] = tag.getFloat("LeftArmDamage");
    }

    public boolean flying() {
        return this.entityData.get(FLYING);
    }

    /** With the thrusters on the machine goes where the pilot looks and hangs in the air otherwise. */
    @Override
    public void travel(Vec3 input) {
        Player pilot = this.pilot();
        if (!this.flying() || pilot == null) {
            super.travel(input);
        } else if (this.isControlledByLocalInstance()) {
            double speed = this.locked() || this.suit() == null ? 0.0 : FLIGHT_SPEED * this.suit().stats().flightSpeed();
            Vec3 wanted = pilot.getLookAngle()
                .scale(Mth.clamp(pilot.zza, -0.5F, 1.0F) * speed)
                .subtract(AbilityTargets.right(pilot.getYRot()).scale(Mth.clamp(pilot.xxa, -1.0F, 1.0F) * speed * 0.6));
            this.setDeltaMovement(this.getDeltaMovement().lerp(wanted, 0.12));
            this.move(MoverType.SELF, this.getDeltaMovement());
        }
    }

    /** The thrusters go out: nobody finds them lit, and the machine hanging in the air, the next time. */
    private void landed() {
        AbilityToggles.set(this.reactor(), ModAbilities.MECH_FLIGHT.get(), false);
        this.airborne = false;
        this.setFlying(false);
    }

    /** No case for this one: it climbs until nobody sees it and waits up there. */
    @Override
    public void flyHome(@Nullable GlobalPos casePos, int ghostTicks) {
        this.ejectPassengers();
        this.rising = 0;
        this.setMode(ShellMode.RETURNING);
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), ModSounds.MISSILE_LAUNCH.get(), SoundSource.NEUTRAL, 2.0F, 0.5F);
    }

    @Override
    protected void customServerAiStep() {
        if (this.mode() != ShellMode.RETURNING || this.leavingCase()) {
            super.customServerAiStep();
            return;
        }

        this.noPhysics = true;
        this.setDeltaMovement(0.0, Math.min(1.8, 0.05 + this.rising * 0.06), 0.0);
        if (++this.rising > RISE_TICKS || this.getY() > this.level().getMaxBuildHeight() + 16) {
            ShellHome.arrive(this, null);
        }
    }

    private void setFlying(boolean flying) {
        if (flying != this.flying()) {
            this.entityData.set(FLYING, flying);
            this.setNoGravity(flying);
            this.fallDistance = 0.0F;
        }
    }

    private void dropHeld() {
        Entity held = this.held();
        if (held != null) {
            held.setNoGravity(false);
        }

        this.release();
    }

    public boolean nextFist() {
        this.rightFist = !this.rightFist;
        return this.rightFist;
    }

    public boolean isHolding() {
        return this.entityData.get(HELD) >= 0;
    }

    @Nullable
    public Entity held() {
        int id = this.entityData.get(HELD);
        return id < 0 ? null : this.level().getEntity(id);
    }

    public void grab(Entity target) {
        target.stopRiding();
        target.ejectPassengers();
        this.entityData.set(HELD, target.getId());
        this.level().playSound(null, target.getX(), target.getY(), target.getZ(), ModSounds.METAL_CLANK.get(), SoundSource.NEUTRAL, 1.0F, 0.6F);
    }

    public void release() {
        if (!this.level().isClientSide) {
            this.entityData.set(HELD, -1);
        }
    }

    public void throwHeld(Vec3 direction, float damage, Player pilot) {
        Entity held = this.held();
        this.release();
        if (held != null) {
            held.setNoGravity(false);
            held.setDeltaMovement(direction.normalize().scale(2.2).add(0.0, 0.45, 0.0));
            held.hurtMarked = true;
            held.hasImpulse = true;
            if (held instanceof LivingEntity living) {
                living.hurt(this.damageSources().playerAttack(pilot), damage);
            }

            this.thrown.add(new MechEntity.Thrown(held, pilot.getUUID(), damage + 8.0F, new int[]{0}));
            this.triggerAnim("arms", "throw");
            this.level().playSound(null, this.getX(), this.getEyeY(), this.getZ(), ModSounds.REPULSOR_FIRE.get(), SoundSource.NEUTRAL, 0.8F, 0.5F);
        }
    }

    public Vec3 holdPoint(Entity held) {
        Vec3 ahead = Vec3.directionFromRotation(0.0F, this.yBodyRot).scale(1.3 + held.getBbWidth() / 2.0F);
        return this.position().add(ahead).add(0.0, 2.0 - held.getBbHeight() / 2.0F, 0.0);
    }

    private void tickHeld() {
        Entity held = this.held();
        if (held == null) {
            if (this.isHolding() && !this.level().isClientSide) {
                this.release();
            }
        } else if (this.level().isClientSide || held.isAlive() && !(held.distanceTo(this) > 8.0F) && this.isVehicle()) {
            Vec3 spot = this.holdPoint(held);
            held.setPos(spot.x, spot.y, spot.z);
            held.setDeltaMovement(Vec3.ZERO);
            held.fallDistance = 0.0F;
            if (held instanceof FallingBlockEntity block) {
                block.setNoGravity(true);
                block.time = 1;
            }
        } else {
            held.setNoGravity(false);
            this.release();
        }
    }

    /** A flying block hits the first creature in its way. */
    private boolean crushed(MechEntity.Thrown t) {
        Player pilot = this.level().getPlayerByUUID(t.pilot());
        Entity block = t.entity();
        for (LivingEntity victim : this.level().getEntitiesOfClass(
            LivingEntity.class,
            block.getBoundingBox().expandTowards(block.getDeltaMovement()).inflate(0.3),
            e -> e != this && e != pilot && AbilityTargets.canHarm(pilot != null ? pilot : this, e)
        )) {
            AbilityTargets.hurt(victim, pilot != null ? this.damageSources().playerAttack(pilot) : this.damageSources().mobAttack(this), t.damage());
            block.setDeltaMovement(block.getDeltaMovement().scale(0.15));
            block.hurtMarked = true;
            this.level().playSound(null, block.getX(), block.getY(), block.getZ(), ModSounds.HEAVY_PUNCH.get(), SoundSource.NEUTRAL, 1.2F, 0.7F);
            return true;
        }

        return false;
    }

    private void tickThrown() {
        Iterator<MechEntity.Thrown> it = this.thrown.iterator();

        while (it.hasNext()) {
            MechEntity.Thrown t = it.next();
            int age = ++t.ticks()[0];
            Entity entity = t.entity();
            if (entity instanceof FallingBlockEntity && this.crushed(t)) {
                it.remove();
                continue;
            }

            if (!entity.isAlive() || age > 80) {
                it.remove();
            } else if (age > 3 && (entity.onGround() || entity.horizontalCollision || entity.verticalCollision)) {
                Player pilot = this.level().getPlayerByUUID(t.pilot());
                if (entity instanceof LivingEntity living) {
                    living.hurt(pilot != null ? this.damageSources().playerAttack(pilot) : this.damageSources().mobAttack(this), t.damage());
                }

                if (this.level() instanceof ServerLevel server) {
                    server.sendParticles(ParticleTypes.EXPLOSION, entity.getX(), entity.getY() + 0.3, entity.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
                    server.playSound(null, entity.getX(), entity.getY(), entity.getZ(), ModSounds.LANDING_IMPACT.get(), SoundSource.NEUTRAL, 0.8F, 1.2F);
                }

                it.remove();
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.isRemoved()) {
            this.tickHeld();
            if (this.level().isClientSide) {
                this.tickGait();
                if (this.flying() || !this.onGround() && this.getDeltaMovement().y > 0.15) {
                    this.thrusters();
                }
            } else {
                this.tickThrown();
                this.tickDigging();
                if (this.tickCount % 20 == 0) {
                    this.refreshCharge();
                    Player pilot = this.pilot();
                    if (pilot != null) {
                        // It is watertight: nobody drowns in there, so the bubbles must not run out either.
                        pilot.setAirSupply(pilot.getMaxAirSupply());
                    }
                }

                if (this.flying()) {
                    this.airborne |= !this.onGround();
                    if (this.airborne && this.onGround()) {
                        this.landed();
                    }
                }

                this.setFlying(this.isVehicle() && AbilityToggles.isOn(this.reactor(), ModAbilities.MECH_FLIGHT.get()));
                this.entityData.set(LOCKED, AbilityToggles.isOn(this.reactor(), ModAbilities.HYDRAULIC_LOCK.get()));
            }
        }
    }

    private void tickGait() {
        double yaw = this.yBodyRot * Mth.DEG_TO_RAD;
        double dx = this.getX() - this.xo;
        double dz = this.getZ() - this.zo;
        double moved = Math.sqrt(dx * dx + dz * dz);
        boolean walks = !this.flying() && !this.mode().flying() && moved > 0.01 && moved < 2.0 && Math.abs(this.getY() - this.yo) < 1.3;
        this.gaitBefore = this.gait;
        this.strideBefore = this.stride;
        this.stride = Mth.clamp(this.stride + (walks ? 0.2F : -0.15F), 0.0F, 1.0F);
        if (walks) {
            // Backwards it steps backwards; sideways the legs go as if forward.
            this.gait += dz * Math.cos(yaw) - dx * Math.sin(yaw) < -moved * 0.3 ? -moved : moved;
            if (MechGait.steps(this.gait) != MechGait.steps(this.gaitBefore)) {
                this.footfall(MechGait.steps(this.gait) % 2 == 0);
            }
        }
    }

    private void footfall(boolean right) {
        double yaw = this.yBodyRot * Mth.DEG_TO_RAD;
        double side = right ? -0.35 : 0.35;
        double x = this.getX() + Math.cos(yaw) * side - Math.sin(yaw) * MechGait.REACH;
        double z = this.getZ() + Math.sin(yaw) * side + Math.cos(yaw) * MechGait.REACH;
        BlockState floor = this.level().getBlockState(BlockPos.containing(x, this.getY() - 0.3, z));
        this.level().playLocalSound(x, this.getY(), z, ModSounds.LANDING_IMPACT.get(), SoundSource.NEUTRAL, 0.28F, 1.25F + this.random.nextFloat() * 0.15F, false);
        if (!floor.isAir()) {
            for (int i = 0; i < 10; i++) {
                double out = this.random.nextDouble() * Math.PI * 2.0;
                this.level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, floor), x + Math.cos(out) * 0.35, this.getY() + 0.08, z + Math.sin(out) * 0.35, Math.cos(out) * 0.12, 0.12, Math.sin(out) * 0.12);
            }
        }
    }

    /** Blocks walked so far, for drawing. */
    public double gait(float partialTick) {
        return Mth.lerp(partialTick, this.gaitBefore, this.gait);
    }

    /** 0 = standing, 1 = in full stride. */
    public float stride(float partialTick) {
        return Mth.lerp(partialTick, this.strideBefore, this.stride);
    }

    private void refreshCharge() {
        this.entityData.set(CHARGE, SuitEnergy.ratio(this.reactor()));
    }

    public boolean locked() {
        return this.entityData.get(LOCKED);
    }

    public float charge() {
        return this.entityData.get(CHARGE);
    }

    private void thrusters() {
        double yaw = this.yBodyRot * (float) (Math.PI / 180.0);

        for (double side : new double[]{-0.35, 0.35}) {
            double x = this.getX() + Math.cos(yaw) * side;
            double z = this.getZ() + Math.sin(yaw) * side;
            this.level().addParticle(ParticleTypes.FLAME, x, this.getY(), z, 0.0, -0.25, 0.0);
            this.level().addParticle(ParticleTypes.LARGE_SMOKE, x, this.getY() - 0.2, z, 0.0, -0.05, 0.0);
        }
    }

    @Override
    public void die(DamageSource source) {
        if (this.level() instanceof ServerLevel server && !this.isRemoved() && !this.dead) {
            server.sendParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getY() + 1.5, this.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
            server.playSound(null, this.getX(), this.getY(), this.getZ(), ModSounds.LANDING_IMPACT.get(), SoundSource.NEUTRAL, 2.0F, 0.6F);
        }

        super.die(source);
    }

    @Override
    public void registerControllers(ControllerRegistrar controllers) {
        super.registerControllers(controllers);
        controllers.add(
            new AnimationController<>(this, "arms", 2, state -> this.isHolding() ? state.setAndContinue(HOLD) : PlayState.STOP)
                .triggerableAnim("punch_right", RawAnimation.begin().thenPlay("punch_right"))
                .triggerableAnim("punch_left", RawAnimation.begin().thenPlay("punch_left"))
                .triggerableAnim("throw", RawAnimation.begin().thenPlay("throw"))
                .triggerableAnim("slam", RawAnimation.begin().thenPlay("slam"))
        );
    }

    private record Thrown(Entity entity, UUID pilot, float damage, int[] ticks) {
    }
}
