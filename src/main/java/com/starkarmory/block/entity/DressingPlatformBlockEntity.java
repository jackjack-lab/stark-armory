package com.starkarmory.block.entity;

import com.starkarmory.ability.AbilityTuning;
import com.starkarmory.block.DressingPlatformBlock;
import com.starkarmory.config.CommonConfig;
import com.starkarmory.dressing.ArmMotion;
import com.starkarmory.dressing.DressingPlan;
import com.starkarmory.dressing.DressingPlan.Mode;
import com.starkarmory.dressing.DressingPlan.Step;
import com.starkarmory.dressing.Fitter;
import com.starkarmory.dressing.Platforms;
import com.starkarmory.energy.BlockEnergy;
import com.starkarmory.energy.WirelessGrid;
import com.starkarmory.energy.WirelessReceiver;
import com.starkarmory.item.SuitArmorItem;
import com.starkarmory.recall.SuitPiece;
import com.starkarmory.registry.ModBlockEntities;
import com.starkarmory.registry.ModSounds;
import com.starkarmory.suit.ModSuits;
import com.starkarmory.suit.PlatformSuits;
import com.starkarmory.suit.SuitDamage;
import com.starkarmory.suit.SuitDefinition;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;

/**
 * Six arms under the floor put a suit on whoever stands above, or take it off. Hit or gone, the pilot keeps what is
 * already on; the rest follows the next time. In a row of platforms a walk is enough to be undressed.
 */
public class DressingPlatformBlockEntity extends StarkBlockEntity implements DropsContents, WirelessReceiver {
    public static final int CAPACITY = 40000;
    private static final int STILL_TO_DRESS = 8;
    private static final int STILL_TO_UNDRESS = 20;
    private static final int HIT_PAUSE = 40;
    private static final double WALKING = 0.06;
    private final SuitRack rack = new SuitRack(this::sync);
    private final BlockEnergy energy = new BlockEnergy(CAPACITY, 1000, 0, this::setChanged);
    private final LazyOptional<IEnergyStorage> energyCapability = LazyOptional.of(() -> this.energy);
    /** Players halfway out of their suit: coming back means going on with it. */
    private final Set<UUID> undressing = new HashSet<>();
    @Nullable
    private UUID served;
    @Nullable
    private UUID watched;
    private double lastX;
    private double lastZ;
    private int still;
    private int hold;

    // The work in progress, the same on both sides.
    @Nullable
    private DressingPlan plan;
    @Nullable
    private SuitDefinition suit;
    private int pieces;
    private float yaw;
    private int occupant = -1;
    private long started;
    private float rate = 1.0F;
    /** How far the work had got when it stopped; negative while it goes on. */
    private float stopped = -1.0F;

    // Clients only.
    private Vec3 feet = Vec3.ZERO;
    private float bodyYaw;
    private float open;
    private float openBefore;

