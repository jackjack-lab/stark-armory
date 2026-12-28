package com.starksolution.assistant;

import com.starksolution.entity.ai.AirPath;
import net.minecraft.core.BlockPos;
import com.starksolution.progress.Milestone;
import com.starksolution.suit.PlatformSuits;
import com.starksolution.suit.NanoReactors;
import com.starksolution.energy.ChestReactor;
import com.starksolution.suit.SuitAccess;
import com.starksolution.entity.MechEntity;
import com.starksolution.network.HomeChoicePacket;
import com.starksolution.armory.HomePlaces;
import com.starksolution.network.PlatformChoicePacket;
import com.starksolution.network.ModNetwork;
import com.starksolution.dressing.Platforms;
import com.starksolution.dressing.PlatformBook;
import com.starksolution.block.entity.DressingPlatformBlockEntity;
import net.minecraft.core.GlobalPos;
import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.armory.ArmoryState;
import com.starksolution.armory.Depot;
import com.starksolution.armory.Orbit;
import com.starksolution.armory.Homecoming;
import com.starksolution.armory.SuitDeposit;
import com.starksolution.armory.SuitIds;
import com.starksolution.block.SuitCase;
import com.starksolution.block.entity.HallOfArmorBlockEntity;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.entity.SuitShellEntity;
import com.starksolution.protocol.Deploy;
import com.starksolution.protocol.DepositTerminal;
import com.starksolution.recall.DeliveryManager;
import com.starksolution.recall.Lending;
import com.starksolution.recall.RecallFx;
import com.starksolution.recall.RecallImplant;
import com.starksolution.recall.RecallService;
import com.starksolution.recall.SuitOffers;
import com.starksolution.suit.SuitDefinition;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Every order given from a tablet or a table ends here, where the owner, the device and the state of each suit are checked again. */
public final class AssistantOrders {
    public static final int MOST_SUITS = 64;
    /** The button is held for two seconds; a little less is accepted, for connections that hiccup. */
    public static final int HOLD_TICKS = 40;
    private static final int HOLD_AT_LEAST = 34;
    private static final int HOLD_AT_MOST = 200;
    static final String DONE = "";
    private static final Map<UUID, Armed> ARMED = new HashMap<>();
    /** Who was asked where to, and for which suits: the answer needs no tablet, the question already had its reasons. */
    private static final Map<UUID, Armed> ASKED = new HashMap<>();
    private static final int ANSWER_TICKS = 1200;

    public enum Order {
        CALL,
        HOME,
        FOLLOW,
        DEFEND,
        SEND,
        /** The self-destruct button went down. */
        ARM,
        DESTRUCT,
        PLATFORM,
        /** Stops where it is and does nothing. */
        STAY,
        /** Each to the case it came from, without asking. */
        OWN_HOME;

        private static final Order[] VALUES = values();

        @Nullable
        public static Order byId(int id) {
            return id >= 0 && id < VALUES.length ? VALUES[id] : null;
        }
    }

    private record Armed(Set<UUID> suits, int tick) {
    }

    private AssistantOrders() {
    }

    public static int give(ServerPlayer player, Order order, List<UUID> wanted, @Nullable UUID friendId) {
        return give(player, order, wanted, friendId, null);
    }

    /**
     * Returns how many suits obeyed.
     *
     * @param platform where to: a platform for {@link Order#PLATFORM}, any case of a carousel or hall for {@link Order#HOME}; null leaves
     *     the choice to the player if there is one to make
     */
    public static int give(ServerPlayer player, Order order, List<UUID> wanted, @Nullable UUID friendId, @Nullable GlobalPos platform) {
        if (!answers(player, order, wanted, platform) && !Assistant.linked(player)) {
            RecallFx.say(player, "message.starkarmory.assistant_no_link");
            return 0;
        }

        int done = obey(player, order, wanted, friendId, platform);
        if (order == Order.CALL && done > 0) {
            Milestone.CALL.reached(player);
        }

        return done;
    }

