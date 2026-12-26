package com.starksolution.armory;

import com.starksolution.entity.ShellMode;
import com.starksolution.entity.SuitShellEntity;
import com.starksolution.protocol.Deploy;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/** The carousels and halls a suit can go back to. */
public final class HomePlaces {
    private HomePlaces() {
    }

    /**
     * @param at one of its cases, which stands for all
     * @param free how many more suits it can take
     * @param own whether the suit comes from here
     */
    public record Place(SuitPlace place, GlobalPos at, int free, boolean own) {
        public void write(FriendlyByteBuf buf) {
            this.place.write(buf);
            buf.writeGlobalPos(this.at);
            buf.writeVarInt(this.free);
            buf.writeBoolean(this.own);
        }

        public static Place read(FriendlyByteBuf buf) {
            return new Place(SuitPlace.read(buf), buf.readGlobalPos(), buf.readVarInt(), buf.readBoolean());
        }
    }

    /** Those with cases of the right size, full ones too; first the one the suit comes from, if it is only one suit. */
    public static List<Place> of(ServerPlayer player, List<ArmoryRecord> suits) {
        ArmorySavedData data = ArmorySavedData.get(player.server);
        Map<GlobalPos, SuitPlace> cases = SuitPlace.cases(data, player.getUUID());
        Map<SuitPlace, List<GlobalPos>> places = new TreeMap<>(SuitPlace.ORDER);
        suits.stream().map(HomePlaces::big).distinct().flatMap(big -> data.hallsOf(player.getUUID(), big).stream()).filter(cases::containsKey)
            .forEach(at -> places.computeIfAbsent(cases.get(at), k -> new ArrayList<>()).add(at));
        GlobalPos home = suits.size() == 1 ? suits.get(0).home() : null;
        return places.entrySet().stream().map(each -> {
            int free = (int)each.getValue().stream().filter(at -> free(player, data, at)).count();
            return new Place(each.getKey(), each.getValue().get(0), free, each.getValue().contains(home));
        }).sorted(Comparator.comparing(place -> !place.own())).toList();
    }

    /**
     * A free case for this suit in the place the given one belongs to: the one it stands in, its own, one nobody will come back to, any.
     * Null if there is none.
     */
    @Nullable
    public static GlobalPos seat(ServerPlayer player, ArmoryRecord suit, GlobalPos in) {
        ArmorySavedData data = ArmorySavedData.get(player.server);
        Map<GlobalPos, SuitPlace> cases = SuitPlace.cases(data, player.getUUID());
        SuitPlace place = cases.get(in);
        if (place == null) {
            return null;
        }

        List<GlobalPos> all = data.hallsOf(player.getUUID(), big(suit)).stream().filter(at -> place.equals(cases.get(at))).toList();
        GlobalPos here = GlobalPos.of(suit.dimension(), suit.pos());
        if (suit.state() == ArmoryState.HALL && all.contains(here)) {
            return here;
        }

        List<GlobalPos> free = all.stream().filter(at -> free(player, data, at)).toList();
        return free.contains(suit.home())
            ? suit.home()
            : free.stream().filter(at -> comingTo(data, player, at).findAny().isEmpty()).findFirst().orElse(free.isEmpty() ? null : free.get(0));
    }

    private static boolean big(ArmoryRecord suit) {
        return suit.suit() != null && suit.suit().mech();
    }

    /** Those that are out and belong in this case. */
    private static Stream<ArmoryRecord> comingTo(ArmorySavedData data, ServerPlayer player, GlobalPos at) {
        return data.owned(player.getUUID()).stream().filter(suit -> suit.state() != ArmoryState.HALL && at.equals(suit.home()));
    }

    /** Empty, and no suit is on its way to it. */
    private static boolean free(ServerPlayer player, ArmorySavedData data, GlobalPos at) {
        return data.hallFree(at) && comingTo(data, player, at).noneMatch(suit -> {
            SuitShellEntity shell = Deploy.find(player, suit);
            return suit.state() == ArmoryState.IN_FLIGHT || shell != null && shell.mode() == ShellMode.RETURNING;
        });
    }
}
