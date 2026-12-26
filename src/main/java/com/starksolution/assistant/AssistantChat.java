package com.starksolution.assistant;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.EquipmentSlot;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.energy.SuitEnergy;
import com.starksolution.suit.SuitIntegrity;
import com.starksolution.suit.SuitCapabilities;
import com.starksolution.network.VoicePacket;
import com.starksolution.network.ModNetwork;
import com.starksolution.progress.GlassesLesson;
import net.minecraft.core.GlobalPos;
import com.starksolution.armory.SuitPlace;
import com.starksolution.armory.HomePlaces;
import com.starksolution.armory.ArmoryEntry;
import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.armory.ArmoryState;
import com.starksolution.armory.LostPieces;
import com.starksolution.armory.SuitDeposit;
import com.starksolution.armory.SuitIds;
import com.starksolution.config.CommonConfig;
import com.starksolution.entity.MechEntity;
import com.starksolution.protocol.CleanSlate;
import com.starksolution.protocol.DepositTerminal;
import com.starksolution.protocol.HouseParty;
import com.starksolution.protocol.RemotePilot;
import com.starksolution.protocol.SentryOrders;
import com.starksolution.recall.DeliveryManager;
import com.starksolution.recall.RecallService;
import com.starksolution.recall.SuitOffers;
import com.starksolution.suit.ModSuits;
import com.starksolution.suit.NanoReactors;
import com.starksolution.suit.SuitDefinition;
import com.starksolution.assistant.AssistantOrders.Order;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * Orders written in the chat, in Italian or English: a message that starts with the name of the assistant goes to it and
 * to nobody else, and only its writer reads the answer. What is asked goes through the same services as the tablet.
 */