    private static boolean answers(ServerPlayer player, Order order, List<UUID> wanted, @Nullable GlobalPos place) {
        boolean answer = order == Order.OWN_HOME || place != null && (order == Order.PLATFORM || order == Order.HOME);
        Armed asked = answer ? ASKED.get(player.getUUID()) : null;
        if (asked == null || wanted.isEmpty() || !asked.suits.containsAll(wanted) || player.server.getTickCount() - asked.tick > ANSWER_TICKS) {
            return false;
        }

        ASKED.remove(player.getUUID());
        return true;
    }

    private static void asked(ServerPlayer player, List<ArmoryRecord> suits) {
        ASKED.put(player.getUUID(), new Armed(idsOf(suits), player.server.getTickCount()));
    }

    /** The suit or the mech around the player goes back, to the given place or, if there is more than one, to where the player says. */
    public static void sendBack(ServerPlayer player, @Nullable GlobalPos place) {
        MechEntity mech = SuitAccess.drivenMech(player);
        ArmoryRecord record = ArmorySavedData.get(player.server).get(mech != null ? mech.recordId() : SuitIds.wornWhole(player));
        if (record == null || !record.owner().equals(player.getUUID()) || !flies(player, record)) {
            RecallService.sendBack(player);
        } else {
            obey(player, Order.HOME, List.of(record.id()), null, place);
        }
    }

    /** Whether it goes back through the air: nanites run into their reactor, some suits only come off on a platform. */
    private static boolean flies(ServerPlayer player, ArmoryRecord record) {
        ChestReactor reactor = NanoReactors.reactor(player);
        return record.state() != ArmoryState.STOWED
            && !(record.suit() != null && record.suit().mech())
            && record.state() != ArmoryState.DESTROYED
            && !(reactor != null && record.id().equals(reactor.nanoId()))
            && !(record.state() == ArmoryState.WORN && record.heldBy(player.getUUID()) && PlatformSuits.worn(player));
    }

    /** Asked for at a platform itself: no tablet needed. */
    public static int bring(ServerPlayer player, UUID suit, GlobalPos platform) {
        return obey(player, Order.PLATFORM, List.of(suit), null, platform);
    }

    /** Asked for at the machine itself, for a suit that waits under its floor. */
    public static int homeFrom(ServerPlayer player, UUID suit) {
        return obey(player, Order.HOME, List.of(suit), null, null);
    }

