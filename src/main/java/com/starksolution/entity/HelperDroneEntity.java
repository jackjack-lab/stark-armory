package com.starksolution.entity;

import com.starksolution.block.DroneLightBlock;
import com.starksolution.energy.WirelessGrid;
import com.starksolution.energy.WirelessReceiver;
import com.starksolution.gadget.Disruptable;
import com.starksolution.gadget.Gadget;
import com.starksolution.item.GadgetItem;
import com.starksolution.registry.ModBlocks;
import com.starksolution.registry.ModEntities;
import com.starksolution.suit.SuitDamage;
import java.util.Comparator;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.jetbrains.annotations.Nullable;

/** Follows its owner with a lamp and brings what lies around. */
@EventBusSubscriber(modid = "starkarmory")
public class HelperDroneEntity extends Entity implements WirelessReceiver, Disruptable {
    /** Lamp on, off by a pulse, or making a fool of itself. */
    private static final EntityDataAccessor<Byte> STATE = SynchedEntityData.defineId(HelperDroneEntity.class, EntityDataSerializers.BYTE);
    public static final byte WORKING = 0;
    public static final byte DISRUPTED = 1;
    public static final byte SILLY = 2;
    private static final int COST = 4;
    private static final int SILLY_TICKS = 100;
    private static final double FETCH_RANGE = 10.0;
    @Nullable
    private UUID owner;
    private int energy;
    private int stateTicks;
    private int lostTicks;
    /** Where its light is: it moves only when the drone does, not with every wobble. */
    @Nullable
    private BlockPos lamp;
    private ItemStack carried = ItemStack.EMPTY;
    private int lerpSteps;
    private Vec3 lerpTarget = Vec3.ZERO;
    private float lerpYaw;

    public HelperDroneEntity(EntityType<? extends HelperDroneEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    public static HelperDroneEntity launch(ServerPlayer owner, int energy, boolean silly) {
        HelperDroneEntity drone = new HelperDroneEntity(ModEntities.HELPER_DRONE.get(), owner.level());
        drone.owner = owner.getUUID();
        drone.energy = energy;
        drone.setPos(owner.getEyePosition().add(owner.getLookAngle().scale(0.8)));
        if (silly) {
            drone.entityData.set(STATE, SILLY);
            drone.stateTicks = SILLY_TICKS;
        }

        owner.level().addFreshEntity(drone);
        return drone;
    }

    @Nullable
    public static HelperDroneEntity of(ServerPlayer owner) {
        for (ServerLevel level : owner.server.getAllLevels()) {
            for (HelperDroneEntity drone : level.getEntities(ModEntities.HELPER_DRONE.get(), d -> d.isAlive() && owner.getUUID().equals(d.owner))) {
                return drone;
            }
        }

        return null;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(STATE, WORKING);
    }

    public byte state() {
        return this.entityData.get(STATE);
    }

    public ItemStack carried() {
        return this.carried;
    }

    public int energy() {
        return this.energy;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.follow();
            return;
        }

        ServerPlayer player = this.owner == null ? null : this.getServer().getPlayerList().getPlayer(this.owner);
        if (player == null) {
            // Players in tests and riders of other mods are not in the list.
            player = this.owner != null && this.level().getPlayerByUUID(this.owner) instanceof ServerPlayer near ? near : null;
        }

        if (player == null) {
            if (++this.lostTicks > 200) {
                this.fold(null);
            }

            return;
        }

        this.lostTicks = 0;
        if (this.stateTicks > 0 && --this.stateTicks == 0) {
            boolean silly = this.state() == SILLY;
            this.entityData.set(STATE, WORKING);
            if (silly) {
                this.fold(player);
                return;
            }
        }

        if (this.state() == DISRUPTED) {
            this.setDeltaMovement(this.getDeltaMovement().multiply(0.8, 1.0, 0.8).add(0.0, -0.05, 0.0));
            this.move(MoverType.SELF, this.getDeltaMovement());
            return;
        }

        if (!player.getAbilities().instabuild && (this.energy -= COST) <= 0 || player.level() != this.level() || this.distanceToSqr(player) > 48.0 * 48.0) {
            this.fold(player);
            return;
        }

        this.fly(this.state() == SILLY ? this.dizzy(player) : this.errand(player));
        if (this.tickCount % 5 == 0) {
            this.shine();
        }
    }

    /** Where to go next: to a thing on the ground, back with it, or beside the shoulder. */
    private Vec3 errand(ServerPlayer player) {
        Vec3 side = Vec3.directionFromRotation(0.0F, player.getYRot() + 115.0F).scale(1.1);
        Vec3 home = player.position().add(side.x, player.getBbHeight() + 0.25 + 0.08 * Mth.sin(this.tickCount * 0.12F), side.z);
        if (!this.carried.isEmpty()) {
            if (this.distanceToSqr(player.getEyePosition()) < 3.0) {
                SuitDamage.giveOrDrop(player, this.carried);
                this.carried = ItemStack.EMPTY;
                this.level().playSound(null, this.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.3F, 1.8F);
            }

            return player.getEyePosition();
        }

        ItemEntity found = this.level()
            .getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(FETCH_RANGE), item -> this.wants(player, item))
            .stream()
            .min(Comparator.comparingDouble(this::distanceToSqr))
            .orElse(null);
        if (found == null) {
            return home;
        }

        if (this.distanceToSqr(found) < 0.8) {
            com.starksolution.armory.LostPieces.held(player, found.getItem());
            this.carried = found.getItem().copy();
            found.discard();
        }

