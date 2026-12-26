package com.starksolution.energy;

import com.starksolution.block.entity.SuitRack;
import com.starksolution.recall.SuitAssembly;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.suit.ModSuits;
import com.starksolution.suit.NanoReactors;
import com.starksolution.suit.SuitDefinition;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.ListTag;
import net.minecraft.core.NonNullList;
import java.util.UUID;
import java.util.List;
import java.util.Collections;
import java.util.Arrays;
import com.starksolution.config.CommonConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;

/**
 * The reactor in a player's chest: it feeds the worn suit and whatever else asks for energy.
 * The server owns it; clients hold the copy of the last {@code ChestReactorPacket}.
 */
public final class ChestReactor {
    public static final int LEVELS = 4;
    public static final int UPGRADE_TIERS = 3;
    /** From this level on there is no palladium inside, and enough power for nanites. */
    public static final int CLEAN_LEVEL = 3;

    public enum Upgrade {
        CAPACITY,
        GENERATION,
        EFFICIENCY
    }

    /** Whether the worn suit runs. */
    public enum Power {
        ON,
        OFF,
        BOOTING
    }

    /** Ticks without spending before the reactor counts as resting, ticks a heavy shot weighs on it, ticks its spending is averaged over. */
    private static final int IDLE_TICKS = 40;
    private static final int STRAIN_TICKS = 240;
    private static final double AVERAGE_TICKS = 50.0;
    private int level;
    private int spent;
    private double average;
    private double made;
    private int idle = IDLE_TICKS;
    private int strain;
    private int energy;
    private final int[] upgrades = new int[Upgrade.values().length];
    private Power power = Power.ON;
    private int bootTicks;
    private boolean exhausted;
    /** Told by the server; zero where the config is the one that counts. */
    private int knownCapacity;
    private boolean dirty = true;
    /** The nanotech suit this reactor is made of. */
    @Nullable
    private SuitDefinition nano;
    @Nullable
    private UUID nanoId;
    private final NonNullList<ItemStack> pieces = NonNullList.withSize(4, ItemStack.EMPTY);
    /** The suit as last seen outside: a piece that got lost is rebuilt from here. */
    private final NonNullList<ItemStack> seen = NonNullList.withSize(4, ItemStack.EMPTY);
    /** On the client copy, which has no pieces. */
    private boolean knownOut;

    public int level() {
        return this.level;
    }

    public boolean installed() {
        return this.level > 0;
    }

    public int energy() {
        return Math.min(this.energy, this.capacity());
    }

    public int capacity() {
        if (this.knownCapacity > 0) {
            return this.knownCapacity;
        }

        return this.level == 0 ? 0 : capacity(this.level, this.upgrade(Upgrade.CAPACITY));
    }

    public static int capacity(int level, int upgrade) {
        long base = CommonConfig.CHEST_CAPACITY[level - 1].get();
        return (int)Math.min(Integer.MAX_VALUE, Math.round(base * (1.0 + upgrade * CommonConfig.CHEST_CAPACITY_UPGRADE.get())));
    }

    /** FE per tick made at rest. The last level makes more the more it holds: from empty to full it always takes about three minutes. */
    public int generation() {
        if (this.level == 0) {
            return 0;
        }

        double made = CommonConfig.CHEST_GENERATION[this.level - 1].get() * (1.0 + this.upgrade(Upgrade.GENERATION) * CommonConfig.CHEST_GENERATION_UPGRADE.get());
        return (int)Math.round(this.selfCharging() ? made * this.capacity() / CommonConfig.CHEST_CAPACITY[this.level - 1].get() : made);
    }

    /** What is really paid for one unit of energy used. */
    public double costFactor() {
        return Math.max(0.1, 1.0 - this.upgrade(Upgrade.EFFICIENCY) * CommonConfig.CHEST_EFFICIENCY_UPGRADE.get());
    }

    public float ratio() {
        int capacity = this.capacity();
        return capacity == 0 ? 0.0F : (float)this.energy() / capacity;
    }

    public int upgrade(Upgrade kind) {
        return this.upgrades[kind.ordinal()];
    }

    public void setUpgrade(Upgrade kind, int tier) {
        this.upgrades[kind.ordinal()] = Mth.clamp(tier, 0, UPGRADE_TIERS);
        this.dirty = true;
    }

    @Nullable
    public SuitDefinition nano() {
        return this.nano;
    }

    @Nullable
    public UUID nanoId() {
        return this.nanoId;
    }