    private static int obey(ServerPlayer player, Order order, List<UUID> wanted, @Nullable UUID friendId, @Nullable GlobalPos platform) {
        ArmorySavedData data = ArmorySavedData.get(player.server);
        Set<UUID> ids = new LinkedHashSet<>(wanted.subList(0, Math.min(wanted.size(), MOST_SUITS)));
        List<ArmoryRecord> suits = new ArrayList<>();
        for (UUID id : ids) {
            ArmoryRecord record = data.get(id);
            if (record != null && record.suit() != null && record.owner().equals(player.getUUID())) {
                suits.add(record);
            }
        }

        if (suits.isEmpty()) {
            RecallFx.say(player, "message.starkarmory.suit_not_registered");
            return 0;
        }

        if ((order == Order.HOME || order == Order.OWN_HOME) && suits.size() > 1) {
            // All of them home: the one on the pilot stays on.
            suits.removeIf(record -> record.state() == ArmoryState.WORN && record.heldBy(player.getUUID()));
            if (suits.isEmpty()) {
                return 0;
            }
        }

        switch (order) {
            case PLATFORM:
                return toPlatform(player, data, suits, platform);
            case HOME:
                List<ArmoryRecord> movable = suits.stream().filter(record -> flies(player, record)).toList();
                List<HomePlaces.Place> homes = platform != null || movable.isEmpty() ? List.of() : HomePlaces.of(player, movable);
                if (homes.size() > 1) {
                    asked(player, suits);
                    ModNetwork.sendToPlayer(player, new HomeChoicePacket(suits.stream().map(ArmoryRecord::id).toList(), homes));
                    return 0;
                }

                break;
            case SEND:
                return offer(player, suits, friendId);
            case ARM:
                ARMED.put(player.getUUID(), new Armed(idsOf(suits), player.server.getTickCount()));
                return 0;
            case DESTRUCT:
                Armed armed = ARMED.remove(player.getUUID());
                int held = armed == null ? 0 : player.server.getTickCount() - armed.tick;
                if (armed == null || held < HOLD_AT_LEAST || held > HOLD_AT_MOST || !armed.suits.equals(idsOf(suits))) {
                    RecallFx.say(player, "message.starkarmory.destruct_not_held");
                    return 0;
                }

                break;
            default:
        }

        if (order == Order.CALL && suits.size() == 1 && RecallService.ontoBody(player, suits.get(0))) {
            // The implants bring it onto the body, each suit in its own way; that service has its own words.
            ArmoryRecord record = suits.get(0);
            if (!fromFriend(player, record)) {
                return 0;
            }

            RecallService.call(player, record.id(), null);
            return 1;
        }

        int done = 0;
        String problem = null;
        for (ArmoryRecord record : suits) {
            String result = switch (order) {
                case CALL -> call(player, record, done, suits.size() == 1);
                case HOME, OWN_HOME -> platform == null || !flies(player, record) ? home(player, record) : homeTo(player, record, platform);
                case FOLLOW -> post(player, record, done, true);
                case DEFEND -> post(player, record, done, false);
                case STAY -> stay(player, record);
                default -> destruct(player, record, done);
            };
            if (DONE.equals(result)) {
                done++;
                data.changed(record);
            } else if (problem == null) {
                problem = result;
            }
        }

        if (done == 0) {
            RecallFx.say(player, problem);
        } else {
            Assistant.Line line = switch (order) {
                case CALL -> Assistant.Line.CALLED;
                case HOME, OWN_HOME -> Assistant.Line.HOME;
                case FOLLOW -> Assistant.Line.FOLLOW;
                case DEFEND -> Assistant.Line.DEFEND;
                case STAY -> Assistant.Line.STAY;
                default -> Assistant.Line.DESTRUCT;
            };
            Assistant.remark(player, line, done);
            if (done < suits.size()) {
                RecallFx.say(player, "message.starkarmory.assistant_partly", done, suits.size(), Component.translatable(problem));
            }
        }

        return done;
    }

    /** Written in the chat and confirmed there: as good as a button held down. */
    public static int destructConfirmed(ServerPlayer player, List<UUID> suits) {
        give(player, Order.ARM, suits, null);
        Armed armed = ARMED.get(player.getUUID());
        if (armed != null) {
            ARMED.put(player.getUUID(), new Armed(armed.suits, armed.tick - HOLD_TICKS));
        }

        return give(player, Order.DESTRUCT, suits, null);
    }

    private static Set<UUID> idsOf(List<ArmoryRecord> suits) {
        Set<UUID> ids = new LinkedHashSet<>();
        suits.forEach(record -> ids.add(record.id()));
        return ids;
    }

    static String unreachable(ArmoryRecord record) {
        return "message.starkarmory.suit_unreachable_" + record.state().name().toLowerCase(Locale.ROOT);
    }

    /** Lets a friend out of it first. False if that cannot be done right now. */
    static boolean fromFriend(ServerPlayer owner, ArmoryRecord record) {
        if (record.state() != ArmoryState.WORN || record.heldBy(owner.getUUID())) {
            return true;
        }

        ServerPlayer friend = Assistant.online(owner.server, record.holder());
        if (friend == null || DeliveryManager.isBusy(record.id()) || Lending.takeOff(owner, friend, record) == null) {
            RecallFx.say(owner, unreachable(record));
            return false;
        }

        return true;
    }