@EventBusSubscriber(modid = "starkarmory")
public final class AssistantChat {
    private static final int CONFIRM_TICKS = 300;
    private static final int MOST_LINES = 20;
    private static final Map<UUID, Pending> PENDING = new HashMap<>();
    private static final Pattern NAMED = Pattern.compile("(?iu)\\b(?:chiamati|ti chiami|ti chiamerai|il tuo nome [e\u00e8]|call yourself|your name is)\\s+(.+)");
    private static final Pattern HOUSE_PARTY = words("house ?party", "festa in casa");
    private static final Pattern CLEAN_SLATE = words("clean ?slate", "tabula rasa");
    private static final Pattern YES = words("conferm\\w*", "confirm\\w*", "si", "yes", "procedi");
    private static final Pattern NO = words("no", "annulla\\w*", "cancel", "rifiut\\w*", "decline", "refuse");
    private static final Pattern ACCEPT = words("accett\\w*", "accept", "si", "yes", "indossa\\w*", "wear");
    private static final Pattern HELP = words("aiuto", "help", "comandi", "commands", "cosa sai fare");
    private static final Pattern SCAN = words("scan\\w*", "scansion\\w*", "perlustra\\w*");
    private static final Pattern DIAGNOSE = words("diagnos\\w*", "rapporto", "report");
    private static final Pattern CLOCK = words("che or[ae]", "what time", "meteo", "weather", "che tempo fa", "dove sono", "where am i");
    private static final Pattern QUIET = words("zitt[oa]", "silenzio", "muto", "mute", "be quiet", "shut up", "voce spenta", "voice off");
    private static final Pattern SPEAK = words("parla", "parlami", "speak", "unmute", "voce accesa", "voice on");
    private static final Pattern GLASSES = words("occhiali", "glasses");
    private static final Pattern EXPLAIN = words("spieg\\w*", "insegn\\w*", "come", "explain\\w*", "teach\\w*", "how");
    private static final Pattern DEPOSIT = words("deposit\\w*", "storage");
    private static final Pattern TAKE = words("prend\\w*", "dammi", "ridammi", "take", "give", "get");
    private static final Pattern CASE = words("tec\\w+", "case", "casa", "home");
    private static final Pattern PIECES = words("pezz\\w+", "pieces?");
    private static final Pattern REMOVE = words("togli\\w*", "rimuovi", "estrai", "remove", "take out");
    private static final Pattern REACTOR = words("reattore", "reactor");
    private static final Pattern DESTRUCT = words("autodistru\\w*", "distrugg\\w*", "self ?destruct\\w*", "destroy", "blow up");
    private static final Pattern SEND = words("manda", "invia", "spedisci", "presta", "offri", "send", "lend", "offer");
    private static final Pattern OFFER = words("invia", "presta", "offri", "spedisci", "lend", "offer");
    private static final Pattern STOP = words("smetti", "basta", "ferma\\w*", "stop");
    private static final Pattern PILOT = words("pilota\\w*", "pilot\\w*", "telecomand\\w*");
    private static final Pattern STATUS = words("stato", "status", "elenco", "elenca", "list\\w*", "dove", "where", "quali", "which", "energia", "energy", "carica", "charge");
    private static final Pattern LEAVE = words("esco", "uscire", "fammi uscire", "lasciami uscire", "step out", "let me out", "get me out");
    private static final Pattern DEFEND = words("dife[ns]\\w*", "protegg\\w*", "guardia", "defend\\w*", "protect\\w*", "guard");
    private static final Pattern FOLLOW = words("segu\\w*", "scort\\w*", "follow\\w*", "escort");
    private static final Pattern STAY = words("resta\\w*", "rimani\\w*", "rimang\\w*", "ferm\\w*", "stai li", "aspetta\\w*", "stay", "wait", "hold");
    private static final Pattern HERE = words("torna da me", "torna qui", "vieni\\w*", "come here", "come to me", "come back to me");
    private static final Pattern CAROUSEL = Pattern.compile("\\b(?:giostra|carosello|carousel) (\\d{1,3})\\b");
    private static final Pattern HALL = Pattern.compile("\\b(?:hall|hall of armor|sala) (\\d{1,3})\\b");
    private static final Pattern HOME = words("casa", "home", "torna\\w*", "rientr\\w*", "rimanda\\w*", "riponi", "teca", "teche", "return", "go back");
    private static final Pattern CALL = words(
        "chiam\\w*", "richiam\\w*", "port\\w*", "evoca\\w*", "voglio", "dammi", "indoss\\w*", "manda\\w*", "arriva", "serve", "mettimi", "vestimi", "call", "recall", "bring", "summon", "wear", "suit up", "suit me up",
        "get", "give", "send", "want", "need"
    );
    private static final Pattern ALL = words("tutt[eoi]", "all", "every", "everyone");
    private static final Pattern LEGION = words("legione", "legion");
    private static final Pattern FILLER = words(
        "l[aeo]?", "il", "i", "gli", "un", "una?o?", "mi", "me", "ne", "ci", "per", "favore", "piacere", "please", "a", "al", "alla", "ad", "da", "dal", "di", "del", "della", "in", "con", "su", "che", "e", "ed", "o",
        "the", "my", "to", "of", "on", "up", "and", "from", "with", "for", "here", "now", "it", "armatur\\w+", "tut[ae]", "suits?", "armou?rs?", "ora", "adesso", "subito", "qui", "qua", "addosso", "puoi", "potresti", "can", "could", "you",
        "ultima", "solita", "last", "mi[ae]", "grazie", "thanks"
    );
    @Nullable
    private static UUID speaking;
    private static boolean replied;

    private record Pending(Runnable action, int expires) {
    }

    private AssistantChat() {
    }

    private static Pattern words(String... words) {
        return Pattern.compile("(?<= )(?:" + String.join("|", words) + ")(?= )");
    }

    private static boolean has(Pattern pattern, String text) {
        return pattern.matcher(text).find();
    }

