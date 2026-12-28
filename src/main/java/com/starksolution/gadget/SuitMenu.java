package com.starksolution.gadget;

import com.starksolution.armory.SuitPlace;
import com.starksolution.assistant.AssistantOrders.Order;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Predicate;
import org.jetbrains.annotations.Nullable;

/** The three lists of the glasses, one inside the other: the places, the suits of one of them, what one of those can be told. */
public final class SuitMenu {
    public enum Level {
        PLACES, SUITS, ACTIONS
    }

    public enum Action {
        CALL(Order.CALL), STAY(Order.STAY), FOLLOW(Order.FOLLOW), DEFEND(Order.DEFEND), PLATFORM(Order.PLATFORM), HOME(Order.HOME), PILOT(null), HIDE(null), SHOW(null),
        PARTY(null), BACK(null),
        /** Every suit of the place that can come, all at once. */
        CALL_ALL(null), HOME_ALL(null);

        /** What the suit is told, for those that are an order. */
        @Nullable
        public final Order order;

        Action(@Nullable Order order) {
            this.order = order;
        }
    }

    public enum Kind {
        PLACE,
        /** The suits the player took off the list. */
        HIDDEN,
        /** No place at all: the House Party, one line further in so that nobody starts it by mistake. */
        PARTY
    }

    public record Group(Kind kind, @Nullable SuitPlace place, List<UUID> suits) {
        public static Group of(SuitPlace place, List<UUID> suits) {
            return new Group(Kind.PLACE, place, suits);
        }

        public static Group hidden(List<UUID> suits) {
            return new Group(Kind.HIDDEN, null, suits);
        }

        public static Group party() {
            return new Group(Kind.PARTY, null, List.of());
        }

        /** Also after a carousel got another name. */
        private boolean same(Group other) {
            return this.kind == other.kind && (this.place == null || this.place.kind() == other.place.kind() && this.place.number() == other.place.number());
        }
    }

    private static final List<Action> PARTY = List.of(Action.PARTY, Action.BACK);
    private static final List<Action> ALL = List.of(Action.CALL_ALL, Action.HOME_ALL);
    private final Predicate<UUID> piloted;
    private final Predicate<UUID> free;
    private List<Group> groups = List.of();
    private Level level = Level.PLACES;
    private int groupAt;
    private int suitAt;
    private int actionAt;

    /** @param piloted which suits can be flown from a distance */
    public SuitMenu(Predicate<UUID> piloted) {
        this(piloted, suit -> true);
    }

    /** @param free which suits can be sent with the others, all at once: not the one worn */
    public SuitMenu(Predicate<UUID> piloted, Predicate<UUID> free) {
        this.piloted = piloted;
        this.free = free;
    }

    /** The suits of the place that the lines for all of them send. */
    public List<UUID> everyone() {
        Group group = this.group();
        return group == null ? List.of() : group.suits().stream().filter(this.free).toList();
    }

    /** Only where the suits are scattered: Elsewhere, when at least one of them can go. */
    public List<Action> forAll() {
        Group group = this.group();
        boolean scattered = group != null && group.kind() == Kind.PLACE && group.place().kind() == SuitPlace.Kind.ELSEWHERE;
        return scattered && !this.everyone().isEmpty() ? ALL : List.of();
    }

    /** The line under the mark when it is not a suit. */
    @Nullable
    public Action marked() {
        Group group = this.group();
        if (group == null || this.level == Level.PLACES) {
            return null;
        }

        if (this.level == Level.ACTIONS) {
            return this.actions().get(this.actionAt);
        }

        if (this.party()) {
            return PARTY.get(this.suitAt);
        }

        int past = this.suitAt - group.suits().size();
        List<Action> all = this.forAll();
        return past < 0 ? null : past < all.size() ? all.get(past) : Action.BACK;
    }