    /** Without a platform in the order, the only one there is; if there are more the player gets a list. */
    private static int toPlatform(ServerPlayer player, ArmorySavedData data, List<ArmoryRecord> suits, @Nullable GlobalPos wanted) {
        List<PlatformBook.Place> places = PlatformBook.get(player.server).placesFor(player);
        if (wanted == null && places.size() > 1) {
            asked(player, suits);
            ModNetwork.sendToPlayer(player, new PlatformChoicePacket(suits.stream().map(ArmoryRecord::id).toList(), places));
            return 0;
        }

        GlobalPos at = wanted != null ? wanted : places.isEmpty() ? null : places.get(0).at();
        DressingPlatformBlockEntity platform = places.stream().anyMatch(place -> place.at().equals(at)) ? Platforms.at(player.server, at) : null;
        if (platform == null) {
            RecallFx.say(player, "message.starkarmory.platform_none");
            return 0;
        }

        int done = 0;
        String problem = null;
        for (ArmoryRecord record : suits) {
            String result = PlatformDelivery.send(player, record, platform);
            if (DONE.equals(result)) {
                done++;
                data.changed(record);
            } else if (problem == null) {
                problem = result;
            }
        }

        if (done == 0) {
            RecallFx.say(player, problem);
        } else {
            Assistant.remark(player, Assistant.Line.PLATFORM, done);
            if (done < suits.size()) {
                RecallFx.say(player, "message.starkarmory.assistant_partly", done, suits.size(), Component.translatable(problem));
            }
        }

        return done;
    }

    private static String call(ServerPlayer player, ArmoryRecord record, int index, boolean toWear) {
        if (Platforms.wear(player, record)) {
            return DONE;
        }

        if (record.state() == ArmoryState.WORN && record.heldBy(player.getUUID())) {
            return "message.starkarmory.suit_already_worn";
        }

        if (DeliveryManager.isBusy(record.id())) {
            return "message.starkarmory.suit_on_its_way";
        }

        if (!fromFriend(player, record)) {
            return unreachable(record);
        }

        if (Depot.waiting(player.server, record) > 0) {
            return "message.starkarmory.deposit_waiting_any";
        }

        if (record.state() == ArmoryState.ORBIT) {
            boolean alone = !toWear && record.suit().sentry();
            return Orbit.drop(player, record, index, alone ? shell -> shell.guard(shell.position()) : null) ? DONE : "message.starkarmory.needs_open_sky";
        }

        SuitShellEntity shell = Deploy.near(player, record, index);
        if (shell == null) {
            return unreachable(record);
        }

        record.lend(null);
        if (toWear || !record.suit().sentry()) {
            shell.flyTo(player, false, 15);
        } else {
            shell.guard(post(player, shell, index));
        }

        return DONE;
    }

    /** From now on it belongs there; if it cannot leave, everything stays as it was. */
    private static String homeTo(ServerPlayer player, ArmoryRecord record, GlobalPos place) {
        GlobalPos before = record.home();
        GlobalPos seat = HomePlaces.seat(player, record, place);
        if (seat == null) {
            return "message.starkarmory.home_full";
        }

        record.setHome(seat);
        String result = home(player, record);
        if (!DONE.equals(result)) {
            record.setHome(before);
        }

        return result;
    }

    private static String home(ServerPlayer player, ArmoryRecord record) {
        if (DeliveryManager.isBusy(record.id())) {
            return "message.starkarmory.suit_on_its_way";
        }

        switch (record.state()) {
            case HALL:
                return record.home() == null || record.home().equals(GlobalPos.of(record.dimension(), record.pos()))
                    ? "message.starkarmory.assistant_already_home"
                    : leave(player, record);
            case WORN:
                if (record.heldBy(player.getUUID())) {
                    if (!record.id().equals(SuitIds.wornWhole(player))) {
                        return unreachable(record);
                    }

                    RecallService.sendBack(player);
                    return record.state() == ArmoryState.WORN ? "message.starkarmory.suit_no_home" : DONE;
                }

                if (!fromFriend(player, record)) {
                    return unreachable(record);
                }

                return fly(player, record);
            case SHELL:
                return fly(player, record);
            case PLATFORM:
                return leave(player, record);
            case LOOSE:
                return Lending.sendHome(player, record) ? DONE : unreachable(record);
            case DEPOSIT:
                for (SuitDeposit entry : ArmorySavedData.get(player.server).depositOf(player.getUUID())) {
                    if (record.id().equals(entry.record())) {
                        return DepositTerminal.claim(player, entry.id(), true) ? DONE : "message.starkarmory.deposit_no_case";
                    }
                }

                return unreachable(record);
            case ORBIT:
                return "message.starkarmory.assistant_already_home";
            case STOWED:
                return "message.starkarmory.assistant_stowed";
            default:
                return unreachable(record);
        }
    }