    /** First of all listeners, so that nothing else repeats the message to the others. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onChat(ServerChatEvent event) {
        ServerPlayer player = event.getPlayer();
        if (CommonConfig.CHAT_ORDERS.get() && addressed(player, event.getRawText()) != null) {
            event.setCanceled(true);
            if (player.server.isSameThread()) {
                hear(player, event.getRawText());
            } else {
                player.server.execute(() -> hear(player, event.getRawText()));
            }
        }
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        PENDING.clear();
        speaking = null;
    }

    /** While it answers a message of this player, everything it says goes to their chat. */
    public static boolean speaking(ServerPlayer player) {
        return player.getUUID().equals(speaking);
    }

    public static void reply(ServerPlayer player, Component text) {
        replied = true;
        MutableComponent name = Component.literal(Assistant.name(player)).withStyle(ChatFormatting.AQUA);
        player.sendSystemMessage(Component.translatable("assistant.starkarmory.says", name, text));
    }

    private static void reply(ServerPlayer player, String key, Object... args) {
        reply(player, Component.translatable("assistant.starkarmory.chat." + key, args));
    }

    /** The words after the name, or null if the message is not for the assistant. */
    @Nullable
    private static String addressed(ServerPlayer player, String message) {
        String name = Pattern.quote(Assistant.name(player));
        Matcher matcher = Pattern.compile("(?iu)^\\s*(?:(?:hey|ehi|ei|ok|ciao)[\\s,]+)?" + name + "(?![\\p{L}\\p{N}_])[\\s,.:;!?-]*(.*)$").matcher(message);
        return matcher.matches() ? matcher.group(1) : null;
    }

    /** True if the message was for the assistant. */
    public static boolean hear(ServerPlayer player, String message) {
        String order = addressed(player, message);
        if (order == null) {
            return false;
        }

        player.sendSystemMessage(Component.literal("<").append(player.getDisplayName()).append("> " + message).withStyle(ChatFormatting.GRAY));
        order(player, order);
        return true;
    }

    public static void order(ServerPlayer player, String order) {
        speaking = player.getUUID();
        replied = false;
        try {
            if (!player.isAlive() || player.isSpectator()) {
                reply(player, "not_now");
            } else {
                obey(player, order);
                if (!replied) {
                    reply(player, "done");
                }
            }
        } finally {
            speaking = null;
        }
    }

    private static void obey(ServerPlayer player, String order) {
        Matcher named = NAMED.matcher(order);
        if (named.find()) {
            Assistant.rename(player, named.group(1));
            return;
        }

        if (Nicknames.hear(player, order)) {
            return;
        }

        String text = Nicknames.expand(player, SuitNames.plain(order));
        if (text.isBlank()) {
            reply(player, "listening");
            return;
        }

        Pending pending = PENDING.remove(player.getUUID());
        if (pending != null && pending.expires >= player.server.getTickCount()) {
            if (has(YES, text)) {
                pending.action.run();
                return;
            }

            if (has(NO, text)) {
                reply(player, "cancelled");
                return;
            }
        }

        // A sentence that names suits is an order about them, not an answer to an offer.
        SuitNames.Found found = SuitNames.find(text);
        if (SuitOffers.waiting(player) && found.suits().isEmpty()) {
            SuitOffers.Answer answer = has(NO, text) ? SuitOffers.Answer.DECLINE : has(DEFEND, text) ? SuitOffers.Answer.DEFEND : has(ACCEPT, text) ? SuitOffers.Answer.WEAR : null;
            if (answer != null) {
                SuitOffers.answer(player, answer);
                return;
            }
        }

        if (has(GLASSES, text) && has(EXPLAIN, text)) {
            GlassesLesson.start(player);
        } else if (has(HOUSE_PARTY, text)) {
            HouseParty.start(player);
        } else if (has(CLEAN_SLATE, text)) {
            confirm(player, Component.translatable("assistant.starkarmory.chat.clean_slate"), () -> CleanSlate.start(player));
        } else if (has(SCAN, text)) {
            AreaScan.start(player);
        } else if (has(DIAGNOSE, text) && found.suits().isEmpty()) {
            diagnosis(player);
        } else if (has(CLOCK, text)) {
            clock(player);
        } else if (has(QUIET, text) || has(SPEAK, text)) {
            boolean on = !has(QUIET, text);
            ModNetwork.sendToPlayer(player, new VoicePacket(on));
            reply(player, on ? "voice_on" : "voice_off", Assistant.name(player));
        } else if (has(HELP, text)) {
            reply(player, "help", Assistant.name(player));
        } else if (has(YES, text) && found.suits().isEmpty() && text.strip().indexOf(' ') < 0) {
            reply(player, "nothing_pending");
        } else if (has(REMOVE, text) && has(REACTOR, text)) {
            NanoReactors.removeToInventory(player);
        } else {
            suits(player, order, text, found);
        }
    }