    /** The suit is formed or on its own somewhere: the reactor has nothing inside and cannot be taken out. */
    public boolean out() {
        return this.nano != null && (this.knownCapacity > 0 ? this.knownOut : this.pieces.stream().anyMatch(ItemStack::isEmpty));
    }

    public NonNullList<ItemStack> pieces() {
        return this.pieces;
    }

    public void installNano(SuitDefinition suit, int level, int energy, int[] upgrades, UUID id, List<ItemStack> suitPieces) {
        this.clear();
        for (int i = 0; i < this.upgrades.length; i++) {
            this.upgrades[i] = Mth.clamp(upgrades[i], 0, UPGRADE_TIERS);
        }
        this.install(level, energy);
        this.nano = suit;
        this.nanoId = id;
        this.put(suitPieces);
    }

    /** No reactor at all, upgrades included. */
    public void clear() {
        this.install(0, 0);
        Arrays.fill(this.upgrades, 0);
    }

    /** The very stacks that will be on the body. */
    public NonNullList<ItemStack> takeOut() {
        NonNullList<ItemStack> taken = NonNullList.withSize(4, ItemStack.EMPTY);
        for (int i = 0; i < 4; i++) {
            taken.set(i, this.pieces.get(i));
        }
        this.remember(taken);
        Collections.fill(this.pieces, ItemStack.EMPTY);
        this.dirty = true;
        return taken;
    }

    public void put(List<ItemStack> back) {
        for (ItemStack stack : back) {
            if (stack.getItem() instanceof SuitArmorItem item && item.definition() == this.nano) {
                SuitAssembly.markComplete(stack);
                SuitArmorItem.setFaceplateOpen(stack, false);
                this.pieces.set(SuitRack.index(item.getEquipmentSlot()), stack);
            }
        }
        this.dirty = true;
    }

    public void remember(List<ItemStack> outside) {
        for (int i = 0; i < 4; i++) {
            this.seen.set(i, outside.get(i).copy());
        }
    }

    public void settle() {
        List<ItemStack> rebuilt = this.seen.stream().noneMatch(ItemStack::isEmpty) ? this.seen : NanoReactors.broken(this.nano, this.nanoId);
        for (int i = 0; i < 4; i++) {
            if (this.pieces.get(i).isEmpty()) {
                this.put(List.of(rebuilt.get(i).copy()));
            }
        }
    }

    public int[] allUpgrades() {
        return this.upgrades.clone();
    }

    /** Puts in another reactor; upgrades stay with the body. */
    public void install(int level, int energy) {
        this.nano = null;
        this.nanoId = null;
        Collections.fill(this.pieces, ItemStack.EMPTY);
        Collections.fill(this.seen, ItemStack.EMPTY);
        this.level = Mth.clamp(level, 0, LEVELS);
        this.exhausted = false;
        this.setEnergy(energy);
        this.dirty = true;
    }

    public void setEnergy(int value) {
        this.energy = Mth.clamp(value, 0, this.capacity());
    }

    /** Takes what is asked, or as much of it as there is; returns the share that was served. */
    public int extract(int amount, boolean simulate) {
        double factor = this.costFactor();
        int due = (int)Math.round(Math.max(0, amount) * factor);
        if (due <= this.energy()) {
            if (!simulate) {
                this.spent += due;
                this.energy = this.energy() - due;
            }

            return Math.max(0, amount);
        }

        int served = (int)(this.energy() / factor);
        if (!simulate) {
            this.spent += this.energy();
            this.energy = 0;
        }

        return served;
    }

    /** Moves energy out one to one, for charging something else. */
    public int drain(int amount) {
        int taken = Mth.clamp(amount, 0, this.energy());
        this.energy = this.energy() - taken;
        return taken;
    }

    public int receive(int amount, boolean simulate) {
        int added = Mth.clamp(amount, 0, this.capacity() - this.energy());
        if (!simulate) {
            this.energy = this.energy() + added;
        }

        return added;
    }

