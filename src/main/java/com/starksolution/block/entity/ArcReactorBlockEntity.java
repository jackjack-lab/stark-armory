package com.starksolution.block.entity;

import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.LivingEntity;
import com.starksolution.energy.WirelessGrid;
import com.starksolution.block.ArcReactorBlock;
import com.starksolution.block.ReactorTier;
import com.starksolution.energy.ReactorGroup;
import com.starksolution.energy.ReactorShapes;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.registry.ModBlockEntities;
import com.starksolution.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem.Type;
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

/** One reactor block. What it does, it does together with its {@link ReactorGroup}, even when it is alone. */
public class ArcReactorBlockEntity extends StarkBlockEntity implements DropsContents {
    private static final int PULSE = 1;
    private final LazyOptional<IEnergyStorage> energyCapability = LazyOptional.of(Outlet::new);
    private ItemStack charging = ItemStack.EMPTY;
    /** The energy of this block while it belongs to no group. */
    private int stored;
    @Nullable
    private ReactorGroup group;
    /** Client: size of the shape this block leads, or null. */
    @Nullable
    private Vec3i shownSize;
    /** Client: the block that leads the shape this one belongs to; only that one knows the rest. */
    private BlockPos lead;
    private Status status = Status.NONE;
    private long pulse = Long.MIN_VALUE;

    /** What a reactor tells whoever looks at it. */
    public record Status(int capacity, int output, int percent) {
        public static final Status NONE = new Status(0, 0, 0);
    }