    /** Suits come and go: the mark stays on what it was on, and a list whose reason is gone closes. */
    public void refresh(List<Group> now) {
        Group before = this.group();
        UUID suit = this.suit();
        Action line = this.level == Level.SUITS && suit == null ? this.marked() : null;
        this.groups = List.copyOf(now);
        int at = -1;
        for (int i = 0; before != null && at < 0 && i < now.size(); i++) {
            at = before.same(now.get(i)) ? i : -1;
        }

        if (at < 0) {
            this.level = Level.PLACES;
            this.groupAt = Math.max(0, Math.min(this.groupAt, now.size() - 1));
            return;
        }

        this.groupAt = at;
        List<UUID> suits = now.get(at).suits();
        if (this.level == Level.PLACES || suits.isEmpty()) {
            return;
        }

        int found = suit == null ? -1 : suits.indexOf(suit);
        if (found < 0) {
            this.level = Level.SUITS;
        }

        if (found >= 0) {
            this.suitAt = found;
        } else if (suit == null) {
            // The same line after the suits: for all of them, or the way back.
            List<Action> all = this.forAll();
            int extra = all.indexOf(line);
            this.suitAt = suits.size() + (extra >= 0 ? extra : all.size());
        } else {
            this.suitAt = Math.min(this.suitAt, suits.size() - 1);
        }
    }

    public Level level() {
        return this.level;
    }

    public List<Group> groups() {
        return this.groups;
    }

    /** The marked line. */
    public int at() {
        return switch (this.level) {
            case PLACES -> this.groupAt;
            case SUITS -> this.suitAt;
            case ACTIONS -> this.actionAt;
        };
    }

    public int size() {
        return switch (this.level) {
            case PLACES -> this.groups.size();
            case SUITS -> this.party() ? PARTY.size() : this.group().suits().size() + this.forAll().size() + 1;
            case ACTIONS -> this.actions().size();
        };
    }

    @Nullable
    public Group group() {
        return this.groupAt < this.groups.size() ? this.groups.get(this.groupAt) : null;
    }

    private boolean party() {
        return this.group() != null && this.group().kind() == Kind.PARTY;
    }

    /** The suit under the mark, or the one whose actions are shown. */
    @Nullable
    public UUID suit() {
        Group group = this.group();
        return group == null || this.level == Level.PLACES || this.suitAt >= group.suits().size() ? null : group.suits().get(this.suitAt);
    }

    /** What there is to do with the suit, or with the party. */
    public List<Action> actions() {
        if (this.party()) {
            return PARTY;
        }

        UUID suit = this.suit();
        if (suit == null) {
            return List.of(Action.BACK);
        }

        List<Action> actions = new ArrayList<>();
        for (Action action : Action.values()) {
            if (action.order != null || action == Action.PILOT && this.piloted.test(suit)) {
                actions.add(action);
            }
        }

        actions.add(Objects.requireNonNull(this.group()).kind() == Kind.HIDDEN ? Action.SHOW : Action.HIDE);
        actions.add(Action.BACK);
        return actions;
    }

    /** Round and round. */
    public void scroll(int steps) {
        int size = this.size();
        if (size > 0) {
            int at = Math.floorMod(this.at() + steps, size);
            switch (this.level) {
                case PLACES -> this.groupAt = at;
                case SUITS -> this.suitAt = at;
                case ACTIONS -> this.actionAt = at;
            }
        }
    }

    /** One list further in, or back out on the last line. Returns what is to be done, or null when there is nothing yet. */
    @Nullable
    public Action confirm() {
        if (this.group() == null) {
            return null;
        }

        switch (this.level) {
            case PLACES -> {
                this.level = Level.SUITS;
                this.suitAt = 0;
                return null;
            }
            case SUITS -> {
                if (this.suit() != null) {
                    this.level = Level.ACTIONS;
                    this.actionAt = 0;
                    return null;
                }

                Action marked = this.marked();
                this.level = Level.PLACES;
                return marked == Action.BACK ? null : marked;
            }
            default -> {
                Action action = this.actions().get(this.actionAt);
                this.level = Level.SUITS;
                return action == Action.BACK ? null : action;
            }
        }
    }

    public void close() {
        this.level = Level.PLACES;
    }
}