    private static void suits(ServerPlayer player, String order, String text, SuitNames.Found found) {
        ServerPlayer friend = has(SEND, text) ? friend(player, text) : null;
        if (friend != null) {
            // A name may have a number in it.
            found = SuitNames.find(text.replace(SuitNames.plain(friend.getGameProfile().getName()), " "));
        }

        Told told = friend == null && !has(HERE, text) && (has(HOME, text) || has(SEND, text) || has(CALL, text)) ? told(player, text) : null;
        if (told != null) {
            // The number of a carousel is not that of a suit.
            found = SuitNames.find(told.rest());
        }

        Wanted wanted = new Wanted(player, found.suits(), has(ALL, text), has(LEGION, text));
        if (has(PIECES, text)) {
            pieces(player, wanted);
        } else if (has(DEPOSIT, text)) {
            deposit(player, wanted, has(TAKE, text), has(CASE, text));
        } else if (has(DESTRUCT, text)) {
            destruct(player, wanted);
        } else if (told != null) {
            home(player, wanted, told.at());
        } else if (friend != null) {
            give(player, Order.SEND, wanted, record -> record.state().recallable(), friend.getUUID());
        } else if (has(PILOT, text)) {
            if (has(STOP, text)) {
                RemotePilot.stop(player, true);
            } else {
                List<ArmoryRecord> one = wanted.records(record -> record.state() == ArmoryState.SHELL || record.state() == ArmoryState.HALL);
                if (one.isEmpty()) {
                    wanted.explain();
                } else {
                    RemotePilot.start(player, one.get(0).id());
                }
            }
        } else if (has(STATUS, text)) {
            status(player, wanted);
        } else if (has(LEAVE, text)) {
            RecallService.leaveStanding(player);
        } else if (has(OFFER, text) || has(SEND, text) && !has(HOME, text) && !left(found.rest()).isEmpty()) {
            reply(player, "to_whom");
        } else if (has(DEFEND, text) || has(FOLLOW, text)) {
            boolean defend = has(DEFEND, text);
            if (wanted.named()) {
                give(player, defend ? Order.DEFEND : Order.FOLLOW, wanted, record -> record.state().recallable() && record.suit().sentry(), null);
            } else {
                SentryOrders.give(player, defend ? SentryOrders.Order.GUARD : SentryOrders.Order.FOLLOW);
            }
        } else if (has(STAY, text) && wanted.named()) {
            give(player, Order.STAY, wanted, record -> record.state() == ArmoryState.SHELL, null);
        } else if (has(HOME, text) && !has(HERE, text)) {
            home(player, wanted, null);
        } else if (has(CALL, text) || has(HERE, text) || wanted.named()) {
            call(player, wanted, found.rest());
        } else {
            reply(player, "unknown", Assistant.name(player));
        }
    }

    /** The suits a sentence is about. */
    private record Wanted(ServerPlayer player, Set<SuitDefinition> models, boolean all, boolean legion) {
        boolean named() {
            return !this.models.isEmpty() || this.all || this.legion;
        }

