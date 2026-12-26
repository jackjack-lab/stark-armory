package com.starksolution.block.entity;

import net.minecraft.util.Mth;
import com.starksolution.config.CommonConfig;
import com.starksolution.block.MechCaseBlock;
import com.starksolution.block.HallOfArmorBlock;
import java.util.List;
import com.starksolution.item.NanoReactorItem;
import com.starksolution.suit.NanoReactors;
import com.starksolution.suit.SuitDamage;
import com.starksolution.suit.PlatformSuits;
import com.starksolution.energy.WirelessReceiver;
import com.starksolution.energy.WirelessGrid;
import com.starksolution.armory.ArmoryHalls;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.armory.SuitRegistration;
import com.starksolution.block.HallGallery;
import com.starksolution.block.SuitCase;
import com.starksolution.energy.BlockEnergy;
import com.starksolution.energy.SuitEnergy;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.registry.ModBlockEntities;
import com.starksolution.registry.ModSounds;
import com.starksolution.suit.SuitDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class HallOfArmorBlockEntity extends StarkBlockEntity implements DropsContents, WirelessReceiver {
    public static final int CAPACITY = 200000;
    private static final int CHARGE_RATE = 2000;
    private static final int REFRESH_INTERVAL = 200;
    /** How long the glass stays up for somebody who puts a suit in or takes it out by hand. */
    private static final int HAND_TICKS = 10;
    private static final int QUICK_TICKS = 4;
    private final SuitRack rack = new SuitRack(this::onRackChanged);
    private final BlockEnergy energy = new BlockEnergy(200000, 4000, 4000, this::setChanged);
    private final LazyOptional<IEnergyStorage> energyCapability = LazyOptional.of(() -> this.energy);
    private boolean validated;
    private long glassUntil;
    private boolean glassUp;
    private boolean quick;
    private int glassTicks = -1;
    private float glass;
    private float glassBefore;

    public HallOfArmorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HALL_OF_ARMOR.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, HallOfArmorBlockEntity hall) {
        hall.tick(level);
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, HallOfArmorBlockEntity hall) {
        hall.moveGlass(hall.glassUp, hall.glassTicks);
    }

    private void tickGlass(Level level) {
        boolean up = level.getGameTime() < this.glassUntil;
        int ticks = this.riseTicks();
        if (up != this.glassUp || ticks != this.glassTicks && this.glassTicks >= 0 && this.glass > 0.0F && this.glass < 1.0F) {
            this.glassUp = up;
            this.glassTicks = ticks;
            level.playSound(null, this.worldPosition, ModSounds.PLATFORM_OPEN.get(), SoundSource.BLOCKS, 0.35F, up ? 1.7F : 1.5F);
            this.sync();
        }

        this.moveGlass(up, ticks);
    }

    private int riseTicks() {
        int ticks = CommonConfig.CASE_GLASS_TICKS.get();
        return this.quick ? Math.min(ticks, QUICK_TICKS) : ticks;
    }

    private void moveGlass(boolean up, int ticks) {
        this.glassBefore = this.glass;
        this.glass = ticks <= 0 ? (up ? 1.0F : 0.0F) : Mth.clamp(this.glass + (up ? 1.0F : -1.0F) / ticks, 0.0F, 1.0F);
    }

    /** The seats of a carousel have no glass. */
    public boolean hasGlass() {
        return this.getBlockState().getBlock() instanceof HallOfArmorBlock || this.getBlockState().getBlock() instanceof MechCaseBlock;
    }

    /** The glass goes up now and stays there for at least this long once it is. */
    public void openGlass(int ticks) {
        this.openGlass(ticks, false);
    }

    /** Quick: somebody is falling and has no time to wait. */
    public void openGlass(int ticks, boolean quick) {
        if (this.level != null && this.hasGlass()) {
            this.quick = quick;
            int rise = Math.round((1.0F - this.glass) * this.riseTicks());
            this.glassUntil = Math.max(this.glassUntil, this.level.getGameTime() + rise + ticks);
        }
    }

    /** 0 = shut, 1 = all the way up. */
    public float glass(float partialTick) {
        return Mth.lerp(partialTick, this.glassBefore, this.glass);
    }

    private void tick(Level level) {
        if (this.hasGlass()) {
            this.tickGlass(level);
        }

        if (level instanceof ServerLevel server) {
            if (!this.validated) {
                this.ensureValidated();
            } else if (level.getGameTime() % 200L == 0L) {
                ArmoryHalls.refresh(server, this.worldPosition, this.rack);
            }
        }

        ItemStack chest = this.rack.get(EquipmentSlot.CHEST);
        if (!chest.isEmpty() && this.energy.getEnergyStored() > 0) {
            int moved = SuitEnergy.receive(chest, Math.min(2000, this.energy.getEnergyStored()), false);
            moved += NanoReactors.charge(chest, Math.min(2000, this.energy.getEnergyStored() - moved));
            if (moved > 0) {
                this.energy.take(moved);
            }
        }

        if (level.getGameTime() % 20L == 0L) {
            this.shareEnergy(level);
        }
    }

    /** Whoever touches the suit before the first tick must see what is really inside. */
    public void ensureValidated() {
        if (!this.validated && this.level instanceof ServerLevel server) {
            this.validated = true;
            ArmoryHalls.validate(server, this.worldPosition, this.rack);
            SuitDefinition suit = this.rack.suit();
            if (NanoReactors.applies(suit) && this.rack.stacks().stream().anyMatch(stack -> !NanoReactors.isMade(stack))) {
                this.rack.show(suit, List.copyOf(this.rack.stacks()));
            }
        }
    }

    private void shareEnergy(Level level) {
        for (BlockPos next : HallGallery.touching(level, this.worldPosition)) {
            if (level.getBlockEntity(next) instanceof HallOfArmorBlockEntity other) {
                int total = this.energy.getEnergyStored() + other.energy.getEnergyStored();
                int half = total / 2;
                this.energy.set(total - half);
                other.energy.set(half);
            }
        }
    }

    public boolean big() {
        return this.getBlockState().getBlock() instanceof SuitCase suitCase && suitCase.big();
    }

    public InteractionResult use(Player player, InteractionHand hand) {
        this.ensureValidated();
        if (player instanceof ServerPlayer owner && this.level != null) {
            ArmorySavedData.get(owner.server).hallOwner(GlobalPos.of(this.level.dimension(), this.worldPosition), owner.getUUID(), this.big());
        }

        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() instanceof NanoReactorItem item) {
            if (this.big() || !this.rack.isEmpty()) {
                player.displayClientMessage(Component.translatable(this.big() ? "message.starkarmory.case_only_mechs" : "message.starkarmory.case_mismatch"), true);
                return InteractionResult.CONSUME;
            }
            this.rack.show(item.suit(), NanoReactors.unpack(held));
            held.shrink(1);
            this.clank();
            return InteractionResult.SUCCESS;
        }
        if (held.getItem() instanceof SuitArmorItem item) {
            // Mechs already standing in a slim case from before stay there; new ones need the big one.
            if (item.definition().mech() != this.big() && this.rack.isEmpty()) {
                player.displayClientMessage(Component.translatable(this.big() ? "message.starkarmory.case_only_mechs" : "message.starkarmory.case_too_small"), true);
                return InteractionResult.CONSUME;
            }

            if (this.rack.insert(held)) {
                this.clank();
                return InteractionResult.SUCCESS;
            } else {
                player.displayClientMessage(Component.translatable("message.starkarmory.case_mismatch"), true);
                return InteractionResult.CONSUME;
            }
        } else {
            if (!held.isEmpty()) {
                return InteractionResult.PASS;
            }

            if (player.isShiftKeyDown()) {
                this.putAway(player);
            } else {
                this.takeOut(player);
            }

            return InteractionResult.SUCCESS;
        }
    }

    /** Registers the suit in the case, or puts the one the player wears in an empty case. */
    public void putAway(Player player) {
        this.ensureValidated();
        if (this.rack.isComplete() && player instanceof ServerPlayer serverPlayer && SuitRegistration.fromCase(serverPlayer, this)) {
            return;
        }

        if (!this.rack.isEmpty()) {
            this.showStatus(player);
        } else if (PlatformSuits.worn(player)) {
            PlatformSuits.refuse(player, true);
        } else if (NanoReactors.worn(player)) {
            NanoReactors.say(player, "nano_compress_first");
        } else if (!this.big() && this.rack.undress(player) > 0) {
            this.clank();
        } else if (!this.big() && player instanceof ServerPlayer wearer && NanoReactors.reactor(player) != null && NanoReactors.reactor(player).nano() != null) {
            ItemStack reactor = NanoReactors.remove(wearer);
            if (reactor.getItem() instanceof NanoReactorItem item) {
                this.rack.show(item.suit(), NanoReactors.unpack(reactor));
            }
            this.clank();
        } else {
            player.displayClientMessage(Component.translatable("message.starkarmory.case_nothing_to_store"), true);
        }
    }

    public void takeOut(Player player) {
        this.ensureValidated();
        if (this.rack.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.starkarmory.case_empty"), true);
            return;
        }

        if (NanoReactors.applies(this.rack.suit())) {
            NanoReactors.asItems(this.rack.takeAll()).forEach(item -> SuitDamage.giveOrDrop(player, item));
        } else if (NanoReactors.worn(player)) {
            NanoReactors.say(player, "nano_compress_first");
            return;
        } else if (PlatformSuits.needs(this.rack.suit())) {
            this.rack.takeAll().forEach(piece -> SuitDamage.giveOrDrop(player, piece));
            PlatformSuits.refuse(player, false);
        } else {
            this.rack.dress(player);
        }

        this.clank();
    }

    private void showStatus(Player player) {
        SuitDefinition suit = this.rack.suit();
        if (suit != null) {
            ItemStack chest = this.rack.get(EquipmentSlot.CHEST);
            int charge = chest.isEmpty() ? 0 : Math.round(SuitEnergy.ratio(chest) * 100.0F);
            player.displayClientMessage(
                Component.translatable(
                    "message.starkarmory.case_status", Component.translatable(suit.translationKey()), charge, this.energy.getEnergyStored() / 1000
                ),
                true
            );
        }
    }

    private void clank() {
        if (this.level != null) {
            this.openGlass(HAND_TICKS);
            this.level.playSound((Player)null, this.worldPosition, ModSounds.METAL_CLANK.get(), SoundSource.BLOCKS, 0.8F, 1.0F);
        }
    }

    protected void onRackChanged() {
        this.sync();
        if (this.level instanceof ServerLevel server) {
            ArmoryHalls.rackChanged(server, this.worldPosition, this.rack);
        }
    }

    public void piecesEdited() {
        this.onRackChanged();
    }

    /** The glass in front is all the way up. */
    public boolean doorOpen() {
        return !this.hasGlass() || this.glass >= 0.999F;
    }

    public SuitRack rack() {
        return this.rack;
    }

    public BlockEnergy energy() {
        return this.energy;
    }

    @Override
    public void dropContents(Level level, BlockPos pos) {
        this.ensureValidated();
        for (ItemStack stack : NanoReactors.asItems(this.rack.takeAll())) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
        }

        if (level instanceof ServerLevel server) {
            ArmorySavedData.get(server.getServer()).hallGone(GlobalPos.of(level.dimension(), pos.immutable()));
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        CompoundTag suit = new CompoundTag();
        this.rack.save(suit);
        tag.put("Suit", suit);
        tag.put("Energy", this.energy.serializeNBT());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.rack.load(tag.getCompound("Suit"));
        if (tag.contains("Energy")) {
            this.energy.deserializeNBT(tag.get("Energy"));
        }
    }

    @Override
    protected void writeClient(CompoundTag tag) {
        CompoundTag suit = new CompoundTag();
        this.rack.save(suit);
        tag.put("Suit", suit);
        tag.putBoolean("GlassUp", this.glassUp);
        tag.putInt("GlassTicks", Math.max(0, this.glassTicks));
    }

    @Override
    protected void readClient(CompoundTag tag) {
        boolean first = this.glassTicks < 0;
        this.glassUp = tag.getBoolean("GlassUp");
        this.glassTicks = tag.getInt("GlassTicks");
        if (first) {
            this.glass = this.glassBefore = this.glassUp ? 1.0F : 0.0F;
        }

        this.rack.load(tag.getCompound("Suit"));
    }

    @NotNull
    @Override
    public <T> LazyOptional<T> getCapability(@NotNull Capability<T> capability, @Nullable Direction side) {
        return capability == ForgeCapabilities.ENERGY ? this.energyCapability.cast() : super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        this.energyCapability.invalidate();
    }

    @Override
    public AABB getRenderBoundingBox() {
        return this.big() ? new AABB(this.worldPosition).inflate(1.0, 0.0, 1.0).expandTowards(0.0, 2.0, 0.0) : new AABB(this.worldPosition).expandTowards(0.0, 1.0, 0.0);
    }

    @Override
    public int receiveWireless(int amount) {
        return this.energy.add(amount);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        WirelessGrid.join(this.level, this);
    }

    @Override
    public void setRemoved() {
        WirelessGrid.leave(this.level, this);
        super.setRemoved();
    }
}