    public ArcReactorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ARC_REACTOR.get(), pos, state);
        this.lead = pos;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ArcReactorBlockEntity reactor) {
        reactor.group().tick();
    }

    /** The group of this block, found again if something changed. Server only. */
    public ReactorGroup group() {
        if (this.group == null) {
            ReactorGroup.form(this.level, this);
        }

        return this.group;
    }

    public ReactorTier tier() {
        return this.getBlockState().getValue(ArcReactorBlock.TIER);
    }

    /** What this block would take with it. */
    public int stored() {
        return this.group == null ? this.stored : this.group.share(this);
    }

    public void leaveGroup() {
        if (this.group != null) {
            this.group.dissolve();
        }
    }

    public void leave(int share) {
        this.stored = share;
        this.group = null;
        this.setChanged();
    }

    public void join(ReactorGroup joined) {
        this.group = joined;
        boolean formed = joined.shape().volume() > 1;
        BlockState state = this.getBlockState();
        if (state.getValue(ArcReactorBlock.FORMED) != formed) {
            this.level.setBlock(this.worldPosition, state.setValue(ArcReactorBlock.FORMED, formed), 18);
        }

        if (!this.charging.isEmpty() && this.worldPosition.getY() < joined.shape().origin().getY() + joined.shape().y() - 1) {
            this.dropContents(this.level, this.worldPosition.above(joined.shape().y()));
        }

        this.sync();
    }

    public void refreshClient() {
        this.sync();
    }

    @Override
    public void setRemoved() {
        this.leaveGroup();
        super.setRemoved();
    }

    /** Just placed by somebody: the shape is worked out at once, and shown if this block made one. */
    public void placedBy(@Nullable LivingEntity placer) {
        ReactorGroup reactor = this.group();
        if (reactor.shape().volume() > 1) {
            BlockPos master = reactor.master().getBlockPos();
            this.level.blockEvent(master, this.getBlockState().getBlock(), PULSE, 0);
            Vec3 center = reactor.bounds().getCenter();
            this.level.playSound(null, center.x, center.y, center.z, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.7F, 1.6F);
            if (placer instanceof Player player) {
                player.displayClientMessage(this.describe(), true);
            }
        }
    }

    /** Size, blocks, capacity and generation of the whole reactor. */
    public Component describe() {
        ReactorGroup reactor = this.group();
        return describe(reactor.shape().x(), reactor.shape().y(), reactor.shape().z(), reactor.energy().getMaxEnergyStored(), reactor.output());
    }

    public static Component describe(int x, int y, int z, int capacity, int output) {
        int blocks = x * y * z;
        return blocks == 1
            ? Component.translatable("message.starkarmory.reactor_single", capacity / 1000, output)
            : Component.translatable("message.starkarmory.reactor_formed", size(x, y, z), blocks, capacity / 1000, output);
    }

    /** Width, depth, height. */
    public static String size(int x, int y, int z) {
        return x + "x" + z + "x" + y;
    }

    @Override
    public boolean triggerEvent(int id, int data) {
        if (id != PULSE) {
            return super.triggerEvent(id, data);
        }

        if (this.level.isClientSide) {
            this.pulse = this.level.getGameTime();
        }

        return true;
    }

    /** Whether a click with this does something to the reactor; anything else, blocks first of all, keeps its own use. */
    public static boolean accepts(BlockState state, ItemStack held) {
        return held.isEmpty()
            || state.getValue(ArcReactorBlock.TIER).upgradedBy(held) != null
            || held.getItem() instanceof SuitArmorItem item && item.getType() == Type.CHESTPLATE;
    }

    public InteractionResult use(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        ReactorGroup reactor = this.group();
        ArcReactorBlockEntity top = reactor.topOf(this.worldPosition);
        ReactorTier next = this.tier().upgradedBy(held);
        if (next != null) {
            boolean free = player.getAbilities().instabuild;
            if (!free && held.getCount() < next.cost()) {
                player.displayClientMessage(Component.translatable("message.starkarmory.reactor_upgrade_cost", next.cost(), held.getHoverName()), true);
                return InteractionResult.CONSUME;
            }

            int used = reactor.upgrade(this, next, free ? Integer.MAX_VALUE : held.getCount());
            if (!free) {
                held.shrink(used);
            }

            this.level.playSound(null, this.worldPosition, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1.0F, 0.8F);
            player.displayClientMessage(Component.translatable("message.starkarmory.reactor_upgraded", next.level()), true);
        } else if (top.charging.isEmpty() && held.getItem() instanceof SuitArmorItem item && item.getType() == Type.CHESTPLATE) {
            top.charging = held.split(1);
            this.level.playSound(null, this.worldPosition, ModSounds.METAL_CLANK.get(), SoundSource.BLOCKS, 0.6F, 1.2F);
            top.sync();
        } else if (!top.charging.isEmpty() && held.isEmpty()) {
            player.setItemInHand(hand, top.charging);
            top.charging = ItemStack.EMPTY;
            top.sync();
        } else {
            ReactorShapes.Cuboid shape = reactor.shape();
            player.displayClientMessage(
                Component.translatable(
                    "message.starkarmory.reactor_status",
                    this.tier().level(),
                    size(shape.x(), shape.y(), shape.z()),
                    reactor.output(),
                    reactor.energy().getEnergyStored() / 1000,
                    reactor.energy().getMaxEnergyStored() / 1000,
                    Math.round(WirelessGrid.radius(shape.volume()))
                ),
                true
            );
        }

        return InteractionResult.SUCCESS;
    }

    public ItemStack charging() {
        return this.charging;
    }

    @Nullable
    public Vec3i shownSize() {
        return this.shownSize;
    }

    /** From 0 to 4. */
    public int shownCharge() {
        return Math.round(this.status.percent() / 25.0F);
    }

    public Status status() {
        return this.status;
    }

    public BlockPos lead() {
        return this.lead;
    }

    /** Client: game time of the last fusion. */
    public long pulse() {
        return this.pulse;
    }

    @Override
    public AABB getRenderBoundingBox() {
        Vec3i size = this.shownSize == null ? new Vec3i(1, 1, 1) : this.shownSize;
        return new AABB(this.worldPosition, this.worldPosition.offset(size)).inflate(0.6).expandTowards(0.0, 1.0, 0.0);
    }

    @Override
    public void dropContents(Level level, BlockPos pos) {
        Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), this.charging);
        this.charging = ItemStack.EMPTY;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Energy", this.stored());
        if (!this.charging.isEmpty()) {
            tag.put("Charging", this.charging.save(new CompoundTag()));
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.leaveGroup();
        this.stored = Math.max(0, Math.min(tag.getInt("Energy"), this.tier().capacity()));
        this.charging = tag.contains("Charging") ? ItemStack.of(tag.getCompound("Charging")) : ItemStack.EMPTY;
    }

    @Override
    protected void writeClient(CompoundTag tag) {
        if (!this.charging.isEmpty()) {
            tag.put("Charging", this.charging.save(new CompoundTag()));
        }

        if (this.group != null) {
            tag.putLong("Lead", this.group.master().getBlockPos().asLong());
            if (this.group.master() == this) {
                ReactorShapes.Cuboid shape = this.group.shape();
                tag.putIntArray("Size", new int[]{shape.x(), shape.y(), shape.z()});
                tag.putIntArray("Status", new int[]{this.group.energy().getMaxEnergyStored(), this.group.output(), this.group.percent()});
            }
        }
    }

    @Override
    protected void readClient(CompoundTag tag) {
        this.charging = tag.contains("Charging") ? ItemStack.of(tag.getCompound("Charging")) : ItemStack.EMPTY;
        int[] size = tag.getIntArray("Size");
        this.shownSize = size.length == 3 && size[0] * size[1] * size[2] > 1 ? new Vec3i(size[0], size[1], size[2]) : null;
        int[] told = tag.getIntArray("Status");
        this.status = told.length == 3 ? new Status(told[0], told[1], told[2]) : Status.NONE;
        this.lead = tag.contains("Lead") ? BlockPos.of(tag.getLong("Lead")) : this.worldPosition;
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

    /** Any block of the shape gives access to the energy of all of them. */
    private final class Outlet implements IEnergyStorage {
        @Override
        public int receiveEnergy(int amount, boolean simulate) {
            return 0;
        }

        @Override
        public int extractEnergy(int amount, boolean simulate) {
            ReactorGroup reactor = ArcReactorBlockEntity.this.group;
            return reactor == null ? 0 : reactor.energy().extractEnergy(amount, simulate);
        }

        @Override
        public int getEnergyStored() {
            ReactorGroup reactor = ArcReactorBlockEntity.this.group;
            return reactor == null ? ArcReactorBlockEntity.this.stored : reactor.energy().getEnergyStored();
        }

        @Override
        public int getMaxEnergyStored() {
            ReactorGroup reactor = ArcReactorBlockEntity.this.group;
            return reactor == null ? ArcReactorBlockEntity.this.tier().capacity() : reactor.energy().getMaxEnergyStored();
        }

        @Override
        public boolean canExtract() {
            return true;
        }

        @Override
        public boolean canReceive() {
            return false;
        }
    }
}
