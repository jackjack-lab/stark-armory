package com.starksolution.armory;

import com.starksolution.block.entity.SuitRack;
import com.starksolution.energy.SuitEnergy;
import com.starksolution.suit.ModSuits;
import com.starksolution.suit.SuitDefinition;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class ArmoryRecord {
    private final UUID id;
    private final UUID owner;
    private final String suitId;
    private ArmoryState state = ArmoryState.LOOSE;
    private ResourceKey<Level> dimension = Level.OVERWORLD;
    private BlockPos pos = BlockPos.ZERO;
    @Nullable
    private GlobalPos home;
    @Nullable
    private UUID holder;
    private final NonNullList<ItemStack> snapshot = NonNullList.withSize(4, ItemStack.EMPTY);
    private int energy;
    /** While it is worn; see Integrity. Only to notice a change. */
    private int integrity;
    /** The friend it was sent to, until it is home again. */
    @Nullable
    private UUID lentTo;

    public ArmoryRecord(UUID id, UUID owner, String suitId) {
        this.id = id;
        this.owner = owner;
        this.suitId = suitId;
    }

    public UUID id() {
        return this.id;
    }

    public UUID owner() {
        return this.owner;
    }

    public String suitId() {
        return this.suitId;
    }

    @Nullable
    public SuitDefinition suit() {
        return ModSuits.byId(this.suitId);
    }

    public ArmoryState state() {
        return this.state;
    }

    public ResourceKey<Level> dimension() {
        return this.dimension;
    }

    public BlockPos pos() {
        return this.pos;
    }

    @Nullable
    public GlobalPos home() {
        return this.home;
    }

    @Nullable
    public UUID holder() {
        return this.holder;
    }

    @Nullable
    public UUID lentTo() {
        return this.lentTo;
    }

    public void lend(@Nullable UUID friend) {
        this.lentTo = friend;
    }

    public int energy() {
        return this.energy;
    }

    public boolean at(ResourceKey<Level> dim, BlockPos at) {
        return this.dimension.equals(dim) && this.pos.equals(at);
    }

    public boolean heldBy(UUID uuid) {
        return uuid.equals(this.holder);
    }

    public void setHall(ResourceKey<Level> dim, BlockPos casePos, List<ItemStack> pieces) {
        this.move(ArmoryState.HALL, dim, casePos, null);
        this.home = GlobalPos.of(dim, casePos.immutable());
        this.takeSnapshot(pieces);
    }

    public void setWorn(UUID wearer, ResourceKey<Level> dim, BlockPos at) {
        this.move(ArmoryState.WORN, dim, at, wearer);
    }

    public void setInFlight(ResourceKey<Level> dim, BlockPos from) {
        this.move(ArmoryState.IN_FLIGHT, dim, from, null);
    }

    public void setShell(UUID shell, ResourceKey<Level> dim, BlockPos at, List<ItemStack> pieces) {
        this.move(ArmoryState.SHELL, dim, at, shell);
        this.takeSnapshot(pieces);
    }

    public void setStowed(UUID wearer, ResourceKey<Level> dim, BlockPos at, List<ItemStack> pieces) {
        this.move(ArmoryState.STOWED, dim, at, wearer);
        this.takeSnapshot(pieces);
    }

    public void setLoose(ResourceKey<Level> dim, BlockPos at) {
        this.move(ArmoryState.LOOSE, dim, at, null);
    }

    public void setDestroyed(ResourceKey<Level> dim, BlockPos at, List<ItemStack> pieces) {
        this.move(ArmoryState.DESTROYED, dim, at, null);
        this.takeSnapshot(pieces);
    }

    public void setDeposit(List<ItemStack> pieces) {
        this.move(ArmoryState.DEPOSIT, this.dimension, this.pos, null);
        this.takeSnapshot(pieces);
    }

    public void setOrbit(List<ItemStack> pieces) {
        this.move(ArmoryState.ORBIT, this.dimension, this.pos, null);
        this.takeSnapshot(pieces);
    }

    /** The pieces themselves, not a copy: for whoever works on a suit that exists nowhere else. */
    NonNullList<ItemStack> kept() {
        return this.snapshot;
    }

    public void setPlatform(ResourceKey<Level> dim, BlockPos at, List<ItemStack> pieces) {
        this.move(ArmoryState.PLATFORM, dim, at, null);
        this.takeSnapshot(pieces);
    }

    public void setHome(@Nullable GlobalPos home) {
        this.home = home;
    }

    public void forgetHome() {
        this.home = null;
    }

    public boolean track(ResourceKey<Level> dim, BlockPos at) {
        if (this.at(dim, at)) {
            return false;
        }

        this.dimension = dim;
        this.pos = at.immutable();
        return true;
    }

    public boolean updateEnergy(ItemStack chest) {
        return this.updateEnergy(chest.isEmpty() ? 0.0F : SuitEnergy.ratio(chest));
    }

    /** True when a piece of the suit somebody wears was damaged or mended since the last time. */
    public boolean updateIntegrity(int now) {
        boolean changed = now != this.integrity;
        this.integrity = now;
        return changed;
    }

    public boolean updateEnergy(float ratio) {
        int now = Math.round(ratio * 1000.0F);
        if (Math.abs(now - this.energy) < 10) {
            return false;
        }

        this.energy = now;
        return true;
    }

    private void move(ArmoryState newState, ResourceKey<Level> dim, BlockPos at, @Nullable UUID newHolder) {
        this.state = newState;
        this.dimension = dim;
        this.pos = at.immutable();
        this.holder = newHolder;
        if (newState == ArmoryState.HALL || newState == ArmoryState.DEPOSIT || newState == ArmoryState.ORBIT || newState == ArmoryState.DESTROYED) {
            this.lentTo = null;
        }
    }

    public NonNullList<ItemStack> copySnapshot() {
        NonNullList<ItemStack> copy = NonNullList.withSize(4, ItemStack.EMPTY);

        for (int i = 0; i < 4; i++) {
            copy.set(i, this.snapshot.get(i).copy());
        }

        return copy;
    }

    public boolean hasSnapshot() {
        return this.snapshot.stream().noneMatch(ItemStack::isEmpty);
    }

    public void takeSnapshot(List<ItemStack> pieces) {
        for (int i = 0; i < 4; i++) {
            this.snapshot.set(i, i < pieces.size() ? pieces.get(i).copy() : ItemStack.EMPTY);
        }

        this.energy = permille(this.snapshot.get(SuitRack.index(EquipmentSlot.CHEST)));
    }

    /** For the lists, when the battery is not what counts. */
    public void showEnergy(float ratio) {
        this.energy = Math.round(ratio * 1000.0F);
    }

    private static int permille(ItemStack chest) {
        return chest.isEmpty() ? 0 : Math.round(SuitEnergy.ratio(chest) * 1000.0F);
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("Id", this.id);
        tag.putUUID("Owner", this.owner);
        tag.putString("Suit", this.suitId);
        tag.putInt("State", this.state.ordinal());
        tag.putString("Dimension", this.dimension.location().toString());
        tag.putLong("Pos", this.pos.asLong());
        if (this.home != null) {
            tag.putString("HomeDimension", this.home.dimension().location().toString());
            tag.putLong("HomePos", this.home.pos().asLong());
        }

        if (this.holder != null) {
            tag.putUUID("Holder", this.holder);
        }

        if (this.lentTo != null) {
            tag.putUUID("LentTo", this.lentTo);
        }

        ListTag pieces = new ListTag();

        for (ItemStack stack : this.snapshot) {
            pieces.add(stack.save(new CompoundTag()));
        }

        tag.put("Snapshot", pieces);
        tag.putInt("Energy", this.energy);
        return tag;
    }

    @Nullable
    public static ArmoryRecord load(CompoundTag tag) {
        if (tag.hasUUID("Id") && tag.hasUUID("Owner")) {
            ArmoryRecord record = new ArmoryRecord(tag.getUUID("Id"), tag.getUUID("Owner"), ModSuits.current(tag.getString("Suit")));
            record.state = ArmoryState.byId(tag.getInt("State"));
            record.dimension = dimension(tag.getString("Dimension"));
            record.pos = BlockPos.of(tag.getLong("Pos"));
            if (tag.contains("HomePos")) {
                record.home = GlobalPos.of(dimension(tag.getString("HomeDimension")), BlockPos.of(tag.getLong("HomePos")));
            }

            if (tag.hasUUID("Holder")) {
                record.holder = tag.getUUID("Holder");
            }

            if (tag.hasUUID("LentTo")) {
                record.lentTo = tag.getUUID("LentTo");
            }

            ListTag pieces = tag.getList("Snapshot", 10);

            for (int i = 0; i < 4 && i < pieces.size(); i++) {
                record.snapshot.set(i, ItemStack.of(pieces.getCompound(i)));
            }

            record.energy = tag.getInt("Energy");
            return record;
        } else {
            return null;
        }
    }

    private static ResourceKey<Level> dimension(String name) {
        ResourceLocation location = ResourceLocation.tryParse(name);
        return location == null ? Level.OVERWORLD : ResourceKey.create(Registries.DIMENSION, location);
    }
}
