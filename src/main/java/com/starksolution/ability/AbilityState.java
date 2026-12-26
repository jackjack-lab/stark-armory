package com.starksolution.ability;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public final class AbilityState {
    private final Map<ResourceLocation, Long> cooldowns = new HashMap<>();
    @Nullable
    private Ability charging;
    private long chargeStart;
    private ActionPose chargePose = ActionPose.NONE;
    /** Since when each hand has been gathering its charge: right, left. */
    private final long[] handStart = new long[2];
    @Nullable
    private Ability channel;
    private int channelTick;
    private int channelLength;
    private float channelPower;
    private final Map<ResourceLocation, Integer> toggleTicks = new HashMap<>();
    private final Map<ResourceLocation, Long> fullAt = new HashMap<>();
    private int flareTicks;
    private float pendingUpkeep;

    public boolean onCooldown(Ability ability, long now) {
        return this.cooldownLeft(ability, now) > 0;
    }

    public int cooldownLeft(Ability ability, long now) {
        long until = this.cooldowns.getOrDefault(ability.id(), 0L);
        return (int)Math.max(0L, until - now);
    }

    public void setCooldown(Ability ability, long until) {
        this.cooldowns.put(ability.id(), until);
    }

    @Nullable
    public Ability charging() {
        return this.charging;
    }

    /** The hands are up, pointing at something. The client keeps this for its own player only. */
    public boolean aiming() {
        return this.charging != null && this.charging.aimed();
    }

    /** The pose the others were told about. */
    public ActionPose chargePose() {
        return this.chargePose;
    }

    public void setChargePose(ActionPose pose) {
        this.chargePose = pose;
    }

    public long chargeStart() {
        return this.chargeStart;
    }

    public void startCharging(Ability ability, long now) {
        this.charging = ability;
        this.chargeStart = now;
        this.handStart[0] = now;
        this.handStart[1] = now;
    }

    public long handStart(boolean left) {
        return this.handStart[left ? 1 : 0];
    }

    /** This hand has fired: it starts again, the other keeps what it has. */
    public void restartHand(boolean left, long now) {
        this.handStart[left ? 1 : 0] = now;
    }

    public void stopCharging() {
        this.charging = null;
    }

    @Nullable
    public Ability channel() {
        return this.channel;
    }

    public int channelTick() {
        return this.channelTick;
    }

    public float channelPower() {
        return this.channelPower;
    }

    public void startChannel(Ability ability, int length, float power) {
        this.channel = ability;
        this.channelTick = 0;
        this.channelLength = Math.max(1, length);
        this.channelPower = power;
    }

    public void advanceChannel() {
        if (this.channel != null && ++this.channelTick >= this.channelLength) {
            this.channel = null;
        }
    }

    public void stopChannel() {
        this.channel = null;
    }

    /** Ticks a timed toggle has been running, this one included. */
    public int tickToggle(Ability ability) {
        return this.toggleTicks.merge(ability.id(), 1, Integer::sum);
    }

    public void resetToggle(Ability ability) {
        this.toggleTicks.remove(ability.id());
    }

    /** When all stored charges of an ability are back. */
    public long fullAt(Ability ability) {
        return this.fullAt.getOrDefault(ability.id(), 0L);
    }

    public void setFullAt(Ability ability, long time) {
        this.fullAt.put(ability.id(), time);
    }

    public int flareTicks() {
        return this.flareTicks;
    }

    public void setFlareTicks(int ticks) {
        this.flareTicks = Math.max(0, ticks);
    }

    public int addUpkeep(float amount, boolean settle) {
        this.pendingUpkeep += amount;
        if (!settle) {
            return 0;
        }

        int whole = (int)this.pendingUpkeep;
        this.pendingUpkeep -= whole;
        return whole;
    }

    public void copyFrom(AbilityState other) {
        this.cooldowns.clear();
        this.cooldowns.putAll(other.cooldowns);
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        this.cooldowns.forEach((id, until) -> tag.putLong(id.toString(), until));
        return tag;
    }

    public void load(CompoundTag tag) {
        this.cooldowns.clear();

        for (String key : tag.getAllKeys()) {
            ResourceLocation id = ResourceLocation.tryParse(key);
            if (id != null) {
                this.cooldowns.put(id, tag.getLong(key));
            }
        }
    }
}