    /** From a platform or a case. */
    private static String leave(ServerPlayer player, ArmoryRecord record) {
        GlobalPos home = record.home();
        SuitShellEntity shell = home == null ? null : Deploy.near(player, record, 0);
        if (shell == null) {
            return home == null ? "message.starkarmory.suit_no_home" : unreachable(record);
        }

        record.setHome(home);
        record.lend(null);
        shell.flyHome(home, 15);
        return DONE;
    }

    private static String fly(ServerPlayer player, ArmoryRecord record) {
        SuitShellEntity shell = Deploy.find(player, record);
        if (shell != null) {
            if (shell.isVehicle()) {
                shell.ejectPassengers();
            }

            if (!Deploy.free(shell)) {
                return unreachable(record);
            }

            record.lend(null);
            shell.flyHome(record.home());
            return DONE;
        }

        // Its chunk is not loaded: the copy goes home and the one left there removes itself.
        if (!record.hasSnapshot()) {
            return unreachable(record);
        }

        Homecoming.suit(player.server, record, record.copySnapshot());
        return DONE;
    }

    private static String post(ServerPlayer player, ArmoryRecord record, int index, boolean follow) {
        if (!record.suit().sentry()) {
            return "message.starkarmory.assistant_not_alone";
        }

        if (record.state() == ArmoryState.WORN && record.heldBy(player.getUUID())) {
            return "message.starkarmory.suit_already_worn";
        }

        if (DeliveryManager.isBusy(record.id())) {
            return "message.starkarmory.suit_on_its_way";
        }

        if (Depot.waiting(player.server, record) > 0) {
            return "message.starkarmory.deposit_waiting_any";
        }

        if (record.state() == ArmoryState.ORBIT) {
            return Orbit.drop(player, record, index, follow ? SuitShellEntity::follow : shell -> shell.guard(shell.position())) ? DONE : "message.starkarmory.needs_open_sky";
        }

        SuitShellEntity shell = fromFriend(player, record) ? Deploy.near(player, record, index) : null;
        if (shell == null) {
            return unreachable(record);
        }

        record.lend(null);
        if (follow) {
            shell.follow();
        } else {
            shell.guard(post(player, shell, index));
        }

        return DONE;
    }

    private static String stay(ServerPlayer player, ArmoryRecord record) {
        if (record.state() == ArmoryState.WORN && record.heldBy(player.getUUID())) {
            return "message.starkarmory.suit_already_worn";
        }

        if (DeliveryManager.isBusy(record.id())) {
            return "message.starkarmory.suit_on_its_way";
        }

        if (record.state() == ArmoryState.HALL || record.state() == ArmoryState.PLATFORM || record.state() == ArmoryState.ORBIT || record.state() == ArmoryState.DEPOSIT) {
            return "message.starkarmory.assistant_not_out";
        }

        SuitShellEntity shell = Deploy.find(player, record);
        if (shell == null || !Deploy.free(shell)) {
            return unreachable(record);
        }

        shell.stand();
        return DONE;
    }

    /** A place around the player that is not in a wall. */
    private static Vec3 post(ServerPlayer player, SuitShellEntity shell, int index) {
        Vec3 up = new Vec3(0.0, (shell.getBbHeight() + 0.1) / 2.0, 0.0);
        return AirPath.near(shell, player.position().add(up), player.position().add(ring(index + 1)).add(up)).subtract(up);
    }

    private static Vec3 ring(int index) {
        double angle = index * 2.4;
        double radius = 2.0 + index * 0.4;
        return new Vec3(Math.cos(angle) * radius, 0.0, Math.sin(angle) * radius);
    }