    /** One tick of its own generation. boosting: the wearer is in a boost. */
    public void regenerate(boolean boosting) {
        if (this.level == 0) {
            return;
        }

        int spent = this.spent;
        this.spent = 0;
        this.average += (spent - this.average) / AVERAGE_TICKS;
        this.idle = spent > 0 ? 0 : Math.min(this.idle + 1, IDLE_TICKS);
        this.strain = spent >= CommonConfig.SELF_CHARGE_HEAVY.get() ? STRAIN_TICKS : Math.max(boosting ? 1 : 0, this.strain - 1);
        if (!this.selfCharging()) {
            int limit = (int)Math.round(this.capacity() * CommonConfig.SELF_CHARGE_LIMIT.get());
            this.receive(Math.min(this.generation(), Math.max(0, limit - this.energy())), false);
            return;
        }

        double made = this.generation();
        if (this.idle < IDLE_TICKS || this.strain > 0) {
            made *= CommonConfig.SELF_CHARGE_BUSY.get();
        }

        if (this.strain > 0) {
            // A boost and the heavy weapons always cost more than what is made meanwhile, whatever the upgrades.
            made = Math.min(made, this.average * 0.5);
        }

        this.made += made;
        int whole = (int)this.made;
        this.made -= whole;
        this.receive(whole, false);
    }

    /** The last level needs no reactor block: it fills up by itself. */
    public boolean selfCharging() {
        return this.level == LEVELS;
    }

    /** A better core in the same reactor, nanotech suit included. */
    public void raise(int level) {
        this.level = Mth.clamp(level, this.level, LEVELS);
        this.dirty = true;
    }

    public Power power() {
        return this.power;
    }

    public void setPower(Power power, int bootTicks) {
        this.dirty |= this.power != power;
        this.power = power;
        this.bootTicks = bootTicks;
    }

    /** True when the start-up sequence is over. */
    public boolean advanceBoot() {
        return --this.bootTicks <= 0;
    }

    public boolean exhausted() {
        return this.exhausted;
    }

    public void setExhausted(boolean v) {
        this.dirty |= this.exhausted != v;
        this.exhausted = v;
    }

    /** True once after something everybody nearby has to know. */
    public boolean takeDirty() {
        boolean was = this.dirty;
        this.dirty = false;
        return was;
    }

    public void markDirty() {
        this.dirty = true;
    }

    public void copyFrom(ChestReactor other) {
        this.load(other.save());
    }

    /** The client copy. */
    public void accept(int level, int energy, int capacity, int upgrades, Power power, boolean exhausted, String nano, boolean out) {
        this.nano = ModSuits.byId(nano);
        this.knownOut = out;
        this.level = level;
        this.knownCapacity = capacity;
        this.energy = energy;
        for (int i = 0; i < this.upgrades.length; i++) {
            this.upgrades[i] = upgrades >> i * 4 & 15;
        }

        this.power = power;
        this.exhausted = exhausted;
    }

    public int packedUpgrades() {
        int packed = 0;
        for (int i = 0; i < this.upgrades.length; i++) {
            packed |= this.upgrades[i] << i * 4;
        }

        return packed;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Level", this.level);
        tag.putInt("Energy", this.energy);
        tag.putIntArray("Upgrades", this.upgrades);
        tag.putBoolean("Off", this.power != Power.ON);
        if (this.nano != null) {
            tag.putString("Nano", this.nano.id());
            tag.putUUID("NanoId", this.nanoId);
            tag.put("Pieces", list(this.pieces));
            tag.put("Seen", list(this.seen));
        }
        return tag;
    }

    private static ListTag list(List<ItemStack> stacks) {
        ListTag list = new ListTag();
        stacks.forEach(stack -> list.add(stack.save(new CompoundTag())));
        return list;
    }

    private static void read(ListTag list, NonNullList<ItemStack> into) {
        for (int i = 0; i < into.size(); i++) {
            into.set(i, i < list.size() ? ItemStack.of(list.getCompound(i)) : ItemStack.EMPTY);
        }
    }

    public void load(CompoundTag tag) {
        this.level = Mth.clamp(tag.getInt("Level"), 0, LEVELS);
        this.energy = Math.max(0, tag.getInt("Energy"));
        int[] saved = tag.getIntArray("Upgrades");
        for (int i = 0; i < this.upgrades.length; i++) {
            this.upgrades[i] = i < saved.length ? Mth.clamp(saved[i], 0, UPGRADE_TIERS) : 0;
        }

        this.power = tag.getBoolean("Off") ? Power.OFF : Power.ON;
        this.nano = tag.hasUUID("NanoId") ? ModSuits.byId(tag.getString("Nano")) : null;
        this.nanoId = this.nano == null ? null : tag.getUUID("NanoId");
        read(tag.getList("Pieces", 10), this.pieces);
        read(tag.getList("Seen", 10), this.seen);
        this.dirty = true;
    }
}
