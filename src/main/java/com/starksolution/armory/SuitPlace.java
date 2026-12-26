package com.starksolution.armory;

import com.starksolution.armory.ArmorySavedData.Case;
import com.starksolution.data.StarkPlayerData;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Where a suit is, as the glasses sort them: every carousel on its own, cases that stand close together as one hall.
 *
 * @param number counts the places of the same kind from the oldest; 0 where there is only one
 * @param given the name a player gave to it, or empty
 */
public record SuitPlace(Kind kind, int number, String given) {
    /** Blocks between two cases of the same hall. */
    private static final int CLOSE = 8;
    public static final SuitPlace NOWHERE = new SuitPlace(Kind.ELSEWHERE, 0);
    public static final Comparator<SuitPlace> ORDER = Comparator.comparing(SuitPlace::kind).thenComparingInt(SuitPlace::number);

    public SuitPlace(Kind kind, int number) {
        this(kind, number, "");
    }

    public enum Kind {
        CAROUSEL, HALL, PLATFORM, ELSEWHERE, DEPOSIT
    }

    public Component name() {
        return !this.given.isEmpty() ? Component.literal(this.given) : Component.translatable("armory.starkarmory.place." + this.kind.name().toLowerCase(Locale.ROOT), this.number);
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeEnum(this.kind);
        buf.writeVarInt(this.number);
        buf.writeUtf(this.given);
    }

    public static SuitPlace read(FriendlyByteBuf buf) {
        return new SuitPlace(buf.readEnum(Kind.class), buf.readVarInt(), buf.readUtf());
    }

    /** All the suits of a player. */
    public static Map<UUID, SuitPlace> of(ArmorySavedData data, UUID owner) {
        List<ArmoryRecord> suits = data.owned(owner);
        Map<GlobalPos, SuitPlace> cases = cases(data, owner, suits);
        Map<UUID, SuitPlace> places = new HashMap<>();
        for (ArmoryRecord suit : suits) {
            places.put(suit.id(), switch (suit.state()) {
                case HALL -> cases.getOrDefault(at(suit), NOWHERE);
                case PLATFORM -> new SuitPlace(Kind.PLATFORM, 0);
                case DEPOSIT -> new SuitPlace(Kind.DEPOSIT, 0);
                default -> NOWHERE;
            });
        }

        return places;
    }

    private static GlobalPos at(ArmoryRecord suit) {
        return GlobalPos.of(suit.dimension(), suit.pos());
    }

    static Map<GlobalPos, SuitPlace> cases(ArmorySavedData data, UUID owner) {
        return cases(data, owner, data.owned(owner));
    }

    /** Those of the player, also empty so that the numbers stay, and those of others that hold one of their suits. */
    private static Map<GlobalPos, SuitPlace> cases(ArmorySavedData data, UUID owner, List<ArmoryRecord> suits) {
        Set<GlobalPos> used = new HashSet<>();
        suits.stream().filter(suit -> suit.state() == ArmoryState.HALL).forEach(suit -> used.add(at(suit)));
        Map<GlobalPos, List<Case>> carousels = new LinkedHashMap<>();
        List<List<Case>> halls = new ArrayList<>();
        data.cases().stream().filter(each -> owner.equals(each.owner()) || used.contains(each.at())).sorted(Comparator.comparingLong(Case::since)).forEach(each -> {
            if (each.machine() != null) {
                carousels.computeIfAbsent(GlobalPos.of(each.at().dimension(), each.machine()), k -> new ArrayList<>()).add(each);
                return;
            }

            // It may stand between two halls and make one of them.
            List<List<Case>> near = halls.stream().filter(hall -> hall.stream().anyMatch(other -> close(each.at(), other.at()))).toList();
            if (near.isEmpty()) {
                halls.add(new ArrayList<>(List.of(each)));
            } else {
                near.get(0).add(each);
                near.stream().skip(1).forEach(hall -> {
                    near.get(0).addAll(hall);
                    halls.removeIf(one -> one == hall);
                });
            }
        });
        Map<GlobalPos, SuitPlace> places = new HashMap<>();
        number(places, Kind.CAROUSEL, List.copyOf(carousels.values()));
        number(places, Kind.HALL, halls);
        return places;
    }

    private static void number(Map<GlobalPos, SuitPlace> places, Kind kind, List<List<Case>> groups) {
        for (int i = 0; i < groups.size(); i++) {
            SuitPlace place = new SuitPlace(kind, i + 1, groups.get(i).get(0).name());
            groups.get(i).forEach(each -> places.put(each.at(), place));
        }
    }

    private static boolean close(GlobalPos a, GlobalPos b) {
        BlockPos way = a.pos().subtract(b.pos());
        return a.dimension().equals(b.dimension()) && Math.max(Math.abs(way.getX()), Math.max(Math.abs(way.getY()), Math.abs(way.getZ()))) <= CLOSE;
    }

    /** Takes a suit off the list of its owner, or puts it back; nothing happens to the suit. */
    public static boolean hide(ServerPlayer player, UUID suit, boolean hidden) {
        ArmorySavedData data = ArmorySavedData.get(player.server);
        ArmoryRecord record = data.get(suit);
        StarkPlayerData stark = StarkPlayerData.get(player).orElse(null);
        if (stark == null || record == null || !record.owner().equals(player.getUUID())) {
            return false;
        }

        stark.hiddenSuits().removeIf(id -> data.get(id) == null);
        boolean changed = hidden ? stark.hiddenSuits().add(suit) : stark.hiddenSuits().remove(suit);
        ArmorySync.markDirty(player.getUUID());
        return changed;
    }
}