    private static int offer(ServerPlayer player, List<ArmoryRecord> suits, @Nullable UUID friendId) {
        ServerPlayer friend = player.getUUID().equals(friendId) ? null : Assistant.online(player.server, friendId);
        if (friend == null || !friend.isAlive() || friend.isSpectator()) {
            RecallFx.say(player, "message.starkarmory.assistant_no_friend");
            return 0;
        }

        List<UUID> ready = suits.stream().filter(record -> record.state().recallable() && !DeliveryManager.isBusy(record.id())).map(ArmoryRecord::id).toList();
        if (ready.isEmpty()) {
            RecallFx.say(player, unreachable(suits.get(0)));
            return 0;
        }

        return SuitOffers.ask(player, friend, ready) ? ready.size() : 0;
    }

    /** The friend said yes. */
    public static boolean deliver(ServerPlayer owner, ServerPlayer friend, UUID id, boolean wear, int index) {
        ArmorySavedData data = ArmorySavedData.get(owner.server);
        ArmoryRecord record = data.get(id);
        SuitDefinition suit = record == null ? null : record.suit();
        if (suit == null || !record.owner().equals(owner.getUUID()) || !record.state().recallable() || DeliveryManager.isBusy(id)) {
            return false;
        }

        if (record.state() == ArmoryState.STOWED) {
            return false;
        }

        if (wear && RecallImplant.has(owner)) {
            RecallService.call(owner, id, friend);
            return friend.getUUID().equals(record.lentTo());
        }

        if (record.state() == ArmoryState.ORBIT) {
            boolean dropped = Orbit.drop(friend, record, index, wear || !suit.sentry() ? null : SuitShellEntity::follow);
            if (dropped) {
                record.lend(friend.getUUID());
                data.changed(record);
            }

            return dropped;
        }

        SuitShellEntity shell = Deploy.near(friend, record, index);
        if (shell == null) {
            return false;
        }

        record.lend(friend.getUUID());
        if (wear || !suit.sentry()) {
            shell.flyTo(friend, false, 15);
        } else {
            shell.follow();
        }

        data.changed(record);
        return true;
    }

    private static String destruct(ServerPlayer player, ArmoryRecord record, int index) {
        if (DeliveryManager.isBusy(record.id())) {
            return "message.starkarmory.suit_on_its_way";
        }

        SuitShellEntity shell;
        switch (record.state()) {
            case WORN:
                return "message.starkarmory.destruct_worn";
            case SHELL:
                shell = Deploy.find(player, record);
                if (shell != null) {
                    if (shell.isVehicle() || !Deploy.free(shell)) {
                        return "message.starkarmory.destruct_worn";
                    }
                }

                break;
            case HALL:
                shell = fromCase(player, record);
                if (shell == null) {
                    return "message.starkarmory.assistant_out_of_range";
                }

                break;
            case ORBIT:
                shell = null;
                break;
            default:
                return unreachable(record);
        }

        // From here on it is gone, whatever happens to the one still counting; what was learned to build it stays.
        record.setDestroyed(record.dimension(), record.pos(), List.of());
        if (shell != null) {
            shell.selfDestruct(index * 8);
        }

        return DONE;
    }

    @Nullable
    private static SuitShellEntity fromCase(ServerPlayer player, ArmoryRecord record) {
        ServerLevel level = player.server.getLevel(record.dimension());
        HallOfArmorBlockEntity hall = level == null ? null : RecallService.loadedCase(level, record);
        if (hall == null) {
            return null;
        }

        NonNullList<ItemStack> items = NonNullList.withSize(4, ItemStack.EMPTY);
        for (EquipmentSlot slot : SuitRack.SLOTS) {
            items.set(SuitRack.index(slot), hall.rack().get(slot));
        }

        Vec3 feet = SuitCase.feet(level, record.pos());
        SuitShellEntity shell = SuitShellEntity.forSuit(level, record.suit(), items, feet, SuitCase.yaw(level, record.pos()), record.id(), record.owner());
        BlockPos at = record.pos();
        record.setShell(shell.getUUID(), level.dimension(), at, items);
        hall.rack().takeAll();
        level.addFreshEntity(shell);
        if (hall.hasGlass()) {
            shell.leaveCase(at);
        }

        return shell;
    }

    public static void clear() {
        ARMED.clear();
    }
}