        return found.position().add(0.0, 0.3, 0.0);
    }

    /** Not what the owner has just thrown away, nor what there is no room for. */
    private boolean wants(ServerPlayer player, ItemEntity item) {
        return item.isAlive()
            && !item.hasPickUpDelay()
            && item.getOwner() != player
            && (player.getInventory().getFreeSlot() >= 0 || player.getInventory().getSlotWithRemainingSpace(item.getItem()) >= 0)
            && player.hasLineOfSight(item);
    }

    private Vec3 dizzy(ServerPlayer player) {
        if (this.tickCount % 8 == 0) {
            this.level().playSound(null, this.blockPosition(), SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.PLAYERS, 0.7F, 0.6F + this.random.nextFloat() * 1.2F);
            ((ServerLevel)this.level()).sendParticles(ParticleTypes.NOTE, this.getX(), this.getY() + 0.4, this.getZ(), 1, 0.2, 0.1, 0.2, 1.0);
        }

        float angle = this.tickCount * 0.45F;
        return player.getEyePosition().add(Mth.cos(angle) * 1.3, 0.5 + 0.4 * Mth.sin(angle * 1.7F), Mth.sin(angle) * 1.3);
    }

    private void fly(Vec3 to) {
        Vec3 way = to.subtract(this.position());
        double speed = Math.min(0.9, way.length() * 0.22);
        Vec3 motion = way.lengthSqr() < 1.0E-4 ? Vec3.ZERO : way.normalize().scale(speed);
        this.setDeltaMovement(motion);
        this.noPhysics = true;
        this.setPos(this.position().add(motion));
        if (motion.horizontalDistanceSqr() > 0.002) {
            this.setYRot(Mth.rotLerp(0.35F, this.getYRot(), (float)(-Mth.atan2(motion.x, motion.z) * Mth.RAD_TO_DEG)));
        }
    }

    private void shine() {
        if (this.lamp != null && this.lights(this.lamp) && this.level().getBlockState(this.lamp).getBlock() instanceof DroneLightBlock) {
            return;
        }

        BlockPos at = this.blockPosition();
        if (this.level().getBlockState(at).isAir() || this.level().getBlockState(at).getBlock() instanceof DroneLightBlock) {
            this.lamp = at;
            this.level().setBlock(at, ModBlocks.DRONE_LIGHT.get().defaultBlockState(), 3);
        }
    }

    @Nullable
    public BlockPos lamp() {
        return this.lamp;
    }

    public boolean lights(BlockPos pos) {
        return this.isAlive() && this.state() != DISRUPTED && pos.equals(this.lamp) && this.distanceToSqr(Vec3.atCenterOf(pos)) < 2.5;
    }

    /** Back into an item, in the hands of the owner or on the ground, with whatever it was carrying. */
    public void fold(@Nullable ServerPlayer player) {
        ItemStack stack = new ItemStack(Gadget.HELPER_DRONE.item());
        GadgetItem.setEnergy(stack, this.energy);
        for (ItemStack each : new ItemStack[]{stack, this.carried}) {
            if (!each.isEmpty()) {
                if (player != null && player.isAlive()) {
                    SuitDamage.giveOrDrop(player, each);
                } else {
                    this.spawnAtLocation(each);
                }
            }
        }

        this.carried = ItemStack.EMPTY;
        this.discard();
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (!player.getUUID().equals(this.owner)) {
            return InteractionResult.PASS;
        }

        if (player instanceof ServerPlayer server) {
            this.fold(server);
        }

        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }

    @Override
    public void disrupt(int ticks) {
        this.entityData.set(STATE, DISRUPTED);
        this.stateTicks = ticks;
        this.noPhysics = false;
    }

    @Override
    public int receiveWireless(int amount) {
        int added = Math.min(amount, Gadget.HELPER_DRONE.capacity() - this.energy);
        this.energy += added;
        return added;
    }

    @Override
    public void onAddedToWorld() {
        super.onAddedToWorld();
        WirelessGrid.join(this.level(), this);
    }

    @Override
    public void onRemovedFromWorld() {
        WirelessGrid.leave(this.level(), this);
        super.onRemovedFromWorld();
    }

    /** Only its owner can take it down, by hand. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        this.lerpTarget = new Vec3(x, y, z);
        this.lerpYaw = yaw;
        this.lerpSteps = 3;
    }

    private void follow() {
        if (this.lerpSteps > 0) {
            this.setPos(this.position().add(this.lerpTarget.subtract(this.position()).scale(1.0 / this.lerpSteps)));
            this.setYRot(this.getYRot() + Mth.wrapDegrees(this.lerpYaw - this.getYRot()) / this.lerpSteps);
            this.lerpSteps--;
        }

        if (this.state() == DISRUPTED && this.random.nextInt(4) == 0) {
            this.level().addParticle(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + 0.3, this.getZ(), 0.0, 0.1, 0.0);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        this.energy = tag.getInt("Energy");
        this.carried = ItemStack.of(tag.getCompound("Carried"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (this.owner != null) {
            tag.putUUID("Owner", this.owner);
        }

        tag.putInt("Energy", this.energy);
        tag.put("Carried", this.carried.save(new CompoundTag()));
    }

    /** Before the inventory is saved: a drone never stays behind. */
    @SubscribeEvent
    public static void onLogout(PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            HelperDroneEntity drone = of(player);
            if (drone != null) {
                drone.fold(player);
            }
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !event.isCanceled()) {
            HelperDroneEntity drone = of(player);
            if (drone != null) {
                drone.fold(null);
                player.sendSystemMessage(Component.translatable("message.starkarmory.drone_down", drone.blockPosition().getX(), drone.blockPosition().getY(), drone.blockPosition().getZ()));
            }
        }
    }
}