        /** One of each model named, the readiest; with "all" every one. */
        List<ArmoryRecord> records(Predicate<ArmoryRecord> ready) {
            List<ArmoryRecord> owned = ArmorySavedData.get(this.player.server)
                .owned(this.player.getUUID())
                .stream()
                .filter(record -> record.suit() != null && record.state() != ArmoryState.DESTROYED)
                .filter(record -> this.models.isEmpty() || this.models.contains(record.suit()))
                .filter(record -> !this.legion || record.suit().legion())
                .sorted(Comparator.comparing(record -> !ready.test(record) || DeliveryManager.isBusy(record.id())))
                .toList();
            if (this.all || this.legion || !this.named()) {
                return owned;
            }

            List<ArmoryRecord> one = new ArrayList<>();
            for (ArmoryRecord record : owned) {
                if (one.stream().noneMatch(other -> other.suit() == record.suit())) {
                    one.add(record);
                }
            }

            return one;
        }

        void explain() {
            if (this.models.isEmpty()) {
                reply(this.player, this.named() ? "none" : "which");
            } else {
                reply(this.player, "not_yours", names(List.copyOf(this.models)));
            }
        }
    }

    private static Component names(List<SuitDefinition> suits) {
        MutableComponent text = Component.empty();
        for (int i = 0; i < suits.size() && i < MOST_LINES; i++) {
            text.append(i == 0 ? "" : ", ").append(Component.translatable(suits.get(i).translationKey()));
        }

        return text;
    }

    private static void give(ServerPlayer player, Order order, Wanted wanted, Predicate<ArmoryRecord> ready, @Nullable UUID friend) {
        List<ArmoryRecord> suits = wanted.named() ? wanted.records(ready) : List.of();
        if (suits.isEmpty()) {
            wanted.explain();
            return;
        }

        if (suits.size() > 1 && (wanted.all || wanted.legion)) {
            // Of a whole armory only those that can obey count.
            List<ArmoryRecord> able = suits.stream().filter(ready).toList();
            suits = able.isEmpty() ? suits : able;
        }

        AssistantOrders.give(player, order, suits.stream().map(ArmoryRecord::id).toList(), friend);
    }

    private static void call(ServerPlayer player, Wanted wanted, String rest) {
        if (wanted.named()) {
            give(player, Order.CALL, wanted, record -> record.state().recallable(), null);
            return;
        }

        String left = left(rest);
        SuitDefinition close = left.isEmpty() ? null : SuitNames.guess(left);
        if (close != null) {
            give(player, Order.CALL, new Wanted(player, Set.of(close), false, false), record -> record.state().recallable(), null);
        } else if (!left.isEmpty()) {
            reply(player, "no_such_suit", left);
        } else if (NanoReactors.worn(player) || SuitIds.wornWhole(player) != null) {
            reply(player, Component.translatable("message.starkarmory.suit_already_worn"));
        } else {
            RecallService.callLast(player);
        }
    }

    /** The suit on the body, or the mech one drives. */
    private static void diagnosis(ServerPlayer player) {
        SuitDefinition suit = SuitCapabilities.fullSuit(player);
        if (suit == null) {
            reply(player, "diagnosis_none");
            return;
        }

        MutableComponent text = Component.translatable("assistant.starkarmory.chat.diagnosis", Component.translatable(suit.translationKey()), Math.round(SuitEnergy.ratio(player) * 100.0F));
        int worst = 100;
        for (EquipmentSlot slot : SuitRack.SLOTS) {
            ItemStack piece = player.getItemBySlot(slot);
            int left = Math.round(SuitIntegrity.ratio(piece) * 100.0F);
            worst = Math.min(worst, left);
            text.append("\n").append(piece.getHoverName()).append(": " + left + "%");
        }

        reply(player, text.append("\n").append(Component.translatable("assistant.starkarmory.chat.diagnosis." + (worst < 50 ? "repair" : "fine"))));
    }

    private static void clock(ServerPlayer player) {
        long time = (player.level().getDayTime() + 6000L) % 24000L;
        String hour = String.format(Locale.ROOT, "%02d:%02d", time / 1000L, time % 1000L * 60L / 1000L);
        String sky = player.level().isThundering() ? "storm" : player.level().isRaining() ? "rain" : "clear";
        BlockPos at = player.blockPosition();
        reply(player, "clock", hour, Component.translatable("assistant.starkarmory.chat.sky." + sky), at.getX(), at.getY(), at.getZ());
    }

