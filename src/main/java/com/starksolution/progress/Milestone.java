package com.starksolution.progress;

import com.starksolution.acheron.Feat;
import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.armory.ArmoryState;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.energy.ChestReactor;
import com.starksolution.flight.FlightState;
import com.starksolution.gadget.Glasses;
import com.starksolution.protocol.RemotePilot;
import com.starksolution.recall.RecallImplant;
import com.starksolution.research.Research;
import com.starksolution.suit.ModSuits;
import com.starksolution.suit.NanoReactors;
import com.starksolution.suit.SuitAccess;
import com.starksolution.suit.SuitCapabilities;
import com.starksolution.suit.SuitDefinition;
import java.util.Locale;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/** What the advancements of the mod wait for, besides having an item. */
public enum Milestone {
    SUIT(player -> SuitCapabilities.fullSuit(player) != null),
    FLIGHT(player -> flight(player).thrusting()),
    BOOST(player -> flight(player) == FlightState.BOOST),
    LANDING,
    GLASSES(Glasses::on),
    HALL(player -> owns(player, record -> record.state() == ArmoryState.HALL)),
    PLATFORM,
    CALL,
    CAROUSEL(player -> ArmorySavedData.get(player.server).cases().stream().anyMatch(at -> at.machine() != null && player.getUUID().equals(at.owner()))),
    IMPLANT(RecallImplant::has),
    NANO(NanoReactors::worn),
    CORE(player -> ArmorySavedData.get(player.server).coreLinked(player.getUUID(), player.server)),
    HOUSE_PARTY,
    CLEAN_SLATE,
    EVERY_SUIT(player -> Research.unlocked(player).containsAll(ModSuits.all().stream().map(SuitDefinition::location).toList())),
    CHEST_REACTOR(player -> reactor(player) > 0),
    CLEAN_REACTOR(player -> reactor(player) >= ChestReactor.CLEAN_LEVEL),
    SCAN,
    ORBIT(player -> owns(player, record -> record.state() == ArmoryState.ORBIT)),
    MECH(player -> SuitAccess.drivenMech(player) != null),
    REMOTE(RemotePilot::isPiloting),
    LENT(player -> owns(player, record -> record.lentTo() != null)),
    OUTPOST(player -> Feat.has(player, Feat.OUTPOST)),
    SMELTER(player -> Feat.has(player, Feat.SMELTER)),
    FLOCK(player -> Feat.has(player, Feat.FLOCK)),
    AUDITOR(player -> Feat.has(player, Feat.AUDITOR)),
    SOUND_BARRIER;

    /** Something that lasts and can be looked at; null for what is over as soon as it happens. */
    @Nullable
    final Predicate<ServerPlayer> state;

    Milestone() {
        this(null);
    }

    Milestone(@Nullable Predicate<ServerPlayer> state) {
        this.state = state;
    }

    private static FlightState flight(ServerPlayer player) {
        return StarkPlayerData.get(player).map(StarkPlayerData::lastFlightState).orElse(FlightState.NONE);
    }

    private static int reactor(ServerPlayer player) {
        return StarkPlayerData.get(player).map(data -> data.reactor().level()).orElse(0);
    }

    private static boolean owns(ServerPlayer player, Predicate<ArmoryRecord> which) {
        return ArmorySavedData.get(player.server).owned(player.getUUID()).stream().anyMatch(which);
    }

    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    /** It just happened. */
    public void reached(ServerPlayer player) {
        MilestoneTrigger.INSTANCE.reached(player, this);
    }
}