    public DressingPlatformBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DRESSING_PLATFORM.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, DressingPlatformBlockEntity platform) {
        platform.tick();
    }

    private void tick() {
        if (this.working()) {
            this.work();
            return;
        }

        if (this.hold > 0) {
            this.hold--;
            return;
        }

        Player player = this.playerAbove();
        if (player == null) {
            this.served = null;
            this.watched = null;
            return;
        }

        boolean known = player.getUUID().equals(this.watched);
        double moved = known ? Math.hypot(player.getX() - this.lastX, player.getZ() - this.lastZ) : 0.0;
        this.still = known && moved < 0.03 ? this.still + 1 : 0;
        this.watched = player.getUUID();
        this.lastX = player.getX();
        this.lastZ = player.getZ();
        SuitDefinition on = Fitter.suitOn(player);
        boolean leaving = this.undressing.contains(player.getUUID());
        if (on != null && !on.mech() && moved > WALKING && !player.isSprinting() && this.inRow() && this.room(on)) {
            this.start(player, on, Mode.WALK, Fitter.on(player, on));
        } else if (player.getUUID().equals(this.served)) {
            return;
        } else if (leaving && on != null) {
            if (this.still >= STILL_TO_DRESS) {
                this.start(player, on, Mode.UNDRESS, Fitter.on(player, on));
            }
        } else if (this.rack.isComplete() || on != null && Fitter.halfBuilt(player)) {
            if (this.still >= STILL_TO_DRESS) {
                this.dress(player, on);
            }
        } else if (on != null && !on.mech() && this.still >= STILL_TO_UNDRESS && this.room(on)) {
            this.start(player, on, Mode.UNDRESS, Fitter.on(player, on));
        }
    }

    private void dress(Player player, @Nullable SuitDefinition on) {
        SuitDefinition wanted = on != null && Fitter.halfBuilt(player) ? on : this.rack.suit();
        if (on != wanted && PlatformSuits.worn(player)) {
            PlatformSuits.refuse(player, true);
            this.served = player.getUUID();
        } else {
            this.start(player, wanted, Mode.DRESS, Fitter.missing(player, this.rack, wanted));
        }
    }

    private void start(Player player, SuitDefinition suit, Mode mode, int mask) {
        if (mask == 0) {
            return;
        }

        if (mode.dressing()) {
            this.undressing.remove(player.getUUID());
        } else {
            Platforms.row(this).forEach(platform -> platform.undressing.add(player.getUUID()));
        }

        this.suit = suit;
        this.pieces = mask;
        this.yaw = player.yBodyRot - this.front().toYRot() + 180.0F;
        this.plan = new DressingPlan(mode, mask, this.yaw);
        this.occupant = player.getId();
        this.started = this.level.getGameTime();
        this.stopped = -1.0F;
        float slow = this.energy.getEnergyStored() < CommonConfig.PLATFORM_COST.get() ? 0.5F : 1.0F;
        this.rate = mode == Mode.WALK ? 1.0F : slow / AbilityTuning.passive(suit, "assembly_time", 1.0F);
        if (slow == 1.0F) {
            this.energy.take(CommonConfig.PLATFORM_COST.get());
        }

        this.sound(ModSounds.PLATFORM_OPEN.get(), 0.9F, mode == Mode.WALK ? 1.4F : 1.0F);
        if (mode != Mode.WALK) {
            player.displayClientMessage(Component.translatable(mode.dressing() ? "message.starkarmory.platform_dress" : "message.starkarmory.platform_undress"), true);
        }

        this.sync();
    }

    private void work() {
        Player player = this.level.getEntity(this.occupant) instanceof Player found && found.isAlive() && this.above(found) ? found : null;
        if (player == null || player.hurtTime > 0) {
            this.stop(player == null ? 0 : HIT_PAUSE);
            return;
        }

        float now = this.elapsed(0.0F);
        for (Step step : this.plan.steps()) {
            float touch = step.start() + this.plan.mode().touch;
            if (now >= touch && now - this.rate < touch) {
                this.touch(player, step.piece());
            } else if (this.plan.mode().dressing() && now >= touch + 2.0F && now - this.rate < touch + 2.0F
                || this.plan.mode() == Mode.UNDRESS && now >= touch - 9.0F && now - this.rate < touch - 9.0F) {
                this.sound(ModSounds.PLATFORM_SCREW.get(), 0.6F, 0.95F + step.arm() * 0.02F);
            }
        }

        if (now >= this.plan.workEnd()) {
            boolean dressed = this.plan.mode().dressing();
            if (dressed) {
                ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
                if (helmet.getItem() instanceof SuitArmorItem && SuitArmorItem.isFaceplateOpen(helmet)) {
                    SuitArmorItem.setFaceplateOpen(helmet, false);
                    this.sound(ModSounds.FACEPLATE_CLOSE.get(), 0.9F, 1.0F);
                }
            } else {
                Platforms.row(this).forEach(platform -> {
                    platform.undressing.remove(player.getUUID());
                    platform.served = player.getUUID();
                });
            }

            this.served = player.getUUID();
            this.stop(0);
        }
    }

    private void touch(Player player, SuitPiece piece) {
        boolean moved = this.plan.mode().dressing()
            ? Fitter.attach(player, this.rack, this.suit, piece)
            : Fitter.detach(player, this.suit, piece, this::store);
        if (moved) {
            if (this.plan.mode().dressing() && piece == SuitPiece.HELMET) {
                SuitArmorItem.setFaceplateOpen(player.getItemBySlot(EquipmentSlot.HEAD), true);
            }

            this.sound(ModSounds.METAL_CLANK.get(), 0.8F, 0.9F + piece.ordinal() * 0.03F);
        }
    }

    /** Beside the other parts of the same suit, wherever in the row the undressing began. */
    private boolean store(ItemStack part) {
        List<DressingPlatformBlockEntity> row = Platforms.row(this);
        for (boolean empty : new boolean[]{false, true}) {
            for (DressingPlatformBlockEntity platform : row) {
                if (platform.rack.isEmpty() == empty && platform.rack.insert(part)) {
                    return true;
                }
            }
        }

        return false;
    }

    private boolean room(SuitDefinition suit) {
        return Platforms.row(this).stream().anyMatch(platform -> platform.rack.isEmpty() || platform.rack.suit() == suit && !platform.rack.isComplete());
    }

    private boolean inRow() {
        return CommonConfig.PLATFORM_ROW_WALK.get() && Platforms.row(this).size() > 1;
    }

    private void stop(int hold) {
        this.stopped = this.elapsed(0.0F);
        this.hold = hold;
        this.still = 0;
        this.sound(ModSounds.PLATFORM_OPEN.get(), 0.6F, 0.8F);
        this.sync();
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        Vec3 at = this.floor();
        this.level.playSound(null, at.x, at.y, at.z, sound, SoundSource.BLOCKS, volume, pitch);
    }

    private boolean above(Player player) {
        Vec3 from = player.position().subtract(this.floor());
        return Math.abs(from.x) <= 1.5 && Math.abs(from.z) <= 1.5 && from.y > -0.1 && from.y < 0.7 && !player.isSpectator() && !player.isPassenger() && !player.getAbilities().flying;
    }

    @Nullable
    private Player playerAbove() {
        for (Player player : this.level.players()) {
            if (player.isAlive() && this.above(player)) {
                return player;
            }
        }

        return null;
    }

    public InteractionResult use(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() instanceof SuitArmorItem item) {
            if (item.definition().mech()) {
                player.displayClientMessage(Component.translatable("message.starkarmory.platform_no_mechs"), true);
            } else if (this.rack.insert(held)) {
                this.sound(ModSounds.METAL_CLANK.get(), 0.8F, 1.1F);
                this.showLoad(player);
            } else {
                player.displayClientMessage(Component.translatable("message.starkarmory.case_mismatch"), true);
            }

            return InteractionResult.SUCCESS;
        }

        if (!held.isEmpty()) {
            return InteractionResult.PASS;
        }

        if (player.isShiftKeyDown() && !this.rack.isEmpty() && !this.working()) {
            this.rack.takeAll().forEach(piece -> SuitDamage.giveOrDrop(player, piece));
            // Whoever stands here with the pieces in hand did not ask to be dressed again.
            this.served = player.getUUID();
        } else {
            this.showLoad(player);
        }

        return InteractionResult.SUCCESS;
    }

    private void showLoad(Player player) {
        long loaded = this.rack.stacks().stream().filter(stack -> !stack.isEmpty()).count();
        player.displayClientMessage(
            this.rack.isComplete()
                ? Component.translatable("message.starkarmory.platform_ready", Component.translatable(this.rack.suit().translationKey()))
                : Component.translatable("message.starkarmory.platform_load", loaded),
            true
        );
    }

    /** A suit called here takes its place under the floor. */
    public boolean receive(List<ItemStack> items) {
        if (!this.free()) {
            return false;
        }

        for (EquipmentSlot slot : SuitRack.SLOTS) {
            this.rack.set(slot, items.get(SuitRack.index(slot)));
        }

        this.sound(ModSounds.METAL_CLANK.get(), 1.0F, 0.8F);
        return true;
    }

    public boolean free() {
        return this.rack.isEmpty() && !this.working();
    }

    public SuitRack rack() {
        return this.rack;
    }

    public BlockEnergy energy() {
        return this.energy;
    }

    @Nullable
    public DressingPlan plan() {
        return this.plan;
    }

    @Nullable
    public SuitDefinition suit() {
        return this.suit;
    }

    public boolean working() {
        return this.plan != null && this.stopped < 0.0F;
    }

    public float stopped() {
        return this.stopped;
    }

    public float elapsed(float partialTick) {
        return (this.level.getGameTime() - this.started + partialTick) * this.rate;
    }

    /** Whether an arm is still above the floor. */
    public boolean moving(float partialTick) {
        return this.plan != null && this.elapsed(partialTick) < (this.working() ? this.plan.end() : Math.min(this.plan.end(), this.stopped + this.plan.mode().end)) + 2.0F;
    }

    public Direction front() {
        return this.getBlockState().getValue(DressingPlatformBlock.FACING);
    }

    /** The middle of the walking surface. */
    public Vec3 floor() {
        return new Vec3(this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.0, this.worldPosition.getZ() + 0.5);
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, DressingPlatformBlockEntity platform) {
        platform.openBefore = platform.open;
        boolean moving = platform.moving(0.0F);
        platform.open = Math.max(0.0F, Math.min(1.0F, platform.open + (moving ? 0.2F : -0.12F)));
        if (moving) {
            platform.body(1.0F);
            for (Step step : platform.plan.steps()) {
                ArmMotion motion = ArmMotion.of(platform, step, 1.0F);
                if (motion != null && motion.screwing()) {
                    Vec3 at = motion.tip();
                    for (int i = 0; i < 3; i++) {
                        level.addParticle(
                            i == 0 ? ParticleTypes.CRIT : ParticleTypes.ELECTRIC_SPARK,
                            at.x, at.y, at.z,
                            motion.out().x * 0.3 + (level.random.nextDouble() - 0.5) * 0.5,
                            level.random.nextDouble() * 0.4,
                            motion.out().z * 0.3 + (level.random.nextDouble() - 0.5) * 0.5
                        );
                    }
                }
            }
        }
    }

    public float open(float partialTick) {
        return this.openBefore + (this.open - this.openBefore) * partialTick;
    }

    /** Follows the body while the work goes on; afterwards the arms finish where it was last. */
    public void body(float partialTick) {
        if (this.working() && this.level.getEntity(this.occupant) instanceof Player player) {
            this.feet = player.getPosition(partialTick);
            this.bodyYaw = net.minecraft.util.Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);
        }
    }

    public Vec3 feet() {
        return this.feet;
    }

    public float bodyYaw() {
        return this.bodyYaw;
    }

    @Override
    public int receiveWireless(int amount) {
        return this.energy.add(amount);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (!this.level.isClientSide) {
            WirelessGrid.join(this.level, this);
            Platforms.join(this.level, this);
        }
    }

    @Override
    public void setRemoved() {
        if (this.level != null && !this.level.isClientSide) {
            WirelessGrid.leave(this.level, this);
            Platforms.leave(this.level, this);
        }

        super.setRemoved();
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        return capability == ForgeCapabilities.ENERGY ? this.energyCapability.cast() : super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        this.energyCapability.invalidate();
    }

    @Override
    public void dropContents(Level level, BlockPos pos) {
        for (ItemStack stack : this.rack.takeAll()) {
            Containers.dropItemStack(level, pos.getX(), pos.getY() + 1, pos.getZ(), stack);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        CompoundTag suit = new CompoundTag();
        this.rack.save(suit);
        tag.put("Suit", suit);
        tag.putInt("Energy", this.energy.getEnergyStored());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.rack.load(tag.getCompound("Suit"));
        this.energy.set(tag.getInt("Energy"));
    }

    @Override
    protected void writeClient(CompoundTag tag) {
        if (this.plan != null) {
            tag.putString("Suit", this.suit.id());
            tag.putByte("Mode", (byte)this.plan.mode().ordinal());
            tag.putInt("Pieces", this.pieces);
            tag.putFloat("Yaw", this.yaw);
            tag.putInt("Occupant", this.occupant);
            tag.putLong("Started", this.started);
            tag.putFloat("Rate", this.rate);
            tag.putFloat("Stopped", this.stopped);
        }
    }

    @Override
    protected void readClient(CompoundTag tag) {
        this.suit = ModSuits.byId(tag.getString("Suit"));
        this.plan = this.suit == null ? null : new DressingPlan(Mode.values()[tag.getByte("Mode")], tag.getInt("Pieces"), tag.getFloat("Yaw"));
        this.occupant = tag.getInt("Occupant");
        this.started = tag.getLong("Started");
        this.rate = tag.getFloat("Rate");
        this.stopped = tag.getFloat("Stopped");
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(this.worldPosition).inflate(1.5, 0.0, 1.5).expandTowards(0.0, 3.5, 0.0);
    }
}
