package com.starkarmory.energy;

import com.starkarmory.config.CommonConfig;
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

    private int level;
    private int energy;
    private final int[] upgrades = new int[Upgrade.values().length];
    private Power power = Power.ON;
    private int bootTicks;
    private boolean exhausted;
    /** Told by the server; zero where the config is the one that counts. */
    private int knownCapacity;
    private boolean dirty = true;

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

    public int generation() {
        return this.level == 0
            ? 0
            : (int)Math.round(CommonConfig.CHEST_GENERATION[this.level - 1].get() * (1.0 + this.upgrade(Upgrade.GENERATION) * CommonConfig.CHEST_GENERATION_UPGRADE.get()));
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

    /** Puts in another reactor; upgrades stay with the body. */
    public void install(int level, int energy) {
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
                this.energy = this.energy() - due;
            }

            return Math.max(0, amount);
        }

        int served = (int)(this.energy() / factor);
        if (!simulate) {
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
    public void accept(int level, int energy, int capacity, int upgrades, Power power, boolean exhausted) {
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
        return tag;
    }

    public void load(CompoundTag tag) {
        this.level = Mth.clamp(tag.getInt("Level"), 0, LEVELS);
        this.energy = Math.max(0, tag.getInt("Energy"));
        int[] saved = tag.getIntArray("Upgrades");
        for (int i = 0; i < this.upgrades.length; i++) {
            this.upgrades[i] = i < saved.length ? Mth.clamp(saved[i], 0, UPGRADE_TIERS) : 0;
        }

        this.power = tag.getBoolean("Off") ? Power.OFF : Power.ON;
        this.dirty = true;
    }
}
