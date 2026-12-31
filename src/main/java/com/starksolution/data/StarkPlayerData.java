package com.starksolution.data;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.ListTag;
import java.util.LinkedHashSet;
import java.util.Set;
import com.starksolution.acheron.Feat;
import com.starksolution.assistant.Assistant;
import com.starksolution.flight.FlightControl;
import com.starksolution.gadget.Gadget;
import com.starksolution.flight.BodyLean;
import com.starksolution.flight.SuitMotion;
import com.starksolution.ability.AbilityState;
import com.starksolution.config.CommonConfig;
import com.starksolution.energy.ChestReactor;
import com.starksolution.flight.FlightState;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class StarkPlayerData {
    public static final Capability<StarkPlayerData> CAPABILITY = CapabilityManager.get(new CapabilityToken<StarkPlayerData>() {});
    private boolean flightGranted;
    private boolean flightSpeedOverridden;
    private boolean nightVision;
    private int palladiumExposure;
    private final ChestReactor reactor = new ChestReactor();
    /** Successful uses of each gadget, by its place in the list. */
    private final int[] trials = new int[Gadget.values().length];
    private int glassesTicks;
    private boolean implant;
    /** The default until 0.9. */
    private static final String FIRST_DEFAULT = "VESPER";
    /** Empty as long as the player has not chosen a name. */
    private String assistant = "";
    /** What the player calls a model, by its id. */
    private final Map<String, String> nicknames = new LinkedHashMap<>();
    private int feats;
    private boolean glassesTaught;
    @Nullable
    private UUID lastSuit;
    /** Suits the player took off the list of the glasses. */
    private final Set<UUID> hiddenSuits = new LinkedHashSet<>();
    private final AbilityState abilities = new AbilityState();
    private final MotionTracker motion = new MotionTracker();
    private boolean flightStateSent;
    private FlightState lastFlightState = FlightState.NONE;
    private int landingTicks;
    private final SuitMotion suitMotion = new SuitMotion();
    private BodyLean lean = BodyLean.NONE;
    private final FlightControl flight = new FlightControl();
    private int touchdownTicks;
    private int diveTicks;
    private boolean slamPose;
    private int flightGrace;
    private boolean hadFlightPieces;
    private int energyWarningBand;
    private boolean nightVisionApplied;
    private float pendingEnergyDrain;

    public static Optional<StarkPlayerData> get(Player player) {
        return player.getCapability(CAPABILITY).resolve();
    }

    public boolean flightGranted() {
        return this.flightGranted;
    }

    public void setFlightGranted(boolean v) {
        this.flightGranted = v;
    }

    public boolean flightSpeedOverridden() {
        return this.flightSpeedOverridden;
    }

    public void setFlightSpeedOverridden(boolean v) {
        this.flightSpeedOverridden = v;
    }

    public boolean nightVision() {
        return this.nightVision;
    }

    public void setNightVision(boolean v) {
        this.nightVision = v;
    }

    public boolean nightVisionApplied() {
        return this.nightVisionApplied;
    }

    public void setNightVisionApplied(boolean v) {
        this.nightVisionApplied = v;
    }

    public int palladiumExposure() {
        return this.palladiumExposure;
    }

    public void setPalladiumExposure(int v) {
        this.palladiumExposure = Math.max(0, v);
    }

    public boolean newElementReactor() {
        return this.reactor.level() >= ChestReactor.CLEAN_LEVEL;
    }

    public ChestReactor reactor() {
        return this.reactor;
    }

    public int[] trials() {
        return this.trials;
    }

    public int glassesTicks() {
        return this.glassesTicks;
    }

    public void setGlassesTicks(int v) {
        this.glassesTicks = v;
    }

    public Map<String, String> nicknames() {
        return this.nicknames;
    }

    /** The name the player gave to the assistant. */
    public String assistant() {
        return this.assistant.isEmpty() ? Assistant.defaultName() : this.assistant;
    }

    public void setAssistant(String name) {
        this.assistant = name.equals(Assistant.defaultName()) ? "" : name;
    }

    /** What this player has won against the Consortium: see Feat. */
    public int feats() {
        return this.feats;
    }

    public void setFeats(int feats) {
        this.feats = feats;
    }

    public boolean implant() {
        return this.implant;
    }

    public void setImplant(boolean v) {
        this.implant = v;
    }

    @Nullable
    public UUID lastSuit() {
        return this.lastSuit;
    }

    public void setLastSuit(@Nullable UUID v) {
        this.lastSuit = v;
    }

    /** The assistant has explained the glasses to this player. */
    public boolean glassesTaught() {
        return this.glassesTaught;
    }

    public void setGlassesTaught(boolean v) {
        this.glassesTaught = v;
    }

    public Set<UUID> hiddenSuits() {
        return this.hiddenSuits;
    }

    public AbilityState abilities() {
        return this.abilities;
    }

    public MotionTracker motion() {
        return this.motion;
    }

    public boolean flightStateSent() {
        return this.flightStateSent;
    }

    public FlightState lastFlightState() {
        return this.lastFlightState;
    }

    public void setLastFlightState(FlightState s) {
        this.lastFlightState = s;
        this.flightStateSent = true;
    }

    /** Whoever is new to this player does not know how he is flying. */
    public void forgetFlightStateSent() {
        this.flightStateSent = false;
    }

    public int flightGrace() {
        return this.flightGrace;
    }

    public void setFlightGrace(int ticks) {
        this.flightGrace = ticks;
    }

    public boolean hadFlightPieces() {
        return this.hadFlightPieces;
    }

    public void setHadFlightPieces(boolean v) {
        this.hadFlightPieces = v;
    }

    public SuitMotion suitMotion() {
        return this.suitMotion;
    }

    public FlightControl flight() {
        return this.flight;
    }

    public BodyLean lean() {
        return this.lean;
    }

    public void setLean(BodyLean v) {
        this.lean = v;
    }

    public int touchdownTicks() {
        return this.touchdownTicks;
    }

    public void setTouchdownTicks(int ticks) {
        this.touchdownTicks = ticks;
    }

    /** Above zero while an impact would be a slam. */
    public int diveTicks() {
        return this.diveTicks;
    }

    public boolean slamPose() {
        return this.slamPose;
    }

    public void setDive(int ticks, boolean pose) {
        this.diveTicks = Math.max(0, ticks);
        this.slamPose = pose && this.diveTicks > 0;
    }

    public int landingTicks() {
        return this.landingTicks;
    }

    public void setLandingTicks(int v) {
        this.landingTicks = v;
    }

    public int energyWarningBand() {
        return this.energyWarningBand;
    }

    public void setEnergyWarningBand(int v) {
        this.energyWarningBand = v;
    }

    public int addEnergyDrain(float amount, boolean settle) {
        this.pendingEnergyDrain += amount;
        if (!settle) {
            return 0;
        }

        int whole = (int)this.pendingEnergyDrain;
        this.pendingEnergyDrain -= whole;
        return whole;
    }

    public void copyFrom(StarkPlayerData other, boolean death) {
        this.nightVision = other.nightVision;
        this.reactor.copyFrom(other.reactor);
        System.arraycopy(other.trials, 0, this.trials, 0, this.trials.length);
        this.palladiumExposure = other.palladiumExposure;
        this.abilities.copyFrom(other.abilities);
        this.implant = other.implant && (!death || CommonConfig.IMPLANT_KEPT_ON_DEATH.get());
        this.lastSuit = other.lastSuit;
        this.hiddenSuits.clear();
        this.hiddenSuits.addAll(other.hiddenSuits);
        this.assistant = other.assistant;
        this.nicknames.clear();
        this.nicknames.putAll(other.nicknames);
        this.feats = other.feats;
        this.glassesTaught = other.glassesTaught;
        this.flightGranted = !death && other.flightGranted;
        this.flightSpeedOverridden = !death && other.flightSpeedOverridden;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("FlightGranted", this.flightGranted);
        tag.putBoolean("FlightSpeedOverridden", this.flightSpeedOverridden);
        tag.putBoolean("NightVision", this.nightVision);
        tag.putInt("PalladiumExposure", this.palladiumExposure);
        tag.put("ChestReactor", this.reactor.save());
        tag.putIntArray("GadgetTrials", this.trials.clone());
        tag.put("Cooldowns", this.abilities.save());
        tag.putBoolean("Implant", this.implant);
        tag.putString("AssistantName", this.assistant);
        CompoundTag names = new CompoundTag();
        this.nicknames.forEach(names::putString);
        tag.put("Nicknames", names);
        tag.putInt("Feats", this.feats);
        tag.putBoolean("GlassesTaught", this.glassesTaught);
        ListTag hidden = new ListTag();
        this.hiddenSuits.forEach(id -> hidden.add(NbtUtils.createUUID(id)));
        tag.put("HiddenSuits", hidden);
        if (this.lastSuit != null) {
            tag.putUUID("LastSuit", this.lastSuit);
        }

        return tag;
    }

    public void load(CompoundTag tag) {
        this.flightGranted = tag.getBoolean("FlightGranted");
        this.flightSpeedOverridden = tag.getBoolean("FlightSpeedOverridden");
        this.nightVision = tag.getBoolean("NightVision");
        this.palladiumExposure = tag.getInt("PalladiumExposure");
        int[] known = tag.getIntArray("GadgetTrials");
        System.arraycopy(known, 0, this.trials, 0, Math.min(known.length, this.trials.length));
        if (tag.contains("ChestReactor")) {
            this.reactor.load(tag.getCompound("ChestReactor"));
        } else if (tag.getBoolean("NewElementReactor")) {
            // Worlds from before the levels: that reactor is now the third one.
            this.reactor.install(ChestReactor.CLEAN_LEVEL, Integer.MAX_VALUE);
        }

        this.abilities.load(tag.getCompound("Cooldowns"));
        this.implant = tag.getBoolean("Implant");
        this.assistant = tag.getString("AssistantName");
        if (!tag.contains("AssistantName")) {
            // Up to 1.1 the default was saved like a choice.
            String old = tag.getString("Assistant");
            boolean chosen = !old.equals(Assistant.languageName()) && (tag.getBoolean("AssistantChosen") || !old.equals(FIRST_DEFAULT));
            this.assistant = chosen ? old : "";
        }

        this.nicknames.clear();
        CompoundTag names = tag.getCompound("Nicknames");
        names.getAllKeys().forEach(suit -> this.nicknames.put(suit, names.getString(suit)));
        this.feats = Feat.load(tag);
        this.glassesTaught = tag.getBoolean("GlassesTaught");
        this.hiddenSuits.clear();
        tag.getList("HiddenSuits", 11).forEach(id -> this.hiddenSuits.add(NbtUtils.loadUUID(id)));
        this.lastSuit = tag.hasUUID("LastSuit") ? tag.getUUID("LastSuit") : null;
    }

    public static final class Provider implements ICapabilitySerializable<CompoundTag> {
        private final StarkPlayerData data = new StarkPlayerData();
        private LazyOptional<StarkPlayerData> optional = LazyOptional.of(() -> this.data);

        @NotNull
        @Override
        public <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
            return StarkPlayerData.CAPABILITY.orEmpty(cap, this.optional);
        }

        public CompoundTag serializeNBT() {
            return this.data.save();
        }

        public void deserializeNBT(CompoundTag tag) {
            this.data.load(tag);
        }

        /**
         * Changing world (and dying, for the copy) Forge puts the player out and then back to life, the same one: who asked before has to ask again,
         * but who asks after must find the data. Without a new one the reactor, the implants and the flight stayed dead until the next login.
         */
        public void invalidate() {
            LazyOptional<StarkPlayerData> before = this.optional;
            this.optional = LazyOptional.of(() -> this.data);
            before.invalidate();
        }
    }
}