    /** The words of a call that mean nothing to it: a suit or a player that is not there. */
    private static String left(String text) {
        for (Pattern known : List.of(CALL, HERE, FILLER)) {
            text = known.matcher(text).replaceAll(" ");
        }

        return text.strip().replaceAll(" +", " ");
    }

    /** A carousel or a hall a sentence is about, and the sentence without it. */
    private record Told(GlobalPos at, String rest) {
    }

    @Nullable
    private static Told told(ServerPlayer player, String text) {
        for (HomePlaces.Place place : HomePlaces.of(player, ArmorySavedData.get(player.server).owned(player.getUUID()))) {
            String name = SuitNames.plain(place.place().given());
            if (!name.isBlank() && text.contains(name)) {
                return new Told(place.at(), text.replace(name, " "));
            }

            Matcher number = (place.place().kind() == SuitPlace.Kind.CAROUSEL ? CAROUSEL : HALL).matcher(text);
            if (number.find() && Integer.parseInt(number.group(1)) == place.place().number()) {
                return new Told(place.at(), number.replaceAll(" "));
            }
        }

        return null;
    }

    private static void home(ServerPlayer player, Wanted wanted, @Nullable GlobalPos place) {
        if (place != null && wanted.named()) {
            List<ArmoryRecord> suits = wanted.records(record -> record.state() != ArmoryState.STOWED);
            if (suits.isEmpty()) {
                wanted.explain();
            } else {
                AssistantOrders.give(player, Order.HOME, suits.stream().map(ArmoryRecord::id).toList(), null, place);
            }

            return;
        }

        if (wanted.named()) {
            give(player, Order.HOME, wanted, record -> record.state() != ArmoryState.HALL && record.state() != ArmoryState.STOWED, null);
        } else if (NanoReactors.worn(player) || SuitIds.wornWhole(player) != null || player.getVehicle() instanceof MechEntity) {
            AssistantOrders.sendBack(player, place);
        } else {
            List<UUID> out = wanted.records(record -> true).stream().filter(record -> record.state() == ArmoryState.SHELL).map(ArmoryRecord::id).toList();
            if (out.isEmpty()) {
                reply(player, Component.translatable("message.starkarmory.no_sentries"));
            } else {
                AssistantOrders.give(player, Order.HOME, out, null, place);
            }
        }
    }

    private static void confirm(ServerPlayer player, Component what, Runnable action) {
        PENDING.put(player.getUUID(), new Pending(action, player.server.getTickCount() + CONFIRM_TICKS));
        reply(player, "confirm", what, Assistant.name(player), CONFIRM_TICKS / 20);
    }

    private static void destruct(ServerPlayer player, Wanted wanted) {
        List<ArmoryRecord> suits = wanted.named() ? wanted.records(record -> record.state() == ArmoryState.SHELL || record.state() == ArmoryState.HALL) : List.of();
        if (suits.isEmpty()) {
            wanted.explain();
            return;
        }

        List<UUID> ids = suits.stream().map(ArmoryRecord::id).limit(AssistantOrders.MOST_SUITS).toList();
        confirm(
            player, Component.translatable("assistant.starkarmory.chat.destruct", names(suits.stream().map(ArmoryRecord::suit).toList())), () -> AssistantOrders.destructConfirmed(player, ids)
        );
    }

    /** The longest name of an online player in the sentence. */
    @Nullable
    private static ServerPlayer friend(ServerPlayer player, String text) {
        ServerPlayer best = null;
        for (ServerPlayer other : Assistant.everyone(player.server)) {
            String name = other.getGameProfile().getName();
            if (other != player && !SuitNames.plain(name).isBlank() && text.contains(SuitNames.plain(name)) && (best == null || name.length() > best.getGameProfile().getName().length())) {
                best = other;
            }
        }

        return best;
    }

