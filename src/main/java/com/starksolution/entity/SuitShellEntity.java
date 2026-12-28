package com.starksolution.entity;

import com.starksolution.entity.ai.AirPath;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import java.util.Arrays;
import com.mojang.datafixers.util.Pair;
import com.starksolution.block.entity.HallOfArmorBlockEntity;
import com.starksolution.recall.DropPodDelivery;
import com.starksolution.recall.CaseDoor;
import com.starksolution.energy.ShellPower;
import com.starksolution.armory.Homecoming;
import com.starksolution.armory.SuitIds;
import com.starksolution.suit.NanoReactors;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.monster.Enemy;
import com.starksolution.ability.Allegiance;
import com.starksolution.assistant.Assistant;
import com.starksolution.suit.PlatformSuits;
import com.starksolution.entity.ai.Spacing;
import java.util.Set;
import java.util.Objects;
import java.util.HashSet;
import com.starksolution.flight.SuitMotionState;
import com.starksolution.flight.SuitMotion;
import com.starksolution.suit.SuitCapabilities;
import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.armory.ArmoryState;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.config.CommonConfig;
import com.starksolution.energy.SuitEnergy;
import com.starksolution.entity.ai.ShellBrain;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.protocol.RemotePilot;
import com.starksolution.recall.PieceSteering;
import com.starksolution.recall.RecallFx;
import com.starksolution.recall.RecallService;
import com.starksolution.recall.ShellHome;
import com.starksolution.recall.SuitPiece;
import com.starksolution.registry.ModEntities;
import com.starksolution.registry.ModSounds;
import com.starksolution.suit.ModSuits;
import com.starksolution.suit.SuitDamage;
import com.starksolution.suit.SuitDefinition;
import com.starksolution.suit.SuitIntegrity;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class SuitShellEntity extends PathfinderMob implements GeoEntity, net.minecraft.world.entity.OwnableEntity {
    private static final EntityDataAccessor<String> SUIT = SynchedEntityData.defineId(SuitShellEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Byte> MODE = SynchedEntityData.defineId(SuitShellEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> ENERGY = SynchedEntityData.defineId(SuitShellEntity.class, EntityDataSerializers.BYTE);
    /** Hundredths of the way out of its case, -1 anywhere else. */
    private static final EntityDataAccessor<Byte> DOOR = SynchedEntityData.defineId(SuitShellEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> PILOT = SynchedEntityData.defineId(SuitShellEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> MOTION = SynchedEntityData.defineId(SuitShellEntity.class, EntityDataSerializers.BYTE);
    private static final RawAnimation OPEN = RawAnimation.begin().thenPlayAndHold("suit_open");
    private static final RawAnimation CLOSE = RawAnimation.begin().thenPlayAndHold("suit_close");
    private static final int OPEN_TIMEOUT = 1200;
    private static final int REMEMBER_TICKS = 100;
    /** How far from everybody a suit on its way home has to be to vanish, and how long it may take to get there. */
    private static final double OUT_OF_SIGHT = 48.0;
    private static final int OUT_OF_SIGHT_TICKS = 60;
    private static final int TURNING_TICKS = 6;
    private static final int OPENING_TICKS = 18;
    private static final int CLOSING_TICKS = 9;
    private static final float JOINING_TICKS = 2.0F;
    private static final int COUNTDOWN = 60;
    private static final int FLIGHT_TIMEOUT = 900;
    private static final int STUCK_TICKS = 60;
    private static final double LANDING_DISTANCE = 2.5;
    private static final double CATCH_DISTANCE = 1.8;
    private static final double CATCH_SPEED = 2.8;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final NonNullList<ItemStack> items = NonNullList.withSize(4, ItemStack.EMPTY);
    @Nullable
    private UUID recordId;
    @Nullable
    private UUID ownerId;
    @Nullable
    private UUID targetId;
    @Nullable
    private GlobalPos home;
    private int modeTicks;
    private boolean validated;
    private int noclipTicks;
    private final AirPath path = new AirPath();
    private int bumps;
    private int stuckTicks;
    private double bestDistance = Double.MAX_VALUE;
    @Nullable
    private Vec3 guard;
    @Nullable
    private ShellBrain brain;
    private int cleanSlateDelay;
    private int formationSlot;
    private int motionTick = -1;
    @Nullable
    private Vec3 landing;
    private float openYaw;
    private float opened;
    private float openedBefore;
    private int openTicks;
    @Nullable
    private Vec3 shutFrom;
    private int shutAge;
    private float door = -1.0F;
    private float doorBefore = -1.0F;
    /** The case the suit is still on its way out of. */
    @Nullable
    private BlockPos leaving;
    /** Blocks between the suit and its place in the case, along the way through the front. Negative: not on that way. */
    private double inDoor = -1.0;
    private int atDoor;
    private boolean leftNext;
    /** Goes up into the sky first and comes down there in a pod. */
    @Nullable
    private Vec3 podLanding;

    public SuitShellEntity(EntityType<? extends SuitShellEntity> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.setMaxUpStep(1.1F);
    }

    public static Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 40.0)
            .add(Attributes.MOVEMENT_SPEED, 0.3)
            .add(Attributes.FOLLOW_RANGE, 32.0)
            .add(Attributes.ATTACK_DAMAGE, 6.0)
            .add(Attributes.ARMOR, 10.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.6);
    }

    /** The hand for the next repulsor shot, true for the left one: they take turns. */
    public boolean nextHand() {
        boolean left = this.leftNext;
        this.leftNext = !left;
        return left;
    }

    public boolean leftHandFired() {
        return !this.leftNext;
    }

    public static SuitShellEntity create(
        ServerLevel level, SuitDefinition suit, NonNullList<ItemStack> pieces, Vec3 feet, float yaw, @Nullable UUID recordId, @Nullable UUID ownerId
    ) {
        SuitShellEntity shell = new SuitShellEntity(ModEntities.SUIT_SHELL.get(), level);
        shell.setUp(suit, pieces, feet, yaw, recordId, ownerId);
        return shell;
    }

    public static SuitShellEntity forSuit(
        ServerLevel level, SuitDefinition suit, NonNullList<ItemStack> pieces, Vec3 feet, float yaw, @Nullable UUID recordId, @Nullable UUID ownerId
    ) {
        return suit.mech() ? MechEntity.create(level, suit, pieces, feet, yaw, recordId, ownerId) : create(level, suit, pieces, feet, yaw, recordId, ownerId);
    }

    protected void setUp(SuitDefinition suit, NonNullList<ItemStack> pieces, Vec3 feet, float yaw, @Nullable UUID recordId, @Nullable UUID ownerId) {
        this.entityData.set(SUIT, suit.id());

        for (int i = 0; i < 4; i++) {
            this.items.set(i, pieces.get(i));
        }

        this.recordId = recordId;
        this.ownerId = ownerId;
        this.moveTo(feet.x, feet.y, feet.z, yaw, 0.0F);
        this.yBodyRot = yaw;
        this.yHeadRot = yaw;
        AttributeInstance health = this.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) {
            health.setBaseValue(20.0 + suit.defaultStats().integrity() / 25.0);
        }

        this.healthFromPieces();
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(SUIT, "");
        this.entityData.define(MODE, (byte)ShellMode.STANDING.ordinal());
        this.entityData.define(ENERGY, (byte)100);
        this.entityData.define(DOOR, (byte)-1);
        this.entityData.define(PILOT, -1);
        this.entityData.define(MOTION, (byte)SuitMotionState.IDLE.ordinal());
    }

    @Nullable
    public SuitDefinition suit() {
        return ModSuits.byId(this.entityData.get(SUIT));
    }

    public ShellMode mode() {
        return ShellMode.byId(this.entityData.get(MODE));
    }

    /** What the suit is doing: clients draw it with the same poses as a pilot. */
    public SuitMotionState motion() {
        return SuitMotionState.byId(this.entityData.get(MOTION));
    }

    public void setMotion(SuitMotionState motion) {
        this.entityData.set(MOTION, (byte)motion.ordinal());
        this.motionTick = this.tickCount;
    }

    /** Client: how far the back has opened, from 0 to 1. */
    public float opened(float partialTick) {
        return Mth.lerp(partialTick, this.openedBefore, this.opened);
    }

    /** Who the plates are shutting around. */
    @Nullable
    public LivingEntity pilot() {
        return this.mode() == ShellMode.CLOSING && this.level().getEntity(this.entityData.get(PILOT)) instanceof LivingEntity living ? living : null;
    }

    /** How far from its pilot the suit is drawn, that many ticks after they stepped in. */
    public static Vec3 shutting(Vec3 stood, float age) {
        float t = Mth.clamp(age / JOINING_TICKS, 0.0F, 1.0F);
        return stood.scale(1.0F - t * t * (3.0F - 2.0F * t));
    }

    /** Client: from where the suit is to where it belongs while it shuts. Its own position comes over the network and lags behind the pilot. */
    public Vec3 aroundPilot(float partialTick) {
        LivingEntity pilot = this.pilot();
        return pilot == null || this.shutFrom == null
            ? Vec3.ZERO
            : pilot.getPosition(partialTick).add(shutting(this.shutFrom, this.shutAge + partialTick)).subtract(this.getPosition(partialTick));
    }

    private void joinPilot() {
        LivingEntity pilot = this.pilot();
        if (pilot == null) {
            this.shutFrom = null;
            return;
        }

        if (this.shutFrom == null) {
            this.shutFrom = this.position().subtract(pilot.position());
            this.shutAge = 0;
        } else {
            this.shutAge++;
        }

        this.yBodyRotO = pilot.yBodyRotO;
        this.yBodyRot = pilot.yBodyRot;
        this.yHeadRotO = pilot.yHeadRotO;
        this.yHeadRot = pilot.yHeadRot;
    }

    public int formationSlot() {
        return this.formationSlot;
    }

    public int energyPercent() {
        return this.entityData.get(ENERGY);
    }

    public void setMode(ShellMode mode) {
        this.entityData.set(MODE, (byte)mode.ordinal());
        this.modeTicks = 0;
        this.setNoGravity(mode.flying());
        this.noPhysics = false;
    }

    @Nullable
    public UUID recordId() {
        return this.recordId;
    }

    @Nullable
    public UUID ownerId() {
        return this.ownerId;
    }

    /** For other mods: whose suit this is, so their powers can tell it from a monster. */
    @Override
    @Nullable
    public UUID getOwnerUUID() {
        return this.ownerId;
    }

    /** Whom it follows and defends: the friend it was sent to, else its owner. */
    @Nullable
    public UUID leaderId() {
        ArmoryRecord record = this.recordId != null && this.level() instanceof ServerLevel level ? ArmorySavedData.get(level.getServer()).get(this.recordId) : null;
        return record != null && record.lentTo() != null ? record.lentTo() : this.ownerId;
    }

    @Nullable
    public UUID targetId() {
        return this.targetId;
    }

    public NonNullList<ItemStack> takeItems() {
        NonNullList<ItemStack> taken = NonNullList.withSize(4, ItemStack.EMPTY);

        for (int i = 0; i < 4; i++) {
            taken.set(i, this.items.get(i));
            this.items.set(i, ItemStack.EMPTY);
        }

        return taken;
    }

    public NonNullList<ItemStack> items() {
        return this.items;
    }

    public void flyTo(LivingEntity target, boolean catchMode, int ghostTicks) {
        this.targetId = target.getUUID();
        this.noclipTicks = ghostTicks;
        this.landing = null;
        this.setMode(catchMode ? ShellMode.CATCH : ShellMode.DRONE);
    }

    public void flyHome(GlobalPos casePos) {
        this.flyHome(casePos, 0);
    }

    /** A nanotech suit nobody has the reactor of in their chest. */
    public boolean carriesReactor() {
        return NanoReactors.applies(this.suit())
            && this.level() instanceof ServerLevel server
            && !NanoReactors.bound(server.getServer(), ArmorySavedData.get(server.getServer()).get(this.recordId), this.items);
    }

    /** Nanites do not fly back to a case: they run into the reactor they came from. */
    private boolean dissolve() {
        if (!(this.level() instanceof ServerLevel server) || !NanoReactors.applies(this.suit()) || this.carriesReactor()) {
            return false;
        }
        ArmoryRecord record = ArmorySavedData.get(server.getServer()).get(this.recordId);
        RecallFx.nanoSuit(server, this, false);
        Homecoming.suit(server.getServer(), record, this.takeItems());
        this.discard();
        return true;
    }

    public void flyHome(@Nullable GlobalPos casePos, int ghostTicks) {
        if (this.dissolve()) {
            return;
        }
        if (casePos == null && this.level() instanceof ServerLevel level) {
            // It never had a case: any free one of the owner, else it goes out of sight into the deposit.
            ArmoryRecord record = ArmorySavedData.get(level.getServer()).get(this.recordId);
            casePos = record == null ? null : Homecoming.where(level.getServer(), record);
        }

        this.home = casePos;
        if (casePos != null && this.level() instanceof ServerLevel level && level.dimension().equals(casePos.dimension()) && level.isLoaded(casePos.pos())
            && level.getBlockEntity(casePos.pos()) instanceof HallOfArmorBlockEntity hall && !hall.rack().isEmpty()
            && !java.util.Objects.equals(this.recordId, SuitIds.any(hall.rack().stacks()))) {
            // Somebody else stands there by now.
            ArmoryRecord record = ArmorySavedData.get(level.getServer()).get(this.recordId);
            GlobalPos other = record == null ? null : Homecoming.where(level.getServer(), record);
            this.home = other == null ? casePos : other;
        }

        this.noclipTicks = ghostTicks;
        this.atDoor = 0;
        this.setMode(ShellMode.RETURNING);
    }

    public void stand() {
        this.targetId = null;
        this.setMode(ShellMode.STANDING);
        this.noPhysics = false;
    }

    public void guard(Vec3 point) {
        this.targetId = null;
        BlockHitResult ground = this.level().clip(new ClipContext(point.add(0.0, 0.5, 0.0), point.subtract(0.0, 64.0, 0.0), Block.COLLIDER, Fluid.NONE, this));
        this.guard = ground.getType() == Type.MISS ? point : ground.getLocation();
        this.setMode(ShellMode.SENTRY);
        this.setNoGravity(!this.onGround());
    }

    /** Joins the Legion in the first free place. */
    public void follow() {
        UUID leader = this.leaderId();
        Set<Integer> taken = new HashSet<>();

        for (SuitShellEntity other : this.level().getEntitiesOfClass(SuitShellEntity.class, this.getBoundingBox().inflate(96.0))) {
            if (other != this && other.mode() == ShellMode.LEGION && Objects.equals(other.leaderId(), leader)) {
                taken.add(other.formationSlot);
            }
        }

        int slot = 0;

        while (taken.contains(slot)) {
            slot++;
        }

        this.follow(slot);
    }

    public void follow(int slot) {
        this.formationSlot = slot;
        this.targetId = null;
        this.setMode(ShellMode.LEGION);
        this.setNoGravity(true);
    }

    public void cleanSlate(int delay) {
        this.cleanSlateDelay = delay;
        this.setMode(ShellMode.CLEAN_SLATE);
    }

    /** Stays where it is, beeps faster and faster and goes off after three seconds, or a little later in a row of many. */
    public void selfDestruct(int delay) {
        // Its record is already closed: only one that comes back from a saved chunk has to vanish for that.
        this.validated = true;
        this.cleanSlateDelay = COUNTDOWN + delay;
        this.setMode(ShellMode.SELF_DESTRUCT);
        this.setNoGravity(true);
    }

    /** Waits for the glass and moves out through the front before it does anything else. */
    public void leaveCase(BlockPos pos) {
        this.leaving = pos;
        this.inDoor = 0.0;
        this.entityData.set(DOOR, (byte)0);
    }

    protected boolean leavingCase() {
        return this.leaving != null;
    }

    /** The case around it is no wall to choke in. */
    @Override
    public boolean isInWall() {
        return !this.inDoor() && super.isInWall();
    }

    /** Between the glass and its place in a case: nothing but the way through the front counts. */
    public boolean inDoor() {
        return this.inDoor >= 0.0;
    }

    /** 0 = in its place in the case, 1 = in front of it, negative = nowhere near one. For drawing. */
    public float door(float partialTick) {
        if (this.tickCount <= 1) {
            return this.entityData.get(DOOR) / 100.0F;
        }

        return this.door < 0.0F ? -1.0F : (this.doorBefore < 0.0F ? this.door : Mth.lerp(partialTick, this.doorBefore, this.door)) / 100.0F;
    }

    private void leaveStep(ServerLevel level) {
        CaseDoor door = CaseDoor.at(level, this.leaving);
        if (door == null || this.inDoor >= door.length()) {
            this.leaving = null;
            this.inDoor = -1.0;
            this.noPhysics = false;
            if (this.mode() != ShellMode.SELF_DESTRUCT) {
                this.modeTicks = 0;
            }

            this.ghost(door == null ? 15 : 0);
            return;
        }

        this.noPhysics = true;
        if (door.open()) {
            this.inDoor += CommonConfig.CASE_LEAVE_SPEED.get();
        }

        this.setDeltaMovement(door.along(this.inDoor).subtract(this.position()));
    }

    /** Settles in front of its case with its back to it, waits for the glass and slides in. True while it does. */
    private boolean enterStep(ServerLevel level) {
        CaseDoor door = CaseDoor.free(level, this.home);
        if (door == null) {
            this.inDoor = -1.0;
            return false;
        }

        Vec3 half = new Vec3(0.0, this.getBbHeight() / 2.0F, 0.0);
        if (!this.inDoor()) {
            Vec3 center = this.position().add(half);
            Vec3 spot = door.outside().add(half);
            double distance = center.distanceTo(spot);
            if (distance < 16.0) {
                door.open();
            }

            if (distance >= 0.6) {
                // Something right in front of the case must not hold it up for good.
                if (distance < 3.0 && ++this.atDoor > 40) {
                    this.ghost(2);
                }

                Vec3 next = door.approach(this.position()).add(half);
                this.steer(center, next, center.distanceTo(next), 1.2);
                return true;
            }

            this.inDoor = door.length();
        }

        this.noPhysics = true;
        float yaw = Mth.approachDegrees(this.getYRot(), door.yaw(), 20.0F);
        this.setYRot(yaw);
        this.yBodyRot = this.yHeadRot = yaw;
        this.setXRot(0.0F);
        Vec3 off = door.along(this.inDoor).subtract(this.position());
        boolean placed = off.length() < 0.05 && Mth.degreesDifferenceAbs(yaw, door.yaw()) < 1.0F;
        if (door.open() && (placed || this.inDoor < door.length())) {
            if (this.inDoor <= 0.0) {
            ShellHome.arrive(this, this.home);
                return true;
            }

            this.inDoor = Math.max(0.0, this.inDoor - CommonConfig.CASE_ENTER_SPEED.get());
            off = door.along(this.inDoor).subtract(this.position());
        }

        this.setDeltaMovement(off.length() > 0.15 && this.inDoor >= door.length() ? off.normalize().scale(0.15) : off);
        return true;
    }

    /** The big ones leave for the sky and come back down in a pod. */
    public void climbForPod(LivingEntity target, Vec3 landing) {
        this.flyTo(target, false, 0);
        this.podLanding = landing;
    }

    private void climbStep(ServerLevel level) {
        this.noPhysics = true;
        this.setDeltaMovement(0.0, Math.min(1.8, 0.1 + this.modeTicks * 0.09), 0.0);
        if (this.modeTicks < 26) {
            return;
        }

        LivingEntity target = this.target();
        Vec3 landing = this.podLanding;
        this.podLanding = null;
        this.noPhysics = false;
        ArmorySavedData data = ArmorySavedData.get(level.getServer());
        ArmoryRecord record = data.get(this.recordId);
        if (target != null && record != null) {
            record.setInFlight(level.dimension(), this.blockPosition());
            data.changed(record);
            DropPodDelivery.launch(level, this.recordId, target, this.ownerId, this.suit(), this.takeItems(), landing);
            this.discard();
        }
    }

    public void ghost(int ticks) {
        this.noclipTicks = Math.max(this.noclipTicks, ticks);
    }

    /** Whoever went through a wall comes out on the other side before it is solid again. */
    private boolean inBlocks() {
        return !this.level().noCollision(null, this.getBoundingBox().deflate(0.05));
    }

    /** Uses up the ghost ticks for whoever flies the suit without steer(). */
    public void passThroughWalls() {
        this.noPhysics = this.noclipTicks > 0 || this.noPhysics && this.inBlocks();
        if (this.noclipTicks > 0) {
            this.noclipTicks--;
        }
    }

    public Vec3 guardPoint() {
        if (this.guard == null) {
            this.guard = this.position();
        }

        return this.guard;
    }

    @Nullable
    public Player ownerNearby(ServerLevel level) {
        UUID leader = this.leaderId();
        if (leader == null) {
            return null;
        }

        Player owner = level.getPlayerByUUID(leader);
        return owner != null && owner.isAlive() && !owner.isSpectator() && owner.distanceToSqr(this) < 65536.0 ? owner : null;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.joinPilot();
            this.openedBefore = this.opened;
            this.doorBefore = this.tickCount <= 1 ? this.entityData.get(DOOR) : this.door;
            this.door = this.entityData.get(DOOR);
            this.openTicks = this.mode() == ShellMode.OPEN ? this.openTicks + 1 : 0;
            float step = this.openTicks > TURNING_TICKS ? 1.0F / (OPENING_TICKS - TURNING_TICKS) : (this.openTicks > 0 ? 0.0F : -1.0F / CLOSING_TICKS);
            this.opened = Mth.clamp(this.opened + step, 0.0F, 1.0F);
        } else {
            this.modeTicks++;
            CaseDoor way = this.inDoor() ? CaseDoor.at((ServerLevel)this.level(), this.leaving != null ? this.leaving : this.home == null ? null : this.home.pos()) : null;
            this.entityData.set(DOOR, (byte)(way == null ? -1 : Math.round(100.0 * Mth.clamp(this.inDoor / way.length(), 0.0, 1.0))));
            if (this.tickCount % 10 == 0) {
                this.entityData.set(ENERGY, (byte)Math.round(ShellPower.ratio(this) * 100.0F));
            }

            if (this.tickCount % REMEMBER_TICKS == 0) {
                if (this.validated && this.keptElsewhere()) {
                    // The armory has this suit in a case, the deposit or the sky by now: this one is an old copy.
                    this.discard();
                    return;
                }

                this.rememberPieces();
            }

            if (!this.validated) {
                this.validated = true;
                if (!this.stillMine()) {
                    this.discard();
                    return;
                }

                if (NanoReactors.applies(this.suit()) && this.items.stream().anyMatch(stack -> !NanoReactors.isMade(stack))) {
                    NonNullList<ItemStack> whole = NanoReactors.assembled(this.suit(), List.copyOf(this.items));
                    for (int i = 0; i < 4; i++) {
                        this.items.set(i, whole.get(i));
                    }
                }
                if (this.mode().flying() && this.targetId == null && this.mode() != ShellMode.RETURNING) {
                    this.stand();
                }
            }

            if (this.mode() == ShellMode.OPEN) {
                LivingEntity target = this.target();
                float yaw = Mth.approachDegrees(this.getYRot(), this.openYaw, 30.0F);
                this.setYRot(yaw);
                this.yBodyRot = this.yHeadRot = yaw;
                this.setXRot(0.0F);
                if (target != null && this.modeTicks >= OPENING_TICKS && this.steppedInto(target)) {
                    this.stepIn(target);
                    return;
                }

                if (this.modeTicks > 1200) {
                    this.closeUp();
                }
            }

            if (this.mode() == ShellMode.CLOSING) {
                this.shutAround();
                if (this.isRemoved()) {
                    return;
                }
            }

            if (!this.inDoor()) {
                Spacing.apart(this);
            }

            if (this.motionTick < this.tickCount - 1) {
                this.setMotion(this.ownMotion());
                this.motionTick = -1;
            }
        }
    }

    /** Outside the Legion nobody is there to copy: the suit's own speed tells. */
    private SuitMotionState ownMotion() {
        ShellMode mode = this.mode();
        if (mode == ShellMode.STANDING || mode == ShellMode.OPEN || mode == ShellMode.CLOSING) {
            return SuitMotionState.IDLE;
        }

        Vec3 moved = this.getDeltaMovement();
        if (mode.flying() || this.isNoGravity()) {
            double speed = moved.length();
            return speed > 1.3 ? SuitMotionState.BOOST : (speed > 0.12 ? SuitMotionState.FLY : SuitMotionState.HOVER);
        } else {
            return this.onGround() ? SuitMotion.onFoot(moved.horizontalDistance()) : SuitMotionState.JUMP;
        }
    }

    /** Keeps the copy in the armory fresh: it is all that is left to bring home once this chunk is unloaded. */
    private void rememberPieces() {
        if (this.recordId != null && this.stillMine() && this.items.stream().noneMatch(ItemStack::isEmpty)) {
            ArmorySavedData data = ArmorySavedData.get(((ServerLevel)this.level()).getServer());
            ArmoryRecord record = data.get(this.recordId);
            int before = record.energy();
            boolean shown = record.updateEnergy(ShellPower.ratio(this));
            shown |= record.track(this.level().dimension(), this.blockPosition());
            record.takeSnapshot(this.items);
            // The copy looks at the battery: for the lists what counts is what the suit really runs on.
            record.showEnergy(shown ? ShellPower.ratio(this) : before / 1000.0F);
            if (shown) {
                data.changed(record);
            } else {
                data.setDirty();
            }
        }
    }

    @Override
    public void onRemovedFromWorld() {
        if (!this.level().isClientSide && this.getRemovalReason() == RemovalReason.UNLOADED_TO_CHUNK) {
            this.rememberPieces();
        }

        super.onRemovedFromWorld();
    }

    /** The record says the suit is put away somewhere, or out as another one. */
    private boolean keptElsewhere() {
        if (this.recordId == null || this.mode() == ShellMode.CLEAN_SLATE || this.mode() == ShellMode.SELF_DESTRUCT) {
            return false;
        }

        ArmoryRecord record = ArmorySavedData.get(((ServerLevel)this.level()).getServer()).get(this.recordId);
        if (record == null) {
            return false;
        }

        return switch (record.state()) {
            case HALL, DEPOSIT, ORBIT, PLATFORM, STOWED -> true;
            case SHELL -> record.holder() != null && !record.heldBy(this.getUUID());
            default -> false;
        };
    }

    protected boolean stillMine() {
        if (this.recordId == null) {
            return true;
        }

        ArmoryRecord record = ArmorySavedData.get(((ServerLevel)this.level()).getServer()).get(this.recordId);
        return record != null && record.state() == ArmoryState.SHELL && record.heldBy(this.getUUID());
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel server = (ServerLevel)this.level();
        if (this.leaving != null) {
            this.leaveStep(server);
            return;
        }

        if (this.podLanding != null && this.mode() == ShellMode.DRONE) {
            this.climbStep(server);
            return;
        }

        if (this.mode() != ShellMode.RETURNING) {
            this.inDoor = -1.0;
        }

        switch (this.mode()) {
            case DRONE:
            case CATCH:
                this.flyToTarget();
                break;
            case RETURNING:
                this.flyHomeStep();
                break;
            case SENTRY:
            case LEGION:
                this.brain().tick((ServerLevel)this.level());
                break;
            case REMOTE:
                RemotePilot.drive(this);
                break;
            case CLEAN_SLATE:
                this.cleanSlateStep((ServerLevel)this.level());
                break;
            case SELF_DESTRUCT:
                this.selfDestructStep((ServerLevel)this.level());
        }
    }

    private ShellBrain brain() {
        if (this.brain == null) {
            this.brain = new ShellBrain(this);
        }

        return this.brain;
    }

    @Override
    public void travel(Vec3 input) {
        if (this.mode().flying() || this.inDoor() || this.isNoGravity() && !this.isVehicle()) {
            if (this.isControlledByLocalInstance()) {
                this.move(MoverType.SELF, this.getDeltaMovement());
            }
        } else {
            super.travel(input);
        }
    }

    private void flyToTarget() {
        LivingEntity target = this.target();
        if (target != null && this.modeTicks <= 900) {
            boolean catching = this.mode() == ShellMode.CATCH;
            Vec3 center = this.position().add(0.0, this.getBbHeight() / 2.0F, 0.0);
            Vec3 goal;
            if (catching) {
                Vec3 body = target.position().add(0.0, target.getBbHeight() * 0.5, 0.0);
                double eta = Math.min(12.0, body.distanceTo(center) / 2.8);
                goal = body.add(target.getDeltaMovement().scale(eta));
            } else {
                goal = this.landingSpot(target, center);
            }

            double distance = center.distanceTo(goal);
            if (catching && distance < 1.8) {
                this.enter(target);
            } else if (!catching && distance < 0.6) {
                this.land(target, goal);
            } else {
                this.steer(center, goal, distance, catching ? 2.8 : 1.2);
            }
        } else {
            this.stand();
        }
    }

    private void flyHomeStep() {
        if (this.farFromHome()) {
            this.outOfSightStep((ServerLevel)this.level());
            return;
        }

        ShellHome.Target target = ShellHome.target(this, this.home);
        if (target != null && this.modeTicks <= 900) {
            Vec3 center = this.position().add(0.0, this.getBbHeight() / 2.0F, 0.0);
            double distance = center.distanceTo(target.center());
            if (distance < 6.0 && ShellHome.comesApart(this, this.home)) {
                return;
            }

            if (target.reachable() && this.enterStep((ServerLevel)this.level())) {
                return;
            }

            if (!(distance < 0.6) && (target.reachable() || !(distance < 4.0))) {
                if (target.reachable() && distance < 4.0) {
                    this.noclipTicks = Math.max(this.noclipTicks, 2);
                }

                this.steer(center, target.center(), distance, 1.2);
            } else {
                ShellHome.arrive(this, this.home);
            }
        } else {
            ShellHome.arrive(this, this.home);
        }
    }

    /** No case to go to, a case in another dimension, in a chunk that is not loaded, or too far to fly to in sight. */
    private boolean farFromHome() {
        if (this.home == null || !this.home.dimension().equals(this.level().dimension()) || !this.level().isLoaded(this.home.pos())) {
            return true;
        }

        double far = CommonConfig.HOME_OUT_OF_SIGHT.get();
        return this.distanceToSqr(Vec3.atCenterOf(this.home.pos())) > far * far;
    }

    /** Up and away from whoever looks, and once out of their sight it stands in its case: it does not cross the world. */
    private void outOfSightStep(ServerLevel level) {
        Player near = level.getNearestPlayer(this, OUT_OF_SIGHT * 4.0);
        Vec3 center = this.position().add(0.0, this.getBbHeight() / 2.0F, 0.0);
        if (near == null || near.distanceTo(this) > OUT_OF_SIGHT || this.modeTicks > OUT_OF_SIGHT_TICKS) {
            level.sendParticles(ParticleTypes.CLOUD, center.x, center.y, center.z, 10, 0.4, 0.6, 0.4, 0.04);
            level.playSound(null, center.x, center.y, center.z, ModSounds.PIECE_WHOOSH.get(), SoundSource.NEUTRAL, 1.2F, 0.8F);
            ShellHome.arrive(this, this.home);
            return;
        }

        Vec3 away = center.subtract(near.position()).multiply(1.0, 0.0, 1.0);
        Vec3 goal = center.add(away.lengthSqr() > 1.0E-4 ? away.normalize().scale(24.0) : Vec3.ZERO).add(0.0, 32.0, 0.0);
        this.noclipTicks = Math.max(this.noclipTicks, 2);
        this.steer(center, goal, center.distanceTo(goal), 1.6);
    }

    public void steerTo(Vec3 goal, double speed) {
        Vec3 center = this.position().add(0.0, this.getBbHeight() / 2.0F, 0.0);
        this.steer(center, goal, center.distanceTo(goal), speed);
    }

    public void face(Vec3 point) {
        double dx = point.x - this.getX();
        double dz = point.z - this.getZ();
        double dy = point.y - this.getEyeY();
        float yaw = (float)(Mth.atan2(-dx, dz) * 180.0F / (float)Math.PI);
        this.setYRot(yaw);
        this.yBodyRot = yaw;
        this.yHeadRot = yaw;
        this.setXRot((float)(-Mth.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * 180.0F / (float)Math.PI));
    }

    private void cleanSlateStep(ServerLevel level) {
        if (this.modeTicks < this.cleanSlateDelay) {
            this.setDeltaMovement(this.getDeltaMovement().scale(0.8).add(0.0, 0.02, 0.0));
        } else {
            int climbing = this.modeTicks - this.cleanSlateDelay;
            this.noPhysics = true;
            this.setDeltaMovement(this.getDeltaMovement().multiply(0.6, 0.0, 0.6).add(0.0, Math.min(1.4, 0.2 + climbing * 0.04), 0.0));
            if (climbing > 45 || this.getY() > level.getMaxBuildHeight() + 16) {
                this.burst(level);
            }
        }
    }

    private void selfDestructStep(ServerLevel level) {
        this.setDeltaMovement(Vec3.ZERO);
        int left = this.cleanSlateDelay - this.modeTicks;
        if (left > 0) {
            if (left % Math.max(2, left / 5) == 0) {
                level.playSound(null, this.blockPosition(), ModSounds.HUD_ALERT.get(), SoundSource.NEUTRAL, 1.0F, 2.0F - Math.min(1.0F, left / 60.0F));
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + this.getBbHeight() * 0.6, this.getZ(), 8, 0.3, 0.5, 0.3, 0.2);
                level.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY() + this.getBbHeight() * 0.7, this.getZ(), 4, 0.2, 0.4, 0.2, 0.02);
            }

            return;
        }

        // Not an explosion of the world: no block, item or friend is ever touched.
        Vec3 heart = this.position().add(0.0, this.getBbHeight() / 2.0F, 0.0);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, heart.x, heart.y, heart.z, 1, 0.0, 0.0, 0.0, 0.0);
        level.sendParticles(ParticleTypes.FLASH, heart.x, heart.y, heart.z, 1, 0.0, 0.0, 0.0, 0.0);
        level.sendParticles(ParticleTypes.LAVA, heart.x, heart.y, heart.z, 24, 0.4, 0.6, 0.4, 0.0);
        level.playSound(null, this.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.NEUTRAL, 2.0F, 0.9F);
        double radius = CommonConfig.SELF_DESTRUCT_RADIUS.get();
        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(radius), e -> e instanceof Enemy && !Allegiance.allies(this, e))) {
            double part = 1.0 - near.distanceTo(this) / (radius + 1.0);
            if (part > 0.0) {
                near.hurt(level.damageSources().explosion(this, this.ownerId == null ? null : level.getPlayerByUUID(this.ownerId)), (float)(CommonConfig.SELF_DESTRUCT_DAMAGE.get() * part));
            }
        }

        this.takeItems();
        this.discard();
    }

    private void burst(ServerLevel level) {
        SuitDefinition suit = this.suit();
        int[] colors = suit == null ? new int[]{11015707, 14264625} : new int[]{suit.palette().primary(), suit.palette().secondary()};
        int fade = suit == null ? 12580095 : suit.palette().glow();

        for (byte shape : new byte[]{1, (byte)(2 + this.random.nextInt(3))}) {
            ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
            CompoundTag fireworks = rocket.getOrCreateTagElement("Fireworks");
            CompoundTag explosion = new CompoundTag();
            explosion.putByte("Type", shape);
            explosion.putIntArray("Colors", colors);
            explosion.putIntArray("FadeColors", new int[]{fade});
            explosion.putBoolean("Trail", true);
            explosion.putBoolean("Flicker", this.random.nextBoolean());
            ListTag explosions = new ListTag();
            explosions.add(explosion);
            fireworks.put("Explosions", explosions);
            fireworks.putByte("Flight", (byte)0);
            level.addFreshEntity(new FireworkRocketEntity(level, this.getX(), this.getY() + 1.0, this.getZ(), rocket));
        }

        level.sendParticles(ParticleTypes.FLASH, this.getX(), this.getY() + 1.0, this.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
        this.takeItems();
        this.discard();
    }

    private void steer(Vec3 center, Vec3 goal, double distance, double speed) {
        boolean bumped = this.horizontalCollision || this.verticalCollision && distance > 2.0;
        this.bumps = bumped ? this.bumps + 1 : Math.max(0, this.bumps - 1);
        Vec3 heading = this.noPhysics ? goal : this.path.toward(this, center, goal, this.bumps > 4 || this.stuckTicks > 15);
        if (this.path.active()) {
            // It knows the way: no hurry, and no wall to go through.
            this.stuckTicks = 0;
            this.bestDistance = distance;
            speed = Math.min(speed, 0.45);
        }

        if (!(distance < this.bestDistance - 0.1) && !(distance < 1.5)) {
            if (++this.stuckTicks > 60) {
                this.noclipTicks = 30;
                this.stuckTicks = 0;
                this.bestDistance = distance;
            }
        } else {
            this.bestDistance = Math.min(this.bestDistance, distance);
            this.stuckTicks = 0;
        }

        boolean ghost = this.noclipTicks > 0 || this.noPhysics && this.inBlocks();
        if (this.noclipTicks > 0) {
            this.noclipTicks--;
        }

        this.noPhysics = ghost;
        Vec3 velocity = PieceSteering.step(this.level(), this, center, this.getDeltaMovement(), heading, speed, 0.12, !ghost, this.getId());
        this.setDeltaMovement(velocity);
        if (velocity.horizontalDistanceSqr() > 0.001) {
            float yaw = (float)(Mth.atan2(-velocity.x, velocity.z) * 180.0F / (float)Math.PI);
            this.setYRot(yaw);
            this.yBodyRot = yaw;
            this.yHeadRot = yaw;
        }
    }

    /** Close by, the place is settled: looking around no longer drags the suit from side to side. */
    private Vec3 landingSpot(LivingEntity target, Vec3 center) {
        if (this.landing == null || this.landing.distanceTo(center) > 8.0 || this.landing.distanceTo(target.position()) > 5.0) {
            this.landing = this.landingCenter(target);
        }

        return this.landing;
    }

    /** The pilot walked into the open suit. */
    private boolean steppedInto(LivingEntity target) {
        double reach = (this.getBbWidth() + target.getBbWidth()) / 2.0 + 0.15;
        return !target.isSpectator()
            && !target.isPassenger()
            && Math.abs(target.getY() - this.getY()) < 1.2
            && Mth.length(target.getX() - this.getX(), target.getZ() - this.getZ()) < reach;
    }

    /** Somebody already in a suit changes suits; everybody else is closed in. */
    protected void stepIn(LivingEntity target) {
        if (target instanceof Player && PlatformSuits.needs(this.suit())) {
            this.enter(target);
            return;
        }

        if (target instanceof ServerPlayer player && SuitCapabilities.wornSuit(player) != null) {
            RecallService.suitJump(player, this);
            if (!this.isRemoved()) {
                this.modeTicks = 0;
            }
        } else {
            this.targetId = target.getUUID();
            this.setMode(ShellMode.CLOSING);
            this.entityData.set(PILOT, target.getId());
            this.shutAround();
            this.level().playSound(null, this.getX(), this.getEyeY(), this.getZ(), ModSounds.NANO_DRESS.get(), SoundSource.NEUTRAL, 0.8F, 1.3F);
        }
    }

    /** Stays around the pilot, facing the same way, until the last plate is shut. */
    private void shutAround() {
        LivingEntity target = this.target();
        if (target == null || target.distanceToSqr(this) > 16.0) {
            this.stand();
            return;
        }

        this.setPos(target.position());
        this.setDeltaMovement(Vec3.ZERO);
        this.setYRot(target.getYRot());
        this.yBodyRot = this.yHeadRot = target.getYRot();
        if (this.modeTicks >= CLOSING_TICKS) {
            this.enter(target);
        }
    }

    private Vec3 landingCenter(LivingEntity target) {
        Vec3 look = target.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0.0, look.z);
        flat = flat.lengthSqr() < 0.001 ? new Vec3(0.0, 0.0, 1.0) : flat.normalize();
        Vec3 spot = target.position().add(flat.scale(2.5));
        for (float turn : new float[]{0.0F, 40.0F, -40.0F, 80.0F, -80.0F, 180.0F}) {
            Vec3 other = target.position().add(flat.yRot(turn * Mth.DEG_TO_RAD).scale(2.5));
            if (!Spacing.taken(this, other)) {
                spot = other;
                break;
            }
        }

        BlockPos column = BlockPos.containing(spot);
        double ground = target.getY();
        if (this.level().isLoaded(column)) {
            int top = this.level().getHeight(Types.MOTION_BLOCKING, column.getX(), column.getZ());
            if (top <= target.getY() + 2.0 && top >= target.getY() - 4.0) {
                ground = top;
            }
        }

        return new Vec3(spot.x, ground + this.getBbHeight() / 2.0F, spot.z);
    }

    private void land(LivingEntity target, Vec3 center) {
        this.setPos(center.x, center.y - this.getBbHeight() / 2.0F, center.z);
        this.setDeltaMovement(Vec3.ZERO);
        this.noPhysics = false;
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), ModSounds.LANDING_IMPACT.get(), SoundSource.NEUTRAL, 0.8F, 1.2F);
        this.openFor(target);
    }

    public void openFor(LivingEntity target) {
        this.targetId = target.getUUID();
        // Its back to the pilot: that is the side that opens.
        this.openYaw = (float)(Mth.atan2(target.getX() - this.getX(), -(target.getZ() - this.getZ())) * 180.0F / (float)Math.PI);
        this.setMode(ShellMode.OPEN);
        this.level().playSound(null, this.getX(), this.getEyeY(), this.getZ(), ModSounds.NANO_UNDRESS.get(), SoundSource.NEUTRAL, 0.8F, 1.1F);
        if (target instanceof ServerPlayer player) {
            RecallFx.hud(player, Component.translatable("hud.starkarmory.suit_open"), false);
        }
    }

    private void closeUp() {
        this.level().playSound(null, this.getX(), this.getEyeY(), this.getZ(), ModSounds.NANO_FORM.get(), SoundSource.NEUTRAL, 0.8F, 1.0F);
        this.stand();
    }

    @Nullable
    protected LivingEntity target() {
        if (this.targetId == null) {
            return null;
        } else {
            return ((ServerLevel)this.level()).getEntity(this.targetId) instanceof LivingEntity living && living.isAlive() ? living : null;
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }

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

        if (player instanceof ServerPlayer server && SuitCapabilities.wornSuit(player) != null) {
            RecallService.suitJump(server, this);
        } else {
            this.enter(player);
        }

        return InteractionResult.CONSUME;
    }

    protected boolean mayEnter(Player player) {
        return this.ownerId == null || this.ownerId.equals(player.getUUID()) || player.getUUID().equals(this.leaderId()) || player.getUUID().equals(this.targetId);
    }

    public void enter(LivingEntity wearer) {
        if (!this.level().isClientSide && !this.stillMine()) {
            this.discard();
        } else if (wearer instanceof Player player && PlatformSuits.needs(this.suit())) {
            PlatformSuits.refuse(player, false);
            this.stand();
        } else if (!this.level().isClientSide && wearer instanceof Player player && NanoReactors.worn(player)) {
            NanoReactors.say(player, "nano_compress_first");
            this.stand();
        } else if (this.carriesReactor()) {
            this.stand();
            if (wearer instanceof ServerPlayer player && NanoReactors.reactor(player) != null && !NanoReactors.reactor(player).out()) {
                // Stepping into it means taking its reactor.
                SuitDefinition suit = this.suit();
                NanoReactors.install(player, NanoReactors.pack(suit, this.takeItems()));
                this.discard();
                RecallService.nano(player);
            }
        } else {
            for (EquipmentSlot slot : SuitRack.SLOTS) {
                ItemStack piece = this.items.get(SuitRack.index(slot));
                if (!piece.isEmpty()) {
                    ItemStack old = wearer.getItemBySlot(slot);
                    SuitArmorItem.setFaceplateOpen(piece, false);
                    wearer.setItemSlot(slot, piece);
                    if (!old.isEmpty()) {
                        if (wearer instanceof Player player) {
                            SuitDamage.giveOrDrop(player, old);
                        } else {
                            wearer.spawnAtLocation(old);
                        }
                    }
                }
            }

            this.takeItems();
            if (this.level() instanceof ServerLevel server) {
                // The worn suit has to be there before this one goes: otherwise the pilot stands there without any for a moment.
                if (wearer instanceof ServerPlayer player) {
                    player.inventoryMenu.broadcastChanges();
                }

                server.getChunkSource().broadcast(wearer, new ClientboundSetEquipmentPacket(
                    wearer.getId(), Arrays.stream(SuitRack.SLOTS).map(slot -> Pair.of(slot, wearer.getItemBySlot(slot).copy())).toList()));
                for (SuitPiece piece : new SuitPiece[]{SuitPiece.CHEST, SuitPiece.HELMET}) {
                    RecallFx.lock(server, wearer, piece);
                }

                server.playSound(null, wearer.getX(), wearer.getEyeY(), wearer.getZ(), ModSounds.FACEPLATE_CLOSE.get(), SoundSource.PLAYERS, 0.9F, 1.0F);
                ArmorySavedData data = ArmorySavedData.get(server.getServer());
                ArmoryRecord record = data.get(this.recordId);
                if (record != null) {
                    record.setWorn(wearer.getUUID(), server.dimension(), wearer.blockPosition());
                    data.changed(record);
                }

                SuitDefinition suit = this.suit();
                if (wearer instanceof ServerPlayer player && suit != null) {
                    RecallFx.hud(player, Component.translatable("hud.starkarmory.suit_online", Component.translatable(suit.translationKey())), false);
                }
            }

            this.discard();
        }
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return this.shrugsOff() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || super.isInvulnerableTo(source);
    }

    protected boolean shrugsOff() {
        return !this.mode().fights() && this.mode() != ShellMode.REMOTE;
    }

    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        super.actuallyHurt(source, amount);
        this.piecesFromHealth();
    }

    protected void healthFromPieces() {
        float sum = 0.0F;
        int count = 0;

        for (ItemStack piece : this.items) {
            if (!piece.isEmpty()) {
                sum += SuitIntegrity.ratio(piece);
                count++;
            }
        }

        this.setHealth(Math.max(1.0F, this.getMaxHealth() * (count == 0 ? 1.0F : sum / count)));
    }

    protected void piecesFromHealth() {
        float ratio = Mth.clamp(this.getHealth() / this.getMaxHealth(), 0.0F, 1.0F);

        for (ItemStack piece : this.items) {
            if (!piece.isEmpty()) {
                SuitIntegrity.set(piece, Math.round(SuitIntegrity.max(piece) * ratio));
                if (ratio <= 0.0F) {
                    SuitIntegrity.setDamaged(piece, true);
                }
            }
        }
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        if (this.stillMine()) {
            boolean scrap = CommonConfig.DESTROYED_SUITS_LEAVE_SCRAP.get();
            NonNullList<ItemStack> pieces = this.takeItems();
            if (NanoReactors.applies(this.suit()) && this.level() instanceof ServerLevel server) {
                pieces.forEach(stack -> SuitIntegrity.setDamaged(stack, true));
                ArmoryRecord record = ArmorySavedData.get(server.getServer()).get(this.recordId);
                if (!NanoReactors.absorb(server.getServer(), record, pieces)) {
                    Containers.dropItemStack(server, this.getX(), this.getY() + 0.5, this.getZ(), NanoReactors.pack(this.suit(), pieces));
                    if (record != null) {
                        record.setLoose(server.dimension(), this.blockPosition());
                        ArmorySavedData.get(server.getServer()).changed(record);
                    }
                }
                return;
            }
            if (scrap) {
                for (ItemStack stack : pieces) {
                    if (!stack.isEmpty()) {
                        SuitIntegrity.setDamaged(stack, true);
                        Containers.dropItemStack(this.level(), this.getX(), this.getY() + 0.5, this.getZ(), stack);
                    }
                }
            }

            if (this.level() instanceof ServerLevel server) {
                ArmorySavedData data = ArmorySavedData.get(server.getServer());
                ArmoryRecord record = data.get(this.recordId);
                if (record != null && record.heldBy(this.getUUID())) {
                    if (scrap) {
                        record.setLoose(server.dimension(), this.blockPosition());
                    } else {
                        record.setDestroyed(server.dimension(), this.blockPosition(), List.of());
                    }

                    data.changed(record);
                }

                SuitDefinition suit = this.suit();
                if ((this.ownerId == null ? null : server.getPlayerByUUID(this.ownerId)) instanceof ServerPlayer player && suit != null) {
                    RecallFx.say(
                        player, scrap ? "message.starkarmory.suit_wrecked" : "message.starkarmory.suit_lost", Component.translatable(suit.translationKey())
                    );
                    Assistant.remark(player, Assistant.Line.WRECKED, Component.translatable(suit.translationKey()));
                }
            }
        }
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
        super.lerpTo(x, y, z, yRot, xRot, this.mode() == ShellMode.REMOTE ? 1 : steps, teleport);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        ListTag list = new ListTag();

        for (ItemStack stack : this.items) {
            list.add(stack.save(new CompoundTag()));
        }

        tag.put("Pieces", list);
        tag.putString("Suit", this.entityData.get(SUIT));
        ShellMode saved = this.mode() == ShellMode.REMOTE
            ? ShellMode.SENTRY
            : (this.mode() == ShellMode.CLOSING || this.mode().flying() && this.mode() != ShellMode.RETURNING ? ShellMode.STANDING : this.mode());
        tag.putByte("Mode", (byte)saved.ordinal());
        tag.putInt("Slot", this.formationSlot);
        if (this.guard != null) {
            tag.putDouble("GuardX", this.guard.x);
            tag.putDouble("GuardY", this.guard.y);
            tag.putDouble("GuardZ", this.guard.z);
        }

        if (this.recordId != null) {
            tag.putUUID("Record", this.recordId);
        }

        if (this.ownerId != null) {
            tag.putUUID("Owner", this.ownerId);
        }

        if (this.home != null) {
            GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, this.home).result().ifPresent(h -> tag.put("Home", h));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        ListTag list = tag.getList("Pieces", 10);

        for (int i = 0; i < 4 && i < list.size(); i++) {
            this.items.set(i, ItemStack.of(list.getCompound(i)));
        }

        this.entityData.set(SUIT, tag.getString("Suit"));
        this.entityData.set(MODE, tag.getByte("Mode"));
        this.openYaw = this.getYRot();
        this.setNoGravity(this.mode().flying());
        this.guard = tag.contains("GuardX") ? new Vec3(tag.getDouble("GuardX"), tag.getDouble("GuardY"), tag.getDouble("GuardZ")) : null;
        this.formationSlot = tag.getInt("Slot");
        this.recordId = tag.hasUUID("Record") ? tag.getUUID("Record") : null;
        this.ownerId = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        this.home = tag.contains("Home") ? GlobalPos.CODEC.parse(NbtOps.INSTANCE, tag.get("Home")).result().orElse(null) : null;
    }

    @Override
    public void registerControllers(ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "body", 3, state -> {
            ShellMode mode = this.mode();
            if (mode == ShellMode.OPEN) {
                return state.setAndContinue(OPEN);
            } else if (mode == ShellMode.CLOSING) {
                return state.setAndContinue(CLOSE);
            } else {
                return !state.isCurrentAnimation(OPEN) && !state.isCurrentAnimation(CLOSE) ? PlayState.STOP : state.setAndContinue(CLOSE);
            }
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