    private static void status(ServerPlayer player, Wanted wanted) {
        List<ArmoryRecord> suits = wanted.records(record -> true);
        if (suits.isEmpty()) {
            if (wanted.named()) {
                wanted.explain();
            } else {
                reply(player, "none");
            }

            return;
        }

        MutableComponent lines = Component.translatable("assistant.starkarmory.chat.status", suits.size());
        for (ArmoryRecord record : suits.subList(0, Math.min(MOST_LINES, suits.size()))) {
            ArmoryEntry entry = ArmoryEntry.of(player.server, record);
            Component state = Component.translatable("armory.starkarmory.state." + entry.state().name().toLowerCase(Locale.ROOT));
            if (!entry.friend().isEmpty()) {
                state = Component.translatable("screen.starkarmory.assistant.lent", state, entry.friend());
            }

            boolean placed = record.state() != ArmoryState.DEPOSIT && record.state() != ArmoryState.ORBIT;
            lines.append("\n").append(Component.translatable("assistant.starkarmory.chat.status." + (placed ? "line" : "stored"),
                Component.translatable(record.suit().translationKey()), state, Math.round(entry.energy() / 10.0F), entry.pos().getX(), entry.pos().getY(), entry.pos().getZ()
            ));
        }

        reply(player, lines);
    }

    /** Lines of the deposit screen that are about the suits wanted, or all of them. */
    private static List<SuitDeposit.Line> chosen(List<SuitDeposit.Line> lines, Wanted wanted) {
        return lines.stream().filter(line -> wanted.models.isEmpty() || wanted.models.contains(ModSuits.byId(line.suitId()))).toList();
    }

    private static void deposit(ServerPlayer player, Wanted wanted, boolean take, boolean toCase) {
        List<SuitDeposit.Line> stored = chosen(ArmorySavedData.get(player.server).depositOf(player.getUUID()).stream().map(entry -> entry.line(com.starksolution.armory.Depot.waiting(player.server, entry))).toList(), wanted);
        if (stored.isEmpty()) {
            reply(player, Component.translatable("screen.starkarmory.deposit.empty").append(". ").append(Component.translatable("screen.starkarmory.deposit.help")));
        } else if (!take && !toCase) {
            MutableComponent lines = Component.translatable("screen.starkarmory.deposit.count", stored.size());
            stored.stream().limit(MOST_LINES).forEach(line -> lines.append("\n").append(line(line)));
            reply(player, lines);
        } else if (!wanted.named() && stored.size() > 1) {
            reply(player, "which");
        } else {
            for (SuitDeposit.Line line : stored) {
                if (!DepositTerminal.claim(player, line.id(), toCase)) {
                    return;
                }
            }
        }
    }

    private static Component line(SuitDeposit.Line line) {
        SuitDefinition suit = ModSuits.byId(line.suitId());
        return Component.empty()
            .append(suit == null ? Component.literal(line.suitId()) : Component.translatable(suit.translationKey()))
            .append(" - ")
            .append(Component.translatable("screen.starkarmory.deposit.pieces", line.pieces()))
            .append(line.delay() > 0 ? Component.literal(" ").append(Component.translatable("screen.starkarmory.deposit.wait", com.starksolution.armory.Depot.clock(line.delay()))) : Component.empty())
            .append(line.away() ? " " : "")
            .append(line.where());
    }

    /** Pieces in chests or with other players: listed, or called back when suits are named. */
    private static void pieces(ServerPlayer player, Wanted wanted) {
        List<SuitDeposit.Line> away = chosen(LostPieces.lines(player), wanted);
        if (away.isEmpty()) {
            reply(player, "no_pieces");
        } else if (wanted.named()) {
            away.forEach(line -> LostPieces.recall(player, line.id()));
        } else {
            MutableComponent lines = Component.translatable("assistant.starkarmory.chat.pieces");
            away.stream().limit(MOST_LINES).forEach(line -> lines.append("\n").append(line(line)));
            reply(player, lines);
        }
    }
}
